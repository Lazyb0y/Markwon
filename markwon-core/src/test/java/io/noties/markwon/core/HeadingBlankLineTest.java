package io.noties.markwon.core;

import android.text.Layout;
import android.text.Spanned;
import android.text.StaticLayout;
import android.text.TextPaint;

import androidx.annotation.NonNull;

import org.commonmark.node.Node;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import io.noties.markwon.AbstractMarkwonPlugin;
import io.noties.markwon.BlockHandlerDef;
import io.noties.markwon.Markwon;
import io.noties.markwon.MarkwonVisitor;
import io.noties.markwon.core.spans.BlankLineSpan;

import static org.junit.Assert.assertEquals;

// The blank line after a heading can have a height of its own. API 36 with native graphics, so
// StaticLayout measures lines as on a device.
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE, sdk = 36)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class HeadingBlankLineTest {

    private static final String MARKDOWN = "# Title\n\nText\n\nMore text";

    @Test
    public void theme_default_is_a_line_of_text() {
        final MarkwonTheme theme = MarkwonTheme.emptyBuilder().build();
        assertEquals(-1, theme.getHeadingBlankLineHeight());
    }

    @Test
    public void theme_copies_the_height() {
        final MarkwonTheme theme = MarkwonTheme.builder(
                MarkwonTheme.emptyBuilder().headingBlankLineHeight(7).build()).build();
        assertEquals(7, theme.getHeadingBlankLineHeight());
    }

    @Test
    public void no_span_by_default() {
        final Spanned spanned = render(-1, MARKDOWN);
        assertEquals("Title\n\nText\n\nMore text", spanned.toString());
        assertEquals(0, spans(spanned).length);
    }

    @Test
    public void span_on_the_blank_line_after_the_heading_only() {
        final Spanned spanned = render(5, MARKDOWN);
        assertEquals("Title\n\nText\n\nMore text", spanned.toString());

        final BlankLineSpan[] spans = spans(spanned);
        assertEquals(1, spans.length);
        // the second new line, the blank line itself
        assertEquals(6, spanned.getSpanStart(spans[0]));
        assertEquals(7, spanned.getSpanEnd(spans[0]));
        assertEquals(5, spans[0].getHeight());
    }

    @Test
    public void heading_at_the_end() {
        final Spanned spanned = render(5, "Text\n\n# Title");
        assertEquals("Text\n\nTitle", spanned.toString());
        assertEquals(0, spans(spanned).length);
    }

    @Test
    public void every_heading() {
        final Spanned spanned = render(5, "# One\n## Two\n\nText");
        assertEquals("One\n\nTwo\n\nText", spanned.toString());
        assertEquals(2, spans(spanned).length);
    }

    @Test
    public void custom_block_handler_decides() {
        final Markwon markwon = Markwon.builder(RuntimeEnvironment.getApplication())
                .usePlugin(theme(5))
                .usePlugin(new AbstractMarkwonPlugin() {
                    @Override
                    public void configureVisitor(@NonNull MarkwonVisitor.Builder builder) {
                        builder.blockHandler(new MarkwonVisitor.BlockHandler() {
                            @Override
                            public void blockStart(@NonNull MarkwonVisitor visitor, @NonNull Node node) {
                                visitor.ensureNewLine();
                            }

                            @Override
                            public void blockEnd(@NonNull MarkwonVisitor visitor, @NonNull Node node) {
                                if (visitor.hasNext(node)) {
                                    visitor.ensureNewLine();
                                    visitor.forceNewLine();
                                }
                            }
                        });
                    }
                })
                .build();
        assertEquals(0, spans(markwon.toMarkdown(MARKDOWN)).length);
    }

    @Test
    public void subclass_of_the_default_handler_keeps_it() {
        final Markwon markwon = Markwon.builder(RuntimeEnvironment.getApplication())
                .usePlugin(theme(5))
                .usePlugin(new AbstractMarkwonPlugin() {
                    @Override
                    public void configureVisitor(@NonNull MarkwonVisitor.Builder builder) {
                        builder.blockHandler(new BlockHandlerDef() {
                        });
                    }
                })
                .build();
        assertEquals(1, spans(markwon.toMarkdown(MARKDOWN)).length);
    }

    @Test
    public void blank_line_has_the_height() {
        assertEquals(12, blankLineHeight(12));
        assertEquals(40, blankLineHeight(40));
    }

    @Test
    public void zero_leaves_no_space() {
        assertEquals(0, blankLineHeight(0));
    }

    @Test
    public void default_blank_line_is_a_line_of_text() {
        final Layout layout = layout(render(-1, MARKDOWN));
        // the blank line is as tall as the paragraph's line below it
        assertEquals(lineHeight(layout, 2), lineHeight(layout, 1));
    }

    private static int blankLineHeight(int height) {
        final Layout layout = layout(render(height, MARKDOWN));
        // lines: "Title", blank line, "Text", blank line, "More text"
        assertEquals(5, layout.getLineCount());
        return lineHeight(layout, 1);
    }

    private static int lineHeight(@NonNull Layout layout, int line) {
        return layout.getLineBottom(line) - layout.getLineTop(line);
    }

    @NonNull
    private static Layout layout(@NonNull CharSequence text) {
        final TextPaint paint = new TextPaint(TextPaint.ANTI_ALIAS_FLAG);
        paint.setTextSize(30);
        return StaticLayout.Builder.obtain(text, 0, text.length(), paint, 1000)
                .setIncludePad(false)
                .build();
    }

    @NonNull
    private static Spanned render(int height, @NonNull String markdown) {
        return Markwon.builder(RuntimeEnvironment.getApplication())
                .usePlugin(theme(height))
                .build()
                .toMarkdown(markdown);
    }

    @NonNull
    private static AbstractMarkwonPlugin theme(final int height) {
        return new AbstractMarkwonPlugin() {
            @Override
            public void configureTheme(@NonNull MarkwonTheme.Builder builder) {
                builder.headingBlankLineHeight(height);
            }
        };
    }

    @NonNull
    private static BlankLineSpan[] spans(@NonNull Spanned spanned) {
        return spanned.getSpans(0, spanned.length(), BlankLineSpan.class);
    }
}
