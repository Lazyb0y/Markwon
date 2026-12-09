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
        // an HTML block is spaced from the Markdown block after it, as Markdown blocks are
        assertEquals("block\n\nSome inline code",
                markwon.toMarkdown("<div>block</div>\n\nSome <code>inline code</code>").toString());
    }

    @Test
    public void block_then_paragraph_starting_with_inline_html() {
        assertEquals("block\n\ninline code",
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

    @Test
    public void paragraph_at_the_end_adds_no_empty_line() {
        // paragraphs are spaced from each other, as Markdown ones, and none follows the last
        assertEquals("First paragraph\n\nSecond paragraph",
                markwon.toMarkdown("<p>First paragraph</p>\n<p>Second paragraph</p>").toString());
        assertEquals("only", markwon.toMarkdown("<p>only</p>").toString());
        assertEquals("a", markwon.toMarkdown("<div><p>a</p></div>").toString());
        assertEquals("q", markwon.toMarkdown("<blockquote><p>q</p></blockquote>").toString());
    }

    @Test
    public void paragraph_in_an_html_block_then_more() {
        // what follows a paragraph is spaced from it by a blank line
        assertEquals("First paragraph\n\nSecond paragraph",
                markwon.toMarkdown("<p>First paragraph</p>\n<b>Second paragraph</b>").toString());
        assertEquals("a\n\ny", markwon.toMarkdown("<p>a</p> y").toString());
        // an HTML block is spaced from the block after it, as Markdown blocks are
        assertEquals("First\n\nSecond",
                markwon.toMarkdown("<p>First</p>\n\n<p>Second</p>").toString());
        assertEquals("First\n\nSecond",
                markwon.toMarkdown("<p>First</p>\n\n<span>Second</span>").toString());
        assertEquals("First\n\nmarkdown after",
                markwon.toMarkdown("<p>First</p>\n\nmarkdown after").toString());
    }

    @Test
    public void inline_paragraph_then_markdown_text() {
        // only the parser can start a new line for the Markdown text after the paragraph
        assertEquals("x \na\n y", markwon.toMarkdown("x <p>a</p> y").toString());
    }
}
