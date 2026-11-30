package io.noties.markwon.inlineparser;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.commonmark.internal.inline.EntityInlineParser;
import org.commonmark.node.Node;
import org.commonmark.parser.beta.InlineContentParserFactory;

/**
 * Parses HTML entities {@code &amp;}
 *
 * @since 4.2.0
 */
public class EntityInlineProcessor extends InlineProcessor {

    @Override
    public char specialCharacter() {
        return '&';
    }

    @Nullable
    @Override
    public Node parse(@NonNull MarkwonInlineParserContext context) {
        return parseWith(new EntityInlineParser(), context);
    }

    @NonNull
    @Override
    InlineContentParserFactory factory() {
        return new EntityInlineParser.Factory();
    }
}
