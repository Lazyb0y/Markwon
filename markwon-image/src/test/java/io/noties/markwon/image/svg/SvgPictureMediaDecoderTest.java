package io.noties.markwon.image.svg;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.Assert.assertEquals;

// The drawable has the SVG's size and draws the SVG over all of its bounds, as an image is
// often given other bounds (fitted to the text's width, or 100% wide).
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE, sdk = 36)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class SvgPictureMediaDecoderTest {

    private static final String RECT = "<rect width=\"100%\" height=\"100%\" fill=\"#ff0000\"/></svg>";

    @Test
    public void width_and_height() {
        assertScalesTo(40, 20, decode("<svg xmlns=\"http://www.w3.org/2000/svg\" "
                + "width=\"40\" height=\"20\" viewBox=\"0 0 4 2\">" + RECT));
    }

    @Test
    public void view_box_only() {
        assertScalesTo(40, 20, decode("<svg xmlns=\"http://www.w3.org/2000/svg\" "
                + "viewBox=\"0 0 40 20\">" + RECT));
    }

    @Test
    public void width_and_view_box() {
        assertScalesTo(40, 20, decode("<svg xmlns=\"http://www.w3.org/2000/svg\" "
                + "width=\"40\" viewBox=\"0 0 4 2\">" + RECT));
    }

    @NonNull
    private static Drawable decode(@NonNull String svg) {
        return SvgPictureMediaDecoder.create()
                .decode(SvgPictureMediaDecoder.CONTENT_TYPE,
                        new ByteArrayInputStream(svg.getBytes(StandardCharsets.UTF_8)));
    }

    private static void assertScalesTo(int width, int height, @NonNull Drawable drawable) {
        assertEquals(width, drawable.getIntrinsicWidth());
        assertEquals(height, drawable.getIntrinsicHeight());

        // four times the size, as an image size resolver may give it
        final int w = width * 4;
        final int h = height * 4;
        drawable.setBounds(0, 0, w, h);
        final Bitmap bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        drawable.draw(new Canvas(bitmap));

        assertEquals(Color.RED, bitmap.getPixel(0, 0));
        assertEquals(Color.RED, bitmap.getPixel(w - 1, h - 1));
    }
}
