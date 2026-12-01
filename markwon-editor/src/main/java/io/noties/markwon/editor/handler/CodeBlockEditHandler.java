package io.noties.markwon.editor.handler;

import android.text.Editable;
import android.text.Spanned;

import androidx.annotation.NonNull;

import io.noties.markwon.Markwon;
import io.noties.markwon.core.MarkwonTheme;
import io.noties.markwon.core.spans.CodeBlockSpan;
import io.noties.markwon.editor.EditHandler;
import io.noties.markwon.editor.PersistedSpans;

/**
 * Styles a code block as the rendered markdown does: a fenced block from its opening fence to
 * its closing one (or the end of the text, while it isn't closed), or an indented block.
 *
 * @since $SNAPSHOT;
 */
public class CodeBlockEditHandler implements EditHandler<CodeBlockSpan> {

    @NonNull
    public static CodeBlockEditHandler create() {
        return new CodeBlockEditHandler();
    }

    private MarkwonTheme theme;

    @Override
    public void init(@NonNull Markwon markwon) {
        theme = markwon.configuration().theme();
    }

    @Override
    public void configurePersistedSpans(@NonNull PersistedSpans.Builder builder) {
        builder.persistSpan(CodeBlockSpan.class, new PersistedSpans.SpanFactory<CodeBlockSpan>() {
            @NonNull
            @Override
            public CodeBlockSpan create() {
                return new CodeBlockSpan(theme);
            }
        });
    }

    @Override
    public void handleMarkdownSpan(
            @NonNull PersistedSpans persistedSpans,
            @NonNull Editable editable,
            @NonNull String input,
            @NonNull CodeBlockSpan span,
            int spanStart,
            int spanTextLength) {

        final int from = Runs.skipLineBreaks(input, spanStart);

        final int start;
        final int end;

        final int fence = findFence(input, from);
        if (fence >= 0) {
            start = fence;
            end = closingFenceEnd(input, fence);
        } else {
            start = Runs.lineStart(input, from);
            end = indentedEnd(input, start);
        }

        if (end > start) {
            editable.setSpan(
                    persistedSpans.get(CodeBlockSpan.class),
                    start,
                    end,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            );
        }
    }

    @NonNull
    @Override
    public Class<CodeBlockSpan> markdownSpanType() {
        return CodeBlockSpan.class;
    }

    // three or more backticks or tildes on the line where the block starts, after a list or
    // block quote marker if there is one
    private static int findFence(@NonNull String input, int spanStart) {
        final int lineEnd = Runs.lineEnd(input, spanStart);
        for (int i = spanStart; i < lineEnd; i++) {
            final char c = input.charAt(i);
            if (c == '`' || c == '~') {
                return Runs.length(input, i, c) >= 3 ? i : -1;
            }
        }
        return -1;
    }

    // end of the line that closes the fence, or of the text when none does
    private static int closingFenceEnd(@NonNull String input, int fence) {
        final char c = input.charAt(fence);
        final int length = Runs.length(input, fence, c);
        int lineStart = Runs.lineEnd(input, fence) + 1;
        while (lineStart < input.length()) {
            final int lineEnd = Runs.lineEnd(input, lineStart);
            final int content = Runs.contentStart(input, lineStart, lineEnd);
            if (content < lineEnd && input.charAt(content) == c) {
                final int run = Runs.length(input, content, c);
                if (run >= length && Runs.isBlank(input, content + run, lineEnd)) {
                    return lineEnd;
                }
            }
            lineStart = lineEnd + 1;
        }
        return input.length();
    }

    // end of the last line indented by four spaces or a tab, blank lines in between included
    private static int indentedEnd(@NonNull String input, int start) {
        int end = start;
        int lineStart = start;
        while (lineStart < input.length()) {
            final int lineEnd = Runs.lineEnd(input, lineStart);
            if (Runs.isBlank(input, lineStart, lineEnd)) {
                lineStart = lineEnd + 1;
                continue;
            }
            if (!input.startsWith("    ", lineStart) && !input.startsWith("\t", lineStart)) {
                break;
            }
            end = lineEnd;
            lineStart = lineEnd + 1;
        }
        return end;
    }
}
