package io.noties.markwon.image.svg;

import android.graphics.RectF;

import androidx.annotation.NonNull;

import com.caverock.androidsvg.SVG;

/**
 * @since $SNAPSHOT
 */
abstract class SvgDocumentSize {

    /**
     * Sets the width and the height of the document, so it is rendered at that size. One that
     * the document doesn't give (as in many icon sets that have only a viewBox) comes from its
     * viewBox: left out, it would be the size of the canvas or the picture it is rendered to.
     * A document with neither a size nor a viewBox is left as it is.
     */
    static void apply(@NonNull SVG svg) {

        float w = svg.getDocumentWidth();
        float h = svg.getDocumentHeight();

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

        if (w > 0 && h > 0) {
            svg.setDocumentWidth(w);
            svg.setDocumentHeight(h);
        }
    }

    private SvgDocumentSize() {
    }
}
