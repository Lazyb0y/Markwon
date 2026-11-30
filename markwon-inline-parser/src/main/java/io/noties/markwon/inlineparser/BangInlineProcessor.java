package io.noties.markwon.inlineparser;

/**
 * Parses markdown images {@code ![alt](#href)}, together with {@link CloseBracketInlineProcessor}.
 * The parser itself handles {@code ![}; add or exclude this processor to turn images on or off.
 *
 * @since 4.2.0
 */
public class BangInlineProcessor extends InlineProcessor {

    @Override
    public char specialCharacter() {
        return '!';
    }
}
