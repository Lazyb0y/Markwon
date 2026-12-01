package io.noties.markwon.app.samples;

import io.noties.markwon.Markwon;
import io.noties.markwon.app.sample.ui.MarkwonTextViewSample;
import io.noties.markwon.sample.annotations.MarkwonArtifact;
import io.noties.markwon.sample.annotations.MarkwonSampleInfo;
import io.noties.markwon.sample.annotations.Tag;

@MarkwonSampleInfo(
  id = "20261130220000",
  title = "Ordered list large numbers",
  description = "Numbers wider than the margin, with the text set directly on the TextView",
  artifacts = MarkwonArtifact.CORE,
  tags = {Tag.lists, Tag.rendering}
)
public class OrderedListLargeNumbersSample extends MarkwonTextViewSample {
  @Override
  public void render() {
    final String md = "" +
      "998. The text is set with `TextView#setText`, so the numbers aren't measured " +
      "first, as `Markwon#setMarkdown` does. Wide numbers are drawn smaller to fit the margin, " +
      "and the text still ends at the edge of the view.\n" +
      "999. nine hundred ninety-nine\n" +
      "1000. one thousand, and a long line of text that wraps onto the next line of the item\n" +
      "1001. one thousand and one\n\n" +
      "A list can also start at zero:\n\n" +
      "0. zero\n" +
      "1. one";

    final Markwon markwon = Markwon.create(context);

    // no Markwon#setMarkdown, so OrderedListItemSpan#measure is not called
    textView.setText(markwon.toMarkdown(md));
  }
}
