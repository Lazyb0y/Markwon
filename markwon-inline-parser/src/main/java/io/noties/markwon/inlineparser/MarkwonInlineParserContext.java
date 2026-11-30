package io.noties.markwon.inlineparser;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.commonmark.node.LinkReferenceDefinition;
import org.commonmark.node.Node;
import org.commonmark.node.Text;
import org.commonmark.parser.beta.InlineParserState;

import java.util.regex.Pattern;

/**
 * The state of the inline parser that an {@link InlineProcessor} works with: the input as a
 * {@code String} with an index into it, or the parser's {@link #scanner()}. Both move together.
 * The scanner is available since $SNAPSHOT;
 */
public interface MarkwonInlineParserContext extends InlineParserState {

    @NonNull
    Node block();

    /**
     * The whole inline content being parsed, with lines separated by {@code \n}.
     */
    @NonNull
    String input();

    /**
     * The current index in {@link #input()}.
     */
    int index();

    void setIndex(int index);

    void spnl();

    /**
     * Returns the char at the current input index, or {@code '\0'} in case there are no more characters.
     */
    char peek();

    @Nullable
    String match(@NonNull Pattern re);

    @NonNull
    Text text(@NonNull String text);

    @NonNull
    Text text(@NonNull String text, int beginIndex, int endIndex);

    @Nullable
    LinkReferenceDefinition getLinkReferenceDefinition(String label);
}
