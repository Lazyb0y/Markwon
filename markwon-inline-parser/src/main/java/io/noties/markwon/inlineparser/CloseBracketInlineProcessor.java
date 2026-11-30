package io.noties.markwon.inlineparser;

/**
 * Parses markdown links and images: {@code ]} closes what {@link OpenBracketInlineProcessor} or
 * {@link BangInlineProcessor} opened. The parser itself handles {@code ]}; add or exclude this
 * processor to turn links and images on or off.
 *
 * @since 4.2.0
 */
public class CloseBracketInlineProcessor extends InlineProcessor {

    @Override
    public char specialCharacter() {
        return ']';
    }
}
