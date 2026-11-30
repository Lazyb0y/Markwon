package io.noties.markwon.inlineparser;

/**
 * Parses markdown links {@code [link](#href)}, together with {@link CloseBracketInlineProcessor}.
 * The parser itself handles {@code [}; add or exclude this processor to turn links on or off.
 *
 * @since 4.2.0
 */
public class OpenBracketInlineProcessor extends InlineProcessor {

    @Override
    public char specialCharacter() {
        return '[';
    }
}
