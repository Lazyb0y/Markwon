package io.noties.markwon.core.spans;

import android.graphics.Paint;
import android.text.style.LineHeightSpan;

import androidx.annotation.NonNull;
import androidx.annotation.Px;

/**
 * Gives a blank line, the new line character that separates two blocks, a height of its own
 * instead of the height of a line of text. The line spacing of the TextView is still added.
 *
 * @see io.noties.markwon.core.MarkwonTheme.Builder#headingBlankLineHeight(int)
 * @since $SNAPSHOT;
 */
public class BlankLineSpan implements LineHeightSpan {

    @NonNull
    public static BlankLineSpan create(@Px int height) {
        return new BlankLineSpan(height);
    }

    private final int height;

    public BlankLineSpan(@Px int height) {
        this.height = height;
    }

    @Override
    public void chooseHeight(CharSequence text, int start, int end, int spanstartv, int lineHeight, Paint.FontMetricsInt fm) {
        fm.ascent = -height;
        fm.top = -height;
        fm.descent = 0;
        fm.bottom = 0;
    }

    @Px
    public int getHeight() {
        return height;
    }
}
