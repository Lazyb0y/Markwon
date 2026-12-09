package io.noties.markwon.inlineparser;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.commonmark.internal.inline.ParsedInlineImpl;
import org.commonmark.node.Node;
import org.commonmark.node.Text;
import org.commonmark.parser.beta.InlineContentParser;
import org.commonmark.parser.beta.InlineContentParserFactory;
import org.commonmark.parser.beta.InlineParserState;
import org.commonmark.parser.beta.ParsedInline;

import java.util.Collections;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Parses inline content that starts with its {@link #specialCharacter()}. Override {@link #parse()}
 * to work with the {@link #input} as a {@code String} and an {@link #index} into it, or
 * {@link #parse(MarkwonInlineParserContext)} to work with the context's scanner.
 *
 * @see AutolinkInlineProcessor
 * @see BackslashInlineProcessor
 * @see BackticksInlineProcessor
 * @see BangInlineProcessor
 * @see CloseBracketInlineProcessor
 * @see EntityInlineProcessor
 * @see HtmlInlineProcessor
 * @see NewLineInlineProcessor
 * @see OpenBracketInlineProcessor
 * @see MarkwonInlineParser.FactoryBuilder#addInlineProcessor(InlineProcessor)
 * @see MarkwonInlineParser.FactoryBuilder#excludeInlineProcessor(Class)
 * @since 4.2.0
 */
public abstract class InlineProcessor {

    /**
     * Special character that triggers parsing attempt
     */
    public abstract char specialCharacter();

    /**
     * Parses at {@link #index}, which is at {@link #specialCharacter()}, and moves
     * {@link #index} past what it parsed. Not abstract since $SNAPSHOT;, for processors that
     * override {@link #parse(MarkwonInlineParserContext)} instead.
     *
     * @return the parsed node, or null if nothing was parsed here
     */
    @Nullable
    protected Node parse() {
        return null;
    }

    protected MarkwonInlineParserContext context;
    protected Node block;
    protected String input;
    protected int index;

    /**
     * Parses at the context's position, which is at {@link #specialCharacter()}, and moves it
     * past what it parsed. By default calls {@link #parse()}.
     *
     * @return the parsed node, or null if nothing was parsed here
     */
    @Nullable
    public Node parse(@NonNull MarkwonInlineParserContext context) {
        this.context = context;
        this.block = context.block();
        this.input = context.input();
        this.index = context.index();

        final Node result = parse();

        // synchronize index
        context.setIndex(index);

        return result;
    }

    protected void spnl() {
        context.setIndex(index);
        context.spnl();
        index = context.index();
    }

    @Nullable
    protected String match(@NonNull Pattern re) {
        // before trying to match, we must notify context about our index (which we store additionally here)
        context.setIndex(index);

        final String result = context.match(re);

        // after match we must reflect index change here
        this.index = context.index();

        return result;
    }

    @NonNull
    protected Text text(@NonNull String text) {
        return context.text(text);
    }

    @NonNull
    protected Text text(@NonNull String text, int start, int end) {
        return context.text(text, start, end);
    }

    protected char peek() {
        context.setIndex(index);
        return context.peek();
    }

    /**
     * How the inline parser runs this processor. The parser asks for a new
     * {@link InlineContentParser} for each piece of inline content it parses.
     */
    @NonNull
    InlineContentParserFactory factory() {
        return new ProcessorParser(this);
    }

    /**
     * Runs a parser at the context's position. On success the context is moved past what the
     * parser parsed.
     */
    @Nullable
    static Node parseWith(@NonNull InlineContentParser parser, @NonNull MarkwonInlineParserContext context) {
        final ParsedInline parsed = parser.tryParse(context);
        if (parsed instanceof ParsedInlineImpl) {
            final ParsedInlineImpl impl = (ParsedInlineImpl) parsed;
            context.scanner().setPosition(impl.getPosition());
            return impl.getNode();
        }
        return null;
    }

    private static class ProcessorParser implements InlineContentParserFactory, InlineContentParser {

        private final InlineProcessor processor;

        ProcessorParser(@NonNull InlineProcessor processor) {
            this.processor = processor;
        }

        @Override
        public Set<Character> getTriggerCharacters() {
            return Collections.singleton(processor.specialCharacter());
        }

        @Override
        public InlineContentParser create() {
            return this;
        }

        @Override
        public ParsedInline tryParse(InlineParserState inlineParserState) {
            final MarkwonInlineParserContext context = (MarkwonInlineParserContext) inlineParserState;
            // @since $SNAPSHOT a processor keeps what it parses in its fields, and one processor
            // is used by every parser of a factory, so it parses for one thread at a time.
            // Before, parsers on several threads got each other's input and positions
            final Node node;
            synchronized (processor) {
                node = processor.parse(context);
            }
            return node != null
                    ? ParsedInline.of(node, context.scanner().position())
                    : ParsedInline.none();
        }
    }
}
