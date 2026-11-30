package io.noties.markwon.inlineparser;

/**
 * Parses a line ending as a soft line break, or as a hard line break after two or more spaces.
 * The parser itself handles it; add or exclude this processor to turn line breaks on or off.
 *
 * @since 4.2.0
 */
public class NewLineInlineProcessor extends InlineProcessor {

    @Override
    public char specialCharacter() {
        return '\n';
    }
}
