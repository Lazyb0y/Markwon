package io.noties.markwon.app.samples.table;

import io.noties.markwon.Markwon;
import io.noties.markwon.app.sample.ui.MarkwonTextViewSample;
import io.noties.markwon.ext.tables.TableAwareMovementMethod;
import io.noties.markwon.ext.tables.TablePlugin;
import io.noties.markwon.movement.MovementMethodPlugin;
import io.noties.markwon.sample.annotations.MarkwonArtifact;
import io.noties.markwon.sample.annotations.MarkwonSampleInfo;
import io.noties.markwon.sample.annotations.Tag;
import io.noties.markwon.utils.Dip;

@MarkwonSampleInfo(
  id = "20261130160000",
  title = "Table columns sized to content",
  description = "Columns as wide as their text needs, instead of equal widths",
  artifacts = MarkwonArtifact.EXT_TABLES,
  tags = {Tag.theme, Tag.rendering}
)
public class TableColumnsSizedToContentSample extends MarkwonTextViewSample {
  @Override
  public void render() {
    final String md = "" +
      "| Option | Description | Default |\n" +
      "|---|---|:---:|\n" +
      "| `padding` | Space between the border of a cell and its text | 4dp |\n" +
      "| `borderWidth` | Width of the lines between cells and around the table | 1dp |\n" +
      "| `sizedToContent` | Columns fit their text instead of sharing the width equally ([#12](https://github.com/noties/Markwon/issues/12)) | off |\n";

    final Markwon markwon = Markwon.builder(context)
      .usePlugin(TablePlugin.create(builder -> {
        final Dip dip = Dip.create(context);
        builder
          .tableBorderWidth(dip.toPx(1))
          .tableCellPadding(dip.toPx(4))
          .tableColumnsSizedToContent(true);
      }))
      // links inside table cells
      .usePlugin(MovementMethodPlugin.create(TableAwareMovementMethod.create()))
      .build();

    markwon.setMarkdown(textView, md);
  }
}
