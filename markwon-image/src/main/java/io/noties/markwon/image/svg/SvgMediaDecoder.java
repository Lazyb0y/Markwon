package io.noties.markwon.image.svg;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.caverock.androidsvg.SVG;
import com.caverock.androidsvg.SVGParseException;

import java.io.InputStream;
import java.util.Collection;
import java.util.Collections;

import io.noties.markwon.image.MediaDecoder;

/**
 * @since 1.1.0
 */
public class SvgMediaDecoder extends MediaDecoder {

    public static final String CONTENT_TYPE = "image/svg+xml";

    /**
     * @see #create(Resources)
     * @since 4.0.0
     */
    @NonNull
    public static SvgMediaDecoder create() {
        return create(Resources.getSystem());
    }

    @NonNull
    public static SvgMediaDecoder create(@NonNull Resources resources) {
        return new SvgMediaDecoder(resources);
    }

    private final Resources resources;

    @SuppressWarnings("WeakerAccess")
    SvgMediaDecoder(Resources resources) {
        this.resources = resources;

        // @since 4.0.0
        validate();
    }

    @NonNull
    @Override
    public Drawable decode(@Nullable String contentType, @NonNull InputStream inputStream) {

        final SVG svg;
        try {
            svg = SVG.getFromInputStream(inputStream);
        } catch (SVGParseException e) {
            throw new IllegalStateException("Exception decoding SVG", e);
        }

        float w = svg.getDocumentWidth();
        float h = svg.getDocumentHeight();

        // @since $SNAPSHOT an SVG without a width or a height (as in many icon sets) takes
        // its size, or the missing side, from its viewBox
        final RectF viewBox = svg.getDocumentViewBox();
        if (viewBox != null && viewBox.width() > 0 && viewBox.height() > 0) {
            if (w <= 0 && h <= 0) {
                w = viewBox.width();
                h = viewBox.height();
            } else if (w <= 0) {
                w = h * viewBox.width() / viewBox.height();
            } else if (h <= 0) {
                h = w * viewBox.height() / viewBox.width();
            }
        }

        // the size is set on the document, so it is rendered at that size: a side that the
        // document doesn't give would otherwise be the canvas's, in pixels
        if (w > 0 && h > 0) {
            svg.setDocumentWidth(w);
            svg.setDocumentHeight(h);
        }

        final float density = resources.getDisplayMetrics().density;

        final int width = (int) (w * density + .5F);
        final int height = (int) (h * density + .5F);

        // ARGB_4444 is deprecated, and since API 19 the system created those bitmaps as ARGB_8888 anyway
        final Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        final Canvas canvas = new Canvas(bitmap);
        canvas.scale(density, density);
        svg.renderToCanvas(canvas);

        return new BitmapDrawable(resources, bitmap);
    }

    @NonNull
    @Override
    public Collection<String> supportedTypes() {
        return Collections.singleton(CONTENT_TYPE);
    }

    private static void validate() {
        if (!SvgSupport.hasSvgSupport()) {
            throw new IllegalStateException(SvgSupport.missingMessage());
        }
    }
}
