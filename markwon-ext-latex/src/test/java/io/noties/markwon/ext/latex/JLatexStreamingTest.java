package io.noties.markwon.ext.latex;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.text.Layout;
import android.text.Spanned;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.TimeUnit;

import io.noties.markwon.Markwon;
import io.noties.markwon.image.AsyncDrawable;
import io.noties.markwon.inlineparser.MarkwonInlineParserPlugin;
import ru.noties.jlatexmath.JLatexMathAndroid;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

// A text set again and again, as one that streams in, shows the formulas it showed before from
// the first layout of each update. Before, every update laid out its formulas again in the
// background, and its first frames showed their text in their place. API 36 with native
// graphics, so the text lays out and draws as on a device.
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 36)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class JLatexStreamingTest {

    private static final int WIDTH = 600;

    private static final String TEXT = "an inline $$\\frac{a}{b}$$ formula\n\n"
            + "$$\n\\sum_{n=1}^{\\infty} \\frac{1}{n^2}\n$$\n\n"
            + "and the text";

    private final Context context = RuntimeEnvironment.getApplication();

    @Before
    public void before() {
        JLatexMathAndroid.init(context);
    }

    @Test
    public void formulas_shown_from_the_first_layout_of_an_update() {
        final Markwon markwon = markwon();
        final TextView textView = textView();

        // the formulas are laid out, and shown
        markwon.setMarkdown(textView, TEXT);
        settle(textView, WIDTH);
        final int[] shown = lineHeights(textView);

        // an update of the text, with more of it
        markwon.setMarkdown(textView, TEXT + " that streams in");
        layout(textView, WIDTH);
        final int[] update = lineHeights(textView);

        assertEquals(Arrays.toString(shown), Arrays.toString(update));
    }

    @Test
    public void formula_shown_in_two_texts_drawn_at_the_bounds_of_each() {
        final Markwon markwon = markwon();
        final String formula = "$$\n\\sum_{n=1}^{\\infty} \\frac{1}{n^2}\n$$";

        final TextView wide = textView();
        markwon.setMarkdown(wide, formula);
        settle(wide, WIDTH);

        final TextView narrow = textView();
        markwon.setMarkdown(narrow, formula);
        settle(narrow, WIDTH / 2);

        final AsyncDrawable drawable = formulaOf(wide);
        draw(wide, WIDTH);
        assertEquals(drawable.getBounds(), drawable.getResult().getBounds());
        assertEquals(WIDTH, drawable.getBounds().width());
    }

    @NonNull
    private Markwon markwon() {
        return Markwon.builder(context)
                .usePlugin(MarkwonInlineParserPlugin.create())
                .usePlugin(JLatexMathPlugin.create(32F, builder -> builder
                        .inlinesEnabled(true)
                        .executorService(new DirectExecutorService())))
                .build();
    }

    @NonNull
    private TextView textView() {
        final TextView textView = new TextView(context);
        textView.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return textView;
    }

    @NonNull
    private static AsyncDrawable formulaOf(@NonNull TextView textView) {
        final Spanned text = (Spanned) textView.getText();
        final JLatexAsyncDrawableSpan[] spans =
                text.getSpans(0, text.length(), JLatexAsyncDrawableSpan.class);
        assertEquals(1, spans.length);
        assertTrue(spans[0].drawable().hasResult());
        return spans[0].drawable();
    }

    private static void settle(@NonNull TextView textView, int width) {
        for (int i = 0; i < 3; i++) {
            layout(textView, width);
            shadowOf(Looper.getMainLooper()).idle();
            draw(textView, width);
            shadowOf(Looper.getMainLooper()).idle();
            textView.setText(textView.getText());
        }
        layout(textView, width);
    }

    private static void layout(@NonNull TextView textView, int width) {
        textView.measure(
                View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        textView.layout(0, 0, width, textView.getMeasuredHeight());
    }

    private static void draw(@NonNull TextView textView, int width) {
        final Bitmap bitmap = Bitmap.createBitmap(
                width, Math.max(1, textView.getMeasuredHeight()), Bitmap.Config.ARGB_8888);
        textView.draw(new Canvas(bitmap));
    }

    // the heights of the lines but the last, which holds the text that streams in
    @NonNull
    private static int[] lineHeights(@NonNull TextView textView) {
        final Layout layout = textView.getLayout();
        final int[] heights = new int[layout.getLineCount() - 1];
        for (int line = 0; line < heights.length; line++) {
            heights[line] = layout.getLineBottom(line) - layout.getLineTop(line);
        }
        return heights;
    }

    private static class DirectExecutorService extends AbstractExecutorService {

        @Override
        public void execute(@NonNull Runnable command) {
            command.run();
        }

        @Override
        public void shutdown() {
        }

        @NonNull
        @Override
        public List<Runnable> shutdownNow() {
            return Collections.emptyList();
        }

        @Override
        public boolean isShutdown() {
            return false;
        }

        @Override
        public boolean isTerminated() {
            return false;
        }

        @Override
        public boolean awaitTermination(long timeout, @NonNull TimeUnit unit) {
            return true;
        }
    }
}
