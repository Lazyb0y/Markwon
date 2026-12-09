package io.noties.markwon.html;

import androidx.annotation.NonNull;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import io.noties.markwon.Markwon;

import static org.junit.Assert.assertEquals;

// HTML paragraphs and blocks are spaced as Markdown ones: a blank line between a paragraph and
// the block before or after it, and between an HTML block and the next Markdown block. A <div>
// has no space around it, as in a browser.
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE)
public class HtmlBlockSpacingTest {

    private final Markwon markwon = Markwon.builder(RuntimeEnvironment.getApplication())
            .usePlugin(HtmlPlugin.create())
            .build();

    @Test
    public void paragraphs() {
        assertEquals(render("a\n\nb"), render("<p>a</p><p>b</p>"));
        assertEquals(render("a\n\nb"), render("<p>a</p>\n<p>b</p>"));
        assertEquals(render("a\n\nb"), render("<p>a</p>\n\n<p>b</p>"));
    }

    @Test
    public void paragraphs_with_a_line_break() {
        assertEquals("Thanks\na lot!\n\nPlease follow these instructions",
                render("<p>Thanks<br>a lot!</p><p>Please follow these instructions</p>"));
    }

    @Test
    public void html_block_then_markdown() {
        assertEquals("a\n\nmarkdown after", render("<p>a</p>\n\nmarkdown after"));
        assertEquals("block\n\ntext", render("<div>block</div>\n\ntext"));
    }

    @Test
    public void markdown_html_block_markdown() {
        assertEquals(render("text\n\nhtml\n\nmore"), render("text\n\n<p>html</p>\n\nmore"));
    }

    @Test
    public void block_before_a_paragraph() {
        assertEquals("x\n\na", render("<h1>x</h1><p>a</p>"));
        assertEquals("a\n\nb", render("<ul><li>a</li></ul><p>b</p>"));
        assertEquals("q\n\nb", render("<blockquote><p>q</p></blockquote><p>b</p>"));
    }

    @Test
    public void paragraph_before_a_block() {
        assertEquals("a\n\nb", render("<p>a</p><ul><li>b</li></ul>"));
        assertEquals("a\n\nb", render("<p>a</p><div>b</div>"));
    }

    @Test
    public void text_after_a_paragraph() {
        assertEquals("a\n\ny", render("<p>a</p> y"));
        assertEquals("a\n\nb", render("<p>a</p>\n<b>b</b>"));
    }

    @Test
    public void divs_keep_one_new_line() {
        assertEquals("a\nb", render("<div>a</div><div>b</div>"));
        assertEquals("block\ntext", render("<div>block</div><span>text</span>"));
    }

    @Test
    public void no_empty_line_at_the_end_or_start() {
        assertEquals("only", render("<p>only</p>"));
        assertEquals("a", render("<div><p>a</p></div>"));
        assertEquals("q", render("<blockquote><p>q</p></blockquote>"));
    }

    @Test
    public void in_a_tight_list_as_a_paragraph() {
        // a <pre> block ends at its closing tag, so a block can follow it in a tight list
        assertEquals(render("* a\n  * b"), render("* <pre>a</pre>\n  * b"));
    }

    @Test
    public void inline_paragraph_in_markdown_text_unchanged() {
        assertEquals("x \na\n y", render("x <p>a</p> y"));
    }

    @NonNull
    private String render(@NonNull String markdown) {
        return markwon.toMarkdown(markdown).toString();
    }
}
