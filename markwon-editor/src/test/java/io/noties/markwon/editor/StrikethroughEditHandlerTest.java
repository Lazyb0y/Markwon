package io.noties.markwon.editor;

import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.StrikethroughSpan;

import androidx.annotation.NonNull;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.Arrays;
import java.util.Comparator;

import io.noties.markwon.Markwon;
import io.noties.markwon.editor.handler.StrikethroughEditHandler;
import io.noties.markwon.editor.handler.StrongEmphasisEditHandler;
import io.noties.markwon.ext.strikethrough.StrikethroughPlugin;

import static org.junit.Assert.assertEquals;

@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE)
public class StrikethroughEditHandlerTest {

    @Test
    public void tildes_are_punctuation_without_the_handler() {
        final SpannableStringBuilder text = process(false, "a ~~b~~ c");
        assertSpans(text, PunctuationSpan.class, 2, 4, 5, 7);
        assertSpans(text, StrikethroughSpan.class);
    }

    @Test
    public void two_tildes() {
        final SpannableStringBuilder text = process(true, "a ~~b~~ c");
        assertSpans(text, StrikethroughSpan.class, 2, 7);
        assertSpans(text, PunctuationSpan.class, 2, 4, 5, 7);
    }

    @Test
    public void one_tilde() {
        assertSpans(process(true, "a ~b~ c"), StrikethroughSpan.class, 2, 5);
    }

    @Test
    public void several() {
        assertSpans(process(true, "~~one~~ and ~two~"), StrikethroughSpan.class, 0, 7, 12, 17);
    }

    @Test
    public void tilde_inside() {
        // a single tilde doesn't close two
        assertSpans(process(true, "~~a ~ b~~"), StrikethroughSpan.class, 0, 9);
    }

    @Test
    public void inside_strong_emphasis() {
        assertSpans(process(true, "**~~a~~**"), StrikethroughSpan.class, 2, 7);
    }

    @Test
    public void around_strong_emphasis() {
        assertSpans(process(true, "~~**a**~~"), StrikethroughSpan.class, 0, 9);
    }

    @Test
    public void not_closed() {
        assertSpans(process(true, "~~a"), StrikethroughSpan.class);
    }

    @NonNull
    private static SpannableStringBuilder process(boolean handler, @NonNull String input) {
        final Markwon markwon = Markwon.builder(RuntimeEnvironment.getApplication())
                .usePlugin(StrikethroughPlugin.create())
                .build();
        final MarkwonEditor.Builder builder = MarkwonEditor.builder(markwon)
                .useEditHandler(StrongEmphasisEditHandler.create());
        if (handler) {
            builder.useEditHandler(StrikethroughEditHandler.create());
        }
        final SpannableStringBuilder text = new SpannableStringBuilder(input);
        builder.build().process(text);
        return text;
    }

    // starts and ends of the spans of a type, in text order
    private static void assertSpans(@NonNull Spanned text, @NonNull Class<?> type, int... expected) {
        final Object[] spans = text.getSpans(0, text.length(), type);
        Arrays.sort(spans, new Comparator<Object>() {
            @Override
            public int compare(Object o1, Object o2) {
                return Integer.compare(text.getSpanStart(o1), text.getSpanStart(o2));
            }
        });
        final int[] actual = new int[spans.length * 2];
        for (int i = 0; i < spans.length; i++) {
            actual[i * 2] = text.getSpanStart(spans[i]);
            actual[i * 2 + 1] = text.getSpanEnd(spans[i]);
        }
        assertEquals(Arrays.toString(expected), Arrays.toString(actual));
    }
}
