package io.noties.markwon.ext.latex;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.commonmark.node.Block;
import org.commonmark.parser.SourceLine;
import org.commonmark.parser.block.AbstractBlockParser;
import org.commonmark.parser.block.AbstractBlockParserFactory;
import org.commonmark.parser.block.BlockContinue;
import org.commonmark.parser.block.BlockStart;
import org.commonmark.parser.block.MatchedBlockParser;
import org.commonmark.parser.block.ParserState;

/**
 * A formula block between {@code \[} and {@code \]}: either each on a line of its own, as
 * {@code $$} is, or a whole line {@code \[ x^2 \]}. As for {@code $$}, the lines can be indented
 * by up to 3 spaces.
 *
 * @since $SNAPSHOT
 */
class JLatexMathBracketBlockParser extends AbstractBlockParser {

    private static final String OPEN = "\\[";
    private static final String CLOSE = "\\]";

    // lines indented by 4 or more spaces are indented code
    private static final int CODE_BLOCK_INDENT = 4;

    private final JLatexMathBlock block = new JLatexMathBlock();

    private final StringBuilder builder = new StringBuilder();

    // a block on one line is complete when it starts
    private final boolean complete;

    JLatexMathBracketBlockParser(@Nullable String latex) {
        this.complete = latex != null;
        if (latex != null) {
            builder.append(latex);
        }
    }

    @Override
    public Block getBlock() {
        return block;
    }

    @Override
    public BlockContinue tryContinue(ParserState parserState) {
        if (complete) {
            return BlockContinue.none();
        }

        if (parserState.getIndent() < CODE_BLOCK_INDENT) {
            final CharSequence line = parserState.getLine().getContent();
            final String rest = line.subSequence(parserState.getNextNonSpaceIndex(), line.length())
                    .toString()
                    .trim();
            if (CLOSE.equals(rest)) {
                return BlockContinue.finished();
            }
        }

        return BlockContinue.atIndex(parserState.getIndex());
    }

    @Override
    public void addLine(SourceLine line) {
        if (!complete) {
            builder.append(line.getContent());
            builder.append('\n');
        }
    }

    @Override
    public void closeBlock() {
        block.latex(builder.toString());
    }

    static class Factory extends AbstractBlockParserFactory {

        @Override
        public BlockStart tryStart(ParserState state, MatchedBlockParser matchedBlockParser) {

            if (state.getIndent() >= CODE_BLOCK_INDENT) {
                return BlockStart.none();
            }

            final CharSequence line = state.getLine().getContent();
            final String rest = line.subSequence(state.getNextNonSpaceIndex(), line.length())
                    .toString()
                    .trim();

            if (!rest.startsWith(OPEN)) {
                return BlockStart.none();
            }

            // \[ on a line of its own
            if (OPEN.equals(rest)) {
                return BlockStart.of(new JLatexMathBracketBlockParser(null))
                        .atIndex(line.length());
            }

            // a whole line \[ ... \], where the first \] ends the line
            final int close = findClose(rest, OPEN.length());
            if (close == rest.length() - CLOSE.length()) {
                final String latex = rest.substring(OPEN.length(), close).trim();
                if (!latex.isEmpty()) {
                    return BlockStart.of(new JLatexMathBracketBlockParser(latex))
                            .atIndex(line.length());
                }
            }

            // anything else is text, where \[ ... \] is an inline formula
            return BlockStart.none();
        }
    }

    // the index of the first \] from start that isn't the second character of an escaped pair, as
    // \\, or -1
    private static int findClose(@NonNull String text, int start) {
        for (int i = start, length = text.length(); i < length - 1; i++) {
            if ('\\' == text.charAt(i)) {
                if (']' == text.charAt(i + 1)) {
                    return i;
                }
                i += 1;
            }
        }
        return -1;
    }
}
