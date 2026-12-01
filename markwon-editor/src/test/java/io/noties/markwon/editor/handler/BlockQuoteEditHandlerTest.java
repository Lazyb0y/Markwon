package io.noties.markwon.editor.handler;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import io.noties.markwon.core.spans.BlockQuoteSpan;

import static io.noties.markwon.editor.handler.EditHandlerTesting.assertSpans;
import static io.noties.markwon.editor.handler.EditHandlerTesting.process;

@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE)
public class BlockQuoteEditHandlerTest {

    @Test
    public void lines_with_markers() {
        assertSpans(process(BlockQuoteEditHandler.create(), "> a\n> b\n\nc"), BlockQuoteSpan.class, 0, 7);
    }

    @Test
    public void text_before() {
        assertSpans(process(BlockQuoteEditHandler.create(), "text\n\n> q"), BlockQuoteSpan.class, 6, 9);
    }

    @Test
    public void after_underlined_heading() {
        assertSpans(process(BlockQuoteEditHandler.create(), "Two\n---\n\n> q"), BlockQuoteSpan.class, 9, 12);
    }

    @Test
    public void two_quotes() {
        assertSpans(process(BlockQuoteEditHandler.create(), "> a\n\n> b"), BlockQuoteSpan.class, 0, 3, 5, 8);
    }

    @Test
    public void nested() {
        // the outer quote takes both lines, the inner one its own
        assertSpans(process(BlockQuoteEditHandler.create(), "> a\n> > b"), BlockQuoteSpan.class, 0, 9, 4, 9);
    }

    @Test
    public void empty_marker_line_continues() {
        assertSpans(process(BlockQuoteEditHandler.create(), "> a\n>\n> b"), BlockQuoteSpan.class, 0, 9);
    }
}
