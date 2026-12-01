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
        final int start = input.indexOf('~', spanStart);
        if (start < 0) {
            return;
        }
        // commonmark-java takes one or two tildes, closed by a run of the same length
        final int length = runLength(input, start);
        final int close = findRun(input, start + length, length);
        if (close > start + length) {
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

    private static int runLength(@NonNull String input, int start) {
        int end = start;
        while (end < input.length() && input.charAt(end) == '~') {
            end += 1;
        }
        return end - start;
    }

    // start of the next run of exactly `length` tildes, or -1
    private static int findRun(@NonNull String input, int from, int length) {
        int i = input.indexOf('~', from);
        while (i >= 0) {
            final int run = runLength(input, i);
            if (run == length) {
                return i;
            }
            i = input.indexOf('~', i + run);
        }
        return -1;
    }
}
