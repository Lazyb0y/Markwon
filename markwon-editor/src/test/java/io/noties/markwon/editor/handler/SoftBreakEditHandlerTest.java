package io.noties.markwon.editor.handler;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import io.noties.markwon.core.spans.EmphasisSpan;
import io.noties.markwon.core.spans.StrongEmphasisSpan;

import static io.noties.markwon.editor.handler.EditHandlerTesting.assertSpans;
import static io.noties.markwon.editor.handler.EditHandlerTesting.process;

// Lines of one paragraph, joined by a soft break, each get their own style. A Markwon renders a
// soft break as a space, so the editor's text and the rendered one differed there, and the
// spans after it were placed on the wrong characters or lost.
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE)
public class SoftBreakEditHandlerTest {

    @Test
    public void strong_emphasis_on_two_lines() {
        assertSpans(process(StrongEmphasisEditHandler.create(), "**b**\n**c**"),
                StrongEmphasisSpan.class, 0, 5, 6, 11);
    }

    @Test
    public void emphasis_on_two_lines() {
        assertSpans(process(new EmphasisEditHandler(), "*b*\n*c*"),
                EmphasisSpan.class, 0, 3, 4, 7);
    }

    @Test
    public void strong_emphasis_after_text_on_the_line_before() {
        assertSpans(process(StrongEmphasisEditHandler.create(), "some text\nand **bold**"),
                StrongEmphasisSpan.class, 14, 22);
    }

    @Test
    public void strong_emphasis_on_three_lines() {
        assertSpans(process(StrongEmphasisEditHandler.create(), "**a**\n**b**\n**c**"),
                StrongEmphasisSpan.class, 0, 5, 6, 11, 12, 17);
    }
}
