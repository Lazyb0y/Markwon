package io.noties.markwon.ext.latex;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.StaticLayout;
import android.text.TextPaint;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import io.noties.markwon.core.MarkwonTheme;
import io.noties.markwon.image.AsyncDrawable;
import io.noties.markwon.image.AsyncDrawableLoader;
import io.noties.markwon.image.ImageSizeResolver;
import ru.noties.jlatexmath.JLatexMathAndroid;
import ru.noties.jlatexmath.JLatexMathDrawable;

import static org.junit.Assert.assertEquals;

// A formula that takes the color of its text follows a change of that color. Before, it kept
// the color of its first draw. API 36 with native graphics, so the text draws as on a device.
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 36)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class JLatexTextColorTest {

    private static final int WIDTH = 400;
    private static final float TEXT_SIZE = 48F;

    @Before
    public void before() {
        JLatexMathAndroid.init(RuntimeEnvironment.getApplication());
    }

    @Test
    public void formula_follows_the_text_color() {
        final String latex = "\\blacksquare";
        final JLatextAsyncDrawable drawable = new JLatextAsyncDrawable(
                latex, new NoLoader(), new IntrinsicSize(), null, false);
        drawable.initWithKnownDimensions(WIDTH, TEXT_SIZE);
        drawable.setResult(JLatexMathDrawable.builder(latex).textSize(TEXT_SIZE).build());

        // only the formula is drawn, so every pixel drawn is the formula's
        final SpannableStringBuilder text = new SpannableStringBuilder("formula");
        text.setSpan(
                new JLatexInlineAsyncDrawableSpan(
                        MarkwonTheme.create(RuntimeEnvironment.getApplication()), drawable, 0),
                0,
                text.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        final TextPaint paint = new TextPaint();
        paint.setTextSize(TEXT_SIZE);
        final StaticLayout layout = StaticLayout.Builder.obtain(text, 0, text.length(), paint, WIDTH)
                .build();

        paint.setColor(Color.RED);
        assertEquals(Color.RED, drawnColor(layout));

        paint.setColor(Color.BLUE);
        assertEquals(Color.BLUE, drawnColor(layout));
    }

    // the color of the formula's middle
    @ColorInt
    private static int drawnColor(@NonNull StaticLayout layout) {
        final Bitmap bitmap = Bitmap.createBitmap(WIDTH, layout.getHeight(), Bitmap.Config.ARGB_8888);
        layout.draw(new Canvas(bitmap));
        final int bottom = layout.getLineBottom(0);
        final int top = layout.getLineTop(0);
        final int width = (int) layout.getLineWidth(0);
        return bitmap.getPixel(width / 2, top + (bottom - top) / 2) | 0xFF000000;
    }

    private static class NoLoader extends AsyncDrawableLoader {

        @Override
        public void load(@NonNull AsyncDrawable drawable) {
        }

        @Override
        public void cancel(@NonNull AsyncDrawable drawable) {
        }

        @Nullable
        @Override
        public Drawable placeholder(@NonNull AsyncDrawable drawable) {
            return null;
        }
    }

    private static class IntrinsicSize extends ImageSizeResolver {

        @NonNull
        @Override
        public Rect resolveImageSize(@NonNull AsyncDrawable drawable) {
            return drawable.getResult().getBounds();
        }
    }
}
