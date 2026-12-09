package io.noties.markwon.html;

import androidx.annotation.NonNull;

import java.util.Collections;
import java.util.List;

/**
 * @since 2.0.0
 */
public abstract class MarkwonHtmlParser {

    public interface FlushAction<T> {
        void apply(@NonNull List<T> tags);
    }

    public abstract <T extends Appendable & CharSequence> void processFragment(
            @NonNull T output,
            @NonNull String htmlFragment);

    /**
     * After this method exists a {@link MarkwonHtmlParser} will clear internal state for stored tags.
     * If you wish to process them further after this method exists create own copy of supplied
     * collection.
     *
     * @param documentLength known document length. This value is used to close all non-closed tags.
     *                       If you wish to keep them open (do not force close at the end of a
     *                       document pass here {@link HtmlTag#NO_END}. Later non-closed tags
     *                       can be detected by calling {@link HtmlTag#isClosed()}
     * @param action         {@link FlushAction} to be called with resulting tags ({@link HtmlTag.Inline})
     */
    public abstract void flushInlineTags(
            int documentLength,
            @NonNull FlushAction<HtmlTag.Inline> action);

    /**
     * Calls the action with the inline tags that are closed so far, in the order they were
     * opened, and forgets them. Tags still open are kept for
     * {@link #flushInlineTags(int, FlushAction)}. This lets inline tags be rendered while
     * their text is where the parser put it: Markdown can take text out of the document
     * before the end, as a table does with the text of its cells.
     * <p>
     * This implementation calls the action with no tags, so all of them wait for
     * {@link #flushInlineTags(int, FlushAction)}.
     *
     * @since $SNAPSHOT
     */
    public void flushClosedInlineTags(@NonNull FlushAction<HtmlTag.Inline> action) {
        action.apply(Collections.<HtmlTag.Inline>emptyList());
    }

    /**
     * After this method exists a {@link MarkwonHtmlParser} will clear internal state for stored tags.
     * If you wish to process them further after this method exists create own copy of supplied
     * collection.
     *
     * @param documentLength known document length. This value is used to close all non-closed tags.
     *                       If you wish to keep them open (do not force close at the end of a
     *                       document pass here {@link HtmlTag#NO_END}. Later non-closed tags
     *                       can be detected by calling {@link HtmlTag#isClosed()}
     * @param action         {@link FlushAction} to be called with resulting tags ({@link HtmlTag.Block})
     */
    public abstract void flushBlockTags(
            int documentLength,
            @NonNull FlushAction<HtmlTag.Block> action);

    public abstract void reset();

}
