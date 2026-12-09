package io.noties.markwon.ext.tables;

import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.TextDirectionHeuristic;
import android.text.TextPaint;

import androidx.annotation.NonNull;
import androidx.annotation.VisibleForTesting;

import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.List;

/**
 * What the rows of one table share: the table's direction, its preferred width, and its column
 * widths when columns are sized to their content ({@link TableTheme#tableColumnsSizedToContent()}).
 * As in the automatic table layout of HTML, a column needs at least the width of its longest word,
 * and would like its whole text on one line; the table's width is split between the columns from
 * these two measurements.
 */
final class TableColumns {

    private final List<List<TableRowSpan.Cell>> rows = new ArrayList<>();
    private final List<Boolean> headers = new ArrayList<>();
    private final TextPaint measurePaint = new TextPaint();

    // the widths for cachedTableWidth; version changes whenever they're dropped
    private int cachedTableWidth = -1;
    private int[] cachedWidths;
    private int version;

    // the preferred width, and what it was measured with
    private int preferredWidth = -1;
    private float preferredTextSize;
    private Typeface preferredTypeface;
    private int preferredCellPadding;
    private boolean preferredSizedToContent;

    // the direction for rtlHeuristic
    private TextDirectionHeuristic rtlHeuristic;
    private boolean rtl;

    void addRow(@NonNull List<TableRowSpan.Cell> cells, boolean header) {
        rows.add(cells);
        headers.add(header);
    }

    /**
     * Drops the computed widths, for example when an image in a cell has loaded and changed the
     * cell's content. Rows lay themselves out again when they see a new {@link #version()}.
     */
    void invalidate() {
        cachedTableWidth = -1;
        cachedWidths = null;
        preferredWidth = -1;
        version += 1;
    }

    int version() {
        return version;
    }

    /**
     * Whether the table reads right to left: the direction {@code heuristic} gives the text of all
     * its cells, as a TextView would for a paragraph.
     */
    boolean isRtl(@NonNull TextDirectionHeuristic heuristic) {
        if (heuristic != rtlHeuristic) {
            final StringBuilder text = new StringBuilder();
            for (List<TableRowSpan.Cell> cells : rows) {
                for (TableRowSpan.Cell cell : cells) {
                    text.append(cell.text()).append('\n');
                }
            }
            rtl = heuristic.isRtl(text, 0, text.length());
            rtlHeuristic = heuristic;
        }
        return rtl;
    }

    /**
     * @return the width of each column, including the cell padding on both sides. The widths add up
     * to {@code tableWidth}.
     */
    @NonNull
    int[] widths(int tableWidth, @NonNull TextPaint paint, int cellPadding) {
        if (cachedWidths == null || cachedTableWidth != tableWidth) {
            cachedWidths = measure(tableWidth, paint, cellPadding);
            cachedTableWidth = tableWidth;
        }
        return cachedWidths;
    }

    /**
     * @return the width at which no cell wraps its text, including the cell padding: the widest
     * cell of each column added up when columns are sized to their content, else the widest cell
     * for each of the equal columns. A table that isn't given a width, in a TextView whose width
     * wraps its content, asks for this one.
     */
    int preferredWidth(@NonNull Paint paint, int cellPadding, boolean sizedToContent) {
        if (preferredWidth < 0
                || preferredTextSize != paint.getTextSize()
                || preferredTypeface != paint.getTypeface()
                || preferredCellPadding != cellPadding
                || preferredSizedToContent != sizedToContent) {
            preferredWidth = measurePreferredWidth(paint, cellPadding, sizedToContent);
            preferredTextSize = paint.getTextSize();
            preferredTypeface = paint.getTypeface();
            preferredCellPadding = cellPadding;
            preferredSizedToContent = sizedToContent;
        }
        return preferredWidth;
    }

    private int measurePreferredWidth(@NonNull Paint paint, int cellPadding, boolean sizedToContent) {

        int columns = 0;
        for (List<TableRowSpan.Cell> cells : rows) {
            columns = Math.max(columns, cells.size());
        }

        final int[] max = new int[columns];

        for (int row = 0, size = rows.size(); row < size; row++) {
            measurePaint.set(paint);
            measurePaint.setFakeBoldText(headers.get(row));
            final List<TableRowSpan.Cell> cells = rows.get(row);
            for (int column = 0; column < cells.size(); column++) {
                final CharSequence text = cells.get(column).text();
                max[column] = Math.max(max[column], (int) Math.ceil(Layout.getDesiredWidth(text, measurePaint)));
            }
        }

        final int padding = cellPadding * 2;

        if (sizedToContent) {
            int width = 0;
            for (int column = 0; column < columns; column++) {
                width += max[column] + padding;
            }
            return width;
        }

        int widest = 0;
        for (int column = 0; column < columns; column++) {
            widest = Math.max(widest, max[column]);
        }
        return (widest + padding) * columns;
    }

    @NonNull
    private int[] measure(int tableWidth, @NonNull TextPaint paint, int cellPadding) {

        int columns = 0;
        for (List<TableRowSpan.Cell> cells : rows) {
            columns = Math.max(columns, cells.size());
        }

        final int[] min = new int[columns];
        final int[] max = new int[columns];

        for (int row = 0, size = rows.size(); row < size; row++) {
            measurePaint.set(paint);
            measurePaint.setFakeBoldText(headers.get(row));
            final List<TableRowSpan.Cell> cells = rows.get(row);
            for (int column = 0; column < cells.size(); column++) {
                final CharSequence text = cells.get(column).text();
                min[column] = Math.max(min[column], longestWordWidth(text, measurePaint));
                max[column] = Math.max(max[column], (int) Math.ceil(Layout.getDesiredWidth(text, measurePaint)));
            }
        }

        final int padding = cellPadding * 2;
        for (int column = 0; column < columns; column++) {
            min[column] += padding;
            max[column] += padding;
        }

        return distribute(min, max, tableWidth);
    }

    private static int longestWordWidth(@NonNull CharSequence text, @NonNull TextPaint paint) {
        final BreakIterator breaks = BreakIterator.getLineInstance();
        breaks.setText(text.toString());
        int longest = 0;
        int start = breaks.first();
        for (int end = breaks.next(); end != BreakIterator.DONE; start = end, end = breaks.next()) {
            int wordEnd = end;
            while (wordEnd > start && Character.isWhitespace(text.charAt(wordEnd - 1))) {
                wordEnd -= 1;
            }
            if (wordEnd > start) {
                longest = Math.max(longest, (int) Math.ceil(Layout.getDesiredWidth(text, start, wordEnd, paint)));
            }
        }
        return longest;
    }

    /**
     * Splits {@code available} pixels between columns that need at least {@code min} pixels each and
     * would like {@code max} pixels each. The result adds up to {@code available} exactly.
     */
    @VisibleForTesting
    @NonNull
    static int[] distribute(@NonNull int[] min, @NonNull int[] max, int available) {

        final int columns = min.length;
        final int[] out = new int[columns];
        if (columns == 0 || available <= 0) {
            return out;
        }

        long sumMin = 0;
        long sumMax = 0;
        for (int i = 0; i < columns; i++) {
            sumMin += min[i];
            sumMax += Math.max(min[i], max[i]);
        }

        final double[] widths = new double[columns];
        for (int i = 0; i < columns; i++) {
            final int wanted = Math.max(min[i], max[i]);
            if (sumMax <= available) {
                // every text fits on one line: the space left over goes to the columns in proportion
                // to their text, so the table still fills its width
                widths[i] = sumMax == 0
                        ? (double) available / columns
                        : (double) available * wanted / sumMax;
            } else if (sumMin <= available) {
                // every column gets its longest word, and the rest goes to the columns that have
                // the most text left to wrap
                widths[i] = min[i] + (double) (available - sumMin) * (wanted - min[i]) / (sumMax - sumMin);
            } else {
                // even the longest words don't fit: columns shrink in proportion, so long words break
                widths[i] = (double) available * min[i] / sumMin;
            }
        }

        // whole pixels; the ones lost to rounding go to the first columns
        int used = 0;
        for (int i = 0; i < columns; i++) {
            out[i] = (int) widths[i];
            used += out[i];
        }
        for (int i = 0; used < available; i = (i + 1) % columns) {
            out[i] += 1;
            used += 1;
        }

        return out;
    }
}
