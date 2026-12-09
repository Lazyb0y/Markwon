package io.noties.markwon.core.spans;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.text.Layout;
import android.view.View;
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
import static org.junit.Assert.assertNotEquals;

// A block quote can have a background, from its start to the end of the text's width, under its
// stripe and its text. By default it has none. API 36 with native graphics, so the TextView lays
// out and draws as on a device.
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE, sdk = 36)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class BlockQuoteBackgroundTest {

    private static final int WIDTH = 400;
    private static final int MARGIN = 40;
    private static final int STRIPE = 8;

    private final Context context = RuntimeEnvironment.getApplication();

    @Test
    public void quote_drawn_on_its_background() {
        final Bitmap bitmap = draw(Color.RED, "> quote\n\nafter");
        final int y = lineMiddle(0);

        // to the right of the text, and between the start and the stripe
        assertEquals(Color.RED, bitmap.getPixel(WIDTH - 2, y));
        assertEquals(Color.RED, bitmap.getPixel(1, y));
        // the stripe is drawn on it, one stripe width from the start
        assertNotEquals(Color.RED, bitmap.getPixel(STRIPE + STRIPE / 2, y));
        // the paragraph after the quote has none
        assertEquals(Color.TRANSPARENT, bitmap.getPixel(WIDTH - 2, lineMiddle(layout.getLineCount() - 1)));
    }

    @Test
    public void right_to_left_quote_drawn_on_its_background() {
        // the quote starts at the right, where its stripe is
        final Bitmap bitmap = draw(Color.RED, "> שלום");
        final int y = lineMiddle(0);
        assertEquals(Color.RED, bitmap.getPixel(WIDTH - 2, y));
        assertEquals(Color.RED, bitmap.getPixel(1, y));
        assertNotEquals(Color.RED, bitmap.getPixel(WIDTH - STRIPE - STRIPE / 2, y));
    }

    @Test
    public void no_background_by_default() {
        final Bitmap bitmap = draw(0, "> quote");
        assertEquals(Color.TRANSPARENT, bitmap.getPixel(WIDTH - 2, lineMiddle(0)));
    }

    @Test
    public void quote_in_a_list_item_starts_after_the_item_margin() {
        final Bitmap bitmap = draw(Color.RED, "* > quote");
        final int y = lineMiddle(0);
        // the item's margin, with its bullet, isn't the quote's
        assertNotEquals(Color.RED, bitmap.getPixel(1, y));
        assertEquals(Color.RED, bitmap.getPixel(MARGIN + 1, y));
        assertEquals(Color.RED, bitmap.getPixel(WIDTH - 2, y));
    }

    @Test
    public void theme_copies_the_background() {
        final MarkwonTheme theme = MarkwonTheme.builderWithDefaults(context)
                .blockQuoteBackgroundColor(Color.RED)
                .build();
        assertEquals(Color.RED, theme.getBlockQuoteBackgroundColor());
        assertEquals(Color.RED, MarkwonTheme.builder(theme).build().getBlockQuoteBackgroundColor());
    }

    private Layout layout;

    @NonNull
    private Bitmap draw(int background, @NonNull String markdown) {
        final Markwon markwon = Markwon.builder(context)
                .usePlugin(new AbstractMarkwonPlugin() {
                    @Override
                    public void configureTheme(@NonNull MarkwonTheme.Builder builder) {
                        builder.blockMargin(MARGIN)
                                .blockQuoteWidth(STRIPE)
                                .blockQuoteBackgroundColor(background);
                    }
                })
                .build();
        final TextView textView = new TextView(context);
        markwon.setMarkdown(textView, markdown);
        textView.measure(
                View.MeasureSpec.makeMeasureSpec(WIDTH, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        textView.layout(0, 0, WIDTH, textView.getMeasuredHeight());
        final Bitmap bitmap = Bitmap.createBitmap(
                WIDTH, Math.max(1, textView.getMeasuredHeight()), Bitmap.Config.ARGB_8888);
        textView.draw(new Canvas(bitmap));
        layout = textView.getLayout();
        return bitmap;
    }

    private int lineMiddle(int line) {
        return (layout.getLineTop(line) + layout.getLineBottom(line)) / 2;
    }
}
