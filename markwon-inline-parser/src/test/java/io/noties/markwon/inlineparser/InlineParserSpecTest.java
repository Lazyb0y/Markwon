package io.noties.markwon.inlineparser;

import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;
import org.commonmark.testutil.Asserts;
import org.commonmark.testutil.TestResources;
import org.commonmark.testutil.example.Example;
import org.commonmark.testutil.example.ExampleReader;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import java.util.List;

// Every example of the CommonMark spec, parsed with the inline parser's defaults.
@RunWith(Parameterized.class)
public class InlineParserSpecTest {

    private static final Parser PARSER = Parser.builder()
            .inlineParserFactory(MarkwonInlineParser.factoryBuilder().build())
            .build();

    // The spec says URL-escaping is optional, but the examples assume that it's enabled.
    private static final HtmlRenderer RENDERER = HtmlRenderer.builder().percentEncodeUrls(true).build();

    @Parameterized.Parameters(name = "{0}")
    public static List<Object[]> data() {
        return ExampleReader.readExampleObjects(TestResources.getSpec(), "");
    }

    private final Example example;

    public InlineParserSpecTest(Example example) {
        this.example = example;
    }

    @Test
    public void html_rendering() {
        final String source = example.getSource();
        Asserts.assertRendering(source, example.getHtml(), RENDERER.render(PARSER.parse(source)));
    }
}
