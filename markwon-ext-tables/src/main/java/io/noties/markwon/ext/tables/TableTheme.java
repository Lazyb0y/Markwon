package io.noties.markwon.ext.tables;

import android.content.Context;
import android.graphics.Paint;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Px;

import io.noties.markwon.utils.ColorUtils;
import io.noties.markwon.utils.Dip;

@SuppressWarnings("WeakerAccess")
public class TableTheme {

    @NonNull
    public static TableTheme create(@NonNull Context context) {
        return buildWithDefaults(context).build();
    }

    @NonNull
    public static Builder buildWithDefaults(@NonNull Context context) {
        final Dip dip = Dip.create(context);
        return emptyBuilder()
                .tableCellPadding(dip.toPx(4))
                .tableBorderWidth(dip.toPx(1));
    }

    @NonNull
    public static Builder emptyBuilder() {
        return new Builder();
    }


    protected static final int TABLE_BORDER_DEF_ALPHA = 75;

    protected static final int TABLE_ODD_ROW_DEF_ALPHA = 22;

    // by default 0
    protected final int tableCellPadding;

    // by default paint.color * TABLE_BORDER_DEF_ALPHA
    protected final int tableBorderColor;

    protected final int tableBorderWidth;

    // by default paint.color * TABLE_ODD_ROW_DEF_ALPHA
    protected final int tableOddRowBackgroundColor;

    // @since $SNAPSHOT;
    // whether tableOddRowBackgroundColor was set: when it was, it's used as is, so that 0
    // (transparent) leaves odd rows with no background instead of the default
    protected final boolean tableOddRowBackgroundColorSet;

    // @since 1.1.1
    // by default no background
    protected final int tableEvenRowBackgroundColor;

    // @since 1.1.1
    // by default no background
    protected final int tableHeaderRowBackgroundColor;

    // @since $SNAPSHOT;
    // by default columns have equal widths
    protected final boolean tableColumnsSizedToContent;

    // @since $SNAPSHOT;
    // by default -1: the line under the header is as wide as the other borders
    protected final int tableHeaderBorderWidth;

    // @since $SNAPSHOT;
    // by default true
    protected final boolean tableVerticalBorders;

    // @since $SNAPSHOT;
    // by default 0: the header has the color of the text
    protected final int tableHeaderTextColor;

    protected TableTheme(@NonNull Builder builder) {
        this.tableCellPadding = builder.tableCellPadding;
        this.tableBorderColor = builder.tableBorderColor;
        this.tableBorderWidth = builder.tableBorderWidth;
        this.tableOddRowBackgroundColor = builder.tableOddRowBackgroundColor;
        this.tableOddRowBackgroundColorSet = builder.tableOddRowBackgroundColorSet;
        this.tableEvenRowBackgroundColor = builder.tableEvenRowBackgroundColor;
        this.tableHeaderRowBackgroundColor = builder.tableHeaderRowBackgroundColor;
        this.tableColumnsSizedToContent = builder.tableColumnsSizedToContent;
        this.tableHeaderBorderWidth = builder.tableHeaderBorderWidth;
        this.tableVerticalBorders = builder.tableVerticalBorders;
        this.tableHeaderTextColor = builder.tableHeaderTextColor;
    }

    /**
     * @since 3.0.0
     */
    @NonNull
    public Builder asBuilder() {
        final Builder builder = new Builder();
        if (tableOddRowBackgroundColorSet) {
            builder.tableOddRowBackgroundColor(tableOddRowBackgroundColor);
        }
        return builder
                .tableCellPadding(tableCellPadding)
                .tableBorderColor(tableBorderColor)
                .tableBorderWidth(tableBorderWidth)
                .tableEvenRowBackgroundColor(tableEvenRowBackgroundColor)
                .tableHeaderRowBackgroundColor(tableHeaderRowBackgroundColor)
                .tableColumnsSizedToContent(tableColumnsSizedToContent)
                .tableHeaderBorderWidth(tableHeaderBorderWidth)
                .tableVerticalBorders(tableVerticalBorders)
                .tableHeaderTextColor(tableHeaderTextColor);
    }

    /**
     * Whether a table's columns get widths that fit their content, instead of equal widths. Each
     * column is then at least as wide as its longest word, and the rest of the table's width goes to
     * the columns with the most text.
     *
     * @since $SNAPSHOT;
     */
    public boolean tableColumnsSizedToContent() {
        return tableColumnsSizedToContent;
    }

    public int tableCellPadding() {
        return tableCellPadding;
    }

    public int tableBorderWidth(@NonNull Paint paint) {
        final int out;
        if (tableBorderWidth == -1) {
            out = (int) (paint.getStrokeWidth() + .5F);
        } else {
            out = tableBorderWidth;
        }
        return out;
    }

    /**
     * The width of the line under the header row. By default it's as wide as the other borders
     * ({@link #tableBorderWidth(Paint)}). It can be set wider, or be the only line when the border
     * width is 0.
     *
     * @since $SNAPSHOT;
     */
    public int tableHeaderBorderWidth(@NonNull Paint paint) {
        return tableHeaderBorderWidth == -1
                ? tableBorderWidth(paint)
                : tableHeaderBorderWidth;
    }

    /**
     * Whether the lines between columns, and on the table's left and right edges, are drawn.
     * {@code true} by default; without them a table is made of horizontal lines only.
     *
     * @since $SNAPSHOT;
     */
    public boolean tableVerticalBorders() {
        return tableVerticalBorders;
    }

    public void applyTableBorderStyle(@NonNull Paint paint) {

        final int color;
        if (tableBorderColor == 0) {
            color = ColorUtils.applyAlpha(paint.getColor(), TABLE_BORDER_DEF_ALPHA);
        } else {
            color = tableBorderColor;
        }

        paint.setColor(color);
        // @since 4.3.1 before it was STROKE... change to FILL as we draw border differently
        paint.setStyle(Paint.Style.FILL);
    }

    public void applyTableOddRowStyle(@NonNull Paint paint) {
        final int color;
        if (tableOddRowBackgroundColorSet) {
            color = tableOddRowBackgroundColor;
        } else {
            color = ColorUtils.applyAlpha(paint.getColor(), TABLE_ODD_ROW_DEF_ALPHA);
        }
        paint.setColor(color);
        paint.setStyle(Paint.Style.FILL);
    }

    /**
     * @since 1.1.1
     */
    public void applyTableEvenRowStyle(@NonNull Paint paint) {
        // by default to background to even row
        paint.setColor(tableEvenRowBackgroundColor);
        paint.setStyle(Paint.Style.FILL);
    }

    /**
     * @since 1.1.1
     */
    public void applyTableHeaderRowStyle(@NonNull Paint paint) {
        paint.setColor(tableHeaderRowBackgroundColor);
        paint.setStyle(Paint.Style.FILL);
    }

    /**
     * Applies the style of the header's text to the paint of its cells: its color, when the
     * theme has one.
     *
     * @since $SNAPSHOT;
     */
    public void applyTableHeaderTextStyle(@NonNull Paint paint) {
        if (tableHeaderTextColor != 0) {
            paint.setColor(tableHeaderTextColor);
        }
    }

    public static class Builder {

        private int tableCellPadding;
        private int tableBorderColor;
        private int tableBorderWidth = -1;
        private int tableOddRowBackgroundColor;
        private boolean tableOddRowBackgroundColorSet; // @since $SNAPSHOT;
        private int tableEvenRowBackgroundColor; // @since 1.1.1
        private int tableHeaderRowBackgroundColor; // @since 1.1.1
        private boolean tableColumnsSizedToContent; // @since $SNAPSHOT;
        private int tableHeaderBorderWidth = -1; // @since $SNAPSHOT;
        private boolean tableVerticalBorders = true; // @since $SNAPSHOT;
        private int tableHeaderTextColor; // @since $SNAPSHOT;

        @NonNull
        public Builder tableCellPadding(@Px int tableCellPadding) {
            this.tableCellPadding = tableCellPadding;
            return this;
        }

        @NonNull
        public Builder tableBorderColor(@ColorInt int tableBorderColor) {
            this.tableBorderColor = tableBorderColor;
            return this;
        }

        @NonNull
        public Builder tableBorderWidth(@Px int tableBorderWidth) {
            this.tableBorderWidth = tableBorderWidth;
            return this;
        }

        /**
         * The background of odd rows. Not set, it's the text color with
         * {@link TableTheme#TABLE_ODD_ROW_DEF_ALPHA} alpha. Since $SNAPSHOT; a color that is set
         * is used as is, so {@code Color.TRANSPARENT} (0) leaves odd rows with no background.
         */
        @NonNull
        public Builder tableOddRowBackgroundColor(@ColorInt int tableOddRowBackgroundColor) {
            this.tableOddRowBackgroundColor = tableOddRowBackgroundColor;
            this.tableOddRowBackgroundColorSet = true;
            return this;
        }

        @NonNull
        public Builder tableEvenRowBackgroundColor(@ColorInt int tableEvenRowBackgroundColor) {
            this.tableEvenRowBackgroundColor = tableEvenRowBackgroundColor;
            return this;
        }

        @NonNull
        public Builder tableHeaderRowBackgroundColor(@ColorInt int tableHeaderRowBackgroundColor) {
            this.tableHeaderRowBackgroundColor = tableHeaderRowBackgroundColor;
            return this;
        }

        /**
         * @see TableTheme#tableColumnsSizedToContent()
         * @since $SNAPSHOT;
         */
        @NonNull
        public Builder tableColumnsSizedToContent(boolean tableColumnsSizedToContent) {
            this.tableColumnsSizedToContent = tableColumnsSizedToContent;
            return this;
        }

        /**
         * @see TableTheme#tableHeaderBorderWidth(Paint)
         * @since $SNAPSHOT;
         */
        @NonNull
        public Builder tableHeaderBorderWidth(@Px int tableHeaderBorderWidth) {
            this.tableHeaderBorderWidth = tableHeaderBorderWidth;
            return this;
        }

        /**
         * @see TableTheme#tableVerticalBorders()
         * @since $SNAPSHOT;
         */
        @NonNull
        public Builder tableVerticalBorders(boolean tableVerticalBorders) {
            this.tableVerticalBorders = tableVerticalBorders;
            return this;
        }

        /**
         * The color of the header's text. 0, the default, keeps the color of the text.
         *
         * @see TableTheme#applyTableHeaderTextStyle(Paint)
         * @since $SNAPSHOT;
         */
        @NonNull
        public Builder tableHeaderTextColor(@ColorInt int tableHeaderTextColor) {
            this.tableHeaderTextColor = tableHeaderTextColor;
            return this;
        }

        @NonNull
        public TableTheme build() {
            return new TableTheme(this);
        }
    }
}
