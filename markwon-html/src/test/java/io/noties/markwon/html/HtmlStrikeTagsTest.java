package io.noties.markwon.html;

import android.text.Spanned;
import android.text.style.StrikethroughSpan;

import androidx.annotation.NonNull;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import io.noties.markwon.Markwon;

import static org.junit.Assert.assertEquals;

// <s>, <del> and the older <strike> all strike their text through.
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE)
public class HtmlStrikeTagsTest {

    private final Markwon markwon = Markwon.builder(RuntimeEnvironment.getApplication())
            .usePlugin(HtmlPlugin.create())
            .build();

    @Test
    public void s() {
        assertStruckThrough("<s>text</s>");
    }

    @Test
    public void del() {
        assertStruckThrough("<del>text</del>");
    }

    @Test
    public void strike() {
        assertStruckThrough("<strike>text</strike>");
    }

    private void assertStruckThrough(@NonNull String html) {
        final Spanned spanned = markwon.toMarkdown("a " + html + " b");
        assertEquals("a text b", spanned.toString());

        final StrikethroughSpan[] spans = spanned.getSpans(0, spanned.length(), StrikethroughSpan.class);
        assertEquals(1, spans.length);
        assertEquals(2, spanned.getSpanStart(spans[0]));
        assertEquals(6, spanned.getSpanEnd(spans[0]));
    }
}
