package io.noties.markwon.ext.tables;

import android.app.Activity;
import android.content.pm.ApplicationInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.text.Layout;
import android.text.SpannableString;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.ArrayList;
import java.util.List;

import io.noties.markwon.core.spans.TextViewSpan;

import static org.junit.Assert.assertEquals;

// A table reads right to left when a TextView would give its text that direction: then its first
// column is on the right, and its cells align to the right. API 36, as Robolectric resolves
// paragraph directions there but not at API 24.
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE, sdk = 36)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class TableRtlTest {

    private static final String HEBREW = "שלום";
    private static final String HEBREW_2 = "עולם";

    @Test
    public void right_to_left_text_puts_the_first_column_on_the_right() {
        final TableColumns table = new TableColumns();
        span(table, true, HEBREW, HEBREW_2);
        final TableRowSpan row = span(table, false, HEBREW_2, HEBREW);
        draw(row, 400, "row");

        assertEquals(HEBREW_2, row.findLayoutForHorizontalOffset(399).getText().toString());
        assertEquals(HEBREW, row.findLayoutForHorizontalOffset(0).getText().toString());
        // offsets inside a cell count from the cell's own left edge
        assertEquals(5, row.cellLocalX(205));
    }

    @Test
    public void left_to_right_text_keeps_the_first_column_on_the_left() {
        final TableColumns table = new TableColumns();
        final TableRowSpan row = span(table, false, "first", "second");
        draw(row, 400, "row");

        assertEquals("first", row.findLayoutForHorizontalOffset(0).getText().toString());
        assertEquals(Layout.Alignment.ALIGN_NORMAL, row.findLayoutForHorizontalOffset(0).getAlignment());
    }

    @Test
    public void numbers_and_latin_text_in_a_right_to_left_table_align_right() {
        final TableColumns table = new TableColumns();
        span(table, true, HEBREW, HEBREW_2);
        final TableRowSpan row = span(table, false, "123", "abc");
        draw(row, 400, "row");

        // a number has no direction of its own: it takes the table's, and aligns to its start
        final Layout number = row.findLayoutForHorizontalOffset(399);
        assertEquals("123", number.getText().toString());
        assertEquals(Layout.DIR_RIGHT_TO_LEFT, number.getParagraphDirection(0));
        assertEquals(Layout.Alignment.ALIGN_NORMAL, number.getAlignment());

        // Latin text reads left to right, so it needs the opposite alignment to sit on the right
        final Layout latin = row.findLayoutForHorizontalOffset(0);
        assertEquals("abc", latin.getText().toString());
        assertEquals(Layout.DIR_LEFT_TO_RIGHT, latin.getParagraphDirection(0));
        assertEquals(Layout.Alignment.ALIGN_OPPOSITE, latin.getAlignment());
    }

    @Test
    public void right_to_left_text_in_a_left_to_right_table_aligns_left() {
        final TableColumns table = new TableColumns();
        span(table, true, "Name", "Word");
        final TableRowSpan row = span(table, false, "one", HEBREW);
        draw(row, 400, "row");

        final Layout hebrew = row.findLayoutForHorizontalOffset(399);
        assertEquals(HEBREW, hebrew.getText().toString());
        assertEquals(Layout.Alignment.ALIGN_OPPOSITE, hebrew.getAlignment());
    }

    // API 24 reads the TextView's direction without TextView#getTextDirectionHeuristic (API 29)
    @Test
    @Config(sdk = {24, 36})
    public void text_view_with_right_to_left_text_direction() {
        // views honor a right-to-left direction only in apps that declare android:supportsRtl
        RuntimeEnvironment.getApplication().getApplicationInfo().flags |= ApplicationInfo.FLAG_SUPPORTS_RTL;
        // a TextView resolves its direction once it's attached to a window and measured
        final Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        final TextView textView = new TextView(activity);
        textView.setTextDirection(View.TEXT_DIRECTION_RTL);
        activity.setContentView(textView);
        // measuring resolves the direction; the row takes its width from the TextView
        textView.measure(
                View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(100, View.MeasureSpec.EXACTLY));
        textView.layout(0, 0, 400, 100);
        final SpannableString text = new SpannableString("row");
        TextViewSpan.applyTo(text, textView);

        final TableColumns table = new TableColumns();
        final TableRowSpan row = span(table, false, "first", "second");
        draw(row, 400, text);

        assertEquals("first", row.findLayoutForHorizontalOffset(399).getText().toString());
    }

    @Test
    public void columns_sized_to_content_in_a_right_to_left_table() {
        final TableColumns table = new TableColumns();
        final TableRowSpan row = new TableRowSpan(
                TableTheme.emptyBuilder().tableCellPadding(4).tableColumnsSizedToContent(true).build(),
                cells("א", "שלום עולם שלום עולם שלום עולם שלום עולם שלום עולם"),
                false,
                false,
                table);
        draw(row, 400, "row");

        // the narrow first column is on the right, and both columns fill the row
        final int first = row.cellWidthAt(0);
        assertEquals(400, first + row.cellWidthAt(1));
        assertEquals("א", row.findLayoutForHorizontalOffset(400 - first).getText().toString());
        assertEquals(1, row.cellLocalX(401 - first));
    }

    @NonNull
    private static TableRowSpan span(@NonNull TableColumns table, boolean header, @NonNull String... texts) {
        final TableTheme theme = TableTheme.emptyBuilder().tableCellPadding(4).build();
        return new TableRowSpan(theme, cells(texts), header, false, table);
    }

    @NonNull
    private static List<TableRowSpan.Cell> cells(@NonNull String... texts) {
        final List<TableRowSpan.Cell> cells = new ArrayList<>(texts.length);
        for (String text : texts) {
            cells.add(new TableRowSpan.Cell(TableRowSpan.ALIGN_LEFT, text));
        }
        return cells;
    }

    private static void draw(@NonNull TableRowSpan span, int width, @NonNull CharSequence text) {
        final Canvas canvas = new Canvas(Bitmap.createBitmap(width, 10, Bitmap.Config.ARGB_8888));
        final Paint paint = new Paint();
        paint.setTextSize(30F);
        span.draw(canvas, text, 0, text.length(), 0F, 0, 0, 10, paint);
    }
}
