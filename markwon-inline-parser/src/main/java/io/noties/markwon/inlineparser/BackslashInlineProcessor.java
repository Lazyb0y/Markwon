package io.noties.markwon.inlineparser;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.commonmark.internal.inline.BackslashInlineParser;
import org.commonmark.node.Node;
import org.commonmark.parser.beta.InlineContentParserFactory;

/**
 * Parses backslash escapes {@code \*}, and a backslash at the end of a line as a hard line break
 *
 * @since 4.2.0
 */
public class BackslashInlineProcessor extends InlineProcessor {

    @Override
    public char specialCharacter() {
        return '\\';
    }

    @Nullable
    @Override
    public Node parse(@NonNull MarkwonInlineParserContext context) {
        return parseWith(new BackslashInlineParser(), context);
    }

    @NonNull
    @Override
    InlineContentParserFactory factory() {
        return new BackslashInlineParser.Factory();
    }
}
