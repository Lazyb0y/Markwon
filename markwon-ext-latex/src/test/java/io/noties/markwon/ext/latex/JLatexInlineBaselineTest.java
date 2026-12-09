package io.noties.markwon.ext.latex;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.text.Layout;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.StaticLayout;
import android.text.TextPaint;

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
import static org.junit.Assert.assertTrue;

// An inline formula sits on the baseline of the text around it, as a formula does in TeX: the
// part of the formula below its own baseline (as the tail of a y, or the denominator of a
// fraction) goes below the text's baseline, and the rest above. Before, a formula was centered
// on its line and was drawn below the text. API 36 with native graphics, so the text lays out
// and draws as on a device.
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 36)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class JLatexInlineBaselineTest {

    private static final int WIDTH = 1000;
    private static final float TEXT_SIZE = 48F;

    @Before
    public void before() {
        JLatexMathAndroid.init(RuntimeEnvironment.getApplication());
    }

    @Test
    public void formula_without_depth() {
        assertOnBaseline("x^2");
    }

    @Test
    public void formula_with_a_descender() {
        assertOnBaseline("y");
    }

    @Test
    public void fraction_taller_than_the_text() {
        assertOnBaseline("\\frac{a}{b}");
    }

    private static void assertOnBaseline(@NonNull String latex) {
        final JLatexMathDrawable formula = JLatexMathDrawable.builder(latex)
                .textSize(TEXT_SIZE)
                .build();
        // the part of the formula above its baseline
        final int height = formula.icon().getIconHeight() - formula.icon().getIconDepth();
        final int depth = formula.icon().getIconDepth();

        final JLatextAsyncDrawable drawable = new JLatextAsyncDrawable(
                latex, new NoLoader(), new IntrinsicSize(), null, false);
        drawable.initWithKnownDimensions(WIDTH, TEXT_SIZE);
        drawable.setResult(formula);

        final JLatexInlineAsyncDrawableSpan span = new JLatexInlineAsyncDrawableSpan(
                MarkwonTheme.create(RuntimeEnvironment.getApplication()), drawable, 0);

        final SpannableStringBuilder text = new SpannableStringBuilder("text ");
        final int start = text.length();
        text.append("formula");
        text.setSpan(span, start, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        text.append(" text");

        final TextPaint paint = new TextPaint(TextPaint.ANTI_ALIAS_FLAG);
        paint.setTextSize(TEXT_SIZE);
        final StaticLayout layout = StaticLayout.Builder.obtain(text, 0, text.length(), paint, WIDTH)
                .build();
        assertEquals(1, layout.getLineCount());

        final int baseline = layout.getLineBaseline(0);

        // the line makes room for the formula
        assertTrue("ascent " + layout.getLineAscent(0) + ", formula " + height,
                -layout.getLineAscent(0) >= height);
        assertTrue("descent " + layout.getLineDescent(0) + ", formula " + depth,
                layout.getLineDescent(0) >= depth);

        // and draws its top where its baseline is the text's
        final RecordingCanvas canvas = new RecordingCanvas();
        layout.draw(canvas);
        assertEquals(latex, baseline - height, canvas.firstTranslateY);
    }

    private static class RecordingCanvas extends Canvas {

        private int firstTranslateY = Integer.MIN_VALUE;

        RecordingCanvas() {
            super(Bitmap.createBitmap(WIDTH, 400, Bitmap.Config.ARGB_8888));
        }

        @Override
        public void translate(float dx, float dy) {
            if (firstTranslateY == Integer.MIN_VALUE) {
                firstTranslateY = (int) dy;
            }
            super.translate(dx, dy);
        }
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
