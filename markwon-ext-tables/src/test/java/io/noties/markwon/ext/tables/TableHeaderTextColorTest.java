package io.noties.markwon.ext.tables;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.text.Layout;
import android.text.Spanned;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.Arrays;
import java.util.Comparator;

import io.noties.markwon.Markwon;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

// The header's text can have its own color, set by the theme. The other rows keep the color of
// the text, as does the header when the theme has none.
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE, sdk = 36)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class TableHeaderTextColorTest {

    private static final int WIDTH = 400;
    private static final int TEXT_COLOR = Color.BLACK;

    private final Context context = RuntimeEnvironment.getApplication();

    @Test
    public void theme_applies_the_header_text_color() {
        final Paint paint = new Paint();
        paint.setColor(TEXT_COLOR);
        TableTheme.emptyBuilder().build().applyTableHeaderTextStyle(paint);
        assertEquals(TEXT_COLOR, paint.getColor());

        TableTheme.emptyBuilder().tableHeaderTextColor(Color.RED).build()
                .asBuilder().build()
                .applyTableHeaderTextStyle(paint);
        assertEquals(Color.RED, paint.getColor());
    }

    @Test
    public void header_drawn_in_its_color() {
        final TextView textView = textView(TablePlugin.create(builder -> builder
                .tableHeaderTextColor(Color.RED)));
        assertEquals(Color.RED, rowPaint(textView, 0).getColor());
        assertEquals(TEXT_COLOR, rowPaint(textView, 1).getColor());
        assertEquals(TEXT_COLOR, rowPaint(textView, 2).getColor());
    }

    @Test
    public void header_without_a_color_keeps_the_text_color() {
        final TextView textView = textView(TablePlugin.create(builder -> {
        }));
        assertEquals(TEXT_COLOR, rowPaint(textView, 0).getColor());
    }

    @NonNull
    private TextView textView(@NonNull TablePlugin plugin) {
        final Markwon markwon = Markwon.builder(context).usePlugin(plugin).build();
        final TextView textView = new TextView(context);
        textView.setTextColor(TEXT_COLOR);
        markwon.setMarkdown(textView, "| a | b |\n|---|---|\n| c | d |\n| e | f |");
        textView.measure(
                View.MeasureSpec.makeMeasureSpec(WIDTH, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        textView.layout(0, 0, WIDTH, textView.getMeasuredHeight());
        final Bitmap bitmap = Bitmap.createBitmap(
                WIDTH, Math.max(1, textView.getMeasuredHeight()), Bitmap.Config.ARGB_8888);
        textView.draw(new Canvas(bitmap));
        return textView;
    }

    // the paint a row draws its cells' text with
    @NonNull
    private static Paint rowPaint(@NonNull TextView textView, int row) {
        final Spanned text = (Spanned) textView.getText();
        final TableRowSpan[] rows = text.getSpans(0, text.length(), TableRowSpan.class);
        Arrays.sort(rows, Comparator.comparingInt(text::getSpanStart));
        final Layout layout = rows[row].findLayoutForHorizontalOffset(1);
        assertNotNull(layout);
        return layout.getPaint();
    }
}
