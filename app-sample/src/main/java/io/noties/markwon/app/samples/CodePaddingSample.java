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
  id = "20261130200000",
  title = "Inline code padding",
  description = "Wider padding on each side of inline code",
  artifacts = MarkwonArtifact.CORE,
  tags = {Tag.padding, Tag.theme}
)
public class CodePaddingSample extends MarkwonTextViewSample {
  @Override
  public void render() {
    final String md = "" +
      "Update the list of packages with `sudo apt update`, then search them " +
      "with `apt search {{package}}`. Each piece of `code` has 6 dp of padding " +
      "on both sides here, instead of a space.";

    final Markwon markwon = Markwon.builder(context)
      .usePlugin(new AbstractMarkwonPlugin() {
        @Override
        public void configureTheme(@NonNull MarkwonTheme.Builder builder) {
          builder.codeHorizontalPadding(Dip.create(context).toPx(6));
        }
      })
      .build();

    markwon.setMarkdown(textView, md);
  }
}
