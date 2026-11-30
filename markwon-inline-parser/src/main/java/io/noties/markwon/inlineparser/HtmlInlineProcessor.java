package io.noties.markwon.inlineparser;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.commonmark.internal.inline.HtmlInlineParser;
import org.commonmark.node.Node;
import org.commonmark.parser.beta.InlineContentParserFactory;

/**
 * Parses inline HTML tags
 *
 * @since 4.2.0
 */
public class HtmlInlineProcessor extends InlineProcessor {

    @Override
    public char specialCharacter() {
        return '<';
    }

    @Nullable
    @Override
    public Node parse(@NonNull MarkwonInlineParserContext context) {
        return parseWith(new HtmlInlineParser(), context);
    }

    @NonNull
    @Override
    InlineContentParserFactory factory() {
        return new HtmlInlineParser.Factory();
    }
}
