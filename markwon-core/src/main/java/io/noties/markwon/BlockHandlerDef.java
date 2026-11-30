package io.noties.markwon;

import androidx.annotation.NonNull;

import org.commonmark.node.Heading;
import org.commonmark.node.Node;

import io.noties.markwon.core.spans.BlankLineSpan;

/**
 * @since 4.3.0
 */
public class BlockHandlerDef implements MarkwonVisitor.BlockHandler {
    @Override
    public void blockStart(@NonNull MarkwonVisitor visitor, @NonNull Node node) {
        visitor.ensureNewLine();
    }

    @Override
    public void blockEnd(@NonNull MarkwonVisitor visitor, @NonNull Node node) {
        if (visitor.hasNext(node)) {
            visitor.ensureNewLine();
            final int start = visitor.length();
            visitor.forceNewLine();

            // @since $SNAPSHOT;
            if (node instanceof Heading) {
                final int height = visitor.configuration().theme().getHeadingBlankLineHeight();
                if (height >= 0) {
                    visitor.builder().setSpan(new BlankLineSpan(height), start, start + 1);
                }
            }
        }
    }
}
