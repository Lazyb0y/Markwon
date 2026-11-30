package io.noties.markwon.app.samples.table;

import io.noties.markwon.Markwon;
import io.noties.markwon.app.sample.ui.MarkwonTextViewSample;
import io.noties.markwon.ext.tables.TablePlugin;
import io.noties.markwon.sample.annotations.MarkwonArtifact;
import io.noties.markwon.sample.annotations.MarkwonSampleInfo;
import io.noties.markwon.sample.annotations.Tag;
import io.noties.markwon.utils.Dip;

@MarkwonSampleInfo(
  id = "20261130180000",
  title = "Table with horizontal lines",
  description = "A wider line under the header, and no lines between columns",
  artifacts = MarkwonArtifact.EXT_TABLES,
  tags = {Tag.theme}
)
public class TableHorizontalLinesSample extends MarkwonTextViewSample {
  @Override
  public void render() {
    final String md = "" +
      "| Planet | Moons | Day length |\n" +
      "|---|:---:|---:|\n" +
      "| Mercury | 0 | 176 days |\n" +
      "| Earth | 1 | 24 hours |\n" +
      "| Mars | 2 | 24.6 hours |\n" +
      "| Jupiter | 95 | 9.9 hours |\n";

    final Markwon markwon = Markwon.builder(context)
      .usePlugin(TablePlugin.create(builder -> {
        final Dip dip = Dip.create(context);
        builder
          .tableCellPadding(dip.toPx(6))
          .tableBorderWidth(dip.toPx(1))
          .tableHeaderBorderWidth(dip.toPx(3))
          .tableVerticalBorders(false);
      }))
      .build();

    markwon.setMarkdown(textView, md);
  }
}
