package io.noties.markwon.image;

import android.graphics.Paint;
import android.text.TextPaint;

import androidx.annotation.NonNull;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import io.noties.markwon.core.MarkwonTheme;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;

// Before its result is loaded, the span draws its text, so it gives its line the text's height.
// Older layouts ask for the size with empty font metrics: in a text made of only this span the
// line had no height, the span was never drawn, and the drawable never got the canvas width it
// waits for to show its result.
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE, sdk = 36)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class AsyncDrawableSpanTest {

    @Test
    public void text_metrics_without_result() {
        final TextPaint paint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        paint.setTextSize(30);

        final Paint.FontMetricsInt expected = paint.getFontMetricsInt();
        assertTrue(expected.descent - expected.ascent > 0);

        // as an older layout passes them
        final Paint.FontMetricsInt fm = new Paint.FontMetricsInt();
        span().getSize(paint, "image", 0, 5, fm);

        assertEquals(expected.top, fm.top);
        assertEquals(expected.ascent, fm.ascent);
        assertEquals(expected.descent, fm.descent);
        assertEquals(expected.bottom, fm.bottom);
    }

    @Test
    public void width_of_the_text_without_result() {
        final TextPaint paint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        paint.setTextSize(30);

        final int expected = (int) (paint.measureText("image") + .5F);
        assertEquals(expected, span().getSize(paint, "image", 0, 5, null));
    }

    @NonNull
    private static AsyncDrawableSpan span() {
        final AsyncDrawable drawable = new AsyncDrawable(
                "https://example.com/image.png",
                mock(AsyncDrawableLoader.class),
                new ImageSizeResolverDef(),
                null);
        return new AsyncDrawableSpan(
                MarkwonTheme.emptyBuilder().build(),
                drawable,
                AsyncDrawableSpan.ALIGN_BOTTOM,
                false);
    }
}
