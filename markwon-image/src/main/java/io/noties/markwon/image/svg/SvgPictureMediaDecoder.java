package io.noties.markwon.image.svg;

import android.graphics.Canvas;
import android.graphics.Picture;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.PictureDrawable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.caverock.androidsvg.SVG;
import com.caverock.androidsvg.SVGParseException;

import java.io.InputStream;
import java.util.Collection;
import java.util.Collections;

import io.noties.markwon.image.MediaDecoder;

/**
 * @since 4.2.0
 */
public class SvgPictureMediaDecoder extends MediaDecoder {

    public static final String CONTENT_TYPE = "image/svg+xml";

    @NonNull
    public static SvgPictureMediaDecoder create() {
        return new SvgPictureMediaDecoder();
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

        // @since $SNAPSHOT an SVG without a width or a height takes them from its viewBox
        // (else the picture has a default size, 512x512)
        SvgDocumentSize.apply(svg);

        final Picture picture = svg.renderToPicture();
        return new FitBoundsPictureDrawable(picture);
    }

    @NonNull
    @Override
    public Collection<String> supportedTypes() {
        return Collections.singleton(CONTENT_TYPE);
    }

    // @since $SNAPSHOT PictureDrawable draws its picture at the picture's size from the top
    // left of its bounds, and an image is often given other bounds (fitted to the text's
    // width, or 100% wide). This one draws the picture over all of its bounds
    private static class FitBoundsPictureDrawable extends PictureDrawable {

        FitBoundsPictureDrawable(@NonNull Picture picture) {
            super(picture);
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            final Picture picture = getPicture();
            if (picture != null) {
                canvas.drawPicture(picture, getBounds());
            }
        }
    }
}
