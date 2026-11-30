package io.noties.markwon.app.samples.table;

import io.noties.markwon.Markwon;
import io.noties.markwon.app.sample.ui.MarkwonTextViewSample;
import io.noties.markwon.ext.tables.TablePlugin;
import io.noties.markwon.sample.annotations.MarkwonArtifact;
import io.noties.markwon.sample.annotations.MarkwonSampleInfo;
import io.noties.markwon.sample.annotations.Tag;

@MarkwonSampleInfo(
  id = "20261130170000",
  title = "Right-to-left table",
  description = "A table in a right-to-left language starts on the right",
  artifacts = MarkwonArtifact.EXT_TABLES,
  tags = {Tag.rendering}
)
public class TableRtlSample extends MarkwonTextViewSample {
  @Override
  public void render() {
    // Hebrew: name, quantity, note. The table reads right to left, so the first column is on the
    // right; numbers and the Latin word align to the right like the rest of their columns.
    final String md = "" +
      "| שם | כמות | הערה |\n" +
      "|---|:---:|---|\n" +
      "| תפוחים | 12 | Fuji |\n" +
      "| בננות | 7 | בשלות |\n" +
      "| ענבים | 250 | ללא חרצנים |\n";

    final Markwon markwon = Markwon.builder(context)
      .usePlugin(TablePlugin.create(context))
      .build();

    markwon.setMarkdown(textView, md);
  }
}
