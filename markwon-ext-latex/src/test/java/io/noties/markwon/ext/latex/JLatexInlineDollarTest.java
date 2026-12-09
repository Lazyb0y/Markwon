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
import java.util.Collections;
import java.util.List;

import io.noties.markwon.Markwon;
import io.noties.markwon.inlineparser.MarkwonInlineParserPlugin;

import static org.junit.Assert.assertEquals;

// Inline formulas between two dollar signs.
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE)
public class JLatexInlineDollarTest {

    @Test
    public void double_dollar_formula() {
        assertEquals(Collections.singletonList("x^2"), formulas("a $$x^2$$ b"));
    }

    @Test
    public void dollar_before_a_formula_keeps_the_text_between() {
        // a dollar sign that opens no formula is text, and so is what follows it
        assertEquals("a $ b {x} c", text("a $ b $$x$$ c"));
    }

    @NonNull
    private static Node parse(@NonNull String markdown) {
        final Markwon markwon = Markwon.builder(RuntimeEnvironment.getApplication())
                .usePlugin(MarkwonInlineParserPlugin.create())
                .usePlugin(JLatexMathPlugin.create(12, builder -> builder
                        .inlinesEnabled(true)))
                .build();
        return markwon.parse(markdown);
    }

    @NonNull
    private static List<String> formulas(@NonNull String markdown) {
        final List<String> formulas = new ArrayList<>();
        parse(markdown).accept(new AbstractVisitor() {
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
    private static String text(@NonNull String markdown) {
        final StringBuilder builder = new StringBuilder();
        parse(markdown).accept(new AbstractVisitor() {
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
