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
    public void pre_in_one_document_does_not_reach_the_next() {
        assertEquals("not closed", markwon.toMarkdown("<pre>not closed").toString());
        // whitespace collapsed, as outside <pre>
        assertEquals("spaced text ",
                markwon.toMarkdown("<span>\n  spaced   text\n</span>").toString());
    }
}
