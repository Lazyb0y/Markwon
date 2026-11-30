package io.noties.markwon.ext.tables;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.text.SpannableString;

import androidx.annotation.NonNull;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

// The line under the header row can be wider than the other borders, or the only line, and the
// lines between columns can be turned off. API 36, as Robolectric's canvas at API 24 doesn't
// apply translations to the rectangles drawn after them.
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE, sdk = 36)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class TableBordersTest {

    private static final int WIDTH = 200;
    private static final int HEIGHT = 60;

    @Test
    public void theme_defaults() {
        final TableTheme theme = TableTheme.emptyBuilder().tableBorderWidth(3).build();
        // the line under the header is as wide as the other borders, and vertical borders are drawn
        assertEquals(3, theme.tableHeaderBorderWidth(new Paint()));
        assertTrue(theme.tableVerticalBorders());
    }

    @Test
    public void theme_copies_the_new_options() {
        final TableTheme theme = TableTheme.emptyBuilder()
                .tableHeaderBorderWidth(6)
                .tableVerticalBorders(false)
                .build()
                .asBuilder()
                .build();
        assertEquals(6, theme.tableHeaderBorderWidth(new Paint()));
        assertFalse(theme.tableVerticalBorders());
    }

    @Test
    public void wider_line_under_the_header() {
        final Bitmap bitmap = draw(theme().tableHeaderBorderWidth(6), true);
        // the bottom 6 px are the header's line, the 7th from the bottom isn't
        assertTrue(isBorder(bitmap, 50, HEIGHT - 6));
        assertFalse(isBorder(bitmap, 50, HEIGHT - 7));
    }

    @Test
    public void other_rows_keep_the_border_width() {
        final Bitmap bitmap = draw(theme().tableHeaderBorderWidth(6), false);
        assertTrue(isBorder(bitmap, 50, HEIGHT - 2));
        assertFalse(isBorder(bitmap, 50, HEIGHT - 3));
    }

    @Test
    public void header_line_without_other_borders() {
        final Bitmap bitmap = draw(theme().tableBorderWidth(0).tableHeaderBorderWidth(4), true);
        assertTrue(isBorder(bitmap, 50, HEIGHT - 4));
        // no lines between or around the columns
        assertFalse(isBorder(bitmap, 0, HEIGHT / 2));
        assertFalse(isBorder(bitmap, WIDTH / 2, HEIGHT / 2));
    }

    @Test
    public void vertical_borders_on_by_default() {
        final Bitmap bitmap = draw(theme(), false);
        assertTrue(isBorder(bitmap, 0, HEIGHT / 2));
        assertTrue(isBorder(bitmap, WIDTH / 2, HEIGHT / 2));
    }

    @Test
    public void vertical_borders_off() {
        final Bitmap bitmap = draw(theme().tableVerticalBorders(false), false);
        assertFalse(isBorder(bitmap, 0, HEIGHT / 2));
        assertFalse(isBorder(bitmap, WIDTH / 2, HEIGHT / 2));
        // the line under the row stays
        assertTrue(isBorder(bitmap, 50, HEIGHT - 1));
    }

    @NonNull
    private static TableTheme.Builder theme() {
        return TableTheme.emptyBuilder()
                .tableCellPadding(4)
                .tableBorderWidth(2)
                .tableBorderColor(Color.RED);
    }

    @NonNull
    private static Bitmap draw(@NonNull TableTheme.Builder theme, boolean header) {
        final List<TableRowSpan.Cell> cells = new ArrayList<>(2);
        // no text, so only borders are red
        cells.add(new TableRowSpan.Cell(TableRowSpan.ALIGN_LEFT, ""));
        cells.add(new TableRowSpan.Cell(TableRowSpan.ALIGN_LEFT, ""));
        final TableRowSpan span = new TableRowSpan(theme.build(), cells, header, false, new TableColumns());

        final Bitmap bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888);
        // a TextView gives spans its text as a Spanned
        span.draw(new Canvas(bitmap), new SpannableString("row"), 0, 3, 0F, 0, 0, HEIGHT, new Paint());
        return bitmap;
    }

    private static boolean isBorder(@NonNull Bitmap bitmap, int x, int y) {
        return bitmap.getPixel(x, y) == Color.RED;
    }
}
