package io.noties.markwon.ext.latex;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

import androidx.annotation.ColorInt;
import androidx.annotation.IntRange;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.scilab.forge.jlatexmath.TeXIcon;

import io.noties.markwon.core.MarkwonTheme;
import io.noties.markwon.image.AsyncDrawable;
import ru.noties.jlatexmath.JLatexMathDrawable;

/**
 * @since 4.3.0
 */
class JLatexInlineAsyncDrawableSpan extends JLatexAsyncDrawableSpan {

    private final AsyncDrawable drawable;

    private final Paint.FontMetricsInt fontMetrics = new Paint.FontMetricsInt();

    JLatexInlineAsyncDrawableSpan(@NonNull MarkwonTheme theme, @NonNull JLatextAsyncDrawable drawable, @ColorInt int color) {
        super(theme, drawable, color);
        this.drawable = drawable;
    }

    @Override
    public int getSize(
            @NonNull Paint paint,
            CharSequence text,
            @IntRange(from = 0) int start,
            @IntRange(from = 0) int end,
            @Nullable Paint.FontMetricsInt fm) {

        // if we have no async drawable result - we will just render text

        final int size;

        if (drawable.hasResult()) {

            final Rect rect = drawable.getBounds();

            if (fm != null) {
                final int depth = depth(rect);
                if (depth < 0) {
                    final int half = rect.bottom / 2;
                    fm.ascent = -half;
                    fm.descent = half;

                    fm.top = fm.ascent;
                    fm.bottom = 0;
                } else {
                    // @since $SNAPSHOT a formula sits on the baseline of the text, as in TeX: the
                    // line makes room for the part of the formula above its baseline, and for
                    // the part below it. Before, a formula was centered on the baseline and was
                    // drawn below the text around it
                    paint.getFontMetricsInt(fontMetrics);
                    fm.ascent = Math.min(fontMetrics.ascent, depth - rect.height());
                    fm.descent = Math.max(fontMetrics.descent, depth);

                    fm.top = Math.min(fontMetrics.top, fm.ascent);
                    fm.bottom = Math.max(fontMetrics.bottom, fm.descent);
                }
            }

            size = rect.right;

        } else {

            // NB, no specific text handling (no new lines, etc)
            size = (int) (paint.measureText(text, start, end) + .5F);
        }

        return size;
    }

    @Override
    public void draw(
            @NonNull Canvas canvas,
            CharSequence text,
            int start,
            int end,
            float x,
            int top,
            int y,
            int bottom,
            @NonNull Paint paint) {

        // @since $SNAPSHOT a formula is centered in its own box, which sits on the baseline
        if (drawable.hasResult()) {
            final Rect rect = drawable.getBounds();
            final int depth = depth(rect);
            if (depth >= 0) {
                super.draw(canvas, text, start, end, x, y + depth - rect.height(), y, y + depth, paint);
                return;
            }
        }

        super.draw(canvas, text, start, end, x, top, y, bottom, paint);
    }

    /**
     * @return the part of the formula below its baseline, in the drawable's bounds, as
     * {@link JLatexMathDrawable} draws it: scaled down to fit them and centered in them. -1 when
     * the result isn't a formula (an error, or a placeholder)
     */
    private int depth(@NonNull Rect bounds) {
        final Drawable result = drawable.getResult();
        if (!(result instanceof JLatexMathDrawable)) {
            return -1;
        }
        final TeXIcon icon = ((JLatexMathDrawable) result).icon();
        final int iconWidth = icon.getIconWidth();
        final int iconHeight = icon.getIconHeight();
        final int w = bounds.width();
        final int h = bounds.height();
        if (iconWidth <= 0 || iconHeight <= 0 || w <= 0 || h <= 0) {
            return -1;
        }
        final float scale;
        if (iconWidth > w || iconHeight > h) {
            scale = Math.min((float) w / iconWidth, (float) h / iconHeight);
        } else {
            scale = 1F;
        }
        final int iconTop = (h - (int) (iconHeight * scale + .5F)) / 2;
        final int baseline = iconTop + (int) ((iconHeight - icon.getIconDepth()) * scale + .5F);
        return Math.max(0, h - baseline);
    }
}
