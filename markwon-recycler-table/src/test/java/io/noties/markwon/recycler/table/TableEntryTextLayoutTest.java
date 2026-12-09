package io.noties.markwon.recycler.table;

import android.content.Context;
import android.content.ContextWrapper;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.commonmark.ext.gfm.tables.TableBlock;
import org.commonmark.node.Node;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import io.noties.markwon.Markwon;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

// A cell's layout given with the id of its TextView, which isn't the layout's root: the cell is
// the whole layout, with its text in that TextView. Before, the TextView was added to the row
// without the rest of its layout, and adding it failed as it already had a parent. The header's
// cells get the color of the header's text when the theme has one.
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE)
public class TableEntryTextLayoutTest {

    // the layouts are made in code, with ids that look like resource ones
    private static final int TABLE_LAYOUT = 0x7f0b0001;
    private static final int TEXT_LAYOUT = 0x7f0b0002;
    private static final int TEXT_ID = 0x7f080001;

    @Test
    public void text_view_inside_its_layout() {
        final Inflater inflater = new Inflater(RuntimeEnvironment.getApplication());
        final Context context = inflater.getContext();

        final Markwon markwon = Markwon.builder(context)
                .usePlugin(TableEntryPlugin.create(context))
                .build();
        final Node document = markwon.parse("| a | b |\n|---|---|\n| c | d |");
        final TableBlock table = (TableBlock) document.getFirstChild();

        final TableEntry entry = TableEntry.create(builder -> builder
                .tableLayoutIsRoot(TABLE_LAYOUT)
                .textLayout(TEXT_LAYOUT, TEXT_ID));
        final TableEntry.Holder holder = entry.createHolder(inflater, new FrameLayout(context));
        entry.bindHolder(markwon, holder, table);

        final TableLayout layout = holder.tableLayout;
        assertEquals(2, layout.getChildCount());
        final String[][] cells = {{"a", "b"}, {"c", "d"}};
        for (int y = 0; y < cells.length; y++) {
            final TableRow row = (TableRow) layout.getChildAt(y);
            assertEquals(2, row.getChildCount());
            for (int x = 0; x < cells[y].length; x++) {
                final View cell = row.getChildAt(x);
                assertTrue(cell.toString(), cell instanceof FrameLayout);
                final TextView textView = cell.findViewById(TEXT_ID);
                assertEquals(cells[y][x], textView.getText().toString());
            }
        }
    }

    @Test
    public void header_text_color() {
        // the theme's color of the header's text is given to the header's cells only
        final Inflater inflater = new Inflater(RuntimeEnvironment.getApplication());
        final Context context = inflater.getContext();

        final Markwon markwon = Markwon.builder(context)
                .usePlugin(TableEntryPlugin.create(builder -> builder.tableHeaderTextColor(Color.RED)))
                .build();
        final Node document = markwon.parse("| a | b |\n|---|---|\n| c | d |");
        final TableBlock table = (TableBlock) document.getFirstChild();

        final TableEntry entry = TableEntry.create(builder -> builder
                .tableLayoutIsRoot(TABLE_LAYOUT)
                .textLayout(TEXT_LAYOUT, TEXT_ID));
        final TableEntry.Holder holder = entry.createHolder(inflater, new FrameLayout(context));
        // the color a cell's TextView has from its layout
        final int textColor = new TextView(context).getCurrentTextColor();
        entry.bindHolder(markwon, holder, table);

        final TableLayout layout = holder.tableLayout;
        for (int x = 0; x < 2; x++) {
            final TextView header = ((TableRow) layout.getChildAt(0)).getChildAt(x).findViewById(TEXT_ID);
            assertEquals(Color.RED, header.getCurrentTextColor());
            final TextView body = ((TableRow) layout.getChildAt(1)).getChildAt(x).findViewById(TEXT_ID);
            assertEquals(textColor, body.getCurrentTextColor());
        }
    }

    // inflates a table layout, and a cell's layout: a frame with its TextView inside
    private static class Inflater extends LayoutInflater {

        Inflater(@NonNull Context base) {
            super(base);
        }

        private Inflater(@NonNull LayoutInflater original, @NonNull Context context) {
            super(original, context);
        }

        @Override
        public LayoutInflater cloneInContext(Context newContext) {
            return new Inflater(this, newContext);
        }

        @Override
        public Context getContext() {
            final Context base = super.getContext();
            final LayoutInflater inflater = this;
            // the context the entry finds its inflater in
            return new ContextWrapper(base) {
                @Override
                public Object getSystemService(String name) {
                    return LAYOUT_INFLATER_SERVICE.equals(name)
                            ? inflater
                            : super.getSystemService(name);
                }
            };
        }

        @Override
        public View inflate(int resource, @Nullable ViewGroup root, boolean attachToRoot) {
            final Context context = getContext();
            if (resource == TABLE_LAYOUT) {
                return new TableLayout(context);
            }
            if (resource == TEXT_LAYOUT) {
                final FrameLayout frame = new FrameLayout(context);
                frame.setLayoutParams(new TableRow.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                final TextView textView = new TextView(context);
                textView.setId(TEXT_ID);
                frame.addView(textView);
                return frame;
            }
            throw new IllegalArgumentException("No layout " + resource);
        }
    }
}
