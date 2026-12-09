package io.noties.markwon.image;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.ShapeDrawable;
import android.text.Spanned;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;

import org.commonmark.node.Image;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import io.noties.markwon.AbstractMarkwonPlugin;
import io.noties.markwon.Markwon;
import io.noties.markwon.MarkwonSpansFactory;
import io.noties.markwon.core.spans.BlockQuoteSpan;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

// An image wider than its text is scaled down to the width its paragraph has: inside a quote or
// a list item that is the text's width less the margin. API 36 with native graphics, so the
// TextView lays out and draws as on a device.
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE, sdk = 36)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ImageWidthInParagraphTest {

    private static final int WIDTH = 600;

    private final Context context = RuntimeEnvironment.getApplication();
    // core's image span, as the images plugin sets it
    private final Markwon markwon = Markwon.builder(context)
            .usePlugin(new AbstractMarkwonPlugin() {
                @Override
                public void configureSpansFactory(@NonNull MarkwonSpansFactory.Builder builder) {
                    builder.setFactory(Image.class, new ImageSpanFactory());
                }
            })
            .build();

    @Test
    public void image_takes_the_text_width() {
        final TextView textView = textView("![image](https://example.com/a.png)");
        final AsyncDrawable drawable = drawable(textView);
        draw(textView);
        assertEquals(WIDTH, drawable.getBounds().width());
    }

    @Test
    public void image_in_a_quote_takes_the_width_after_the_margin() {
        final TextView textView = textView("> ![image](https://example.com/a.png)");
        final AsyncDrawable drawable = drawable(textView);
        draw(textView);

        final Spanned text = (Spanned) textView.getText();
        final int margin = text.getSpans(0, text.length(), BlockQuoteSpan.class)[0]
                .getLeadingMargin(true);
        assertTrue(margin > 0);
        assertEquals(WIDTH - margin, drawable.getBounds().width());
    }

    @Test
    public void image_in_a_list_item_takes_the_width_after_the_margin() {
        final TextView textView = textView("* ![image](https://example.com/a.png)");
        final AsyncDrawable drawable = drawable(textView);
        draw(textView);

        final int line = textView.getLayout().getLineForOffset(0);
        final int margin = textView.getLayout().getParagraphLeft(line);
        assertTrue(margin > 0);
        assertEquals(WIDTH - margin, drawable.getBounds().width());
    }

    @NonNull
    private TextView textView(@NonNull String markdown) {
        final TextView textView = new TextView(context);
        markwon.setMarkdown(textView, markdown);
        return textView;
    }

    // gives the image a result wider than the text
    @NonNull
    private static AsyncDrawable drawable(@NonNull TextView textView) {
        final Spanned text = (Spanned) textView.getText();
        final AsyncDrawableSpan[] spans = text.getSpans(0, text.length(), AsyncDrawableSpan.class);
        assertEquals(1, spans.length);

        // with bounds, as an image loader gives it
        final ShapeDrawable result = new ShapeDrawable();
        result.setBounds(0, 0, WIDTH * 2, 100);

        final AsyncDrawable drawable = spans[0].getDrawable();
        drawable.setResult(result);
        return drawable;
    }

    private static void draw(@NonNull TextView textView) {
        textView.measure(
                View.MeasureSpec.makeMeasureSpec(WIDTH, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        textView.layout(0, 0, WIDTH, textView.getMeasuredHeight());
        final Bitmap bitmap = Bitmap.createBitmap(
                WIDTH, Math.max(1, textView.getMeasuredHeight()), Bitmap.Config.ARGB_8888);
        textView.draw(new Canvas(bitmap));
    }
}
