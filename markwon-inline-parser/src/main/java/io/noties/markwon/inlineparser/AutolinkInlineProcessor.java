package io.noties.markwon.inlineparser;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.commonmark.internal.inline.AutolinkInlineParser;
import org.commonmark.node.Node;
import org.commonmark.parser.beta.InlineContentParserFactory;

/**
 * Parses autolinks, for example {@code <me@mydoma.in>}
 *
 * @since 4.2.0
 */
public class AutolinkInlineProcessor extends InlineProcessor {

    @Override
    public char specialCharacter() {
        return '<';
    }

    @Nullable
    @Override
    public Node parse(@NonNull MarkwonInlineParserContext context) {
        return parseWith(new AutolinkInlineParser(), context);
    }

    @NonNull
    @Override
    InlineContentParserFactory factory() {
        return new AutolinkInlineParser.Factory();
    }
}
