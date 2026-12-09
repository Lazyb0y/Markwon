package io.noties.markwon.editor.handler;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import io.noties.markwon.core.spans.CodeBlockSpan;

import static io.noties.markwon.editor.handler.EditHandlerTesting.assertSpans;
import static io.noties.markwon.editor.handler.EditHandlerTesting.process;

@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE)
public class CodeBlockEditHandlerTest {

    @Test
    public void fenced() {
        assertSpans(process(CodeBlockEditHandler.create(), "```\ncode\n```"), CodeBlockSpan.class, 0, 12);
    }

    @Test
    public void info_string_and_text_after() {
        assertSpans(process(CodeBlockEditHandler.create(), "```java\ncode\n```\n\ntext"),
                CodeBlockSpan.class, 0, 16);
    }

    @Test
    public void not_closed_runs_to_the_end() {
        assertSpans(process(CodeBlockEditHandler.create(), "```\ncode\nmore"), CodeBlockSpan.class, 0, 13);
    }

    @Test
    public void tildes() {
        assertSpans(process(CodeBlockEditHandler.create(), "~~~\na\n~~~"), CodeBlockSpan.class, 0, 9);
    }

    @Test
    public void shorter_fence_does_not_close() {
        assertSpans(process(CodeBlockEditHandler.create(), "````\na\n```\nb\n````"),
                CodeBlockSpan.class, 0, 17);
    }

    @Test
    public void heading_right_before() {
        // no blank line between them: the block's span starts in text only the render has
        assertSpans(process(CodeBlockEditHandler.create(), "## Heading\n```\ncode\n```"),
                CodeBlockSpan.class, 11, 23);
    }

    @Test
    public void text_right_before() {
        assertSpans(process(CodeBlockEditHandler.create(), "text\n```\ncode\n```"),
                CodeBlockSpan.class, 5, 17);
    }

    @Test
    public void text_before() {
        assertSpans(process(CodeBlockEditHandler.create(), "text\n\n```\na\n```"),
                CodeBlockSpan.class, 6, 15);
    }

    @Test
    public void two_blocks() {
        assertSpans(process(CodeBlockEditHandler.create(), "```\na\n```\n\n```\nb\n```"),
                CodeBlockSpan.class, 0, 9, 11, 20);
    }

    @Test
    public void in_block_quote() {
        assertSpans(process(CodeBlockEditHandler.create(), "> ```\n> a\n> ```"),
                CodeBlockSpan.class, 2, 15);
    }

    @Test
    public void after_underlined_heading() {
        assertSpans(process(CodeBlockEditHandler.create(), "Two\n---\n\n```\na\n```"),
                CodeBlockSpan.class, 9, 18);
    }

    @Test
    public void indented() {
        assertSpans(process(CodeBlockEditHandler.create(), "    code\n\n    more\n\ntext"),
                CodeBlockSpan.class, 0, 18);
    }
}
