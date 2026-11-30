package io.noties.markwon.core.spans;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.text.TextPaint;
import android.text.style.ReplacementSpan;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.Px;

/**
 * Space of a fixed width on one side of inline code, inside its background. Set on the
 * non-breaking space that pads the code, so the padding still never breaks away from the code.
 * The background is the one the code span gives the text.
 *
 * @see io.noties.markwon.core.MarkwonTheme.Builder#codeHorizontalPadding(int)
 * @since $SNAPSHOT;
 */
public class CodePaddingSpan extends ReplacementSpan {

    @NonNull
    public static CodePaddingSpan create(@Px int width) {
        return new CodePaddingSpan(width);
    }

    private final int width;

    public CodePaddingSpan(@Px int width) {
        this.width = width;
    }

    @Override
    public int getSize(@NonNull Paint paint, CharSequence text, int start, int end, @Nullable Paint.FontMetricsInt fm) {
        if (fm != null) {
            // the line is as tall as the code text around it
            paint.getFontMetricsInt(fm);
        }
        return width;
    }

    @Override
    public void draw(@NonNull Canvas canvas, CharSequence text, int start, int end, float x, int top, int y, int bottom, @NonNull Paint paint) {
        final int background = paint instanceof TextPaint
                ? ((TextPaint) paint).bgColor
                : 0;
        if (background == 0 || width == 0) {
            return;
        }
        final int color = paint.getColor();
        final Paint.Style style = paint.getStyle();
        paint.setColor(background);
        paint.setStyle(Paint.Style.FILL);
        canvas.drawRect(x, top, x + width, bottom, paint);
        paint.setColor(color);
        paint.setStyle(style);
    }

    @Px
    public int getWidth() {
        return width;
    }
}
