package io.noties.markwon.editor.handler;

import android.text.SpannableStringBuilder;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import io.noties.markwon.core.spans.HeadingSpan;

import static io.noties.markwon.editor.handler.EditHandlerTesting.assertSpans;
import static io.noties.markwon.editor.handler.EditHandlerTesting.process;
import static org.junit.Assert.assertEquals;

@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE)
public class HeadingEditHandlerTest {

    @Test
    public void hash() {
        assertSpans(process(HeadingEditHandler.create(), "# Title"), HeadingSpan.class, 0, 7);
    }

    @Test
    public void text_after() {
        assertSpans(process(HeadingEditHandler.create(), "## Two\n\ntext"), HeadingSpan.class, 0, 6);
    }

    @Test
    public void in_block_quote() {
        assertSpans(process(HeadingEditHandler.create(), "> # Quoted"), HeadingSpan.class, 2, 10);
    }

    @Test
    public void every_level() {
        for (int level = 1; level <= 6; level++) {
            final StringBuilder input = new StringBuilder();
            for (int i = 0; i < level; i++) {
                input.append('#');
            }
            input.append(" Title");
            final SpannableStringBuilder text = process(HeadingEditHandler.create(), input.toString());
            assertSpans(text, HeadingSpan.class, 0, input.length());
            assertEquals(level, text.getSpans(0, text.length(), HeadingSpan.class)[0].getLevel());
        }
    }

    @Test
    public void underlined_with_equals() {
        final SpannableStringBuilder text = process(HeadingEditHandler.create(), "Title\n===");
        assertSpans(text, HeadingSpan.class, 0, 9);
        assertEquals(1, text.getSpans(0, text.length(), HeadingSpan.class)[0].getLevel());
    }

    @Test
    public void underlined_with_dashes() {
        final SpannableStringBuilder text = process(HeadingEditHandler.create(), "Title\n---\n\ntext");
        assertSpans(text, HeadingSpan.class, 0, 9);
        assertEquals(2, text.getSpans(0, text.length(), HeadingSpan.class)[0].getLevel());
    }

    @Test
    public void hash_inside_underlined_heading() {
        assertSpans(process(HeadingEditHandler.create(), "C# rocks\n==="), HeadingSpan.class, 0, 12);
    }

    @Test
    public void mixed() {
        final String input = "# One\n\ntext\n\nTwo\n---\n\n### Three\n\n#### Four";
        final SpannableStringBuilder text = process(HeadingEditHandler.create(), input);
        assertSpans(text, HeadingSpan.class, 0, 5, 13, 20, 22, 31, 33, 42);
    }

    @Test
    public void several() {
        assertSpans(process(HeadingEditHandler.create(), "# One\n\ntext\n\n## Two"),
                HeadingSpan.class, 0, 5, 13, 19);
    }

    // an empty heading's span is placed at the end of the text, after the blank lines
    @Test
    public void empty_heading_before_blank_lines() {
        assertSpans(process(HeadingEditHandler.create(), EMPTY_HEADING + "## \n\n\n"),
                HeadingSpan.class, 0, 13, 66, 77, 78, 85);
    }

    @Test
    public void typing_in_an_empty_heading() {
        assertSpans(process(HeadingEditHandler.create(), EMPTY_HEADING + "## t\n\n\n"),
                HeadingSpan.class, 0, 13, 66, 77, 78, 85, 86, 90);
    }

    private static final String EMPTY_HEADING = "Repro\n=======\n\n"
            + "https://test.test/likfkfjfjfjfkfkfkfkfknfnnfkfnnf\n\n"
            + "# Test Test\n## Test\n";
}
