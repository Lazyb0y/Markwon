package io.noties.markwon.ext.latex;

import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import io.noties.markwon.image.AsyncDrawable;
import io.noties.markwon.image.AsyncDrawableLoader;
import io.noties.markwon.image.ImageSize;
import io.noties.markwon.image.ImageSizeResolver;

/**
 * @since 4.3.0
 */
class JLatextAsyncDrawable extends AsyncDrawable {

    private final boolean isBlock;

    JLatextAsyncDrawable(
            @NonNull String destination,
            @NonNull AsyncDrawableLoader loader,
            @NonNull ImageSizeResolver imageSizeResolver,
            @Nullable ImageSize imageSize,
            boolean isBlock
    ) {
        super(destination, loader, imageSizeResolver, imageSize);
        this.isBlock = isBlock;
    }

    public boolean isBlock() {
        return isBlock;
    }

    // @since $SNAPSHOT a formula laid out once is the result of every drawable of the same
    // formula, so it is drawn at the bounds of the drawable that draws it
    @Override
    public void draw(@NonNull Canvas canvas) {
        final Drawable result = getResult();
        if (result != null) {
            final Rect bounds = getBounds();
            if (!bounds.isEmpty() && !bounds.equals(result.getBounds())) {
                result.setBounds(bounds);
            }
        }
        super.draw(canvas);
    }
}
