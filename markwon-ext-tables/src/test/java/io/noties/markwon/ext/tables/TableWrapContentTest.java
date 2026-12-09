package io.noties.markwon.ext.tables;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.text.Layout;
import android.text.Spanned;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.Arrays;
import java.util.Comparator;

import io.noties.markwon.Markwon;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

// A TextView whose width wraps its content (measured AT_MOST, as for wrap_content) is as wide as
// its table needs, up to the width it is given. API 36 with native graphics, so the table measures
// and draws as on a device.
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE, sdk = 36)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class TableWrapContentTest {

    private static final int MAX_WIDTH = 600;
    private static final int PADDING = 10;

    private static final String NARROW = "| head | head |\n|---|---|\n| a | b |\n";
    private static final String WIDE = "| head | head |\n|---|---|\n"
            + "| a cell with a lot of text that would not fit on one line, as it goes on and on, "
            + "and on again, well past the width that the text view is given | b |\n";

    private final Context context = RuntimeEnvironment.getApplication();

    @Test
    public void narrow_table_as_wide_as_its_content() {
        assertAsWideAsContent(false);
    }

    @Test
    public void narrow_table_as_wide_as_its_content_columns_sized_to_content() {
        assertAsWideAsContent(true);
    }

    @Test
    public void wide_table_as_wide_as_allowed() {
        assertAsWideAsAllowed(false);
    }

    @Test
    public void wide_table_as_wide_as_allowed_columns_sized_to_content() {
        assertAsWideAsAllowed(true);
    }

    private void assertAsWideAsContent(boolean sizedToContent) {
        final TextView textView = textView(sizedToContent, NARROW);

        final int width = measure(textView);
        assertTrue("width: " + width, width > 2 * PADDING);
        assertTrue("width: " + width, width < MAX_WIDTH);

        draw(textView);

        // no cell wraps its text
        for (TableRowSpan row : rows(textView)) {
            assertEquals(1, cell(row, 1).getLineCount());
            assertEquals(1, cell(row, width - 2 * PADDING - 1).getLineCount());
        }

        // and the width stays as it is once the rows are laid out
        assertEquals(width, measure(textView));
    }

    private void assertAsWideAsAllowed(boolean sizedToContent) {
        final TextView textView = textView(sizedToContent, WIDE);

        assertEquals(MAX_WIDTH, measure(textView));

        draw(textView);

        assertEquals(MAX_WIDTH, measure(textView));
    }

    @NonNull
    private TextView textView(boolean sizedToContent, @NonNull String markdown) {
        final Markwon markwon = Markwon.builder(context)
                .usePlugin(TablePlugin.create(builder -> builder
                        .tableColumnsSizedToContent(sizedToContent)))
                .build();
        final TextView textView = new TextView(context);
        textView.setPadding(PADDING, PADDING, PADDING, PADDING);
        markwon.setMarkdown(textView, markdown);
        return textView;
    }

    private static int measure(@NonNull TextView textView) {
        textView.measure(
                View.MeasureSpec.makeMeasureSpec(MAX_WIDTH, View.MeasureSpec.AT_MOST),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        return textView.getMeasuredWidth();
    }

    private static void draw(@NonNull TextView textView) {
        textView.layout(0, 0, textView.getMeasuredWidth(), textView.getMeasuredHeight());
        final Bitmap bitmap = Bitmap.createBitmap(
                textView.getMeasuredWidth(),
                Math.max(1, textView.getMeasuredHeight()),
                Bitmap.Config.ARGB_8888);
        textView.draw(new Canvas(bitmap));
    }

    @NonNull
    private static TableRowSpan[] rows(@NonNull TextView textView) {
        final Spanned text = (Spanned) textView.getText();
        final TableRowSpan[] rows = text.getSpans(0, text.length(), TableRowSpan.class);
        Arrays.sort(rows, Comparator.comparingInt(text::getSpanStart));
        assertEquals(2, rows.length);
        return rows;
    }

    @NonNull
    private static Layout cell(@NonNull TableRowSpan row, int x) {
        final Layout layout = row.findLayoutForHorizontalOffset(x);
        assertNotNull(layout);
        return layout;
    }
}
