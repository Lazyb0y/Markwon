package io.noties.markwon.editor.handler;

import androidx.annotation.NonNull;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import io.noties.markwon.AbstractMarkwonPlugin;
import io.noties.markwon.Markwon;
import io.noties.markwon.core.MarkwonTheme;
import io.noties.markwon.core.spans.CodeSpan;

import static io.noties.markwon.editor.handler.EditHandlerTesting.assertSpans;
import static io.noties.markwon.editor.handler.EditHandlerTesting.process;

@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE)
public class CodeEditHandlerTest {

    @Test
    public void single_backticks() {
        assertSpans(process(CodeEditHandler.create(), "a `b` c"), CodeSpan.class, 2, 5);
    }

    @Test
    public void double_backticks_around_one() {
        assertSpans(process(CodeEditHandler.create(), "``a ` b``"), CodeSpan.class, 0, 9);
    }

    @Test
    public void inside_strong_emphasis() {
        assertSpans(process(CodeEditHandler.create(), "**`a`**"), CodeSpan.class, 2, 5);
    }

    @Test
    public void several() {
        assertSpans(process(CodeEditHandler.create(), "`a` and `b`"), CodeSpan.class, 0, 3, 8, 11);
    }

    @Test
    public void after_underlined_heading() {
        assertSpans(process(CodeEditHandler.create(), "Two\n---\n\n`a` b"), CodeSpan.class, 9, 12);
    }

    @Test
    public void not_closed() {
        assertSpans(process(CodeEditHandler.create(), "`a"), CodeSpan.class);
    }

    @Test
    public void without_padding() {
        // no non-breaking spaces in the rendered text
        final Markwon markwon = Markwon.builder(RuntimeEnvironment.getApplication())
                .usePlugin(new AbstractMarkwonPlugin() {
                    @Override
                    public void configureTheme(@NonNull MarkwonTheme.Builder builder) {
                        builder.codeHorizontalPadding(0);
                    }
                })
                .build();
        assertSpans(process(markwon, CodeEditHandler.create(), "a `b` c"), CodeSpan.class, 2, 5);
    }
}
