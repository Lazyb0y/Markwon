package io.noties.markwon.inlineparser;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.commonmark.internal.inline.BackticksInlineParser;
import org.commonmark.node.Node;
import org.commonmark.parser.beta.InlineContentParserFactory;

/**
 * Parses inline code surrounded with {@code `} chars {@code `code`}
 *
 * @since 4.2.0
 */
public class BackticksInlineProcessor extends InlineProcessor {

    @Override
    public char specialCharacter() {
        return '`';
    }

    @Nullable
    @Override
    public Node parse(@NonNull MarkwonInlineParserContext context) {
        return parseWith(new BackticksInlineParser(), context);
    }

    @NonNull
    @Override
    InlineContentParserFactory factory() {
        return new BackticksInlineParser.Factory();
    }
}
