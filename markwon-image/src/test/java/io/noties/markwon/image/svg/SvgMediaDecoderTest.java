package io.noties.markwon.image.svg;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.Assert.assertEquals;

// The bitmap has the SVG's size in dp, also when the size comes only from the viewBox, as in
// many icon sets. A density of 2, so a size counted twice would show.
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE, sdk = 36, qualifiers = "xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class SvgMediaDecoderTest {

    private static final String RECT = "<rect width=\"100%\" height=\"100%\" fill=\"#ff0000\"/></svg>";

    @Test
    public void width_and_height() {
        assertRedBitmap(80, 40, decode("<svg xmlns=\"http://www.w3.org/2000/svg\" "
                + "width=\"40\" height=\"20\" viewBox=\"0 0 4 2\">" + RECT));
    }

    @Test
    public void view_box_only() {
        assertRedBitmap(80, 40, decode("<svg xmlns=\"http://www.w3.org/2000/svg\" "
                + "viewBox=\"0 0 40 20\">" + RECT));
    }

    @Test
    public void width_and_view_box() {
        assertRedBitmap(80, 40, decode("<svg xmlns=\"http://www.w3.org/2000/svg\" "
                + "width=\"40\" viewBox=\"0 0 4 2\">" + RECT));
    }

    @NonNull
    private static Drawable decode(@NonNull String svg) {
        return SvgMediaDecoder.create(RuntimeEnvironment.getApplication().getResources())
                .decode(SvgMediaDecoder.CONTENT_TYPE,
                        new ByteArrayInputStream(svg.getBytes(StandardCharsets.UTF_8)));
    }

    private static void assertRedBitmap(int width, int height, @NonNull Drawable drawable) {
        final Bitmap bitmap = ((BitmapDrawable) drawable).getBitmap();
        assertEquals(width, bitmap.getWidth());
        assertEquals(height, bitmap.getHeight());
        // filled to the corners, not drawn at another scale
        assertEquals(Color.RED, bitmap.getPixel(0, 0));
        assertEquals(Color.RED, bitmap.getPixel(width - 1, height - 1));
    }
}
