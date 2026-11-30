package io.noties.markwon.inlineparser;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.commonmark.internal.inline.AsteriskDelimiterProcessor;
import org.commonmark.internal.inline.UnderscoreDelimiterProcessor;
import org.commonmark.node.Code;
import org.commonmark.node.Node;
import org.commonmark.parser.Parser;
import org.commonmark.parser.beta.InlineContentParser;
import org.commonmark.parser.beta.InlineContentParserFactory;
import org.commonmark.parser.beta.LinkProcessor;
import org.commonmark.parser.beta.LinkResult;
import org.commonmark.parser.beta.ParsedInline;
import org.commonmark.parser.beta.Position;
import org.commonmark.parser.beta.Scanner;
import org.commonmark.renderer.html.HtmlRenderer;
import org.junit.Test;

import java.util.Collections;
import java.util.Set;
import java.util.regex.Pattern;

import static org.junit.Assert.assertEquals;

// What the spec suite doesn't cover: leaving built-in syntax out, custom inline processors, and
// commonmark's own extension points used together with this parser.
public class MarkwonInlineParserTest {

    private static final HtmlRenderer RENDERER = HtmlRenderer.builder().build();

    @Test
    public void emphasis() {
        // noties/Markwon#511
        assertEquals(
                "<p>This is <em>italic</em> and this is <em>also italic</em></p>\n",
                render(MarkwonInlineParser.factoryBuilder(), "This is *italic* and this is _also italic_"));
    }

    @Test
    public void delimiter_processors_of_the_parser_builder() {
        // noties/Markwon#511 registers them with the parser builder
        final Parser parser = Parser.builder()
                .customDelimiterProcessor(new AsteriskDelimiterProcessor())
                .customDelimiterProcessor(new UnderscoreDelimiterProcessor())
                .inlineParserFactory(MarkwonInlineParser.factoryBuilderNoDefaults().build())
                .build();
        assertEquals(
                "<p>This is <em>italic</em> and this is <em>also italic</em></p>\n",
                RENDERER.render(parser.parse("This is *italic* and this is _also italic_")));
    }

    @Test
    public void no_defaults() {
        assertEquals(
                "<p>*a* `b` [c](/d) &amp;copy;</p>\n",
                render(MarkwonInlineParser.factoryBuilderNoDefaults(), "*a* `b` [c](/d) &copy;"));
    }

    @Test
    public void exclude_backticks() {
        assertEquals("<p>`code`</p>\n", renderExcluding(BackticksInlineProcessor.class, "`code`"));
    }

    @Test
    public void exclude_html() {
        assertEquals(
                "<p>a &lt;b&gt;bold&lt;/b&gt;</p>\n",
                renderExcluding(HtmlInlineProcessor.class, "a <b>bold</b>"));
    }

    @Test
    public void exclude_entities() {
        assertEquals("<p>&amp;copy;</p>\n", renderExcluding(EntityInlineProcessor.class, "&copy;"));
    }

    @Test
    public void exclude_autolinks() {
        assertEquals(
                "<p>&lt;https://example.com&gt;</p>\n",
                renderExcluding(AutolinkInlineProcessor.class, "<https://example.com>"));
    }

    @Test
    public void exclude_backslash_escapes() {
        assertEquals("<p>a_b</p>\n", render(MarkwonInlineParser.factoryBuilder(), "a\\_b"));
        assertEquals("<p>a\\_b</p>\n", renderExcluding(BackslashInlineProcessor.class, "a\\_b"));
    }

    @Test
    public void exclude_links() {
        // images stay
        assertEquals(
                "<p>[a](/b) <img src=\"/d\" alt=\"c\" /></p>\n",
                renderExcluding(OpenBracketInlineProcessor.class, "[a](/b) ![c](/d)"));
    }

    @Test
    public void exclude_images() {
        assertEquals(
                "<p>!<a href=\"/d\">c</a></p>\n",
                renderExcluding(BangInlineProcessor.class, "![c](/d)"));
    }

    @Test
    public void exclude_close_bracket() {
        assertEquals(
                "<p>[a](/b) ![c](/d)</p>\n",
                renderExcluding(CloseBracketInlineProcessor.class, "[a](/b) ![c](/d)"));
    }

    @Test
    public void exclude_line_breaks() {
        assertEquals("<p>a<br />\nb</p>\n", render(MarkwonInlineParser.factoryBuilder(), "a  \nb"));
        assertEquals("<p>a  \nb</p>\n", renderExcluding(NewLineInlineProcessor.class, "a  \nb"));
    }

    @Test
    public void exclude_delimiter_processor() {
        final MarkwonInlineParser.FactoryBuilder builder = MarkwonInlineParser.factoryBuilder()
                .excludeDelimiterProcessor(AsteriskDelimiterProcessor.class);
        assertEquals("<p>*a* <em>b</em></p>\n", render(builder, "*a* _b_"));
    }

    @Test
    public void references_disabled() {
        final String markdown = "[a] [b](/c)\n\n[a]: /url";
        assertEquals(
                "<p><a href=\"/url\">a</a> <a href=\"/c\">b</a></p>\n",
                render(MarkwonInlineParser.factoryBuilder(), markdown));
        assertEquals(
                "<p>[a] <a href=\"/c\">b</a></p>\n",
                render(MarkwonInlineParser.factoryBuilder().referencesEnabled(false), markdown));
    }

    @Test
    public void processor_with_match() {
        // matches on the second line, gives up on a lone @, and the built-in processors still
        // parse what comes after
        final MarkwonInlineParser.FactoryBuilder builder = MarkwonInlineParser.factoryBuilder()
                .addInlineProcessor(new UserProcessor());
        assertEquals(
                "<p>line one\nhi <code>user</code> and @ alone, then <code>code</code></p>\n",
                render(builder, "line one\nhi @user and @ alone, then `code`"));
    }

    @Test
    public void processor_with_input_and_index() {
        // the content spans two lines
        final MarkwonInlineParser.FactoryBuilder builder = MarkwonInlineParser.factoryBuilder()
                .addInlineProcessor(new DollarProcessor());
        assertEquals("<p>a <code>x\ny</code> b</p>\n", render(builder, "a $x\ny$ b"));
    }

    @Test
    public void processors_on_the_same_character() {
        // the first one moves the index and then gives up, the second one starts at the same place
        final MarkwonInlineParser.FactoryBuilder builder = MarkwonInlineParser.factoryBuilderNoDefaults()
                .addInlineProcessor(new GivingUpProcessor())
                .addInlineProcessor(new DollarProcessor());
        assertEquals("<p>a <code>x</code> b</p>\n", render(builder, "a $x$ b"));
    }

    @Test
    public void processor_moving_the_index_back() {
        // like a code span without its closing backtick: look ahead, then keep only the opener
        final MarkwonInlineParser.FactoryBuilder builder = MarkwonInlineParser.factoryBuilder()
                .addInlineProcessor(new LookAheadProcessor());
        assertEquals("<p>a %b\n%c <em>d</em></p>\n", render(builder, "a %b\n%c *d*"));
    }

    @Test
    public void inline_content_parser_of_the_parser_builder() {
        final Parser parser = Parser.builder()
                .customInlineContentParserFactory(new CaretParser())
                .inlineParserFactory(MarkwonInlineParser.factoryBuilder().build())
                .build();
        assertEquals("<p>a <code>sup</code> <em>b</em></p>\n", RENDERER.render(parser.parse("a ^sup *b*")));
    }

    @Test
    public void link_processor_of_the_parser_builder() {
        final LinkProcessor footnotes = (linkInfo, scanner, context) -> {
            if (linkInfo.destination() == null && linkInfo.label() == null) {
                final String text = linkInfo.text(scanner);
                if (text.startsWith("^")) {
                    return LinkResult.replaceWith(new Code(text.substring(1)), scanner.position());
                }
            }
            return LinkResult.none();
        };
        final Parser parser = Parser.builder()
                .linkProcessor(footnotes)
                .inlineParserFactory(MarkwonInlineParser.factoryBuilder().build())
                .build();
        assertEquals(
                "<p>a <code>1</code> <a href=\"/b\">b</a></p>\n",
                RENDERER.render(parser.parse("a [^1] [b](/b)")));
    }

    @NonNull
    private static String render(@NonNull MarkwonInlineParser.FactoryBuilder builder, @NonNull String markdown) {
        final Parser parser = Parser.builder()
                .inlineParserFactory(builder.build())
                .build();
        return RENDERER.render(parser.parse(markdown));
    }

    @NonNull
    private static String renderExcluding(@NonNull Class<? extends InlineProcessor> type, @NonNull String markdown) {
        return render(MarkwonInlineParser.factoryBuilder().excludeInlineProcessor(type), markdown);
    }

    private static class UserProcessor extends InlineProcessor {

        private static final Pattern RE = Pattern.compile("^@\\w+");

        @Override
        public char specialCharacter() {
            return '@';
        }

        @Nullable
        @Override
        protected Node parse() {
            final String user = match(RE);
            return user != null ? new Code(user.substring(1)) : null;
        }
    }

    // reads the input and index directly: everything up to the next $
    private static class DollarProcessor extends InlineProcessor {

        @Override
        public char specialCharacter() {
            return '$';
        }

        @Nullable
        @Override
        protected Node parse() {
            final int end = input.indexOf('$', index + 1);
            if (end == -1) {
                return null;
            }
            final Node node = new Code(input.substring(index + 1, end));
            index = end + 1;
            return node;
        }
    }

    private static class GivingUpProcessor extends InlineProcessor {

        @Override
        public char specialCharacter() {
            return '$';
        }

        @Nullable
        @Override
        protected Node parse() {
            index += 2;
            return null;
        }
    }

    private static class LookAheadProcessor extends InlineProcessor {

        @Override
        public char specialCharacter() {
            return '%';
        }

        @Nullable
        @Override
        protected Node parse() {
            final int start = index;
            index = input.length();
            index = start + 1;
            return text("%");
        }
    }

    // ^ followed by letters
    private static class CaretParser implements InlineContentParserFactory, InlineContentParser {

        @Override
        public Set<Character> getTriggerCharacters() {
            return Collections.singleton('^');
        }

        @Override
        public InlineContentParser create() {
            return this;
        }

        @Override
        public ParsedInline tryParse(org.commonmark.parser.beta.InlineParserState state) {
            final Scanner scanner = state.scanner();
            scanner.next();
            final Position start = scanner.position();
            if (scanner.match(Character::isLetter) == 0) {
                return ParsedInline.none();
            }
            final String text = scanner.getSource(start, scanner.position()).getContent();
            return ParsedInline.of(new Code(text), scanner.position());
        }
    }
}
