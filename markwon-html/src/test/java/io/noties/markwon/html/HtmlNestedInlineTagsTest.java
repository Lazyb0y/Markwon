package io.noties.markwon.html;

import android.graphics.Color;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.style.CharacterStyle;
import android.text.style.ForegroundColorSpan;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.Collection;
import java.util.Collections;

import io.noties.markwon.Markwon;
import io.noties.markwon.MarkwonConfiguration;
import io.noties.markwon.RenderProps;
import io.noties.markwon.html.tag.SimpleTagHandler;

import static org.junit.Assert.assertEquals;

// An inline tag inside another one styles its text over the outer tag, as nested Markdown does.
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE)
public class HtmlNestedInlineTagsTest {

    private static final int RED = Color.parseColor("#ff0000");
    private static final int YELLOW = Color.parseColor("#ffff00");

    private final Markwon markwon = Markwon.builder(RuntimeEnvironment.getApplication())
            .usePlugin(HtmlPlugin.create(plugin -> plugin.addHandler(new ColorHandler())))
            .build();

    @Test
    public void inner_color_inside_outer_color() {
        final Spanned spanned = markwon.toMarkdown("1234<span style=\"color:#ff0000\">5678" +
                "<span style=\"color:#ffff00\">9012</span>3456</span>7890");
        assertEquals("12345678901234567890", spanned.toString());

        assertEquals(Color.BLACK, colorAt(spanned, 0));
        assertEquals(RED, colorAt(spanned, 4));
        assertEquals(YELLOW, colorAt(spanned, 8));
        assertEquals(RED, colorAt(spanned, 12));
        assertEquals(Color.BLACK, colorAt(spanned, 16));
    }

    @Test
    public void inner_color_over_the_same_text() {
        final Spanned spanned = markwon.toMarkdown("<span style=\"color:#ff0000\">" +
                "<span style=\"color:#ffff00\">text</span></span>");
        assertEquals("text", spanned.toString());
        assertEquals(YELLOW, colorAt(spanned, 0));
    }

    // applies the spans in the order a TextView's layout does
    private static int colorAt(@NonNull Spanned spanned, int index) {
        final TextPaint paint = new TextPaint();
        paint.setColor(Color.BLACK);
        for (CharacterStyle span : spanned.getSpans(index, index + 1, CharacterStyle.class)) {
            span.updateDrawState(paint);
        }
        return paint.getColor();
    }

    private static class ColorHandler extends SimpleTagHandler {

        @Nullable
        @Override
        public Object getSpans(
                @NonNull MarkwonConfiguration configuration,
                @NonNull RenderProps renderProps,
                @NonNull HtmlTag tag) {
            final String style = tag.attributes().get("style");
            if (style == null) {
                return null;
            }
            for (CssProperty property : CssInlineStyleParser.create().parse(style)) {
                if ("color".equals(property.key())) {
                    return new ForegroundColorSpan(Color.parseColor(property.value()));
                }
            }
            return null;
        }

        @NonNull
        @Override
        public Collection<String> supportedTags() {
            return Collections.singleton("span");
        }
    }
}
