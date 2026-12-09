package io.noties.markwon.html;

import android.text.Spanned;

import androidx.annotation.NonNull;

import org.commonmark.node.ListItem;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.Arrays;

import io.noties.markwon.AbstractMarkwonPlugin;
import io.noties.markwon.Markwon;
import io.noties.markwon.MarkwonSpansFactory;
import io.noties.markwon.core.CoreProps;

import static org.junit.Assert.assertEquals;

// An HTML ordered list numbers its items from its `start` attribute, read as a browser reads
// it. Before, it always started at 1.
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE)
public class HtmlOrderedListStartTest {

    @Test
    public void no_start() {
        assertNumbers("<ol><li>a</li><li>b</li></ol>", 1, 2);
    }

    @Test
    public void start() {
        assertNumbers("<ol start=\"2\"><li>a</li><li>b</li></ol>", 2, 3);
    }

    @Test
    public void negative_start() {
        assertNumbers("<ol start=\"-1\"><li>a</li><li>b</li></ol>", -1, 0);
    }

    @Test
    public void start_with_text_after_its_number() {
        assertNumbers("<ol start=\" 7th\"><li>a</li><li>b</li></ol>", 7, 8);
    }

    @Test
    public void start_not_a_number() {
        assertNumbers("<ol start=\"two\"><li>a</li><li>b</li></ol>", 1, 2);
    }

    private static void assertNumbers(@NonNull String html, int... expected) {
        final Markwon markwon = Markwon.builder(RuntimeEnvironment.getApplication())
                .usePlugin(HtmlPlugin.create())
                .usePlugin(new AbstractMarkwonPlugin() {
                    @Override
                    public void configureSpansFactory(@NonNull MarkwonSpansFactory.Builder builder) {
                        builder.setFactory(ListItem.class, (configuration, props) ->
                                new NumberSpan(CoreProps.ORDERED_LIST_ITEM_NUMBER.require(props)));
                    }
                })
                .build();

        final Spanned text = (Spanned) markwon.toMarkdown(html);
        final NumberSpan[] spans = text.getSpans(0, text.length(), NumberSpan.class);
        Arrays.sort(spans, (a, b) -> Integer.compare(text.getSpanStart(a), text.getSpanStart(b)));
        final int[] numbers = new int[spans.length];
        for (int i = 0; i < spans.length; i++) {
            numbers[i] = spans[i].number;
        }
        assertEquals(Arrays.toString(expected), Arrays.toString(numbers));
    }

    private static class NumberSpan {

        final int number;

        NumberSpan(int number) {
            this.number = number;
        }
    }
}
