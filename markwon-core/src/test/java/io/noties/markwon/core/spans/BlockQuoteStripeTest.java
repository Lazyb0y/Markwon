package io.noties.markwon.core.spans;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

import androidx.annotation.NonNull;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import io.noties.markwon.core.MarkwonTheme;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

// The stripe of a block quote can be placed apart from its width. API 36 with native graphics,
// so the stripe is drawn as on a device.
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE, sdk = 36)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class BlockQuoteStripeTest {

    private static final int WIDTH = 100;
    private static final int HEIGHT = 10;

    @Test
    public void theme_default_is_the_stripe_width() {
        final MarkwonTheme theme = MarkwonTheme.emptyBuilder().blockQuoteWidth(6).build();
        assertEquals(6, theme.getBlockQuoteStripeOffset());
    }

    @Test
    public void theme_copies_the_offset() {
        final MarkwonTheme theme = MarkwonTheme.builder(
                MarkwonTheme.emptyBuilder().blockQuoteStripeOffset(3).build()).build();
        assertEquals(3, theme.getBlockQuoteStripeOffset());
    }

    @Test
    public void default_stripe_is_one_width_from_the_start() {
        assertStripe(draw(theme(), 1), 4, 8);
    }

    @Test
    public void wider_stripe_moves_by_default() {
        assertStripe(draw(theme().blockQuoteWidth(10), 1), 10, 20);
    }

    @Test
    public void wider_stripe_stays_at_the_offset() {
        assertStripe(draw(theme().blockQuoteWidth(10).blockQuoteStripeOffset(2), 1), 2, 12);
    }

    @Test
    public void zero_offset_draws_at_the_start() {
        assertStripe(draw(theme().blockQuoteStripeOffset(0), 1), 0, 4);
    }

    @Test
    public void right_to_left() {
        // the stripe is measured from the right edge
        assertStripe(draw(theme().blockQuoteStripeOffset(2), -1), WIDTH - 6, WIDTH - 2);
    }

    @NonNull
    private static MarkwonTheme.Builder theme() {
        return MarkwonTheme.emptyBuilder()
                .blockMargin(40)
                .blockQuoteWidth(4)
                .blockQuoteColor(Color.RED);
    }

    @NonNull
    private static Bitmap draw(@NonNull MarkwonTheme.Builder theme, int dir) {
        final Bitmap bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888);
        final int x = dir > 0 ? 0 : WIDTH;
        new BlockQuoteSpan(theme.build()).drawLeadingMargin(
                new Canvas(bitmap), new Paint(), x, dir, 0, HEIGHT / 2, HEIGHT,
                "quote", 0, 5, true, null);
        return bitmap;
    }

    // red from start (inclusive) to end (exclusive), nothing else
    private static void assertStripe(@NonNull Bitmap bitmap, int start, int end) {
        for (int x = 0; x < WIDTH; x++) {
            final boolean red = bitmap.getPixel(x, HEIGHT / 2) == Color.RED;
            if (x >= start && x < end) {
                assertTrue("expected the stripe at " + x, red);
            } else {
                assertFalse("expected no stripe at " + x, red);
            }
        }
    }
}
