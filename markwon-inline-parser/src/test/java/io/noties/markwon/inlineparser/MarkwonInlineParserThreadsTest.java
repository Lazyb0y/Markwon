package io.noties.markwon.inlineparser;

import androidx.annotation.Nullable;

import org.commonmark.node.Link;
import org.commonmark.node.Node;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.Assert.assertEquals;

// One parser, with the inline processors of its factory, parses documents on several threads at
// once as it does on one. Before, the threads shared the state of a processor that parses with
// the processor's own position (as most processors written outside this module do), and got
// each other's input and positions.
public class MarkwonInlineParserThreadsTest {

    private static final int THREADS = 8;
    private static final int PARSES = 200;

    @Test
    public void parses_on_several_threads_as_on_one() throws Exception {
        final Parser parser = Parser.builder()
                .inlineParserFactory(MarkwonInlineParser.factoryBuilder()
                        .addInlineProcessor(new MentionProcessor())
                        .build())
                .build();
        final HtmlRenderer renderer = HtmlRenderer.builder().build();

        // each thread its own document, with every kind of inline processor in it
        final List<String> documents = new ArrayList<>(THREADS);
        final List<String> expected = new ArrayList<>(THREADS);
        for (int i = 0; i < THREADS; i++) {
            final StringBuilder builder = new StringBuilder();
            for (int line = 0; line < 20; line++) {
                builder.append("Thread ").append(i).append(" @user").append(i).append('x')
                        .append(line).append(", `code ").append(line)
                        .append("` &amp; &#").append(65 + i).append("; <https://").append(i)
                        .append(".example> <b>html ").append(line).append("</b> \\* ")
                        .append("[link ").append(i).append("](https://example.com/").append(line)
                        .append(") ![image](").append(i).append(".png)  \n");
            }
            documents.add(builder.toString());
            expected.add(renderer.render(parser.parse(builder.toString())));
        }

        final ExecutorService executor = Executors.newFixedThreadPool(THREADS);
        try {
            final List<Future<String>> results = new ArrayList<>(THREADS);
            for (int i = 0; i < THREADS; i++) {
                final String document = documents.get(i);
                final String html = expected.get(i);
                results.add(executor.submit(new Callable<String>() {
                    @Override
                    public String call() {
                        for (int parse = 0; parse < PARSES; parse++) {
                            final String result = renderer.render(parser.parse(document));
                            if (!html.equals(result)) {
                                return result;
                            }
                        }
                        return html;
                    }
                }));
            }
            for (int i = 0; i < THREADS; i++) {
                assertEquals(expected.get(i), results.get(i).get());
            }
        } finally {
            executor.shutdownNow();
        }
    }

    // a mention, as `@name`, made a link; it parses with the processor's own position
    private static class MentionProcessor extends InlineProcessor {

        private static final Pattern RE = Pattern.compile("^@[a-z0-9]+");

        @Override
        public char specialCharacter() {
            return '@';
        }

        @Nullable
        @Override
        protected Node parse() {
            final String mention = match(RE);
            if (mention == null) {
                return null;
            }
            final Link link = new Link("https://example.com/" + mention.substring(1), null);
            link.appendChild(text(mention));
            return link;
        }
    }
}
