package io.noties.markwon.core.spans;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.text.SpannableString;
import android.text.Spanned;

import androidx.annotation.NonNull;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import io.noties.markwon.core.MarkwonTheme;

import static org.junit.Assert.assertEquals;

// Bullets are a third of the line height by default, as browsers draw them. API 36 with native
// graphics, so the bullet is drawn as on a device.
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE, sdk = 36)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class BulletSizeTest {

    @Test
    public void default_is_a_third_of_the_line_height() {
        final MarkwonTheme theme = MarkwonTheme.emptyBuilder().blockMargin(100).build();
        assertEquals(10, theme.getBulletWidth(30));
        assertEquals(20, theme.getBulletWidth(60));
    }

    @Test
    public void default_fits_half_the_block_margin() {
        final MarkwonTheme theme = MarkwonTheme.emptyBuilder().blockMargin(12).build();
        assertEquals(6, theme.getBulletWidth(30));
    }

    @Test
    public void bullet_width_overrides() {
        final MarkwonTheme theme = MarkwonTheme.emptyBuilder().blockMargin(100).bulletWidth(14).build();
        assertEquals(14, theme.getBulletWidth(30));
    }

    @Test
    public void bullet_width_is_at_most_half_the_line() {
        final MarkwonTheme theme = MarkwonTheme.emptyBuilder().blockMargin(100).bulletWidth(50).build();
        assertEquals(15, theme.getBulletWidth(30));
    }

    @Test
    public void drawn_bullet_has_the_width() {
        final Paint paint = new Paint();
        paint.setTextSize(30);
        paint.setColor(Color.RED);
        final int lineHeight = (int) (paint.descent() - paint.ascent() + .5F);

        final Bitmap bitmap = draw(MarkwonTheme.emptyBuilder().blockMargin(60).build(), paint);
        assertEquals(lineHeight / 3, redWidth(bitmap), 1);
    }

    @NonNull
    private static Bitmap draw(@NonNull MarkwonTheme theme, @NonNull Paint paint) {
        final Bitmap bitmap = Bitmap.createBitmap(60, 60, Bitmap.Config.ARGB_8888);
        final BulletListItemSpan span = new BulletListItemSpan(theme, 0);
        final SpannableString text = new SpannableString("item");
        text.setSpan(span, 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        span.drawLeadingMargin(new Canvas(bitmap), paint, 0, 1, 0, 40, 60, text, 0, 4, true, null);
        return bitmap;
    }

    // width of the painted area, edges included
    private static int redWidth(@NonNull Bitmap bitmap) {
        int left = Integer.MAX_VALUE;
        int right = -1;
        for (int y = 0; y < bitmap.getHeight(); y++) {
            for (int x = 0; x < bitmap.getWidth(); x++) {
                if (Color.alpha(bitmap.getPixel(x, y)) > 0) {
                    left = Math.min(left, x);
                    right = Math.max(right, x);
                }
            }
        }
        return right - left + 1;
    }
}
