package io.noties.markwon.html;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import io.noties.markwon.Markwon;

import static org.junit.Assert.assertEquals;

// New lines that the HTML parser adds after a block tag.
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE)
public class HtmlNewLineTest {

    private final Markwon markwon = Markwon.builder(RuntimeEnvironment.getApplication())
            .usePlugin(HtmlPlugin.create())
            .build();

    @Test
    public void block_in_one_document_does_not_reach_the_next() {
        assertEquals("block", markwon.toMarkdown("<div>block</div>").toString());
        assertEquals("Some inline code",
                markwon.toMarkdown("Some <code>inline code</code>").toString());
    }

    @Test
    public void block_then_paragraph_with_inline_html() {
        assertEquals("block\nSome inline code",
                markwon.toMarkdown("<div>block</div>\n\nSome <code>inline code</code>").toString());
    }

    @Test
    public void block_then_paragraph_starting_with_inline_html() {
        assertEquals("block\ninline code",
                markwon.toMarkdown("<div>block</div>\n\n<code>inline code</code>").toString());
    }

    @Test
    public void block_then_inline_html_in_the_same_fragment() {
        assertEquals("block\ntext",
                markwon.toMarkdown("<div>block</div><span>text</span>").toString());
    }

    @Test
    public void inline_block_then_soft_break_and_inline_html() {
        // only white space after the block, so the HTML after it still starts a line
        assertEquals("a \nblock \ntext",
                markwon.toMarkdown("a <div>block</div>\n<span>text</span>").toString());
    }

    @Test
    public void inline_block_then_text_and_inline_html() {
        // the text after the block continues its line, and the code continues the text
        assertEquals("a \nblock and code",
                markwon.toMarkdown("a <div>block</div> and <code>code</code>").toString());
    }

    @Test
    public void pre_in_one_document_does_not_reach_the_next() {
        assertEquals("not closed", markwon.toMarkdown("<pre>not closed").toString());
        // whitespace collapsed, as outside <pre>
        assertEquals("spaced text ",
                markwon.toMarkdown("<span>\n  spaced   text\n</span>").toString());
    }
}
