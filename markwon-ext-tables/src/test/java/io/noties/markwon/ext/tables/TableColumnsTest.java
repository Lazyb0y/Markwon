package io.noties.markwon.ext.tables;

import org.junit.Test;

import java.util.Random;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

// How a table's width is split between columns that need at least `min` pixels (their longest
// word) and would like `max` pixels (their whole text on one line).
public class TableColumnsTest {

    @Test
    public void everything_fits_the_rest_goes_by_text() {
        // 80 px of text in 160 px: each column doubles
        assertArrayEquals(
                new int[]{40, 120},
                TableColumns.distribute(new int[]{10, 10}, new int[]{20, 60}, 160));
    }

    @Test
    public void wrapping_longest_word_first_then_by_text_left_to_wrap() {
        // 50 px for the longest words, 50 px left: 10/190 of it to the first column, 180/190 to the second
        assertArrayEquals(
                new int[]{33, 67},
                TableColumns.distribute(new int[]{30, 20}, new int[]{40, 200}, 100));
    }

    @Test
    public void longest_words_do_not_fit() {
        // 100 px of longest words in 50 px: every column halves, and long words break
        assertArrayEquals(
                new int[]{30, 20},
                TableColumns.distribute(new int[]{60, 40}, new int[]{100, 80}, 50));
    }

    @Test
    public void empty_cells_share_equally() {
        assertArrayEquals(
                new int[]{51, 50},
                TableColumns.distribute(new int[]{0, 0}, new int[]{0, 0}, 101));
    }

    @Test
    public void no_width_or_no_columns() {
        assertArrayEquals(new int[]{0, 0}, TableColumns.distribute(new int[]{10, 10}, new int[]{20, 20}, 0));
        assertArrayEquals(new int[0], TableColumns.distribute(new int[0], new int[0], 100));
    }

    @Test
    public void widths_add_up_to_the_table_width() {
        final Random random = new Random(42);
        for (int run = 0; run < 1000; run++) {
            final int columns = 1 + random.nextInt(8);
            final int[] min = new int[columns];
            final int[] max = new int[columns];
            for (int i = 0; i < columns; i++) {
                min[i] = random.nextInt(200);
                max[i] = min[i] + random.nextInt(600);
            }
            final int available = 1 + random.nextInt(1500);
            int sum = 0;
            for (int width : TableColumns.distribute(min, max, available)) {
                sum += width;
            }
            assertEquals(available, sum);
        }
    }
}
