package io.noties.markwon.core.spans;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.text.Layout;
import android.text.Spanned;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.widget.TextView;

import androidx.annotation.NonNull;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import io.noties.markwon.AbstractMarkwonPlugin;
import io.noties.markwon.Markwon;
import io.noties.markwon.core.MarkwonTheme;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

// Ordered list numbers never push the item's text past the end of the line, measured or not.
// API 36 with native graphics, so text is measured and drawn as on a device.
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE, sdk = 36)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class OrderedListNumberTest {

    private static final int MARGIN = 20;
    private static final int TEXT_SIZE = 30;
    private static final int WIDTH = 400;

    // much wider than a short number, so it's clear at which end of the margin it is
    private static final int WIDE_MARGIN = 80;

    // long enough to fill the first line
    private static final String MARKDOWN = "1000. "
            + "word word word word word word word word word word word word word word word";

    @Test
    public void not_measured_margin_stays_after_drawing() {
        final Spanned spanned = render(MARKDOWN);
        final OrderedListItemSpan span = span(spanned);
        assertEquals(MARGIN, span.getLeadingMargin(true));
        draw(layout(spanned));
        assertEquals(MARGIN, span.getLeadingMargin(true));
    }

    @Test
    public void not_measured_text_stays_inside_the_line() {
        final Layout layout = layout(render(MARKDOWN));
        final Bitmap bitmap = draw(layout);
        // nothing is drawn past the layout's width
        assertEquals(-1, lastColumn(bitmap, WIDTH, bitmap.getWidth()));
        // the first line is full, so text reaches close to the end
        assertTrue(lastColumn(bitmap, 0, WIDTH) > WIDTH / 2);
    }

    @Test
    public void not_measured_number_fits_the_margin() {
        final Layout layout = layout(render(MARKDOWN));
        final Bitmap bitmap = draw(layout);
        // the number is red, the text black: the number is drawn, inside the margin
        final int lastRed = lastRedColumn(bitmap);
        assertTrue(lastRed >= 0);
        assertTrue("number drawn up to " + lastRed, lastRed <= MARGIN);
    }

    @Test
    public void measured_margin_is_the_number_width() {
        final Spanned spanned = render(MARKDOWN);
        final TextView textView = new TextView(RuntimeEnvironment.getApplication());
        textView.getPaint().setTextSize(TEXT_SIZE);
        OrderedListItemSpan.measure(textView, spanned);

        final TextPaint paint = paint();
        final int expected = (int) (paint.measureText("1000. ") + .5F);
        assertTrue(expected > MARGIN);
        final OrderedListItemSpan span = span(spanned);
        assertEquals(expected, span.getLeadingMargin(true));
        draw(layout(spanned));
        assertEquals(expected, span.getLeadingMargin(true));
    }

    @Test
    public void numbers_that_fit_keep_the_block_margin() {
        final Spanned spanned = render("1. one", 200);
        final TextView textView = new TextView(RuntimeEnvironment.getApplication());
        textView.getPaint().setTextSize(TEXT_SIZE);
        OrderedListItemSpan.measure(textView, spanned);
        assertEquals(200, span(spanned).getLeadingMargin(true));
    }

    @Test
    public void list_starting_at_zero() {
        final Spanned spanned = render("0. zero\n1. one");
        assertEquals("zero\none", spanned.toString());
        final OrderedListItemSpan[] spans = spanned.getSpans(0, spanned.length(), OrderedListItemSpan.class);
        assertEquals(2, spans.length);
        final Bitmap bitmap = draw(layout(spanned));
        assertEquals(-1, lastColumn(bitmap, WIDTH, bitmap.getWidth()));
    }

    @Test
    public void number_is_next_to_the_text() {
        // the margin is on the left; the number is in its half next to the text, with the
        // space after it between the two
        final Bitmap bitmap = draw(layout(render("1. one", WIDE_MARGIN)));
        final int first = firstRedColumn(bitmap);
        final int last = lastRedColumn(bitmap);
        assertTrue("number drawn from " + first + " to " + last,
                first >= WIDE_MARGIN / 2 && last < WIDE_MARGIN - 3);
    }

    @Test
    public void right_to_left_number_is_next_to_the_text() {
        // Hebrew ("shalom") makes the paragraph right-to-left, so the margin is on the right
        final Bitmap bitmap = draw(layout(render(
                "1. \u05e9\u05dc\u05d5\u05dd", WIDE_MARGIN)));
        final int first = firstRedColumn(bitmap);
        final int last = lastRedColumn(bitmap);
        assertTrue("number drawn from " + first + " to " + last,
                first > WIDTH - WIDE_MARGIN + 3 && last < WIDTH - WIDE_MARGIN / 2);
    }

    @NonNull
    private static OrderedListItemSpan span(@NonNull Spanned spanned) {
        final OrderedListItemSpan[] spans = spanned.getSpans(0, spanned.length(), OrderedListItemSpan.class);
        assertEquals(1, spans.length);
        return spans[0];
    }

    @NonNull
    private static Spanned render(@NonNull String markdown) {
        return render(markdown, MARGIN);
    }

    @NonNull
    private static Spanned render(@NonNull String markdown, final int margin) {
        return Markwon.builder(RuntimeEnvironment.getApplication())
                .usePlugin(new AbstractMarkwonPlugin() {
                    @Override
                    public void configureTheme(@NonNull MarkwonTheme.Builder builder) {
                        builder
                                .blockMargin(margin)
                                .listItemColor(Color.RED);
                    }
                })
                .build()
                .toMarkdown(markdown);
    }

    @NonNull
    private static TextPaint paint() {
        final TextPaint paint = new TextPaint(TextPaint.ANTI_ALIAS_FLAG);
        paint.setTextSize(TEXT_SIZE);
        paint.setColor(Color.BLACK);
        return paint;
    }

    @NonNull
    private static Layout layout(@NonNull CharSequence text) {
        return StaticLayout.Builder.obtain(text, 0, text.length(), paint(), WIDTH)
                .setIncludePad(false)
                .build();
    }

    // wider than the layout, to catch text drawn past its end
    @NonNull
    private static Bitmap draw(@NonNull Layout layout) {
        final Bitmap bitmap = Bitmap.createBitmap(WIDTH + 200, layout.getHeight(), Bitmap.Config.ARGB_8888);
        layout.draw(new Canvas(bitmap));
        return bitmap;
    }

    private static int lastColumn(@NonNull Bitmap bitmap, int from, int to) {
        for (int x = to - 1; x >= from; x--) {
            for (int y = 0; y < bitmap.getHeight(); y++) {
                if (Color.alpha(bitmap.getPixel(x, y)) > 0) {
                    return x;
                }
            }
        }
        return -1;
    }

    private static int lastRedColumn(@NonNull Bitmap bitmap) {
        for (int x = bitmap.getWidth() - 1; x >= 0; x--) {
            if (isRedColumn(bitmap, x)) {
                return x;
            }
        }
        return -1;
    }

    private static int firstRedColumn(@NonNull Bitmap bitmap) {
        for (int x = 0; x < bitmap.getWidth(); x++) {
            if (isRedColumn(bitmap, x)) {
                return x;
            }
        }
        return -1;
    }

    private static boolean isRedColumn(@NonNull Bitmap bitmap, int x) {
        for (int y = 0; y < bitmap.getHeight(); y++) {
            final int pixel = bitmap.getPixel(x, y);
            if (Color.alpha(pixel) > 0 && Color.red(pixel) > 128) {
                return true;
            }
        }
        return false;
    }
}
