package io.noties.markwon.ext.latex;

import android.text.Spanned;

import androidx.annotation.NonNull;

import org.commonmark.node.AbstractVisitor;
import org.commonmark.node.Code;
import org.commonmark.node.CustomNode;
import org.commonmark.node.Node;
import org.commonmark.node.Paragraph;
import org.commonmark.node.SoftLineBreak;
import org.commonmark.node.Text;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import io.noties.markwon.Markwon;
import io.noties.markwon.inlineparser.MarkwonInlineParserPlugin;

import static org.junit.Assert.assertEquals;

// Formulas between LaTeX's own delimiters, when the plugin is set to: \( \) inline, and \[ \] as
// a block when each is on a line of its own or the formula is a whole line, and inline elsewhere.
// Each document is described by its blocks: a paragraph's text, with its formulas in braces, and
// a formula block's LaTeX.
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE)
public class JLatexBackslashDelimitersTest {

    @Test
    public void off_by_default() {
        // Markdown escapes, as before
        assertEquals("paragraph [a (x) b]", blocks(false, "a \\(x\\) b"));
        assertEquals("paragraph [[x]]", blocks(false, "\\[x\\]"));
        assertEquals("paragraph [[ x ]]", blocks(false, "\\[\nx\n\\]"));
    }

    @Test
    public void inline_parentheses() {
        assertEquals("paragraph [a {x^2} b]", blocks(true, "a \\(x^2\\) b"));
        assertEquals("paragraph [{a} and {b}]", blocks(true, "\\(a\\) and \\(b\\)"));
    }

    @Test
    public void inline_over_two_lines() {
        assertEquals("paragraph [a {x\ny} b]", blocks(true, "a \\(x\ny\\) b"));
    }

    @Test
    public void inline_brackets_in_text() {
        assertEquals("paragraph [a {x} b]", blocks(true, "a \\[x\\] b"));
        assertEquals("paragraph [{a} and {b}]", blocks(true, "\\[a\\] and \\[b\\]"));
    }

    @Test
    public void escaped_pair_does_not_close() {
        // \\ is a pair, so the ) after it doesn't close the formula
        assertEquals("paragraph [{a \\\\) b}]", blocks(true, "\\(a \\\\) b\\)"));
    }

    @Test
    public void not_closed_or_empty_is_an_escape() {
        assertEquals("paragraph [a (x b]", blocks(true, "a \\(x b"));
        assertEquals("paragraph [()]", blocks(true, "\\(\\)"));
        assertEquals("paragraph [( )]", blocks(true, "\\( \\)"));
    }

    @Test
    public void code_is_text() {
        assertEquals("paragraph [`\\(x\\)`]", blocks(true, "`\\(x\\)`"));
    }

    @Test
    public void block_over_lines() {
        assertEquals("block [x^2]", blocks(true, "\\[\nx^2\n\\]"));
        // indented delimiters; the lines between keep their spaces, as in a $$ block
        assertEquals("block [a\n  b]", blocks(true, "  \\[\n  a\n  b\n  \\]  "));
    }

    @Test
    public void block_on_one_line() {
        assertEquals("block [E = mc^2]", blocks(true, "\\[ E = mc^2 \\]"));
    }

    @Test
    public void block_between_paragraphs() {
        assertEquals("paragraph [Text], block [x], paragraph [more]",
                blocks(true, "Text\n\\[\nx\n\\]\nmore"));
        assertEquals("paragraph [Text], block [x], paragraph [more]",
                blocks(true, "Text\n\\[ x \\]\nmore"));
    }

    @Test
    public void indented_code_is_not_a_block() {
        assertEquals("IndentedCodeBlock", blocks(true, "    \\[ x \\]"));
    }

    @Test
    public void dollar_signs_unchanged() {
        assertEquals("paragraph [a {x} {y} b]", blocks(true, "a $$x$$ \\(y\\) b"));
        assertEquals("block [x], block [y]", blocks(true, "$$\nx\n$$\n\\[\ny\n\\]"));
    }

    @Test
    public void rendered_as_formulas() {
        final Spanned spanned = (Spanned) markwon(true).toMarkdown("a \\(x\\) b\n\n\\[\ny\n\\]");
        final JLatexAsyncDrawableSpan[] spans =
                spanned.getSpans(0, spanned.length(), JLatexAsyncDrawableSpan.class);
        assertEquals(2, spans.length);
        assertEquals(1, spanned.getSpans(0, spanned.length(), JLatexInlineAsyncDrawableSpan.class).length);
    }

    @NonNull
    private static Markwon markwon(boolean backslashDelimiters) {
        return Markwon.builder(RuntimeEnvironment.getApplication())
                .usePlugin(MarkwonInlineParserPlugin.create())
                .usePlugin(JLatexMathPlugin.create(12, builder -> builder
                        .inlinesEnabled(true)
                        .backslashDelimiters(backslashDelimiters)))
                .build();
    }

    @NonNull
    private static String blocks(boolean backslashDelimiters, @NonNull String markdown) {
        final Node document = markwon(backslashDelimiters).parse(markdown);
        final StringBuilder builder = new StringBuilder();
        for (Node node = document.getFirstChild(); node != null; node = node.getNext()) {
            if (builder.length() > 0) {
                builder.append(", ");
            }
            if (node instanceof Paragraph) {
                builder.append("paragraph [").append(text(node)).append(']');
            } else if (node instanceof JLatexMathBlock) {
                builder.append("block [").append(((JLatexMathBlock) node).latex().trim()).append(']');
            } else {
                builder.append(node.getClass().getSimpleName());
            }
        }
        return builder.toString();
    }

    // a paragraph's text, with its formulas in braces
    @NonNull
    private static String text(@NonNull Node paragraph) {
        final StringBuilder builder = new StringBuilder();
        paragraph.accept(new AbstractVisitor() {
            @Override
            public void visit(Text text) {
                builder.append(text.getLiteral());
            }

            @Override
            public void visit(Code code) {
                builder.append('`').append(code.getLiteral()).append('`');
            }

            @Override
            public void visit(SoftLineBreak softLineBreak) {
                builder.append(' ');
            }

            @Override
            public void visit(CustomNode customNode) {
                if (customNode instanceof JLatexMathNode) {
                    builder.append('{').append(((JLatexMathNode) customNode).latex()).append('}');
                }
                super.visit(customNode);
            }
        });
        return builder.toString();
    }
}
