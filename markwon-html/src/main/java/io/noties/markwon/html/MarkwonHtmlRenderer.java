package io.noties.markwon.html;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.List;

import io.noties.markwon.MarkwonVisitor;

/**
 * @since 2.0.0
 */
public abstract class MarkwonHtmlRenderer {

    public abstract void render(
            @NonNull MarkwonVisitor visitor,
            @NonNull MarkwonHtmlParser parser
    );

    @Nullable
    public abstract TagHandler tagHandler(@NonNull String tagName);

    /**
     * Renders the inline tags that the parser has closed so far, see
     * {@link MarkwonHtmlParser#flushClosedInlineTags(MarkwonHtmlParser.FlushAction)}. An inner
     * tag is rendered before the outer one, so its spans are applied over the outer tag's.
     *
     * @since $SNAPSHOT
     */
    public void renderClosedInlineTags(
            @NonNull final MarkwonVisitor visitor,
            @NonNull MarkwonHtmlParser parser) {
        parser.flushClosedInlineTags(new MarkwonHtmlParser.FlushAction<HtmlTag.Inline>() {
            @Override
            public void apply(@NonNull List<HtmlTag.Inline> tags) {
                // last opened first
                for (int i = tags.size() - 1; i >= 0; i--) {
                    final HtmlTag.Inline inline = tags.get(i);
                    final TagHandler handler = tagHandler(inline.name());
                    if (handler != null) {
                        handler.handle(visitor, MarkwonHtmlRenderer.this, inline);
                    }
                }
            }
        });
    }
}
