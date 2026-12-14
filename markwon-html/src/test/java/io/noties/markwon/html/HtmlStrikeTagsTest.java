package io.noties.markwon.html;

import android.text.Spanned;
import android.text.style.StrikethroughSpan;

import androidx.annotation.NonNull;

import org.commonmark.ext.gfm.strikethrough.Strikethrough;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import io.noties.markwon.AbstractMarkwonPlugin;
import io.noties.markwon.Markwon;
import io.noties.markwon.MarkwonSpansFactory;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

// <s>, <del> and the older <strike> all strike their text through. They use the span that
// Markdown strikethrough gets, when one is set up, and a StrikethroughSpan otherwise, even when
// commonmark's strikethrough extension is on the classpath (as it is for these tests).
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE)
public class HtmlStrikeTagsTest {

    private final Markwon markwon = Markwon.builder(RuntimeEnvironment.getApplication())
            .usePlugin(HtmlPlugin.create())
            .build();

    @Test
    public void s() {
        assertStruckThrough(markwon, "<s>text</s>");
    }

    @Test
    public void del() {
        assertStruckThrough(markwon, "<del>text</del>");
    }

    @Test
    public void strike() {
        assertStruckThrough(markwon, "<strike>text</strike>");
    }

    @Test
    public void markdown_strikethrough_span() {
        final Markwon markwon = Markwon.builder(RuntimeEnvironment.getApplication())
                .usePlugin(HtmlPlugin.create())
                .usePlugin(new AbstractMarkwonPlugin() {
                    @Override
                    public void configureSpansFactory(@NonNull MarkwonSpansFactory.Builder builder) {
                        builder.setFactory(Strikethrough.class,
                                (configuration, props) -> new MarkdownStrikethroughSpan());
                    }
                })
                .build();
        final StrikethroughSpan span = assertStruckThrough(markwon, "<del>text</del>");
        assertTrue(span instanceof MarkdownStrikethroughSpan);
    }

    @NonNull
    private static StrikethroughSpan assertStruckThrough(@NonNull Markwon markwon, @NonNull String html) {
        final Spanned spanned = markwon.toMarkdown("a " + html + " b");
        assertEquals("a text b", spanned.toString());

        final StrikethroughSpan[] spans = spanned.getSpans(0, spanned.length(), StrikethroughSpan.class);
        assertEquals(1, spans.length);
        assertEquals(2, spanned.getSpanStart(spans[0]));
        assertEquals(6, spanned.getSpanEnd(spans[0]));
        return spans[0];
    }

    private static class MarkdownStrikethroughSpan extends StrikethroughSpan {
    }
}
