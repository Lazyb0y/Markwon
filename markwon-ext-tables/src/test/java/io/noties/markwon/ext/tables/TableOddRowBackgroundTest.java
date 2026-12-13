package io.noties.markwon.ext.tables;

import android.graphics.Color;
import android.graphics.Paint;

import androidx.annotation.NonNull;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import io.noties.markwon.utils.ColorUtils;

import static org.junit.Assert.assertEquals;

// Odd rows are tinted with the text color by default. A color set for them is used as is, and
// a transparent one (0) leaves them with no background.
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE)
public class TableOddRowBackgroundTest {

    private static final int TEXT_COLOR = Color.BLACK;

    @Test
    public void default_is_a_tint_of_the_text_color() {
        final TableTheme theme = TableTheme.emptyBuilder().build();
        final int tint = ColorUtils.applyAlpha(TEXT_COLOR, TableTheme.TABLE_ODD_ROW_DEF_ALPHA);
        assertEquals(tint, oddRowColor(theme));
        assertEquals(tint, oddRowColor(theme.asBuilder().build()));
    }

    @Test
    public void color() {
        final TableTheme theme = TableTheme.emptyBuilder()
                .tableOddRowBackgroundColor(Color.YELLOW)
                .build();
        assertEquals(Color.YELLOW, oddRowColor(theme));
        assertEquals(Color.YELLOW, oddRowColor(theme.asBuilder().build()));
    }

    @Test
    public void transparent_is_no_background() {
        final TableTheme theme = TableTheme.emptyBuilder()
                .tableOddRowBackgroundColor(Color.TRANSPARENT)
                .build();
        assertEquals(Color.TRANSPARENT, oddRowColor(theme));
        assertEquals(Color.TRANSPARENT, oddRowColor(theme.asBuilder().build()));
    }

    private static int oddRowColor(@NonNull TableTheme theme) {
        final Paint paint = new Paint();
        paint.setColor(TEXT_COLOR);
        theme.applyTableOddRowStyle(paint);
        return paint.getColor();
    }
}
