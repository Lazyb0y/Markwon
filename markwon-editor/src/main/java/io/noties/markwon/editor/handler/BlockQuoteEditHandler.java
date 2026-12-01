package io.noties.markwon.editor.handler;

import android.text.Editable;
import android.text.Spanned;

import androidx.annotation.NonNull;

import io.noties.markwon.Markwon;
import io.noties.markwon.core.MarkwonTheme;
import io.noties.markwon.core.spans.BlockQuoteSpan;
import io.noties.markwon.editor.EditHandler;
import io.noties.markwon.editor.PersistedSpans;

/**
 * Draws the block quote stripe next to the lines of a quote: from the line where it starts,
 * through the lines that follow it starting with {@code >}. A line continuing a quoted paragraph
 * without {@code >} is not included.
 *
 * @since $SNAPSHOT;
 */
public class BlockQuoteEditHandler implements EditHandler<BlockQuoteSpan> {

    @NonNull
    public static BlockQuoteEditHandler create() {
        return new BlockQuoteEditHandler();
    }

    private MarkwonTheme theme;

    @Override
    public void init(@NonNull Markwon markwon) {
        theme = markwon.configuration().theme();
    }

    @Override
    public void configurePersistedSpans(@NonNull PersistedSpans.Builder builder) {
        builder.persistSpan(BlockQuoteSpan.class, new PersistedSpans.SpanFactory<BlockQuoteSpan>() {
            @NonNull
            @Override
            public BlockQuoteSpan create() {
                return new BlockQuoteSpan(theme);
            }
        });
    }

    @Override
    public void handleMarkdownSpan(
            @NonNull PersistedSpans persistedSpans,
            @NonNull Editable editable,
            @NonNull String input,
            @NonNull BlockQuoteSpan span,
            int spanStart,
            int spanTextLength) {

        final int start = Runs.lineStart(input, Runs.skipLineBreaks(input, spanStart));

        int end = Runs.lineEnd(input, start);
        int lineStart = end + 1;
        while (lineStart < input.length()) {
            final int lineEnd = Runs.lineEnd(input, lineStart);
            if (!startsWithMarker(input, lineStart, lineEnd)) {
                break;
            }
            end = lineEnd;
            lineStart = lineEnd + 1;
        }

        if (end > start) {
            editable.setSpan(
                    persistedSpans.get(BlockQuoteSpan.class),
                    start,
                    end,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            );
        }
    }

    @NonNull
    @Override
    public Class<BlockQuoteSpan> markdownSpanType() {
        return BlockQuoteSpan.class;
    }

    // `>` after at most three spaces
    private static boolean startsWithMarker(@NonNull String input, int lineStart, int lineEnd) {
        int i = lineStart;
        while (i < lineEnd && i - lineStart < 3 && input.charAt(i) == ' ') {
            i += 1;
        }
        return i < lineEnd && input.charAt(i) == '>';
    }
}
