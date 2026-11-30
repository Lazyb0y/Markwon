package io.noties.markwon.inlineparser;

import org.commonmark.node.Text;
import org.commonmark.parser.beta.Position;

/**
 * Opening bracket for links ({@code [}), images ({@code ![}), or links with other markers.
 * From commonmark-java.
 */
class Bracket {

    /**
     * The node of a marker such as {@code !} if present, null otherwise.
     */
    final Text markerNode;

    /**
     * The position of the marker if present, null otherwise.
     */
    final Position markerPosition;

    /**
     * The node of {@code [}.
     */
    final Text bracketNode;

    /**
     * The position of {@code [}.
     */
    final Position bracketPosition;

    /**
     * The position of the content (after the opening bracket)
     */
    final Position contentPosition;

    /**
     * Previous bracket.
     */
    final Bracket previous;

    /**
     * Previous delimiter (emphasis, etc) before this bracket.
     */
    final Delimiter previousDelimiter;

    /**
     * Whether this bracket is allowed to form a link/image (also known as "active").
     */
    boolean allowed = true;

    /**
     * Whether there is an unescaped bracket (opening or closing) after this opening bracket in the
     * text parsed so far.
     */
    boolean bracketAfter = false;

    /**
     * How deeply nested the content parsed since this bracket is, as the deepest nesting depth
     * recorded for it. Only maintained when the parser limits inline nesting.
     */
    int contentNestingDepth = 0;

    static Bracket link(Text bracketNode, Position bracketPosition, Position contentPosition, Bracket previous, Delimiter previousDelimiter) {
        return new Bracket(null, null, bracketNode, bracketPosition, contentPosition, previous, previousDelimiter);
    }

    static Bracket withMarker(Text markerNode, Position markerPosition, Text bracketNode, Position bracketPosition, Position contentPosition, Bracket previous, Delimiter previousDelimiter) {
        return new Bracket(markerNode, markerPosition, bracketNode, bracketPosition, contentPosition, previous, previousDelimiter);
    }

    private Bracket(Text markerNode, Position markerPosition, Text bracketNode, Position bracketPosition, Position contentPosition, Bracket previous, Delimiter previousDelimiter) {
        this.markerNode = markerNode;
        this.markerPosition = markerPosition;
        this.bracketNode = bracketNode;
        this.bracketPosition = bracketPosition;
        this.contentPosition = contentPosition;
        this.previous = previous;
        this.previousDelimiter = previousDelimiter;
    }
}
