package io.noties.markwon.ext.latex;

import androidx.annotation.NonNull;

import org.commonmark.node.AbstractVisitor;
import org.commonmark.node.CustomNode;
import org.commonmark.node.Node;
import org.commonmark.node.Text;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import io.noties.markwon.Markwon;
import io.noties.markwon.inlineparser.MarkwonInlineParserPlugin;

import static org.junit.Assert.assertEquals;

// Inline formulas between two dollar signs, and, when the plugin is set to, between single ones.
// A single dollar sign opens a formula only before a non-space character. The formula ends at the
// next dollar sign, which must follow a non-space character and have no digit after it, or there
// is no formula, so prices stay text.
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE)
public class JLatexInlineDollarTest {

    @Test
    public void double_dollar_formula() {
        assertEquals(Collections.singletonList("x^2"), formulas(false, "a $$x^2$$ b"));
    }

    @Test
    public void dollar_before_a_formula_keeps_the_text_between() {
        // a dollar sign that opens no formula is text, and so is what follows it
        assertEquals("a $ b {x} c", text(false, "a $ b $$x$$ c"));
    }

    @Test
    public void single_dollar_off_by_default() {
        assertEquals(Collections.<String>emptyList(), formulas(false, "a $x^2$ b"));
    }

    @Test
    public void single_dollar_formula() {
        assertEquals(Collections.singletonList("x^2"), formulas(true, "a $x^2$ b"));
        assertEquals(Arrays.asList("a", "b"), formulas(true, "$a$ and $b$"));
        assertEquals("area {\\pi r^2}.", text(true, "area $\\pi r^2$."));
    }

    @Test
    public void single_dollar_with_double_dollar() {
        assertEquals(Arrays.asList("x", "y"), formulas(true, "$$x$$ and $y$"));
    }

    @Test
    public void prices_stay_text() {
        assertEquals("$20,000 and $30,000", text(true, "$20,000 and $30,000"));
        assertEquals("costs $5 and $10", text(true, "costs $5 and $10"));
        assertEquals("$5 to $x$10", text(true, "$5 to $x$10"));
        // the dollar sign after "and" ends no formula, so the prices stay apart from the formula
        assertEquals("costs $5 and $10 or {x}", text(true, "costs $5 and $10 or $x$"));
    }

    @Test
    public void two_dollar_signs_that_open_no_formula_are_text() {
        assertEquals("$$x$ y", text(true, "$$x$ y"));
    }

    @Test
    public void space_inside_the_dollar_signs_is_text() {
        assertEquals(Collections.<String>emptyList(), formulas(true, "a $ x$ b"));
        assertEquals(Collections.<String>emptyList(), formulas(true, "a $x $ b"));
    }

    @Test
    public void escaped_dollar_signs() {
        assertEquals(Collections.<String>emptyList(), formulas(true, "\\$x$"));
        assertEquals(Collections.singletonList("a\\$b"), formulas(true, "$a\\$b$"));
    }

    @Test
    public void dollar_signs_in_code_are_text() {
        assertEquals(Collections.<String>emptyList(), formulas(true, "`$x$`"));
    }

    @NonNull
    private static Node parse(boolean singleDollar, @NonNull String markdown) {
        final Markwon markwon = Markwon.builder(RuntimeEnvironment.getApplication())
                .usePlugin(MarkwonInlineParserPlugin.create())
                .usePlugin(JLatexMathPlugin.create(12, builder -> builder
                        .inlinesEnabled(true)
                        .inlinesWithSingleDollar(singleDollar)))
                .build();
        return markwon.parse(markdown);
    }

    @NonNull
    private static List<String> formulas(boolean singleDollar, @NonNull String markdown) {
        final List<String> formulas = new ArrayList<>();
        parse(singleDollar, markdown).accept(new AbstractVisitor() {
            @Override
            public void visit(CustomNode customNode) {
                if (customNode instanceof JLatexMathNode) {
                    formulas.add(((JLatexMathNode) customNode).latex());
                }
                super.visit(customNode);
            }
        });
        return formulas;
    }

    // the text of a document, with its formulas in braces
    @NonNull
    private static String text(boolean singleDollar, @NonNull String markdown) {
        final StringBuilder builder = new StringBuilder();
        parse(singleDollar, markdown).accept(new AbstractVisitor() {
            @Override
            public void visit(Text text) {
                builder.append(text.getLiteral());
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
