package io.noties.markwon.ext.tables;

import android.text.Spanned;

import androidx.annotation.NonNull;

import org.commonmark.ext.gfm.tables.TableBlock;
import org.commonmark.node.AbstractVisitor;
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

import static org.junit.Assert.assertEquals;

// A table right after a paragraph, with no blank line between them, is a table, as in GitHub
// Flavored Markdown: the paragraph ends where the table's header row starts.
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE)
public class TableAfterParagraphTest {

    private final Markwon markwon = Markwon.builder(RuntimeEnvironment.getApplication())
            .usePlugin(TablePlugin.create(RuntimeEnvironment.getApplication()))
            .build();

    @Test
    public void table_right_after_a_paragraph() {
        final Node document = markwon.parse("Some text\n| a | b |\n|---|---|\n| 1 | 2 |");
        assertEquals("paragraph [Some text], table", blocks(document));
    }

    @Test
    public void table_after_a_paragraph_of_several_lines() {
        final Node document = markwon.parse("Line one\nline two\n| a | b |\n| - | - |\n| 1 | 2 |");
        assertEquals("paragraph [Line one line two], table", blocks(document));
    }

    @Test
    public void table_after_a_blank_line() {
        final Node document = markwon.parse("Some text\n\n| a | b |\n|---|---|\n| 1 | 2 |");
        assertEquals("paragraph [Some text], table", blocks(document));
    }

    @Test
    public void rendered_as_after_a_blank_line() {
        final CharSequence withBlankLine = markwon.toMarkdown("Some text\n\n| a | b |\n|---|---|\n| 1 | 2 |");
        final CharSequence without = markwon.toMarkdown("Some text\n| a | b |\n|---|---|\n| 1 | 2 |");
        assertEquals(withBlankLine.toString(), without.toString());
        assertEquals(
                ((Spanned) withBlankLine).getSpans(0, withBlankLine.length(), TableRowSpan.class).length,
                ((Spanned) without).getSpans(0, without.length(), TableRowSpan.class).length);
        assertEquals(2, ((Spanned) without).getSpans(0, without.length(), TableRowSpan.class).length);
    }

    // the blocks of a document, with a paragraph's text
    @NonNull
    private static String blocks(@NonNull Node document) {
        final StringBuilder builder = new StringBuilder();
        for (Node node = document.getFirstChild(); node != null; node = node.getNext()) {
            if (builder.length() > 0) {
                builder.append(", ");
            }
            if (node instanceof Paragraph) {
                builder.append("paragraph [").append(text(node)).append(']');
            } else if (node instanceof TableBlock) {
                builder.append("table");
            } else {
                builder.append(node.getClass().getSimpleName());
            }
        }
        return builder.toString();
    }

    @NonNull
    private static String text(@NonNull Node node) {
        final StringBuilder builder = new StringBuilder();
        node.accept(new AbstractVisitor() {
            @Override
            public void visit(Text text) {
                builder.append(text.getLiteral());
            }

            @Override
            public void visit(SoftLineBreak softLineBreak) {
                builder.append(' ');
            }
        });
        return builder.toString();
    }
}
