package io.noties.markwon.editor.handler;

import android.text.Editable;
import android.text.Spanned;

import androidx.annotation.NonNull;

import io.noties.markwon.Markwon;
import io.noties.markwon.core.MarkwonTheme;
import io.noties.markwon.core.spans.CodeSpan;
import io.noties.markwon.editor.EditHandler;
import io.noties.markwon.editor.PersistedSpans;

/**
 * Styles inline code and its backticks as the rendered markdown does.
 *
 * @since $SNAPSHOT;
 */
public class CodeEditHandler implements EditHandler<CodeSpan> {

    @NonNull
    public static CodeEditHandler create() {
        return new CodeEditHandler();
    }

    private MarkwonTheme theme;

    @Override
    public void init(@NonNull Markwon markwon) {
        theme = markwon.configuration().theme();
    }

    @Override
    public void configurePersistedSpans(@NonNull PersistedSpans.Builder builder) {
        builder.persistSpan(CodeSpan.class, new PersistedSpans.SpanFactory<CodeSpan>() {
            @NonNull
            @Override
            public CodeSpan create() {
                return new CodeSpan(theme);
            }
        });
    }

    @Override
    public void handleMarkdownSpan(
            @NonNull PersistedSpans persistedSpans,
            @NonNull Editable editable,
            @NonNull String input,
            @NonNull CodeSpan span,
            int spanStart,
            int spanTextLength) {
        // the opening backticks can follow other punctuation, for example `**`code`**`
        final int start = Runs.findOnLine(input, Runs.skipLineBreaks(input, spanStart), '`');
        if (start < 0) {
            return;
        }
        // closed by a run of as many backticks
        final int length = Runs.length(input, start, '`');
        final int close = Runs.find(input, start + length, '`', length);
        if (close > 0) {
            editable.setSpan(
                    persistedSpans.get(CodeSpan.class),
                    start,
                    close + length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            );
        }
    }

    @NonNull
    @Override
    public Class<CodeSpan> markdownSpanType() {
        return CodeSpan.class;
    }
}
