package io.noties.markwon.app.samples;

import androidx.annotation.NonNull;

import io.noties.markwon.AbstractMarkwonPlugin;
import io.noties.markwon.Markwon;
import io.noties.markwon.app.sample.ui.MarkwonTextViewSample;
import io.noties.markwon.core.MarkwonTheme;
import io.noties.markwon.sample.annotations.MarkwonArtifact;
import io.noties.markwon.sample.annotations.MarkwonSampleInfo;
import io.noties.markwon.sample.annotations.Tag;
import io.noties.markwon.utils.Dip;

@MarkwonSampleInfo(
  id = "20261130190000",
  title = "Heading blank line height",
  description = "A smaller space between a heading and the text under it",
  artifacts = MarkwonArtifact.CORE,
  tags = {Tag.heading, Tag.spacing, Tag.theme}
)
public class HeadingBlankLineSample extends MarkwonTextViewSample {
  @Override
  public void render() {
    final String md = "" +
      "# Heading\n\n" +
      "The blank line under each heading is 4 dp tall here, instead of a line of text.\n\n" +
      "## Second level\n\n" +
      "Paragraphs keep their blank line.\n\n" +
      "Like this one.\n\n" +
      "### Third level\n\n" +
      "* and lists\n" +
      "* too";

    final Markwon markwon = Markwon.builder(context)
      .usePlugin(new AbstractMarkwonPlugin() {
        @Override
        public void configureTheme(@NonNull MarkwonTheme.Builder builder) {
          builder.headingBlankLineHeight(Dip.create(context).toPx(4));
        }
      })
      .build();

    markwon.setMarkdown(textView, md);
  }
}
