# Tables extension

<MavenBadge4 :artifact="'ext-tables'" />

This extension adds support for GFM tables.

```java
final Markwon markwon = Markwon.builder(context)
        // create default instance of TablePlugin
        .usePlugin(TablePlugin.create(context))
        .build();
```

```java
final TableTheme tableTheme = TableTheme.buildWithDefaults(context)
        .tableBorderColor(Color.RED)
        .tableBorderWidth(0)
        .tableCellPadding(0)
        .tableHeaderRowBackgroundColor(Color.BLACK)
        .tableEvenRowBackgroundColor(Color.GREEN)
        .tableOddRowBackgroundColor(Color.YELLOW)
        .build();

final Markwon markwon = Markwon.builder(context)
        .usePlugin(TablePlugin.create(tableTheme))
        .build();
```

```java
final Markwon markwon = Markwon.builder(context)
        .usePlugin(TablePlugin.create(builder ->
                builder
                        .tableBorderColor(Color.RED)
                        .tableBorderWidth(0)
                        .tableCellPadding(0)
                        .tableHeaderRowBackgroundColor(Color.BLACK)
                        .tableEvenRowBackgroundColor(Color.GREEN)
                        .tableOddRowBackgroundColor(Color.YELLOW)))
        .build();
```

Please note, that _by default_ tables have limitations. For example, table contents won't be copied to clipboard if a TextView
has such functionality. Table will always take full width of a TextView in which it is displayed.
By default all columns have the same width; since <Badge text="5.0.0" /> they can
[fit their content](#columns-sized-to-content) instead. So, _default_ implementation provides basic
functionality which can answer some needs. These all come from the limited nature of the TextView
to display such content.

:::warning
If table contains links a special `MovementMethod` must be used on a `TextView` widget - `TableAwareMovementMethod`,
for example with `MovementMethodPlugin`:
```java
final Markwon markwon = Markwon.builder(context)
  .usePlugin(LinkifyPlugin.create())
  .usePlugin(TablePlugin.create(context))
  // use TableAwareLinkMovementMethod to handle clicks inside tables,
  // wraps LinkMovementMethod internally
  .usePlugin(MovementMethodPlugin.create(TableAwareMovementMethod.create()))
  .build();
```
:::

In order to provide full-fledged experience, tables must be displayed in a special widget.
Since version `3.0.0` Markwon provides a special artifact `markwon-recycler` that allows
to render markdown in a set of widgets in a RecyclerView. It also gives ability to change
display widget form TextView to any other.

```java
final Table table = Table.parse(Markwon, TableBlock);
myTableWidget.setTable(table);
```

:::tip
To take advantage of this functionality and render tables without limitations (including
horizontally scrollable layout when its contents exceed screen width), refer to [recycler-table](/docs/v5/recycler-table/)
module documentation that adds support for rendering `TableBlock` markdown node inside Android-native `TableLayout` widget.
:::

## Layout <Badge text="5.0.0" />

- **Right-to-left tables.** A table takes the direction its `TextView` would give the table's
  text: the view's text direction and layout direction, first-strong by default. A table in
  Hebrew or Arabic, or any table in a view set to right-to-left, starts on the right: its
  columns, its borders and the touch areas of its links are mirrored. A cell whose text runs the
  other way keeps its own reading order.
- **Centered cells.** The text of each cell is centered vertically between its row's borders.

## Theme

### Cell padding

Padding inside a table cell

<ThemeProperty name="tableCellPadding" type="@Px int" defaults="4dp" />

### Border color

The color of table borders

<ThemeProperty name="tableBorderColor" type="@ColorInt int" defaults="(text color) with 75 (0-255) alpha" />

### Border width

The width of table borders

<ThemeProperty name="tableBorderWidth" type="@Px int" defaults="1dp" />

### Odd row background

Background of an odd table row

<ThemeProperty name="tableOddRowBackgroundColor" type="@ColorInt int" defaults="(text color) with 22 (0-255) alpha" />

<Badge text="5.0.0" /> Set to `Color.TRANSPARENT`, odd rows have no background. Before, `0`
meant the default background.

### Even row background <Badge text="1.1.1" />

Background of an even table row

<ThemeProperty name="tableEvenRowBackgroundColor" type="@ColorInt int" defaults="0" />

### Header row background <Badge text="1.1.1" />

Background of header table row

<ThemeProperty name="tableHeaderRowBackgroundColor" type="@ColorInt int" defaults="0" />

### Header text color <Badge text="5.0.0" />

Color of the text of the header row. The header keeps the color of the text when it is 0

<ThemeProperty name="tableHeaderTextColor" type="@ColorInt int" defaults="0" />

### Columns sized to content <Badge text="5.0.0" />

Gives the columns widths that fit their content, as browsers lay out tables, instead of equal
widths. Each column is at least as wide as its longest word, and the rest of the table's width
goes to the columns that have the most text left to wrap. When every cell fits on one line, the
columns share the width in proportion to their text. Bold header text is measured as bold.

<ThemeProperty name="tableColumnsSizedToContent" type="boolean" defaults="false" />

### Header border width <Badge text="5.0.0" />

Width of the line under the header row. With a [border width](#border-width) of `0` it can be
the only line of the table.

<ThemeProperty name="tableHeaderBorderWidth" type="@Px int" defaults="the <a href='#border-width'>border width</a>" />

### Vertical borders <Badge text="5.0.0" />

Whether the lines between and around the columns are drawn. With `false` only the horizontal
lines are left.

<ThemeProperty name="tableVerticalBorders" type="boolean" defaults="true" />
