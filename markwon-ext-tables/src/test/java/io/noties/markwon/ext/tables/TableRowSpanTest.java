package io.noties.markwon.ext.tables;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.text.SpannableString;
import android.widget.TextView;

import androidx.annotation.NonNull;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

import io.noties.markwon.core.spans.TextViewSpan;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

// Cells get the row width divided by the number of columns, minus the cell padding on both sides.
// A row too narrow for that must still draw, instead of giving StaticLayout a negative width
// ("IllegalArgumentException: Layout: -N < 0").
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE)
public class TableRowSpanTest {

    @Test
    public void columns_narrower_than_cell_padding() {
        // 3 columns of 17 px, each with 2 x 20 px of padding
        final TableRowSpan span = span(20, 3);
        draw(span, canvas(50), "row");
        assertEquals(17, span.cellWidth());
    }

    @Test
    public void text_view_narrower_than_its_padding() {
        // a TextView that isn't laid out yet has a width of 0, so 0 - 10 - 10 is left for the row
        final TextView textView = new TextView(RuntimeEnvironment.getApplication());
        textView.setPadding(10, 0, 10, 0);
        final SpannableString text = new SpannableString("row");
        TextViewSpan.applyTo(text, textView);

        final TableRowSpan span = span(4, 2);
        draw(span, canvas(100), text);
        assertEquals(0, span.cellWidth());
    }

    @Test
    public void zero_width() {
        final TableRowSpan span = span(4, 2);
        draw(span, new Canvas(), "row");
        assertEquals(0, span.cellWidth());
        assertNull(span.findLayoutForHorizontalOffset(0));
    }

    // a cell's text is centered between the row's borders: the space above it equals the space below
    @Test
    public void cell_text_is_centered_between_the_borders() {
        // a 100 px row whose bottom border is 1 px: 30 px of text leaves 34 px above, 35 below the border
        assertEquals(34, TableRowSpan.cellTop(0, 99, 30));
        // the first row also has its top border inside it
        assertEquals(35, TableRowSpan.cellTop(1, 99, 30));
        // text taller than the row starts at the top border
        assertEquals(1, TableRowSpan.cellTop(1, 99, 98));
    }

    @NonNull
    private static TableRowSpan span(int cellPadding, int columns) {
        final TableTheme theme = TableTheme.emptyBuilder()
                .tableCellPadding(cellPadding)
                .build();
        final List<TableRowSpan.Cell> cells = new ArrayList<>(columns);
        for (int i = 0; i < columns; i++) {
            cells.add(new TableRowSpan.Cell(TableRowSpan.ALIGN_LEFT, "cell " + i));
        }
        return new TableRowSpan(theme, cells, false, false);
    }

    @NonNull
    private static Canvas canvas(int width) {
        return new Canvas(Bitmap.createBitmap(width, 10, Bitmap.Config.ARGB_8888));
    }

    private static void draw(@NonNull TableRowSpan span, @NonNull Canvas canvas, @NonNull CharSequence text) {
        span.draw(canvas, text, 0, text.length(), 0F, 0, 0, 10, new Paint());
    }
}
