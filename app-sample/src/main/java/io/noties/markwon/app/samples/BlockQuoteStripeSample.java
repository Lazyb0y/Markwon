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
  id = "20261130210000",
  title = "Block quote stripe",
  description = "A wider block quote stripe at the start of the quote",
  artifacts = MarkwonArtifact.CORE,
  tags = {Tag.theme}
)
public class BlockQuoteStripeSample extends MarkwonTextViewSample {
  @Override
  public void render() {
    final String md = "" +
      "> The stripe is 6 dp wide here, and drawn right at the start of the quote " +
      "instead of one stripe width from it.\n" +
      ">\n" +
      "> > Nested quotes too.";

    final Markwon markwon = Markwon.builder(context)
      .usePlugin(new AbstractMarkwonPlugin() {
        @Override
        public void configureTheme(@NonNull MarkwonTheme.Builder builder) {
          builder
            .blockQuoteWidth(Dip.create(context).toPx(6))
            .blockQuoteStripeOffset(0);
        }
      })
      .build();

    markwon.setMarkdown(textView, md);
  }
}
