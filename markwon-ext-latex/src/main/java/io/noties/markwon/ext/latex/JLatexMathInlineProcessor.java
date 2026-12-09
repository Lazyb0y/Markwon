package io.noties.markwon.ext.latex;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.commonmark.node.Node;

import java.util.regex.Pattern;

import io.noties.markwon.inlineparser.InlineProcessor;

/**
 * @since 4.3.0
 */
class JLatexMathInlineProcessor extends InlineProcessor {

    // @since $SNAPSHOT anchored: the formula starts where the parser is, so a dollar sign that
    // opens no formula is text, and so is the text after it
    private static final Pattern RE = Pattern.compile("^(\\${2})([\\s\\S]+?)\\1");

    // @since $SNAPSHOT whether a formula can also be between single dollar signs
    private final boolean singleDollar;

    JLatexMathInlineProcessor() {
        this(false);
    }

    /**
     * @since $SNAPSHOT
     */
    JLatexMathInlineProcessor(boolean singleDollar) {
        this.singleDollar = singleDollar;
    }

    @Override
    public char specialCharacter() {
        return '$';
    }

    @Nullable
    @Override
    protected Node parse() {

        if (input.startsWith("$$", index)) {
            final String latex = match(RE);
            if (latex != null) {
                return node(latex.substring(2, latex.length() - 2));
            }
            if (singleDollar) {
                // two dollar signs that open no formula are text: the second does not open one
                index += 2;
                return text("$$");
            }
            return null;
        }

        return singleDollar
                ? parseSingleDollar()
                : null;
    }

    // a formula between single dollar signs, as Pandoc reads one: the opening dollar sign is
    // followed by a non-space character, and the formula ends at the next dollar sign that is not
    // escaped, which must follow a non-space character and have no digit after it. So prices, as
    // "$5 and $10", stay text
    @Nullable
    private Node parseSingleDollar() {

        final int length = input.length();
        final int start = index + 1;

        if (start >= length
                || Character.isWhitespace(input.charAt(start))) {
            return null;
        }

        int end = start;
        while (end < length && '$' != input.charAt(end)) {
            // an escaped character, as \$, does not end the formula
            end += '\\' == input.charAt(end) ? 2 : 1;
        }

        if (end >= length
                || Character.isWhitespace(input.charAt(end - 1))
                || (end + 1 < length && Character.isDigit(input.charAt(end + 1)))) {
            return null;
        }

        index = end + 1;
        return node(input.substring(start, end));
    }

    @NonNull
    private static Node node(@NonNull String latex) {
        final JLatexMathNode node = new JLatexMathNode();
        node.latex(latex);
        return node;
    }
}
