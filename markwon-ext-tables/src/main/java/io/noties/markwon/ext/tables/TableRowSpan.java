package io.noties.markwon.ext.tables;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.text.Layout;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.Spanned;
import android.os.Build;
import android.text.StaticLayout;
import android.text.TextDirectionHeuristic;
import android.text.TextDirectionHeuristics;
import android.text.TextPaint;
import android.text.style.ReplacementSpan;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.IntDef;
import androidx.annotation.IntRange;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import io.noties.markwon.core.spans.TextLayoutSpan;
import io.noties.markwon.core.spans.TextViewSpan;
import io.noties.markwon.image.AsyncDrawable;
import io.noties.markwon.image.AsyncDrawableSpan;
import io.noties.markwon.utils.LeadingMarginUtils;
import io.noties.markwon.utils.SpanUtils;

public class TableRowSpan extends ReplacementSpan {

    public static final int ALIGN_LEFT = 0;
    public static final int ALIGN_CENTER = 1;
    public static final int ALIGN_RIGHT = 2;

    @IntDef(value = {ALIGN_LEFT, ALIGN_CENTER, ALIGN_RIGHT})
    @Retention(RetentionPolicy.SOURCE)
    public @interface Alignment {
    }

    public interface Invalidator {
        void invalidate();
    }

    public static class Cell {

        final int alignment;
        final CharSequence text;

        public Cell(@Alignment int alignment, CharSequence text) {
            this.alignment = alignment;
            this.text = text;
        }

        @Alignment
        public int alignment() {
            return alignment;
        }

        public CharSequence text() {
            return text;
        }

        @NonNull
        @Override
        public String toString() {
            return "Cell{" +
                    "alignment=" + alignment +
                    ", text=" + text +
                    '}';
        }
    }

    private final TableTheme theme;
    private final List<Cell> cells;
    private final List<Layout> layouts;
    private final TextPaint textPaint;
    private final boolean header;
    private final boolean odd;

    private final Rect rect = new Rect();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint.FontMetricsInt fontMetrics = new Paint.FontMetricsInt();

    // @since $SNAPSHOT; shared by the rows of one table: its direction, and its column widths
    // when they're sized to their content
    @NonNull
    private final TableColumns columns;
    private final boolean sizedToContent;

    private int width;
    private int height;
    private Invalidator invalidator;

    // @since $SNAPSHOT; the width of each cell in the current layouts, and the version of the
    // shared column widths they were made with
    private int[] cellWidths = new int[0];
    private int columnsVersion;

    // @since $SNAPSHOT; whether the current layouts are for a right-to-left table
    private boolean rtl;

    public TableRowSpan(
            @NonNull TableTheme theme,
            @NonNull List<Cell> cells,
            boolean header,
            boolean odd) {
        this(theme, cells, header, odd, null);
    }

    // @since $SNAPSHOT;
    TableRowSpan(
            @NonNull TableTheme theme,
            @NonNull List<Cell> cells,
            boolean header,
            boolean odd,
            @Nullable TableColumns columns) {
        this.theme = theme;
        this.cells = cells;
        this.layouts = new ArrayList<>(cells.size());
        this.textPaint = new TextPaint();
        this.header = header;
        this.odd = odd;
        // a row made on its own takes its direction from its own cells, and keeps equal widths
        this.columns = columns != null ? columns : new TableColumns();
        this.sizedToContent = columns != null && theme.tableColumnsSizedToContent();
        this.columns.addRow(cells, header);
    }

    @Override
    public int getSize(
            @NonNull Paint paint,
            CharSequence text,
            @IntRange(from = 0) int start,
            @IntRange(from = 0) int end,
            @Nullable Paint.FontMetricsInt fm) {

        // it's our absolute requirement to have width of the canvas here... because, well, it changes
        // the way we draw text. So, if we do not know the width of canvas we cannot correctly measure our text

        // @since $SNAPSHOT a row that hasn't been drawn yet lays out its cells here, at the width
        // it will be drawn at when that is known, so the layout that measures it gives it its
        // height. Before, a row got its height only after its first draw, and a table set again
        // and again (as a text that streams in) showed its rows squashed for a frame each time
        if (layouts.isEmpty()) {
            final TextView textView = TextViewSpan.textViewOf(text);
            final int expected = expectedWidth(textView);
            if (expected > 0) {
                width = expected;
                rtl = columns.isRtl(textDirection(textView));
                setTextPaint(paint);
                makeNewLayouts();
            }
        }

        if (layouts.size() > 0) {

            if (fm != null) {

                int max = 0;
                for (Layout layout : layouts) {
                    final int height = layout.getHeight();
                    if (height > max) {
                        max = height;
                    }
                }

                // we store actual height
                height = max;

                // but apply height with padding
                final int padding = theme.tableCellPadding() * 2;

                fm.ascent = -(max + padding);

                // @since $SNAPSHOT; the new line that ends a row adds the font's descent to its
                // line, and the layout adds line spacing below every line but the last. A row at
                // the end of the text has neither, so both are added here: the last row is as
                // tall as the others
                paint.getFontMetricsInt(fontMetrics);
                fm.descent = fontMetrics.descent
                        + lastLineSpacing(text, end, fm.ascent, fontMetrics.descent);

                fm.top = fm.ascent;
                fm.bottom = fm.descent;
            }
        }

        // @since $SNAPSHOT a row takes its width from the text when it is drawn, so it has none
        // before. Until then it asks for the width at which no cell of its table wraps, so that a
        // TextView whose width wraps its content makes room for the table
        if (width > 0) {
            return width;
        }
        return columns.preferredWidth(paint, theme.tableCellPadding(), sizedToContent);
    }

    /**
     * The width a row that hasn't been drawn yet will be drawn at: its TextView's width less
     * padding, as {@link SpanUtils#width} gives when drawing. 0 when it isn't known: the TextView
     * hasn't been laid out yet, or its width wraps its content, so it depends on the new text.
     */
    private static int expectedWidth(@Nullable TextView textView) {
        if (textView == null) {
            return 0;
        }
        final ViewGroup.LayoutParams params = textView.getLayoutParams();
        if (params != null && params.width == ViewGroup.LayoutParams.WRAP_CONTENT) {
            return 0;
        }
        return Math.max(0, textView.getWidth() - textView.getPaddingLeft() - textView.getPaddingRight());
    }

    private void setTextPaint(@NonNull Paint paint) {
        // @since 4.3.1 it's important to cast to TextPaint in order to display links, etc
        if (paint instanceof TextPaint) {
            // there must be a reason why this method receives Paint instead of TextPaint...
            textPaint.set((TextPaint) paint);
        } else {
            textPaint.set(paint);
        }
        textPaint.setFakeBoldText(header);
        // @since $SNAPSHOT the header's text can have its own color
        if (header) {
            theme.applyTableHeaderTextStyle(textPaint);
        }
    }

    /**
     * @return the line spacing that a layout would add below this row if it weren't the last line
     * of the text, as {@code StaticLayout} computes it, or 0
     */
    private static int lastLineSpacing(@Nullable CharSequence text, int end, int ascent, int descent) {
        if (text == null || end < text.length()) {
            return 0;
        }
        final TextView textView = TextViewSpan.textViewOf(text);
        if (textView == null) {
            return 0;
        }
        final float add = textView.getLineSpacingExtra();
        final float multiplier = textView.getLineSpacingMultiplier();
        if (add == 0F && multiplier == 1F) {
            return 0;
        }
        final double extra = (descent - ascent) * (multiplier - 1) + add;
        return extra >= 0
                ? (int) (extra + 0.5)
                : -(int) (-extra + 0.5);
    }

    @Override
    public void draw(
            @NonNull Canvas canvas,
            CharSequence text,
            @IntRange(from = 0) int start,
            @IntRange(from = 0) int end,
            float x,
            int top,
            int y,
            int bottom,
            @NonNull Paint p) {

        // a TextView narrower than its horizontal padding leaves a negative width
        final int spanWidth = Math.max(0, SpanUtils.width(canvas, text));
        final boolean spanRtl = columns.isRtl(textDirection(TextViewSpan.textViewOf(text)));
        // @since $SNAPSHOT the paint is taken at every draw: layouts made while the row was
        // measured have the measuring paint, without the colors that only drawing sets
        setTextPaint(p);
        if (recreateLayouts(spanWidth, spanRtl)) {
            width = spanWidth;
            rtl = spanRtl;
            makeNewLayouts();
        }

        int maxHeight = 0;

        final int padding = theme.tableCellPadding();

        final int size = layouts.size();

        final int w = cellWidth(size);

        // @since 4.6.0 roundingDiff to offset last vertical border
        final int roundingDiff = w - (width / size);

        // @since 1.1.1
        // draw backgrounds
        {
            if (header) {
                theme.applyTableHeaderRowStyle(paint);
            } else if (odd) {
                theme.applyTableOddRowStyle(paint);
            } else {
                // even
                theme.applyTableEvenRowStyle(paint);
            }

            // if present (0 is transparent)
            if (paint.getColor() != 0) {
                final int save = canvas.save();
                try {
                    rect.set(0, 0, width, bottom - top);
                    canvas.translate(x, top);
                    canvas.drawRect(rect, paint);
                } finally {
                    canvas.restoreToCount(save);
                }
            }
        }

        // @since 1.1.1 reset after applying background color
        // as background changes color attribute and if not specific tableBorderColor
        // is specified then after this row all borders will have color of this row (plus alpha)
        paint.set(p);
        theme.applyTableBorderStyle(paint);

        final int borderWidth = theme.tableBorderWidth(paint);
        final boolean drawBorder = borderWidth > 0;

        // @since $SNAPSHOT; the line under the header can be wider than the other borders, or the
        // only line; vertical borders can be off
        final int bottomBorderWidth = header
                ? theme.tableHeaderBorderWidth(paint)
                : borderWidth;
        final boolean drawVerticalBorders = drawBorder && theme.tableVerticalBorders();

        // required for borderTop calculation
        final boolean isFirstTableRow;

        // @since 4.3.1
        if (drawBorder) {
            boolean first = false;
            // only if first draw the line
            {
                final Spanned spanned = (Spanned) text;
                final TableSpan[] spans = spanned.getSpans(start, end, TableSpan.class);
                if (spans != null && spans.length > 0) {
                    final TableSpan span = spans[0];
                    if (LeadingMarginUtils.selfStart(start, text, span)) {
                        first = true;
                        rect.set((int) x, top, width, top + borderWidth);
                        canvas.drawRect(rect, paint);
                    }
                }
            }

            isFirstTableRow = first;
        } else {
            isFirstTableRow = false;
        }

        // draw the line at the bottom
        if (bottomBorderWidth > 0) {
            rect.set((int) x, bottom - bottomBorderWidth, width, bottom);
            canvas.drawRect(rect, paint);
        }

        final int borderWidthHalf = borderWidth / 2;

        // to NOT overlap borders inset top and bottom
        final int borderTop = isFirstTableRow ? borderWidth : 0;
        final int borderBottom = bottom - top - Math.max(0, bottomBorderWidth);

        Layout layout;
        for (int i = 0; i < size; i++) {
            layout = layouts.get(i);
            final int save = canvas.save();
            try {

                canvas.translate(x + cellX(i), top);

                // @since $SNAPSHOT; the same borders, mirrored: the first column is on the right
                if (drawVerticalBorders && rtl) {
                    final int cellWidth = cellWidths[i];
                    if (i == 0) {
                        rect.set(cellWidth - borderWidth, borderTop, cellWidth, borderBottom);
                    } else {
                        rect.set(cellWidth - borderWidthHalf, borderTop, cellWidth + borderWidthHalf, borderBottom);
                    }
                    canvas.drawRect(rect, paint);

                    if (i == (size - 1)) {
                        rect.set(0, borderTop, borderWidth, borderBottom);
                        canvas.drawRect(rect, paint);
                    }
                } else if (drawVerticalBorders) {
                    // first vertical border will have full width (it cannot exceed canvas)
                    if (i == 0) {
                        rect.set(0, borderTop, borderWidth, borderBottom);
                    } else {
                        rect.set(-borderWidthHalf, borderTop, borderWidthHalf, borderBottom);
                    }

                    canvas.drawRect(rect, paint);

                    if (i == (size - 1)) {
                        // @since 4.6.0 subtract rounding offset for the last vertical divider
                        // @since $SNAPSHOT; columns sized to their content add up to the row's width
                        final int right = sizedToContent
                                ? cellWidths[i]
                                : w - roundingDiff;
                        rect.set(
                                right - borderWidth,
                                borderTop,
                                right,
                                borderBottom
                        );
                        canvas.drawRect(rect, paint);
                    }
                }

                canvas.translate(padding, cellTop(borderTop, borderBottom, layout.getHeight()));
                layout.draw(canvas);

                if (layout.getHeight() > maxHeight) {
                    maxHeight = layout.getHeight();
                }

            } finally {
                canvas.restoreToCount(save);
            }
        }

        if (height != maxHeight) {
            if (invalidator != null) {
                invalidator.invalidate();
            }
        }
    }

    /**
     * Where a cell's text starts, so that it's centered vertically between the row's borders: the
     * space above and below it is the same, the cell padding plus half of any line spacing the
     * TextView adds to the row.
     *
     * @since $SNAPSHOT;
     */
    @VisibleForTesting
    static int cellTop(int borderTop, int borderBottom, int textHeight) {
        return borderTop + (borderBottom - borderTop - textHeight) / 2;
    }

    private boolean recreateLayouts(int newWidth, boolean newRtl) {
        // width starts at 0, so a first draw at width 0 must still create the layouts
        return width != newWidth
                || rtl != newRtl
                || layouts.isEmpty()
                || (sizedToContent && columnsVersion != columns.version());
    }

    /**
     * The direction a TextView gives a paragraph of the table's text, from its textDirection.
     * Without a TextView, the first strong character decides, and left to right is the default.
     */
    @NonNull
    private static TextDirectionHeuristic textDirection(@Nullable TextView textView) {
        if (textView == null) {
            return TextDirectionHeuristics.FIRSTSTRONG_LTR;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return textView.getTextDirectionHeuristic();
        }
        // what TextView#getTextDirectionHeuristic does, which is public only from API 29
        switch (textView.getTextDirection()) {
            case View.TEXT_DIRECTION_ANY_RTL:
                return TextDirectionHeuristics.ANYRTL_LTR;
            case View.TEXT_DIRECTION_LTR:
                return TextDirectionHeuristics.LTR;
            case View.TEXT_DIRECTION_RTL:
                return TextDirectionHeuristics.RTL;
            case View.TEXT_DIRECTION_LOCALE:
                return TextDirectionHeuristics.LOCALE;
            case View.TEXT_DIRECTION_FIRST_STRONG_LTR:
                return TextDirectionHeuristics.FIRSTSTRONG_LTR;
            case View.TEXT_DIRECTION_FIRST_STRONG_RTL:
                return TextDirectionHeuristics.FIRSTSTRONG_RTL;
            default:
                return textView.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL
                        ? TextDirectionHeuristics.FIRSTSTRONG_RTL
                        : TextDirectionHeuristics.FIRSTSTRONG_LTR;
        }
    }

    private void makeNewLayouts() {

        textPaint.setFakeBoldText(header);

        final int size = cells.size();
        final int padding = theme.tableCellPadding() * 2;

        cellWidths = new int[size];
        if (sizedToContent) {
            final int[] widths = columns.widths(width, textPaint, theme.tableCellPadding());
            System.arraycopy(widths, 0, cellWidths, 0, Math.min(size, widths.length));
            columnsVersion = columns.version();
        } else {
            Arrays.fill(cellWidths, cellWidth(size));
        }

        this.layouts.clear();

        for (int i = 0; i < size; i++) {
            // a column narrower than its padding leaves no room for text; StaticLayout throws on a negative width
            makeLayout(i, Math.max(0, cellWidths[i] - padding), cells.get(i));
        }
    }

    private void makeLayout(final int index, final int width, @NonNull final Cell cell) {

        final Runnable recreate = new Runnable() {
            @Override
            public void run() {
                final Invalidator invalidator = TableRowSpan.this.invalidator;
                if (invalidator != null) {
                    if (sizedToContent) {
                        // the content changed, so the columns of the whole table may need new widths
                        columns.invalidate();
                    }
                    layouts.remove(index);
                    makeLayout(index, width, cell);
                    invalidator.invalidate();
                }
            }
        };

        final Spannable spannable;

        if (cell.text instanceof Spannable) {
            spannable = (Spannable) cell.text;
        } else {
            spannable = new SpannableString(cell.text);
        }

        // the same settings as the deprecated StaticLayout constructor this replaces
        final Layout layout = StaticLayout.Builder.obtain(spannable, 0, spannable.length(), textPaint, width)
                .setAlignment(alignment(cell))
                .setTextDirection(cellDirection())
                .setLineSpacing(0.0F, 1.0F)
                .setIncludePad(false)
                .build();

        // @since 4.4.0
        TextLayoutSpan.applyTo(spannable, layout);

        // @since 4.4.0
        scheduleAsyncDrawables(spannable, recreate);

        layouts.add(index, layout);
    }

    private void scheduleAsyncDrawables(@NonNull Spannable spannable, @NonNull final Runnable recreate) {

        final AsyncDrawableSpan[] spans = spannable.getSpans(0, spannable.length(), AsyncDrawableSpan.class);
        if (spans != null
                && spans.length > 0) {

            for (AsyncDrawableSpan span : spans) {

                final AsyncDrawable drawable = span.getDrawable();

                // it is absolutely crucial to check if drawable is already attached,
                //  otherwise we would end up with a loop
                if (drawable.isAttached()) {
                    continue;
                }

                drawable.setCallback2(new CallbackAdapter() {
                    @Override
                    public void invalidateDrawable(@NonNull Drawable who) {
                        recreate.run();
                    }
                });
            }
        }
    }

    /**
     * Obtain Layout given horizontal offset. Primary usage target - MovementMethod
     *
     * @since 4.6.0
     */
    @Nullable
    public Layout findLayoutForHorizontalOffset(int x) {
        final int i = cellIndex(x);
        return i < 0 ? null : layouts.get(i);
    }

    /**
     * The horizontal offset {@code x} relative to the start of the cell it falls in.
     *
     * @since $SNAPSHOT;
     */
    int cellLocalX(int x) {
        final int i = cellIndex(x);
        return i < 0 ? x : x - cellX(i);
    }

    // @since $SNAPSHOT;
    @VisibleForTesting
    int cellWidthAt(int index) {
        return cellWidths[index];
    }

    // @since $SNAPSHOT; the cell at the horizontal offset x, or -1
    private int cellIndex(int x) {
        final int size = Math.min(layouts.size(), cellWidths.length);
        for (int i = 0; i < size; i++) {
            final int left = cellX(i);
            if (x >= left && x < left + cellWidths[i]) {
                return i;
            }
        }
        return -1;
    }

    // @since $SNAPSHOT; where a cell starts on the row: in a right-to-left table the first column is
    // on the right
    private int cellX(int index) {
        final int left = cellLeft(index);
        return rtl
                ? cellLeft(cellWidths.length) - left - cellWidths[index]
                : left;
    }

    // @since $SNAPSHOT;
    private int cellLeft(int index) {
        int left = 0;
        for (int i = 0; i < index; i++) {
            left += cellWidths[i];
        }
        return left;
    }

    /**
     * The width of a cell when columns have equal widths. With columns sized to their content
     * ({@link TableTheme#tableColumnsSizedToContent()}), cells differ in width.
     *
     * @since 4.6.0
     */
    public int cellWidth() {
        return cellWidth(layouts.size());
    }

    // @since 4.6.0
    protected int cellWidth(int size) {
        return (int) (1F * width / size + 0.5F);
    }

    // @since $SNAPSHOT; cells without a strong direction of their own (numbers) take the table's
    @NonNull
    private TextDirectionHeuristic cellDirection() {
        return rtl
                ? TextDirectionHeuristics.FIRSTSTRONG_RTL
                : TextDirectionHeuristics.FIRSTSTRONG_LTR;
    }

    // Left and right alignments are relative to the table: left is its start. A layout aligns
    // relative to its own paragraph direction, so for a cell whose text reads the other way than
    // the table (a number or a word in another script) the alignment is flipped.
    @NonNull
    private Layout.Alignment alignment(@NonNull Cell cell) {
        if (cell.alignment == ALIGN_CENTER) {
            return Layout.Alignment.ALIGN_CENTER;
        }
        final boolean cellRtl = cellDirection().isRtl(cell.text, 0, cell.text.length());
        final boolean start = cell.alignment != ALIGN_RIGHT;
        return start == (cellRtl == rtl)
                ? Layout.Alignment.ALIGN_NORMAL
                : Layout.Alignment.ALIGN_OPPOSITE;
    }

    public void invalidator(@Nullable Invalidator invalidator) {
        this.invalidator = invalidator;
    }

    private static abstract class CallbackAdapter implements Drawable.Callback {
        @Override
        public void invalidateDrawable(@NonNull Drawable who) {

        }

        @Override
        public void scheduleDrawable(@NonNull Drawable who, @NonNull Runnable what, long when) {

        }

        @Override
        public void unscheduleDrawable(@NonNull Drawable who, @NonNull Runnable what) {

        }
    }
}
