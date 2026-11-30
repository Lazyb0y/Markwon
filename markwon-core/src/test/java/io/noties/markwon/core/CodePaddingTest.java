package io.noties.markwon.core;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.text.Layout;
import android.text.Spanned;
import android.text.StaticLayout;
import android.text.TextPaint;

import androidx.annotation.NonNull;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import io.noties.markwon.AbstractMarkwonPlugin;
import io.noties.markwon.Markwon;
import io.noties.markwon.core.spans.CodePaddingSpan;
import io.noties.markwon.core.spans.CodeSpan;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

// The space on each side of inline code can have a width of its own. API 36 with native
// graphics, so text is measured and drawn as on a device.
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE, sdk = 36)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class CodePaddingTest {

    private static final String MARKDOWN = "a `code` b";

    @Test
    public void theme_default_is_a_space() {
        assertEquals(-1, MarkwonTheme.emptyBuilder().build().getCodeHorizontalPadding());
    }

    @Test
    public void theme_copies_the_padding() {
        final MarkwonTheme theme = MarkwonTheme.builder(
                MarkwonTheme.emptyBuilder().codeHorizontalPadding(9).build()).build();
        assertEquals(9, theme.getCodeHorizontalPadding());
    }

    @Test
    public void default_keeps_the_non_breaking_spaces() {
        final Spanned spanned = render(-1);
        assertEquals("a  code  b", spanned.toString());
        assertEquals(0, paddings(spanned).length);
        assertCode(spanned, 2, 8);
    }

    @Test
    public void zero_adds_no_spaces() {
        final Spanned spanned = render(0);
        assertEquals("a code b", spanned.toString());
        assertEquals(0, paddings(spanned).length);
        assertCode(spanned, 2, 6);
    }

    @Test
    public void padding_on_both_spaces() {
        final Spanned spanned = render(10);
        assertEquals("a  code  b", spanned.toString());
        assertCode(spanned, 2, 8);

        final CodePaddingSpan[] paddings = paddings(spanned);
        assertEquals(2, paddings.length);
        for (CodePaddingSpan padding : paddings) {
            assertEquals(10, padding.getWidth());
            final int start = spanned.getSpanStart(padding);
            assertEquals(1, spanned.getSpanEnd(padding) - start);
            assertEquals(' ', spanned.charAt(start));
        }
    }

    @Test
    public void padding_has_the_width() {
        final float none = width(render(0));
        assertEquals(none + 2 * 10, width(render(10)), .5F);
        assertEquals(none + 2 * 25, width(render(25)), .5F);
    }

    @Test
    public void default_is_wider_than_none() {
        // the two spaces of the code font
        assertNotEquals(width(render(0)), width(render(-1)), .5F);
    }

    @Test
    public void padding_takes_the_code_background() {
        final Spanned spanned = render(20);
        final Layout layout = layout(spanned);
        final Bitmap bitmap = Bitmap.createBitmap(
                (int) Math.ceil(layout.getLineWidth(0)) + 10, layout.getHeight(), Bitmap.Config.ARGB_8888);
        layout.draw(new Canvas(bitmap));

        final int y = layout.getHeight() / 2;
        final int left = (int) layout.getPrimaryHorizontal(2);
        final int right = (int) layout.getPrimaryHorizontal(8);
        // inside the leading and the trailing padding
        assertEquals(Color.RED, bitmap.getPixel(left + 10, y));
        assertEquals(Color.RED, bitmap.getPixel(right - 10, y));
        // before the code, no background
        assertNotEquals(Color.RED, bitmap.getPixel(left - 3, y));
    }

    private static float width(@NonNull Spanned spanned) {
        return layout(spanned).getLineWidth(0);
    }

    @NonNull
    private static Layout layout(@NonNull CharSequence text) {
        final TextPaint paint = new TextPaint(TextPaint.ANTI_ALIAS_FLAG);
        paint.setTextSize(30);
        paint.setColor(Color.BLACK);
        return StaticLayout.Builder.obtain(text, 0, text.length(), paint, 1000)
                .setIncludePad(false)
                .build();
    }

    private static void assertCode(@NonNull Spanned spanned, int start, int end) {
        final CodeSpan[] spans = spanned.getSpans(0, spanned.length(), CodeSpan.class);
        assertEquals(1, spans.length);
        assertEquals(start, spanned.getSpanStart(spans[0]));
        assertEquals(end, spanned.getSpanEnd(spans[0]));
    }

    @NonNull
    private static Spanned render(final int padding) {
        return Markwon.builder(RuntimeEnvironment.getApplication())
                .usePlugin(new AbstractMarkwonPlugin() {
                    @Override
                    public void configureTheme(@NonNull MarkwonTheme.Builder builder) {
                        builder
                                .codeHorizontalPadding(padding)
                                .codeBackgroundColor(Color.RED);
                    }
                })
                .build()
                .toMarkdown(MARKDOWN);
    }

    @NonNull
    private static CodePaddingSpan[] paddings(@NonNull Spanned spanned) {
        return spanned.getSpans(0, spanned.length(), CodePaddingSpan.class);
    }
}
