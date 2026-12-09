package io.noties.markwon.ext.tables;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.text.Layout;
import android.text.Spanned;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.Arrays;

import io.noties.markwon.Markwon;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

// A table set on a TextView that already has its width, as when the text is updated while it
// streams in, has its rows' heights in the first layout. Before, a row got its height only after
// it was first drawn, and every update showed the rows squashed for a frame. API 36 with native
// graphics, so the table lays out and draws as on a device.
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE, sdk = 36)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class TableFirstLayoutTest {

    private static final int WIDTH = 600;

    private static final String TABLE = "before the table\n\n"
            + "| head | head |\n|---|---|\n"
            + "| a | a cell with enough text in it to take more than one line in its column |\n"
            + "| b | c |\n\n"
            + "after the table";

    private final Context context = RuntimeEnvironment.getApplication();

    @Test
    public void equal_columns() {
        assertRowsHaveTheirHeights(TablePlugin.create(context));
    }

    @Test
    public void columns_sized_to_content() {
        assertRowsHaveTheirHeights(TablePlugin.create(builder -> builder
                .tableColumnsSizedToContent(true)));
    }

    @Test
    public void cells_drawn_in_the_text_color() {
        final Markwon markwon = Markwon.builder(context)
                .usePlugin(TablePlugin.create(context))
                .build();
        final TextView textView = laidOutTextView(markwon);

        // a TextView sets its paint's color when it draws, so the color the rows are measured
        // with is the previous one
        textView.setTextColor(Color.RED);
        markwon.setMarkdown(textView, TABLE);
        layout(textView);
        draw(textView);

        final Spanned text = (Spanned) textView.getText();
        for (TableRowSpan row : text.getSpans(0, text.length(), TableRowSpan.class)) {
            final Layout cell = row.findLayoutForHorizontalOffset(1);
            assertNotNull(cell);
            assertEquals(Color.RED, cell.getPaint().getColor());
        }
    }

    private void assertRowsHaveTheirHeights(@NonNull TablePlugin plugin) {
        final Markwon markwon = Markwon.builder(context)
                .usePlugin(plugin)
                .build();
        final TextView textView = laidOutTextView(markwon);

        markwon.setMarkdown(textView, TABLE);
        layout(textView);
        final int[] first = lineHeights(textView);

        // what the rows do once they have been drawn, when their height has changed
        draw(textView);
        textView.setText(textView.getText());
        layout(textView);
        final int[] settled = lineHeights(textView);

        assertEquals(Arrays.toString(settled), Arrays.toString(first));
    }

    // a TextView that already has its width, and has been drawn
    @NonNull
    private TextView laidOutTextView(@NonNull Markwon markwon) {
        final TextView textView = new TextView(context);
        textView.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        markwon.setMarkdown(textView, "streaming");
        layout(textView);
        draw(textView);
        return textView;
    }

    private static void layout(@NonNull TextView textView) {
        textView.measure(
                View.MeasureSpec.makeMeasureSpec(WIDTH, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        textView.layout(0, 0, WIDTH, textView.getMeasuredHeight());
    }

    private static void draw(@NonNull TextView textView) {
        final Bitmap bitmap = Bitmap.createBitmap(
                WIDTH, Math.max(1, textView.getMeasuredHeight()), Bitmap.Config.ARGB_8888);
        textView.draw(new Canvas(bitmap));
    }

    @NonNull
    private static int[] lineHeights(@NonNull TextView textView) {
        final Layout layout = textView.getLayout();
        final int[] heights = new int[layout.getLineCount()];
        for (int line = 0; line < heights.length; line++) {
            heights[line] = layout.getLineBottom(line) - layout.getLineTop(line);
        }
        return heights;
    }
}
