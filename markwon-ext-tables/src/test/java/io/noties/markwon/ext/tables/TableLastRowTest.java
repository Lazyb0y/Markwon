package io.noties.markwon.ext.tables;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.ArrayList;
import java.util.List;

import io.noties.markwon.core.spans.TextViewSpan;

import static org.junit.Assert.assertEquals;

// A table at the end of the text has no new line after its last row. The last row must still be
// as tall as the others, which get the font's descent from the new line that ends them, and the
// line spacing that the layout adds below every line but the last.
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE, sdk = 36)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class TableLastRowTest {

    private static final int WIDTH = 300;
    private static final int ROWS = 3;

    @Test
    public void last_row_as_tall_as_the_others() {
        assertRowsEqual(layout(null, 0F, 1F));
    }

    @Test
    public void line_spacing_extra() {
        assertRowsEqual(layout(textView(9F, 1F), 9F, 1F));
    }

    @Test
    public void line_spacing_multiplier() {
        assertRowsEqual(layout(textView(0F, 1.5F), 0F, 1.5F));
    }

    private static void assertRowsEqual(@NonNull StaticLayout layout) {
        assertEquals(ROWS, layout.getLineCount());
        final int expected = height(layout, 0);
        for (int line = 1; line < ROWS; line++) {
            assertEquals("row " + line, expected, height(layout, line));
        }
    }

    private static int height(@NonNull StaticLayout layout, int line) {
        return layout.getLineBottom(line) - layout.getLineTop(line);
    }

    @NonNull
    private static TextView textView(float add, float multiplier) {
        final TextView textView = new TextView(RuntimeEnvironment.getApplication());
        textView.setPadding(0, 0, 0, 0);
        textView.setLineSpacing(add, multiplier);
        textView.layout(0, 0, WIDTH, 100);
        return textView;
    }

    // rows of one table, one per line, with no new line after the last one, laid out as a
    // TextView lays its text out
    @NonNull
    private static StaticLayout layout(@Nullable TextView textView, float add, float multiplier) {
        final TextPaint paint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        paint.setTextSize(30);

        final TableTheme theme = TableTheme.emptyBuilder()
                .tableCellPadding(4)
                .build();

        final SpannableStringBuilder text = new SpannableStringBuilder();
        final List<TableRowSpan> rows = new ArrayList<>(ROWS);
        final List<int[]> ranges = new ArrayList<>(ROWS);
        for (int i = 0; i < ROWS; i++) {
            if (i > 0) {
                text.append('\n');
            }
            final List<TableRowSpan.Cell> cells = new ArrayList<>(2);
            cells.add(new TableRowSpan.Cell(TableRowSpan.ALIGN_LEFT, "cell"));
            cells.add(new TableRowSpan.Cell(TableRowSpan.ALIGN_LEFT, "cell"));
            final TableRowSpan row = new TableRowSpan(theme, cells, false, i % 2 == 1);
            final int start = text.length();
            text.append("row");
            text.setSpan(row, start, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            rows.add(row);
            ranges.add(new int[]{start, text.length()});
        }

        if (textView != null) {
            TextViewSpan.applyTo(text, textView);
        }

        // a row lays its cells out when it's first drawn, as it needs the width for that
        final Canvas canvas = new Canvas(Bitmap.createBitmap(WIDTH, 10, Bitmap.Config.ARGB_8888));
        for (int i = 0; i < ROWS; i++) {
            final int[] range = ranges.get(i);
            rows.get(i).draw(canvas, text, range[0], range[1], 0F, 0, 0, 10, paint);
        }

        return StaticLayout.Builder.obtain(text, 0, text.length(), paint, WIDTH)
                .setLineSpacing(add, multiplier)
                .setIncludePad(true)
                .build();
    }
}
