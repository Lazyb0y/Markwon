package io.noties.markwon.ext.tables;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.text.Layout;
import android.text.Spanned;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;

import org.commonmark.node.Image;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.Arrays;
import java.util.Comparator;

import io.noties.markwon.AbstractMarkwonPlugin;
import io.noties.markwon.Markwon;
import io.noties.markwon.MarkwonSpansFactory;
import io.noties.markwon.core.spans.StrongEmphasisSpan;
import io.noties.markwon.html.HtmlPlugin;
import io.noties.markwon.image.ImageProps;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

// Inline HTML in a table cell, an image or a style, is rendered in the cell. A cell's text is
// taken out of the document when the cell has been visited, before the end of the document. API 36
// with native graphics, so the table lays out and draws as on a device.
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE, sdk = 36)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class TableHtmlTest {

    private static final int WIDTH = 600;

    private final Context context = RuntimeEnvironment.getApplication();

    private final Markwon markwon = Markwon.builder(context)
            .usePlugin(TablePlugin.create(context))
            .usePlugin(HtmlPlugin.create())
            .usePlugin(new AbstractMarkwonPlugin() {
                @Override
                public void configureSpansFactory(@NonNull MarkwonSpansFactory.Builder builder) {
                    builder.setFactory(Image.class, (configuration, props) ->
                            new ImageMarker(ImageProps.DESTINATION.require(props)));
                }
            })
            .build();

    @Test
    public void inline_html_styled_in_the_cell() {
        final TextView textView = textView("| head |\n|---|\n| a <b>bold</b> c |\n\nafter the table");

        final Spanned cell = cellText(textView, 1);
        assertEquals("a bold c", cell.toString());
        final StrongEmphasisSpan[] spans = cell.getSpans(0, cell.length(), StrongEmphasisSpan.class);
        assertEquals(1, spans.length);
        assertEquals(2, cell.getSpanStart(spans[0]));
        assertEquals(6, cell.getSpanEnd(spans[0]));
    }

    @Test
    public void inline_html_in_the_cell_not_styling_text_after_the_table() {
        final TextView textView = textView("| head |\n|---|\n| a <b>bold</b> c |\n\nafter the table");

        final Spanned text = (Spanned) textView.getText();
        final int after = text.toString().indexOf("after the table");
        assertEquals(0, text.getSpans(after, text.length(), StrongEmphasisSpan.class).length);
    }

    @Test
    public void image_in_the_cell() {
        final String src = "data:image/png;base64,iVBORw0KGgo=";
        final TextView textView = textView("| head |\n|---|\n| <img src=\"" + src + "\"/> |");

        final Spanned cell = cellText(textView, 1);
        assertEquals("￼", cell.toString());
        final ImageMarker[] spans = cell.getSpans(0, cell.length(), ImageMarker.class);
        assertEquals(1, spans.length);
        assertEquals(src, spans[0].destination);
        assertEquals(0, cell.getSpanStart(spans[0]));
        assertEquals(1, cell.getSpanEnd(spans[0]));
    }

    @Test
    public void inline_html_at_the_end_of_a_cell() {
        // a tag right before the cell's border, after text of more than one script
        final TextView textView = textView("| Feature | Dyson |\n| - | - |\n"
                + "| 你好，世界!  <b>1</b>| Intelligent heat control |");

        final Spanned first = cellText(textView, 1);
        assertEquals("你好，世界!  1", first.toString());
        final StrongEmphasisSpan[] spans = first.getSpans(0, first.length(), StrongEmphasisSpan.class);
        assertEquals(1, spans.length);
        assertEquals(first.length() - 1, first.getSpanStart(spans[0]));
        assertEquals(first.length(), first.getSpanEnd(spans[0]));

        final Spanned second = cellText(textView, 1, WIDTH * 3 / 4);
        assertEquals("Intelligent heat control", second.toString());
        assertEquals(0, second.getSpans(0, second.length(), StrongEmphasisSpan.class).length);
    }

    @NonNull
    private TextView textView(@NonNull String markdown) {
        final TextView textView = new TextView(context);
        markwon.setMarkdown(textView, markdown);
        textView.measure(
                View.MeasureSpec.makeMeasureSpec(WIDTH, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        textView.layout(0, 0, WIDTH, textView.getMeasuredHeight());
        final Bitmap bitmap = Bitmap.createBitmap(
                WIDTH, Math.max(1, textView.getMeasuredHeight()), Bitmap.Config.ARGB_8888);
        textView.draw(new Canvas(bitmap));
        return textView;
    }

    // the text of the first cell of a row, as the row lays it out
    @NonNull
    private static Spanned cellText(@NonNull TextView textView, int row) {
        return cellText(textView, row, 1);
    }

    // the text of the cell of a row at a horizontal offset, as the row lays it out
    @NonNull
    private static Spanned cellText(@NonNull TextView textView, int row, int x) {
        final Spanned text = (Spanned) textView.getText();
        final TableRowSpan[] rows = text.getSpans(0, text.length(), TableRowSpan.class);
        Arrays.sort(rows, Comparator.comparingInt(text::getSpanStart));
        final Layout layout = rows[row].findLayoutForHorizontalOffset(x);
        assertNotNull(layout);
        return (Spanned) layout.getText();
    }

    private static class ImageMarker {
        final String destination;

        ImageMarker(@NonNull String destination) {
            this.destination = destination;
        }
    }
}
