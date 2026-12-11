package io.noties.markwon.ext.latex;

import org.commonmark.parser.beta.InlineContentParser;
import org.commonmark.parser.beta.InlineContentParserFactory;
import org.commonmark.parser.beta.InlineParserState;
import org.commonmark.parser.beta.ParsedInline;
import org.commonmark.parser.beta.Position;
import org.commonmark.parser.beta.Scanner;

import java.util.Collections;
import java.util.Set;

/**
 * An inline formula between {@code \(} and {@code \)}, or between {@code \[} and {@code \]} when
 * it isn't a block. The formula ends at the first {@code \)} (or {@code \]}) that isn't the second
 * character of an escaped pair, as {@code \\}. A {@code \(} with no {@code \)} after it is a
 * Markdown escape, as before. It is added to the parser builder, so it is tried before the
 * backslash escapes of the inline parser.
 *
 * @since $SNAPSHOT
 */
class JLatexMathBackslashInlineParser implements InlineContentParser {

    static class Factory implements InlineContentParserFactory {

        @Override
        public Set<Character> getTriggerCharacters() {
            return Collections.singleton('\\');
        }

        @Override
        public InlineContentParser create() {
            return new JLatexMathBackslashInlineParser();
        }
    }

    @Override
    public ParsedInline tryParse(InlineParserState inlineParserState) {

        final Scanner scanner = inlineParserState.scanner();

        // the backslash
        scanner.next();

        final char close;
        if (scanner.next('(')) {
            close = ')';
        } else if (scanner.next('[')) {
            close = ']';
        } else {
            return ParsedInline.none();
        }

        final Position start = scanner.position();

        while (scanner.hasNext()) {
            final Position position = scanner.position();
            if (scanner.next('\\')) {
                if (scanner.next(close)) {
                    final String latex = scanner.getSource(start, position).getContent();
                    if (latex.trim().isEmpty()) {
                        return ParsedInline.none();
                    }
                    final JLatexMathNode node = new JLatexMathNode();
                    node.latex(latex);
                    return ParsedInline.of(node, scanner.position());
                }
                // an escaped character, as \\, does not end the formula
                scanner.next();
            } else {
                scanner.next();
            }
        }

        return ParsedInline.none();
    }
}
