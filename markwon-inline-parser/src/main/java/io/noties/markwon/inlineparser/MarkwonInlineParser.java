package io.noties.markwon.inlineparser;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.commonmark.internal.inline.AsteriskDelimiterProcessor;
import org.commonmark.internal.inline.LinkResultImpl;
import org.commonmark.internal.inline.ParsedInlineImpl;
import org.commonmark.internal.inline.UnderscoreDelimiterProcessor;
import org.commonmark.internal.util.Escaping;
import org.commonmark.internal.util.LinkScanner;
import org.commonmark.node.HardLineBreak;
import org.commonmark.node.Image;
import org.commonmark.node.Link;
import org.commonmark.node.LinkReferenceDefinition;
import org.commonmark.node.Node;
import org.commonmark.node.SoftLineBreak;
import org.commonmark.node.SourceSpans;
import org.commonmark.node.Text;
import org.commonmark.parser.InlineParser;
import org.commonmark.parser.InlineParserContext;
import org.commonmark.parser.InlineParserFactory;
import org.commonmark.parser.SourceLines;
import org.commonmark.parser.beta.InlineContentParser;
import org.commonmark.parser.beta.InlineContentParserFactory;
import org.commonmark.parser.beta.LinkInfo;
import org.commonmark.parser.beta.LinkProcessor;
import org.commonmark.parser.beta.LinkResult;
import org.commonmark.parser.beta.ParsedInline;
import org.commonmark.parser.beta.Position;
import org.commonmark.parser.beta.Scanner;
import org.commonmark.parser.delimiter.DelimiterProcessor;
import org.commonmark.text.Characters;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * An inline parser whose syntax is configurable: each built-in {@link InlineProcessor} and
 * delimiter processor can be left out, and custom ones added. Custom inline content parsers,
 * delimiter processors, link processors and link markers registered with commonmark's
 * {@code Parser.Builder} are used too, and its custom inline content parsers are tried before
 * the inline processors of this parser.
 * <p>
 * Based on commonmark-java's {@code InlineParserImpl}
 * (BSD 2-Clause License, Copyright (c) 2015, Robin Stocker).
 *
 * @see #factoryBuilder()
 * @see #factoryBuilderNoDefaults()
 * @see FactoryBuilder
 * @since 4.2.0
 */
public class MarkwonInlineParser implements InlineParser, MarkwonInlineParserContext {

    @SuppressWarnings("unused")
    public interface FactoryBuilder {

        /**
         * @see InlineProcessor
         */
        @NonNull
        FactoryBuilder addInlineProcessor(@NonNull InlineProcessor processor);

        /**
         * @see AsteriskDelimiterProcessor
         * @see UnderscoreDelimiterProcessor
         */
        @NonNull
        FactoryBuilder addDelimiterProcessor(@NonNull DelimiterProcessor processor);

        /**
         * Indicate if markdown references are enabled. By default = `true`
         */
        @NonNull
        FactoryBuilder referencesEnabled(boolean referencesEnabled);

        @NonNull
        FactoryBuilder excludeInlineProcessor(@NonNull Class<? extends InlineProcessor> processor);

        @NonNull
        FactoryBuilder excludeDelimiterProcessor(@NonNull Class<? extends DelimiterProcessor> processor);

        @NonNull
        InlineParserFactory build();
    }

    public interface FactoryBuilderNoDefaults extends FactoryBuilder {
        /**
         * Includes all default delimiter and inline processors, and sets {@code referencesEnabled=true}.
         * Useful with subsequent calls to {@link #excludeInlineProcessor(Class)} or {@link #excludeDelimiterProcessor(Class)}
         */
        @NonNull
        FactoryBuilder includeDefaults();
    }

    /**
     * Creates an instance of {@link FactoryBuilder} and includes all defaults.
     *
     * @see #factoryBuilderNoDefaults()
     */
    @NonNull
    public static FactoryBuilder factoryBuilder() {
        return new FactoryBuilderImpl().includeDefaults();
    }

    /**
     * NB, this return an <em>empty</em> builder, so if no {@link FactoryBuilderNoDefaults#includeDefaults()}
     * is called, it means effectively <strong>no inline parsing</strong> (unless further calls
     * to {@link FactoryBuilder#addInlineProcessor(InlineProcessor)} or {@link FactoryBuilder#addDelimiterProcessor(DelimiterProcessor)}).
     */
    @NonNull
    public static FactoryBuilderNoDefaults factoryBuilderNoDefaults() {
        return new FactoryBuilderImpl();
    }

    private static final Pattern SPNL = Pattern.compile("^ *(?:\n *)?");

    private final InlineParserContext context;
    private final boolean referencesEnabled;

    private final List<InlineContentParserFactory> inlineContentParserFactories;
    private final Map<Character, DelimiterProcessor> delimiterProcessors;
    private final List<LinkProcessor> linkProcessors;
    private final BitSet linkMarkers;
    private final BitSet specialCharacters;

    // the syntax this parser handles itself, each turned on by its inline processor
    private final boolean openBrackets;
    private final boolean closeBrackets;
    private final boolean lineBreaks;

    private final int maxInlineNesting;

    /**
     * Whether {@link #maxInlineNesting} is in effect, i.e. whether nesting depth is tracked.
     */
    private final boolean limitInlineNesting;

    // How deeply nested each inline node we created is, keyed by node identity. A node's depth is
    // one more than the deepest recorded depth among the nodes it wraps, so it accounts for its
    // whole subtree without having to walk it. Both emphasis-like delimiters and links/images
    // record here and read from here, so neither can be used to hide depth from the other.
    // Only maintained when limitInlineNesting is set.
    private final Map<Node, Integer> nestingDepths = new IdentityHashMap<>();

    private Map<Character, List<InlineContentParser>> inlineParsers;
    private Scanner scanner;
    private boolean includeSourceSpans;
    private int trailingSpaces;

    /**
     * Top delimiter (emphasis, strong emphasis or custom emphasis). (Brackets are on a separate
     * stack, different from the algorithm described in the spec.)
     */
    private Delimiter lastDelimiter;

    /**
     * Top opening bracket (<code>[</code> or <code>![)</code>).
     */
    private Bracket lastBracket;

    // For inline processors that work with the input as a String and an index into it. The input
    // is created when first asked for. An index is counted from the last position whose index is
    // known, which is usually close. To move the index back, the scanner walks forward again from
    // where the current inline parser started, or else from the start.
    private Node block;
    private SourceLines lines;
    private String input;
    private Position start;
    private Position knownPosition;
    private int knownIndex;
    private Position attemptPosition;
    private int attemptIndex;

    public MarkwonInlineParser(
            @NonNull InlineParserContext inlineParserContext,
            boolean referencesEnabled,
            @NonNull List<InlineProcessor> inlineProcessors,
            @NonNull List<DelimiterProcessor> delimiterProcessors) {
        this.context = inlineParserContext;
        this.referencesEnabled = referencesEnabled;

        // Custom parsers can override the inline processors, so make sure they are tried first
        final List<InlineContentParserFactory> factories =
                new ArrayList<>(nonNull(inlineParserContext.getCustomInlineContentParserFactories()));
        boolean openBrackets = false;
        boolean closeBrackets = false;
        boolean bang = false;
        boolean lineBreaks = false;
        for (InlineProcessor processor : inlineProcessors) {
            if (processor instanceof OpenBracketInlineProcessor) {
                openBrackets = true;
            } else if (processor instanceof CloseBracketInlineProcessor) {
                closeBrackets = true;
            } else if (processor instanceof BangInlineProcessor) {
                bang = true;
            } else if (processor instanceof NewLineInlineProcessor) {
                lineBreaks = true;
            } else {
                factories.add(processor.factory());
            }
        }
        this.inlineContentParserFactories = factories;
        this.openBrackets = openBrackets;
        this.closeBrackets = closeBrackets;
        this.lineBreaks = lineBreaks;

        this.delimiterProcessors = calculateDelimiterProcessors(
                delimiterProcessors,
                nonNull(inlineParserContext.getCustomDelimiterProcessors()));
        this.linkProcessors = calculateLinkProcessors(nonNull(inlineParserContext.getCustomLinkProcessors()));
        this.linkMarkers = calculateLinkMarkers(inlineParserContext.getCustomLinkMarkers(), bang);
        this.maxInlineNesting = inlineParserContext.getMaxInlineNesting();
        this.limitInlineNesting = maxInlineNesting != Integer.MAX_VALUE;
        this.specialCharacters = calculateSpecialCharacters(
                linkMarkers,
                this.delimiterProcessors.keySet(),
                factories);
    }

    @NonNull
    private static <T> List<T> nonNull(@Nullable List<T> list) {
        return list != null ? list : Collections.<T>emptyList();
    }

    @NonNull
    private List<LinkProcessor> calculateLinkProcessors(@NonNull List<LinkProcessor> linkProcessors) {
        // Custom link processors can override the built-in behavior, so make sure they are tried first
        final List<LinkProcessor> list = new ArrayList<>(linkProcessors);
        list.add(new CoreLinkProcessor());
        return list;
    }

    @NonNull
    private static Map<Character, DelimiterProcessor> calculateDelimiterProcessors(
            @NonNull List<DelimiterProcessor> delimiterProcessors,
            @NonNull List<DelimiterProcessor> customDelimiterProcessors) {
        final Map<Character, DelimiterProcessor> map = new HashMap<>();
        addDelimiterProcessors(delimiterProcessors, map);
        addDelimiterProcessors(customDelimiterProcessors, map);
        return map;
    }

    private static void addDelimiterProcessors(Iterable<DelimiterProcessor> delimiterProcessors, Map<Character, DelimiterProcessor> map) {
        for (DelimiterProcessor delimiterProcessor : delimiterProcessors) {
            char opening = delimiterProcessor.getOpeningCharacter();
            char closing = delimiterProcessor.getClosingCharacter();
            if (opening == closing) {
                DelimiterProcessor old = map.get(opening);
                if (old != null && old.getOpeningCharacter() == old.getClosingCharacter()) {
                    StaggeredDelimiterProcessor s;
                    if (old instanceof StaggeredDelimiterProcessor) {
                        s = (StaggeredDelimiterProcessor) old;
                    } else {
                        s = new StaggeredDelimiterProcessor(opening);
                        s.add(old);
                    }
                    s.add(delimiterProcessor);
                    map.put(opening, s);
                } else {
                    addDelimiterProcessorForChar(opening, delimiterProcessor, map);
                }
            } else {
                addDelimiterProcessorForChar(opening, delimiterProcessor, map);
                addDelimiterProcessorForChar(closing, delimiterProcessor, map);
            }
        }
    }

    private static void addDelimiterProcessorForChar(char delimiterChar, DelimiterProcessor toAdd, Map<Character, DelimiterProcessor> delimiterProcessors) {
        DelimiterProcessor existing = delimiterProcessors.put(delimiterChar, toAdd);
        if (existing != null) {
            throw new IllegalArgumentException("Delimiter processor conflict with delimiter char '" + delimiterChar + "'");
        }
    }

    @NonNull
    private static BitSet calculateLinkMarkers(@Nullable Set<Character> linkMarkers, boolean bang) {
        final BitSet bitSet = new BitSet();
        if (linkMarkers != null) {
            for (Character c : linkMarkers) {
                bitSet.set(c);
            }
        }
        if (bang) {
            bitSet.set('!');
        }
        return bitSet;
    }

    @NonNull
    private BitSet calculateSpecialCharacters(
            @NonNull BitSet linkMarkers,
            @NonNull Set<Character> delimiterCharacters,
            @NonNull List<InlineContentParserFactory> inlineContentParserFactories) {
        final BitSet bitSet = (BitSet) linkMarkers.clone();
        for (Character c : delimiterCharacters) {
            bitSet.set(c);
        }
        for (InlineContentParserFactory factory : inlineContentParserFactories) {
            for (Character c : factory.getTriggerCharacters()) {
                bitSet.set(c);
            }
        }
        if (openBrackets) {
            bitSet.set('[');
        }
        if (closeBrackets) {
            bitSet.set(']');
        }
        if (lineBreaks) {
            bitSet.set('\n');
        }
        return bitSet;
    }

    @NonNull
    private Map<Character, List<InlineContentParser>> createInlineContentParsers() {
        final Map<Character, List<InlineContentParser>> map = new HashMap<>();
        for (InlineContentParserFactory factory : inlineContentParserFactories) {
            final InlineContentParser parser = factory.create();
            for (Character c : factory.getTriggerCharacters()) {
                List<InlineContentParser> list = map.get(c);
                if (list == null) {
                    list = new ArrayList<>(1);
                    map.put(c, list);
                }
                list.add(parser);
            }
        }
        return map;
    }

    @Override
    public Scanner scanner() {
        return scanner;
    }

    /**
     * Parse content in block into inline children, appending them to the block node.
     */
    @Override
    public void parse(SourceLines lines, Node block) {
        reset(lines, block);

        while (true) {
            final List<? extends Node> nodes = parseInline();
            if (nodes == null) {
                break;
            }
            for (Node node : nodes) {
                block.appendChild(node);
            }
        }

        processDelimiters(null);
        mergeChildTextNodes(block);
    }

    private void reset(SourceLines lines, Node block) {
        this.scanner = Scanner.of(lines);
        this.includeSourceSpans = !lines.getSourceSpans().isEmpty();
        this.trailingSpaces = 0;
        this.lastDelimiter = null;
        this.lastBracket = null;
        this.nestingDepths.clear();
        this.inlineParsers = createInlineContentParsers();

        this.block = block;
        this.lines = lines;
        this.input = null;
        this.start = scanner.position();
        this.knownPosition = start;
        this.knownIndex = 0;
        this.attemptPosition = start;
        this.attemptIndex = 0;
    }

    private Text text(SourceLines sourceLines) {
        Text text = new Text(sourceLines.getContent());
        text.setSourceSpans(sourceLines.getSourceSpans());
        return text;
    }

    /**
     * Parse the next inline element in subject, advancing our position.
     * On success, return the new inline node.
     * On failure, return null.
     */
    @Nullable
    private List<? extends Node> parseInline() {
        final char c = scanner.peek();

        switch (c) {
            case '[':
                if (openBrackets) {
                    return Collections.singletonList(parseOpenBracket());
                }
                break;
            case ']':
                if (closeBrackets) {
                    return Collections.singletonList(parseCloseBracket());
                }
                break;
            case '\n':
                if (lineBreaks) {
                    return Collections.singletonList(parseLineBreak());
                }
                break;
            case Scanner.END:
                return null;
        }

        if (linkMarkers.get(c)) {
            final Position markerPosition = scanner.position();
            final List<? extends Node> nodes = parseLinkMarker();
            if (nodes != null) {
                return nodes;
            }
            // Reset and try other things (e.g. inline parsers below)
            scanner.setPosition(markerPosition);
        }

        // No inline parser, delimiter or other special handling.
        if (!specialCharacters.get(c)) {
            return Collections.singletonList(parseText());
        }

        final List<InlineContentParser> inlineParsers = this.inlineParsers.get(c);
        if (inlineParsers != null) {
            final Position position = scanner.position();
            for (InlineContentParser inlineParser : inlineParsers) {
                attemptPosition = position;
                attemptIndex = -1;
                final ParsedInline parsedInline = inlineParser.tryParse(this);
                if (parsedInline instanceof ParsedInlineImpl) {
                    final ParsedInlineImpl parsedInlineImpl = (ParsedInlineImpl) parsedInline;
                    final Node node = parsedInlineImpl.getNode();
                    scanner.setPosition(parsedInlineImpl.getPosition());
                    if (includeSourceSpans && node.getSourceSpans().isEmpty()) {
                        node.setSourceSpans(scanner.getSource(position, scanner.position()).getSourceSpans());
                    }
                    return Collections.singletonList(node);
                } else {
                    // Reset position
                    scanner.setPosition(position);
                }
            }
        }

        final DelimiterProcessor delimiterProcessor = delimiterProcessors.get(c);
        if (delimiterProcessor != null) {
            final List<? extends Node> nodes = parseDelimiters(delimiterProcessor, c);
            if (nodes != null) {
                return nodes;
            }
        }

        // If we get here, even for a special/delimiter character, we will just treat it as text.
        return Collections.singletonList(parseText());
    }

    /**
     * Attempt to parse delimiters like emphasis, strong emphasis or custom delimiters.
     */
    @Nullable
    private List<? extends Node> parseDelimiters(DelimiterProcessor delimiterProcessor, char delimiterChar) {
        final DelimiterData res = scanDelimiters(delimiterProcessor, delimiterChar);
        if (res == null) {
            return null;
        }

        final List<Text> characters = res.characters;

        // Add entry to stack for this opener
        lastDelimiter = new Delimiter(characters, delimiterChar, res.canOpen, res.canClose, lastDelimiter);
        if (lastDelimiter.previous != null) {
            lastDelimiter.previous.next = lastDelimiter;
        }

        return characters;
    }

    /**
     * Add open bracket to delimiter stack and add a text node to block's children.
     */
    private Node parseOpenBracket() {
        final Position start = scanner.position();
        scanner.next();
        final Position contentPosition = scanner.position();

        final Text node = text(scanner.getSource(start, contentPosition));

        // Add entry to stack for this opener
        addBracket(Bracket.link(node, start, contentPosition, lastBracket, lastDelimiter));

        return node;
    }

    /**
     * If next character is {@code [}, add a bracket to the stack.
     * Otherwise, return null.
     */
    @Nullable
    private List<? extends Node> parseLinkMarker() {
        final Position markerPosition = scanner.position();
        scanner.next();
        final Position bracketPosition = scanner.position();
        if (scanner.next('[')) {
            final Position contentPosition = scanner.position();
            final Text bangNode = text(scanner.getSource(markerPosition, bracketPosition));
            final Text bracketNode = text(scanner.getSource(bracketPosition, contentPosition));

            // Add entry to stack for this opener
            addBracket(Bracket.withMarker(bangNode, markerPosition, bracketNode, bracketPosition, contentPosition, lastBracket, lastDelimiter));
            return Collections.unmodifiableList(Arrays.asList(bangNode, bracketNode));
        } else {
            return null;
        }
    }

    /**
     * Try to match close bracket against an opening in the delimiter stack. Return either a link or image, or a
     * plain [ character. If there is a matching delimiter, remove it from the delimiter stack.
     */
    private Node parseCloseBracket() {
        final Position beforeClose = scanner.position();
        scanner.next();
        final Position afterClose = scanner.position();

        // Get previous `[` or `![`
        final Bracket opener = lastBracket;
        if (opener == null) {
            // No matching opener, just return a literal.
            return text(scanner.getSource(beforeClose, afterClose));
        }

        if (!opener.allowed) {
            // Matching opener, but it's not allowed, just return a literal.
            removeLastBracket();
            return text(scanner.getSource(beforeClose, afterClose));
        }

        final Node linkOrImage = parseLinkOrImage(opener, beforeClose);
        if (linkOrImage != null) {
            return linkOrImage;
        }
        scanner.setPosition(afterClose);

        // Nothing parsed, just parse the bracket as text and continue
        removeLastBracket();
        return text(scanner.getSource(beforeClose, afterClose));
    }

    @Nullable
    private Node parseLinkOrImage(Bracket opener, Position beforeClose) {
        final LinkInfo linkInfo = parseLinkInfo(opener, beforeClose);
        if (linkInfo == null) {
            return null;
        }
        final Position processorStartPosition = scanner.position();

        for (LinkProcessor linkProcessor : linkProcessors) {
            final LinkResult linkResult = linkProcessor.process(linkInfo, scanner, context);
            if (!(linkResult instanceof LinkResultImpl)) {
                // Reset position in case the processor used the scanner, and it didn't work out.
                scanner.setPosition(processorStartPosition);
                continue;
            }

            final LinkResultImpl result = (LinkResultImpl) linkResult;
            final Node node = result.getNode();
            final Position position = result.getPosition();
            final boolean includeMarker = result.isIncludeMarker();

            switch (result.getType()) {
                case WRAP:
                    scanner.setPosition(position);
                    return wrapBracket(opener, node, includeMarker);
                case REPLACE:
                    scanner.setPosition(position);
                    return replaceBracket(opener, node, includeMarker);
            }
        }

        return null;
    }

    @Nullable
    private LinkInfo parseLinkInfo(Bracket opener, Position beforeClose) {
        // Check to see if we have a link (or image, with a ! in front). The different types:
        // - Inline:       `[foo](/uri)` or with optional title `[foo](/uri "title")`
        // - Reference links
        //   - Full:      `[foo][bar]` (foo is the text and bar is the label that needs to match a reference)
        //   - Collapsed: `[foo][]`    (foo is both the text and label)
        //   - Shortcut:  `[foo]`      (foo is both the text and label)

        // Starting position is after the closing `]`
        final Position afterClose = scanner.position();

        // Maybe an inline link/image
        final DestinationTitle destinationTitle = parseInlineDestinationTitle(scanner);
        if (destinationTitle != null) {
            return new LinkInfoImpl(opener.markerNode, opener.bracketNode, opener.contentPosition, beforeClose, null, destinationTitle.destination, destinationTitle.title, afterClose);
        }
        // Not an inline link/image, rewind back to after `]`.
        scanner.setPosition(afterClose);

        // Maybe a reference link/image like `[foo][bar]`, `[foo][]` or `[foo]`.
        // Note that even `[foo](` could be a valid link if foo is a reference, which is why we try this even if the `(`
        // failed to be parsed as an inline link/image before.

        // See if there's a link label like `[bar]` or `[]`
        final String label = parseLinkLabel(scanner);
        if (label == null) {
            // No label, rewind back
            scanner.setPosition(afterClose);
        }
        final boolean textIsReference = label == null || label.isEmpty();
        if (opener.bracketAfter && textIsReference && opener.markerNode == null) {
            // In case of shortcut or collapsed links, the text is used as the reference. But the reference is not allowed to
            // contain an unescaped bracket, so if that's the case we don't need to continue. This is an optimization.
            return null;
        }

        return new LinkInfoImpl(opener.markerNode, opener.bracketNode, opener.contentPosition, beforeClose, label, null, null, afterClose);
    }

    @Nullable
    private Node wrapBracket(Bracket opener, Node wrapperNode, boolean includeMarker) {
        // Wrapping this content would nest it one level deeper. Images can contain images, so
        // without a limit input like "![".repeat(n) + "x" + "](u)".repeat(n) nests arbitrarily
        // deep, same as for delimiters. Bail out before changing anything; the caller then treats
        // the brackets as plain text.
        if (limitInlineNesting && opener.contentNestingDepth >= maxInlineNesting) {
            return null;
        }

        // Add all nodes between the opening bracket and now (closing bracket) as child nodes of the link
        Node n = opener.bracketNode.getNext();
        while (n != null) {
            final Node next = n.getNext();
            wrapperNode.appendChild(n);
            n = next;
        }

        if (includeSourceSpans) {
            final Position startPosition = includeMarker && opener.markerPosition != null
                    ? opener.markerPosition
                    : opener.bracketPosition;
            wrapperNode.setSourceSpans(scanner.getSource(startPosition, scanner.position()).getSourceSpans());
        }

        // Process delimiters such as emphasis inside link/image
        processDelimiters(opener.previousDelimiter);
        mergeChildTextNodes(wrapperNode);
        // We don't need the corresponding text node anymore, we turned it into a link/image node
        if (includeMarker && opener.markerNode != null) {
            opener.markerNode.unlink();
        }
        opener.bracketNode.unlink();
        removeLastBracket();

        // Record the depth after removing the bracket, so that it counts towards the content of the
        // enclosing bracket (if any) instead of this one.
        recordNestingDepth(wrapperNode, opener.contentNestingDepth + 1);

        // Links within links are not allowed. We found this link, so there can be no other links around it.
        if (opener.markerNode == null) {
            disallowPreviousLinks();
        }

        return wrapperNode;
    }

    private Node replaceBracket(Bracket opener, Node node, boolean includeMarker) {
        // Remove delimiters (but keep text nodes)
        while (lastDelimiter != null && lastDelimiter != opener.previousDelimiter) {
            removeDelimiterKeepNode(lastDelimiter);
        }

        if (includeSourceSpans) {
            final Position startPosition = includeMarker && opener.markerPosition != null
                    ? opener.markerPosition
                    : opener.bracketPosition;
            node.setSourceSpans(scanner.getSource(startPosition, scanner.position()).getSourceSpans());
        }

        removeLastBracket();

        // Remove nodes that we added since the opener, because we're replacing them
        Node n = includeMarker && opener.markerNode != null ? opener.markerNode : opener.bracketNode;
        while (n != null) {
            final Node next = n.getNext();
            n.unlink();
            n = next;
        }

        // Record the depth after removing the bracket, so that it counts towards the content of the
        // enclosing bracket (if any) instead of this one.
        recordNestingDepth(node, nestingDepthOfSiblings(node.getFirstChild(), null) + 1);

        // Links within links are not allowed. We found this link, so there can be no other links around it.
        if (opener.markerNode == null || !includeMarker) {
            disallowPreviousLinks();
        }

        return node;
    }

    private void addBracket(Bracket bracket) {
        if (lastBracket != null) {
            lastBracket.bracketAfter = true;
        }
        lastBracket = bracket;
    }

    private void removeLastBracket() {
        final Bracket bracket = lastBracket;
        lastBracket = bracket.previous;
        // Whatever was nested inside this bracket is now content of the enclosing bracket
        if (lastBracket != null && bracket.contentNestingDepth > lastBracket.contentNestingDepth) {
            lastBracket.contentNestingDepth = bracket.contentNestingDepth;
        }
    }

    private void disallowPreviousLinks() {
        Bracket bracket = lastBracket;
        while (bracket != null) {
            if (bracket.markerNode == null) {
                // Disallow link opener. It will still get matched, but will not result in a link.
                bracket.allowed = false;
            }
            bracket = bracket.previous;
        }
    }

    /**
     * Try to parse the destination and an optional title for an inline link/image.
     */
    @Nullable
    private static DestinationTitle parseInlineDestinationTitle(Scanner scanner) {
        if (!scanner.next('(')) {
            return null;
        }

        scanner.whitespace();
        final String dest = parseLinkDestination(scanner);
        if (dest == null) {
            return null;
        }

        String title = null;
        final int whitespace = scanner.whitespace();
        // title needs a whitespace before
        if (whitespace >= 1) {
            title = parseLinkTitle(scanner);
            scanner.whitespace();
        }
        if (!scanner.next(')')) {
            // Don't have a closing `)`, so it's not a destination and title.
            // Note that something like `[foo](` could still be valid later, `(` will just be text.
            return null;
        }
        return new DestinationTitle(dest, title);
    }

    /**
     * Attempt to parse link destination, returning the string or null if no match.
     */
    @Nullable
    private static String parseLinkDestination(Scanner scanner) {
        final char delimiter = scanner.peek();
        final Position start = scanner.position();
        if (!LinkScanner.scanLinkDestination(scanner)) {
            return null;
        }

        final String dest;
        if (delimiter == '<') {
            // chop off surrounding <..>:
            final String rawDestination = scanner.getSource(start, scanner.position()).getContent();
            dest = rawDestination.substring(1, rawDestination.length() - 1);
        } else {
            dest = scanner.getSource(start, scanner.position()).getContent();
        }

        return Escaping.unescapeString(dest);
    }

    /**
     * Attempt to parse link title (sans quotes), returning the string or null if no match.
     */
    @Nullable
    private static String parseLinkTitle(Scanner scanner) {
        final Position start = scanner.position();
        if (!LinkScanner.scanLinkTitle(scanner)) {
            return null;
        }

        // chop off ', " or parens
        final String rawTitle = scanner.getSource(start, scanner.position()).getContent();
        final String title = rawTitle.substring(1, rawTitle.length() - 1);
        return Escaping.unescapeString(title);
    }

    /**
     * Attempt to parse a link label, returning the label between the brackets or null.
     */
    @Nullable
    private static String parseLinkLabel(Scanner scanner) {
        if (!scanner.next('[')) {
            return null;
        }

        final Position start = scanner.position();
        if (!LinkScanner.scanLinkLabelContent(scanner)) {
            return null;
        }
        final Position end = scanner.position();

        if (!scanner.next(']')) {
            return null;
        }

        final String content = scanner.getSource(start, end).getContent();
        // spec: A link label can have at most 999 characters inside the square brackets.
        if (content.length() > 999) {
            return null;
        }

        return content;
    }

    private Node parseLineBreak() {
        scanner.next();

        final boolean hard = trailingSpaces >= 2;
        trailingSpaces = 0;
        if (hard) {
            return new HardLineBreak();
        } else {
            return new SoftLineBreak();
        }
    }

    /**
     * Parse the next character as plain text, and possibly more if the following characters are non-special.
     */
    private Node parseText() {
        final Position start = scanner.position();
        scanner.next();
        char c;
        while (true) {
            c = scanner.peek();
            if (c == Scanner.END || specialCharacters.get(c)) {
                break;
            }
            scanner.next();
        }

        final SourceLines source = scanner.getSource(start, scanner.position());
        String content = source.getContent();

        if (c == '\n') {
            // We parsed until the end of the line. Trim any trailing spaces and remember them (for hard line breaks).
            final int end = Characters.skipBackwards(' ', content, content.length() - 1, 0) + 1;
            trailingSpaces = content.length() - end;
            content = content.substring(0, end);
        } else if (c == Scanner.END) {
            // For the last line, both tabs and spaces are trimmed for some reason (checked with commonmark.js).
            final int end = Characters.skipSpaceTabBackwards(content, content.length() - 1, 0) + 1;
            content = content.substring(0, end);
        }

        final Text text = new Text(content);
        text.setSourceSpans(source.getSourceSpans());
        return text;
    }

    /**
     * Scan a sequence of characters with code delimiterChar, and return information about the number of delimiters
     * and whether they are positioned such that they can open and/or close emphasis or strong emphasis.
     *
     * @return information about delimiter run, or {@code null}
     */
    @Nullable
    private DelimiterData scanDelimiters(DelimiterProcessor delimiterProcessor, char delimiterChar) {
        final int before = scanner.peekPreviousCodePoint();
        final Position start = scanner.position();

        // Quick check to see if we have enough delimiters.
        final int delimiterCount = scanner.matchMultiple(delimiterChar);
        if (delimiterCount < delimiterProcessor.getMinLength()) {
            scanner.setPosition(start);
            return null;
        }

        // We do have enough, extract a text node for each delimiter character.
        final List<Text> delimiters = new ArrayList<>();
        scanner.setPosition(start);
        Position positionBefore = start;
        while (scanner.next(delimiterChar)) {
            delimiters.add(text(scanner.getSource(positionBefore, scanner.position())));
            positionBefore = scanner.position();
        }

        final int after = scanner.peekCodePoint();

        // We could be more lazy here, in most cases we don't need to do every match case.
        final boolean beforeIsPunctuation = before == Scanner.END || Characters.isPunctuationCodePoint(before);
        final boolean beforeIsWhitespace = before == Scanner.END || Characters.isWhitespaceCodePoint(before);
        final boolean afterIsPunctuation = after == Scanner.END || Characters.isPunctuationCodePoint(after);
        final boolean afterIsWhitespace = after == Scanner.END || Characters.isWhitespaceCodePoint(after);

        final boolean leftFlanking = !afterIsWhitespace &&
                (!afterIsPunctuation || beforeIsWhitespace || beforeIsPunctuation);
        final boolean rightFlanking = !beforeIsWhitespace &&
                (!beforeIsPunctuation || afterIsWhitespace || afterIsPunctuation);
        final boolean canOpen;
        final boolean canClose;
        if (delimiterChar == '_') {
            canOpen = leftFlanking && (!rightFlanking || beforeIsPunctuation);
            canClose = rightFlanking && (!leftFlanking || afterIsPunctuation);
        } else {
            canOpen = leftFlanking && delimiterChar == delimiterProcessor.getOpeningCharacter();
            canClose = rightFlanking && delimiterChar == delimiterProcessor.getClosingCharacter();
        }

        return new DelimiterData(delimiters, canOpen, canClose);
    }

    private void processDelimiters(Delimiter stackBottom) {
        // Keep track of the bottom of each kind of opener to have a lower bound on search
        final Map<DelimiterSearchKey, Delimiter> openerBottoms = new HashMap<>();

        // Some delimiter processors only consume part of a run per call (e.g. 2 characters for
        // StrongEmphasis), so a run can be matched over and over, each time nesting the node just
        // created one level deeper inside a new one. To limit that, a match is only allowed if the
        // node it creates would be nested at most maxInlineNesting levels deep, which is one more
        // than the deepest of the nodes it wraps (see nestingDepths). Delimiters that can't be
        // matched are left as plain text by the cleanup at the end of this method.

        // find first closer above stackBottom:
        Delimiter closer = lastDelimiter;
        while (closer != null && closer.previous != stackBottom) {
            closer = closer.previous;
        }
        // move forward, looking for closers, and handling each
        while (closer != null) {
            final DelimiterProcessor delimiterProcessor = delimiterProcessors.get(closer.delimiterChar);
            if (!closer.canClose() || delimiterProcessor == null) {
                closer = closer.next;
                continue;
            }

            final DelimiterSearchKey searchKey = new DelimiterSearchKey(
                    closer.delimiterChar,
                    // Also distinguish by length of run and whether closer can open.
                    closer.originalLength() % 3 + (closer.canOpen() ? 3 : 0));
            final Delimiter openerBottom = openerBottoms.get(searchKey);

            final char openingDelimiterChar = delimiterProcessor.getOpeningCharacter();

            // Found delimiter closer. Now look back for first matching opener.
            int usedDelims = 0;
            boolean openerFound = false;
            int matchDepth = 0;
            Node createdNode = null;
            Delimiter opener = closer.previous;
            // The depth of the content is monotonically non-decreasing as opener moves further
            // back (the range it would wrap only grows), so extend a running maximum, scanning
            // each newly-exposed segment once.
            Text scanBoundary = closer.getCloser();
            int contentDepth = 0;
            while (opener != null && opener != stackBottom && opener != openerBottom) {
                if (limitInlineNesting) {
                    contentDepth = Math.max(contentDepth, nestingDepthOfSiblings(opener.getOpener().getNext(), scanBoundary));
                    scanBoundary = opener.getOpener();
                    if (contentDepth >= maxInlineNesting) {
                        // Because the depth only grows as we move further back, no opener can match anymore.
                        break;
                    }
                }

                if (opener.canOpen() && opener.delimiterChar == openingDelimiterChar) {
                    usedDelims = delimiterProcessor.process(opener, closer);
                    if (usedDelims > 0) {
                        openerFound = true;
                        matchDepth = contentDepth + 1;
                        // The node process() just created is conventionally inserted right after
                        // the opener's innermost remaining character; grab it now, before the
                        // character removal below unlinks that very character.
                        createdNode = opener.getOpener().getNext();
                        break;
                    }
                }
                opener = opener.previous;
            }

            if (!openerFound) {
                // Set lower bound for future searches for openers.
                openerBottoms.put(searchKey, closer.previous);
                if (!closer.canOpen()) {
                    // We can remove a closer that can't be an opener,
                    // once we've seen there's no matching opener:
                    removeDelimiterKeepNode(closer);
                }
                closer = closer.next;
                continue;
            }

            // Remove number of used delimiters nodes.
            for (int i = 0; i < usedDelims; i++) {
                final Text delimiter = opener.characters.remove(opener.characters.size() - 1);
                delimiter.unlink();
            }
            for (int i = 0; i < usedDelims; i++) {
                final Text delimiter = closer.characters.remove(0);
                delimiter.unlink();
            }

            removeDelimitersBetween(opener, closer);

            if (createdNode != null) {
                recordNestingDepth(createdNode, matchDepth);
            }

            // No delimiter characters left to process, so we can remove delimiter and the now empty node.
            if (opener.length() == 0) {
                removeDelimiterAndNodes(opener);
            }

            if (closer.length() == 0) {
                final Delimiter next = closer.next;
                removeDelimiterAndNodes(closer);
                closer = next;
            }
        }

        // remove all delimiters
        while (lastDelimiter != null && lastDelimiter != stackBottom) {
            removeDelimiterKeepNode(lastDelimiter);
        }
    }

    /**
     * Remember how deeply nested a node we just created is, so that anything wrapping it later sees
     * the depth it contributes.
     */
    private void recordNestingDepth(Node node, int depth) {
        if (!limitInlineNesting) {
            return;
        }
        nestingDepths.put(node, depth);
        if (lastBracket != null && depth > lastBracket.contentNestingDepth) {
            lastBracket.contentNestingDepth = depth;
        }
    }

    // The deepest recorded nesting depth among the siblings starting at first, up to (excluding)
    // end (or to the last sibling if end is null). Only these direct siblings are inspected, not
    // their descendants -- each recorded depth already accounts for its own subtree.
    private int nestingDepthOfSiblings(Node first, Node end) {
        int depth = 0;
        for (Node node = first; node != null && node != end; node = node.getNext()) {
            final Integer nodeDepth = nestingDepths.get(node);
            if (nodeDepth != null && nodeDepth > depth) {
                depth = nodeDepth;
            }
        }
        return depth;
    }

    private void removeDelimitersBetween(Delimiter opener, Delimiter closer) {
        Delimiter delimiter = closer.previous;
        while (delimiter != null && delimiter != opener) {
            final Delimiter previousDelimiter = delimiter.previous;
            removeDelimiterKeepNode(delimiter);
            delimiter = previousDelimiter;
        }
    }

    /**
     * Remove the delimiter and the corresponding text node. For used delimiters, e.g. `*` in `*foo*`.
     */
    private void removeDelimiterAndNodes(Delimiter delim) {
        removeDelimiter(delim);
    }

    /**
     * Remove the delimiter but keep the corresponding node as text. For unused delimiters such as `_` in `foo_bar`.
     */
    private void removeDelimiterKeepNode(Delimiter delim) {
        removeDelimiter(delim);
    }

    private void removeDelimiter(Delimiter delim) {
        if (delim.previous != null) {
            delim.previous.next = delim.next;
        }
        if (delim.next == null) {
            // top of stack
            lastDelimiter = delim.previous;
        } else {
            delim.next.previous = delim.previous;
        }
    }

    private void mergeChildTextNodes(Node node) {
        // No children, no need for merging
        if (node.getFirstChild() == null) {
            return;
        }

        // Merge adjacent text nodes among the children of `node` and, iteratively, of all its
        // descendants. An explicit stack is used rather than recursion so that deeply nested
        // inline content cannot overflow the call stack.
        final Deque<Node> parents = new ArrayDeque<>();
        parents.addLast(node);
        while (!parents.isEmpty()) {
            mergeTextNodesInclusive(parents.removeLast(), parents);
        }
    }

    private void mergeTextNodesInclusive(Node parent, Deque<Node> parents) {
        Text first = null;
        Text last = null;
        int length = 0;

        Node node = parent.getFirstChild();
        final Node toNode = parent.getLastChild();
        while (node != null) {
            if (node instanceof Text) {
                final Text text = (Text) node;
                if (first == null) {
                    first = text;
                }
                length += text.getLiteral().length();
                last = text;
            } else {
                mergeIfNeeded(first, last, length);
                first = null;
                last = null;
                length = 0;

                // Defer this child's own children to the outer loop instead of recursing.
                if (node.getFirstChild() != null) {
                    parents.addLast(node);
                }
            }
            if (node == toNode) {
                break;
            }
            node = node.getNext();
        }

        mergeIfNeeded(first, last, length);
    }

    private void mergeIfNeeded(Text first, Text last, int textLength) {
        if (first != null && last != null && first != last) {
            final StringBuilder sb = new StringBuilder(textLength);
            sb.append(first.getLiteral());
            SourceSpans sourceSpans = null;
            if (includeSourceSpans) {
                sourceSpans = new SourceSpans();
                sourceSpans.addAll(first.getSourceSpans());
            }
            Node node = first.getNext();
            final Node stop = last.getNext();
            while (node != stop) {
                sb.append(((Text) node).getLiteral());
                if (sourceSpans != null) {
                    sourceSpans.addAll(node.getSourceSpans());
                }

                final Node unlink = node;
                node = node.getNext();
                unlink.unlink();
            }
            final String literal = sb.toString();
            first.setLiteral(literal);
            if (sourceSpans != null) {
                first.setSourceSpans(sourceSpans.getSourceSpans());
            }
        }
    }

    // MarkwonInlineParserContext, for inline processors

    @NonNull
    @Override
    public Node block() {
        return block;
    }

    @NonNull
    @Override
    public String input() {
        if (input == null) {
            input = lines.getContent();
        }
        return input;
    }

    @Override
    public int index() {
        final Position position = scanner.position();
        final int compare = position.compareTo(knownPosition);
        if (compare > 0) {
            knownIndex += scanner.getSource(knownPosition, position).getContent().length();
        } else if (compare < 0) {
            knownIndex -= scanner.getSource(position, knownPosition).getContent().length();
        }
        knownPosition = position;
        if (attemptIndex < 0 && position.equals(attemptPosition)) {
            attemptIndex = knownIndex;
        }
        return knownIndex;
    }

    @Override
    public void setIndex(int index) {
        final int target = Math.min(index, input().length());
        if (target < knownIndex) {
            // a scanner only moves forward
            if (attemptIndex >= 0 && attemptIndex <= target) {
                knownPosition = attemptPosition;
                knownIndex = attemptIndex;
            } else {
                knownPosition = start;
                knownIndex = 0;
            }
        }
        scanner.setPosition(knownPosition);
        for (int i = knownIndex; i < target; i++) {
            scanner.next();
        }
        knownPosition = scanner.position();
        knownIndex = target;
    }

    /**
     * Parse zero or more space characters, including at most one newline.
     */
    @Override
    public void spnl() {
        match(SPNL);
    }

    /**
     * Returns the char at the current input index, or {@code '\0'} in case there are no more characters.
     */
    @Override
    public char peek() {
        return scanner.peek();
    }

    /**
     * If RE matches at current index in the input, advance index and return the match; otherwise return null.
     */
    @Nullable
    @Override
    public String match(@NonNull Pattern re) {
        final String input = input();
        final int index = index();
        if (index >= input.length()) {
            return null;
        }
        final Matcher matcher = re.matcher(input);
        matcher.region(index, input.length());
        if (matcher.find()) {
            setIndex(matcher.end());
            return matcher.group();
        } else {
            return null;
        }
    }

    @NonNull
    @Override
    public Text text(@NonNull String text) {
        return new Text(text);
    }

    @NonNull
    @Override
    public Text text(@NonNull String text, int beginIndex, int endIndex) {
        return new Text(text.substring(beginIndex, endIndex));
    }

    @Nullable
    @Override
    public LinkReferenceDefinition getLinkReferenceDefinition(String label) {
        return referencesEnabled
                ? context.getDefinition(LinkReferenceDefinition.class, label)
                : null;
    }

    /**
     * Links and images to a destination, or to a link reference definition when references are enabled.
     */
    private class CoreLinkProcessor implements LinkProcessor {

        @Override
        public LinkResult process(LinkInfo linkInfo, Scanner scanner, InlineParserContext context) {
            if (linkInfo.destination() != null) {
                return process(linkInfo, scanner, linkInfo.destination(), linkInfo.title());
            }

            final String label = linkInfo.label();
            final String ref = label != null && !label.isEmpty() ? label : linkInfo.text(scanner);
            final LinkReferenceDefinition def = getLinkReferenceDefinition(ref);
            if (def != null) {
                return process(linkInfo, scanner, def.getDestination(), def.getTitle());
            }
            return LinkResult.none();
        }

        private LinkResult process(LinkInfo linkInfo, Scanner scanner, String destination, String title) {
            if (linkInfo.marker() != null && linkInfo.marker().getLiteral().equals("!")) {
                return LinkResult.wrapTextIn(new Image(destination, title), scanner.position()).includeMarker();
            }
            return LinkResult.wrapTextIn(new Link(destination, title), scanner.position());
        }
    }

    private static class DelimiterSearchKey {

        private final char delimiterChar;
        private final int caseNumber;

        DelimiterSearchKey(char delimiterChar, int caseNumber) {
            this.delimiterChar = delimiterChar;
            this.caseNumber = caseNumber;
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof DelimiterSearchKey)) return false;
            final DelimiterSearchKey that = (DelimiterSearchKey) o;
            return delimiterChar == that.delimiterChar && caseNumber == that.caseNumber;
        }

        @Override
        public int hashCode() {
            return Objects.hash(delimiterChar, caseNumber);
        }
    }

    private static class DelimiterData {

        final List<Text> characters;
        final boolean canClose;
        final boolean canOpen;

        DelimiterData(List<Text> characters, boolean canOpen, boolean canClose) {
            this.characters = characters;
            this.canOpen = canOpen;
            this.canClose = canClose;
        }
    }

    /**
     * A destination and optional title for a link or image.
     */
    private static class DestinationTitle {

        final String destination;
        final String title;

        DestinationTitle(String destination, String title) {
            this.destination = destination;
            this.title = title;
        }
    }

    private static class LinkInfoImpl implements LinkInfo {

        private final Text marker;
        private final Text openingBracket;
        private final Position textStart;
        private final Position textEnd;
        private String text;
        private final String label;
        private final String destination;
        private final String title;
        private final Position afterTextBracket;

        LinkInfoImpl(Text marker, Text openingBracket, Position textStart, Position textEnd,
                     String label, String destination, String title, Position afterTextBracket) {
            this.marker = marker;
            this.openingBracket = openingBracket;
            this.textStart = textStart;
            this.textEnd = textEnd;
            this.label = label;
            this.destination = destination;
            this.title = title;
            this.afterTextBracket = afterTextBracket;
        }

        @Override
        public Text marker() {
            return marker;
        }

        @Override
        public Text openingBracket() {
            return openingBracket;
        }

        @Override
        public String text(Scanner scanner) {
            // Inline links don't need the source text unless a custom processor requests it.
            // Copying it eagerly for each nested image would take quadratic time.
            if (text == null) {
                text = scanner.getSource(textStart, textEnd).getContent();
            }
            return text;
        }

        @Override
        public String label() {
            return label;
        }

        @Override
        public String destination() {
            return destination;
        }

        @Override
        public String title() {
            return title;
        }

        @Override
        public Position afterTextBracket() {
            return afterTextBracket;
        }
    }

    static class FactoryBuilderImpl implements FactoryBuilder, FactoryBuilderNoDefaults {

        private final List<InlineProcessor> inlineProcessors = new ArrayList<>(3);
        private final List<DelimiterProcessor> delimiterProcessors = new ArrayList<>(3);
        private boolean referencesEnabled;

        @NonNull
        @Override
        public FactoryBuilder addInlineProcessor(@NonNull InlineProcessor processor) {
            this.inlineProcessors.add(processor);
            return this;
        }

        @NonNull
        @Override
        public FactoryBuilder addDelimiterProcessor(@NonNull DelimiterProcessor processor) {
            this.delimiterProcessors.add(processor);
            return this;
        }

        @NonNull
        @Override
        public FactoryBuilder referencesEnabled(boolean referencesEnabled) {
            this.referencesEnabled = referencesEnabled;
            return this;
        }

        @NonNull
        @Override
        public FactoryBuilder includeDefaults() {

            // by default enabled
            this.referencesEnabled = true;

            this.inlineProcessors.addAll(Arrays.asList(
                    new AutolinkInlineProcessor(),
                    new BackslashInlineProcessor(),
                    new BackticksInlineProcessor(),
                    new BangInlineProcessor(),
                    new CloseBracketInlineProcessor(),
                    new EntityInlineProcessor(),
                    new HtmlInlineProcessor(),
                    new NewLineInlineProcessor(),
                    new OpenBracketInlineProcessor()));

            this.delimiterProcessors.addAll(Arrays.asList(
                    new AsteriskDelimiterProcessor(),
                    new UnderscoreDelimiterProcessor()));

            return this;
        }

        @NonNull
        @Override
        public FactoryBuilder excludeInlineProcessor(@NonNull Class<? extends InlineProcessor> type) {
            for (int i = 0, size = inlineProcessors.size(); i < size; i++) {
                if (type.equals(inlineProcessors.get(i).getClass())) {
                    inlineProcessors.remove(i);
                    break;
                }
            }
            return this;
        }

        @NonNull
        @Override
        public FactoryBuilder excludeDelimiterProcessor(@NonNull Class<? extends DelimiterProcessor> type) {
            for (int i = 0, size = delimiterProcessors.size(); i < size; i++) {
                if (type.equals(delimiterProcessors.get(i).getClass())) {
                    delimiterProcessors.remove(i);
                    break;
                }
            }
            return this;
        }

        @NonNull
        @Override
        public InlineParserFactory build() {
            return new InlineParserFactoryImpl(referencesEnabled, inlineProcessors, delimiterProcessors);
        }
    }

    static class InlineParserFactoryImpl implements InlineParserFactory {

        private final boolean referencesEnabled;
        private final List<InlineProcessor> inlineProcessors;
        private final List<DelimiterProcessor> delimiterProcessors;

        InlineParserFactoryImpl(
                boolean referencesEnabled,
                @NonNull List<InlineProcessor> inlineProcessors,
                @NonNull List<DelimiterProcessor> delimiterProcessors) {
            this.referencesEnabled = referencesEnabled;
            this.inlineProcessors = inlineProcessors;
            this.delimiterProcessors = delimiterProcessors;
        }

        @Override
        public InlineParser create(InlineParserContext inlineParserContext) {
            // the parser adds the custom delimiter processors of the context
            return new MarkwonInlineParser(
                    inlineParserContext,
                    referencesEnabled,
                    inlineProcessors,
                    delimiterProcessors);
        }
    }
}
