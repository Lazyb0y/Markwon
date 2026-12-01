package io.noties.markwon.editor.handler;

import android.text.SpannableStringBuilder;
import android.text.Spanned;

import androidx.annotation.NonNull;

import org.robolectric.RuntimeEnvironment;

import java.util.Arrays;
import java.util.Comparator;

import io.noties.markwon.Markwon;
import io.noties.markwon.editor.EditHandler;
import io.noties.markwon.editor.MarkwonEditor;

import static org.junit.Assert.assertEquals;

abstract class EditHandlerTesting {

    // the input after the editor processed it with the handler
    @NonNull
    static SpannableStringBuilder process(@NonNull EditHandler<?> handler, @NonNull String input) {
        return process(Markwon.create(RuntimeEnvironment.getApplication()), handler, input);
    }

    @NonNull
    static SpannableStringBuilder process(
            @NonNull Markwon markwon,
            @NonNull EditHandler<?> handler,
            @NonNull String input) {
        final SpannableStringBuilder text = new SpannableStringBuilder(input);
        MarkwonEditor.builder(markwon)
                .useEditHandler(handler)
                .build()
                .process(text);
        return text;
    }

    // starts and ends of the spans of a type, in text order
    static void assertSpans(@NonNull final Spanned text, @NonNull Class<?> type, int... expected) {
        final Object[] spans = text.getSpans(0, text.length(), type);
        Arrays.sort(spans, new Comparator<Object>() {
            @Override
            public int compare(Object o1, Object o2) {
                final int byStart = Integer.compare(text.getSpanStart(o1), text.getSpanStart(o2));
                return byStart != 0
                        ? byStart
                        : Integer.compare(text.getSpanEnd(o2), text.getSpanEnd(o1));
            }
        });
        final int[] actual = new int[spans.length * 2];
        for (int i = 0; i < spans.length; i++) {
            actual[i * 2] = text.getSpanStart(spans[i]);
            actual[i * 2 + 1] = text.getSpanEnd(spans[i]);
        }
        assertEquals(Arrays.toString(expected), Arrays.toString(actual));
    }

    private EditHandlerTesting() {
    }
}
