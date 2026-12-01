package io.noties.markwon.editor.handler;

import android.text.Editable;
import android.text.Spanned;
import android.text.style.StrikethroughSpan;

import androidx.annotation.NonNull;

import io.noties.markwon.editor.AbstractEditHandler;
import io.noties.markwon.editor.PersistedSpans;

/**
 * Strikes through the text between {@code ~~} or {@code ~} delimiters, for markdown rendered
 * with {@code StrikethroughPlugin} (artifact {@code markwon-ext-strikethrough}).
 *
 * @since $SNAPSHOT;
 */
public class StrikethroughEditHandler extends AbstractEditHandler<StrikethroughSpan> {

    @NonNull
    public static StrikethroughEditHandler create() {
        return new StrikethroughEditHandler();
    }

    @Override
    public void configurePersistedSpans(@NonNull PersistedSpans.Builder builder) {
        builder.persistSpan(StrikethroughSpan.class, new PersistedSpans.SpanFactory<StrikethroughSpan>() {
            @NonNull
            @Override
            public StrikethroughSpan create() {
                return new StrikethroughSpan();
            }
        });
    }

    @Override
    public void handleMarkdownSpan(
            @NonNull PersistedSpans persistedSpans,
            @NonNull Editable editable,
            @NonNull String input,
            @NonNull StrikethroughSpan span,
            int spanStart,
            int spanTextLength) {
        // the opening delimiter can follow other punctuation, for example `**~~text~~**`
        final int start = Runs.findOnLine(input, Runs.skipLineBreaks(input, spanStart), '~');
        if (start < 0) {
            return;
        }
        // commonmark-java takes one or two tildes, closed by a run of the same length
        final int length = Runs.length(input, start, '~');
        final int close = Runs.find(input, start + length, '~', length);
        if (close > 0) {
            editable.setSpan(
                    persistedSpans.get(StrikethroughSpan.class),
                    start,
                    close + length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            );
        }
    }

    @NonNull
    @Override
    public Class<StrikethroughSpan> markdownSpanType() {
        return StrikethroughSpan.class;
    }
}
