package io.noties.markwon.ext.tables;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;

import androidx.annotation.NonNull;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

// With TableTheme#tableColumnsSizedToContent, the rows of one table share column widths measured
// from all their cells. Native graphics, so text is really measured.
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class TableColumnsSizedToContentTest {

    private static final String SHORT = "1";
    private static final String LONG = "A much longer description that wraps over several lines in its cell";

    @Test
    public void rows_share_widths_that_follow_the_content() {
        final TableColumns columns = new TableColumns();
        final TableRowSpan header = span(columns, true, "Id", "Description");
        final TableRowSpan row = span(columns, false, SHORT, LONG);

        draw(header, 400);
        draw(row, 400);

        assertEquals(header.cellWidthAt(0), row.cellWidthAt(0));
        assertEquals(header.cellWidthAt(1), row.cellWidthAt(1));
        assertEquals(400, row.cellWidthAt(0) + row.cellWidthAt(1));
        // the column with a short word gets little, the long text gets the rest
        assertTrue(row.cellWidthAt(0) < 100);
    }

    @Test
    public void hit_test_follows_the_widths() {
        final TableColumns columns = new TableColumns();
        final TableRowSpan row = span(columns, false, SHORT, LONG);
        draw(row, 400);

        final int first = row.cellWidthAt(0);
        assertEquals(row.findLayoutForHorizontalOffset(first - 1).getText().toString(), SHORT);
        assertEquals(row.findLayoutForHorizontalOffset(first).getText().toString(), LONG);
        assertEquals(5, row.cellLocalX(first + 5));
        assertNull(row.findLayoutForHorizontalOffset(400));
    }

    @Test
    public void widths_follow_the_row_width() {
        final TableColumns columns = new TableColumns();
        final TableRowSpan row = span(columns, false, SHORT, LONG);

        draw(row, 400);
        draw(row, 200);

        assertEquals(200, row.cellWidthAt(0) + row.cellWidthAt(1));
    }

    @Test
    public void equal_widths_by_default() {
        final TableTheme theme = TableTheme.emptyBuilder().tableCellPadding(4).build();
        final TableRowSpan row = new TableRowSpan(theme, cells(SHORT, LONG), false, false);
        draw(row, 400);
        assertEquals(200, row.cellWidthAt(0));
        assertEquals(200, row.cellWidthAt(1));
    }

    @NonNull
    private static TableRowSpan span(@NonNull TableColumns columns, boolean header, @NonNull String... texts) {
        final TableTheme theme = TableTheme.emptyBuilder()
                .tableCellPadding(4)
                .tableColumnsSizedToContent(true)
                .build();
        return new TableRowSpan(theme, cells(texts), header, false, columns);
    }

    @NonNull
    private static List<TableRowSpan.Cell> cells(@NonNull String... texts) {
        final List<TableRowSpan.Cell> cells = new ArrayList<>(texts.length);
        for (String text : texts) {
            cells.add(new TableRowSpan.Cell(TableRowSpan.ALIGN_LEFT, text));
        }
        return cells;
    }

    private static void draw(@NonNull TableRowSpan span, int width) {
        final Canvas canvas = new Canvas(Bitmap.createBitmap(width, 10, Bitmap.Config.ARGB_8888));
        final Paint paint = new Paint();
        paint.setTextSize(30F);
        span.draw(canvas, "row", 0, 3, 0F, 0, 0, 10, paint);
    }
}
