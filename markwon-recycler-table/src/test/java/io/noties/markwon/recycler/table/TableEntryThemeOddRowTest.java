package io.noties.markwon.recycler.table;

import android.graphics.Color;
import android.graphics.Paint;

import androidx.annotation.NonNull;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import io.noties.markwon.ext.tables.TableTheme;
import io.noties.markwon.utils.ColorUtils;

import static org.junit.Assert.assertEquals;

// The odd row background of a TableEntry follows the TableTheme it is made from.
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE)
public class TableEntryThemeOddRowTest {

    private static final int TEXT_COLOR = Color.BLACK;

    @Test
    public void default_is_a_tint_of_the_text_color() {
        assertEquals(
                ColorUtils.applyAlpha(TEXT_COLOR, 22),
                oddRowColor(TableTheme.emptyBuilder()));
    }

    @Test
    public void color() {
        assertEquals(
                Color.YELLOW,
                oddRowColor(TableTheme.emptyBuilder().tableOddRowBackgroundColor(Color.YELLOW)));
    }

    @Test
    public void transparent_is_no_background() {
        assertEquals(
                Color.TRANSPARENT,
                oddRowColor(TableTheme.emptyBuilder().tableOddRowBackgroundColor(Color.TRANSPARENT)));
    }

    private static int oddRowColor(@NonNull TableTheme.Builder builder) {
        final Paint paint = new Paint();
        paint.setColor(TEXT_COLOR);
        return TableEntryTheme.create(builder.build()).tableOddRowBackgroundColor(paint);
    }
}
