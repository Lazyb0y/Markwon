package io.noties.markwon.core.spans;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.text.Layout;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.style.LeadingMarginSpan;
import android.widget.TextView;

import androidx.annotation.NonNull;

import io.noties.markwon.core.MarkwonTheme;
import io.noties.markwon.utils.LeadingMarginUtils;

public class OrderedListItemSpan implements LeadingMarginSpan {

    /**
     * Process supplied `text` argument and supply TextView paint to all OrderedListItemSpans
     * in order for them to measure number.
     * <p>
     * NB, this method must be called <em>before</em> setting text to a TextView (`TextView#setText`
     * internally can trigger new Layout creation which will ask for leading margins right away).
     * {@code Markwon#setMarkdown} and {@code Markwon#setParsedMarkdown} call it. Without it a
     * number wider than the block margin is drawn smaller, to fit the margin.
     *
     * @param textView to which markdown will be applied
     * @param text     parsed markdown to process
     * @since 2.0.1
     */
    public static void measure(@NonNull TextView textView, @NonNull CharSequence text) {

        if (!(text instanceof Spanned)) {
            // nothing to do here
            return;
        }

        final OrderedListItemSpan[] spans = ((Spanned) text).getSpans(
                0,
                text.length(),
                OrderedListItemSpan.class);

        if (spans != null) {
            final TextPaint paint = textView.getPaint();
            for (OrderedListItemSpan span : spans) {
                span.margin = (int) (paint.measureText(span.number) + .5F);
            }
        }
    }

    private final MarkwonTheme theme;
    private final String number;
    private final Paint paint = ObjectsPool.paint();

    // we will use this variable to check if our order number text exceeds block margin,
    // so we will use it instead of block margin
    // @since 1.0.3
    private int margin;

    public OrderedListItemSpan(
            @NonNull MarkwonTheme theme,
            @NonNull String number
    ) {
        this.theme = theme;
        this.number = number;
    }

    @Override
    public int getLeadingMargin(boolean first) {
        // @since 2.0.1 we return maximum value of both (now we should measure number before)
        return Math.max(margin, theme.getBlockMargin());
    }

    @Override
    public void drawLeadingMargin(Canvas c, Paint p, int x, int dir, int top, int baseline, int bottom, CharSequence text, int start, int end, boolean first, Layout layout) {

        // if there was a line break, we don't need to draw anything
        if (!first
                || !LeadingMarginUtils.selfStart(start, text, this)) {
            return;
        }

        paint.set(p);

        theme.applyListItemStyle(paint);

        // @since $SNAPSHOT; the margin is never changed while drawing: the text of the item
        // was laid out with it already, and would be pushed past the end of the line. A number
        // that doesn't fit, because #measure wasn't called or the text size changed after it,
        // is drawn smaller instead
        final int width = getLeadingMargin(true);

        int numberWidth = (int) (paint.measureText(number) + .5F);
        if (numberWidth > width) {
            paint.setTextSize(paint.getTextSize() * width / numberWidth);
            numberWidth = Math.min(width, (int) (paint.measureText(number) + .5F));
        }

        // @since 1.1.1 we are using `baseline` argument to position text
        if (dir > 0) {
            // the number ends where the text starts
            c.drawText(number, x + width - numberWidth, baseline, paint);
        } else {
            // @since $SNAPSHOT; right-to-left the margin goes from x - width to x, and the number
            // starts where the text ends. It's drawn right-to-left, as the paragraph is (and as
            // the same characters would be in the text), so the space after it faces the text
            c.drawTextRun(number, 0, number.length(), 0, number.length(),
                    x - width, baseline, true, paint);
        }
    }
}
