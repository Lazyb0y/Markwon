package io.noties.markwon.editor.handler;

import android.text.Editable;
import android.text.Spanned;

import androidx.annotation.NonNull;

import io.noties.markwon.Markwon;
import io.noties.markwon.core.MarkwonTheme;
import io.noties.markwon.core.spans.HeadingSpan;
import io.noties.markwon.editor.EditHandler;
import io.noties.markwon.editor.PersistedSpans;

/**
 * Styles headings of every level as the rendered markdown does: a {@code #} heading from its
 * first {@code #} to the end of the line, and a heading underlined with {@code =} or {@code -}
 * together with its underline.
 *
 * @since $SNAPSHOT;
 */
public class HeadingEditHandler implements EditHandler<HeadingSpan> {

    @NonNull
    public static HeadingEditHandler create() {
        return new HeadingEditHandler();
    }

    private MarkwonTheme theme;

    @Override
    public void init(@NonNull Markwon markwon) {
        theme = markwon.configuration().theme();
    }

    @Override
    public void configurePersistedSpans(@NonNull PersistedSpans.Builder builder) {
        // one type for each level, as persisted spans are told apart by their type
        builder
                .persistSpan(Heading1.class, new PersistedSpans.SpanFactory<Heading1>() {
                    @NonNull
                    @Override
                    public Heading1 create() {
                        return new Heading1(theme);
                    }
                })
                .persistSpan(Heading2.class, new PersistedSpans.SpanFactory<Heading2>() {
                    @NonNull
                    @Override
                    public Heading2 create() {
                        return new Heading2(theme);
                    }
                })
                .persistSpan(Heading3.class, new PersistedSpans.SpanFactory<Heading3>() {
                    @NonNull
                    @Override
                    public Heading3 create() {
                        return new Heading3(theme);
                    }
                })
                .persistSpan(Heading4.class, new PersistedSpans.SpanFactory<Heading4>() {
                    @NonNull
                    @Override
                    public Heading4 create() {
                        return new Heading4(theme);
                    }
                })
                .persistSpan(Heading5.class, new PersistedSpans.SpanFactory<Heading5>() {
                    @NonNull
                    @Override
                    public Heading5 create() {
                        return new Heading5(theme);
                    }
                })
                .persistSpan(Heading6.class, new PersistedSpans.SpanFactory<Heading6>() {
                    @NonNull
                    @Override
                    public Heading6 create() {
                        return new Heading6(theme);
                    }
                });
    }

    @Override
    public void handleMarkdownSpan(
            @NonNull PersistedSpans persistedSpans,
            @NonNull Editable editable,
            @NonNull String input,
            @NonNull HeadingSpan span,
            int spanStart,
            int spanTextLength) {

        final Class<? extends HeadingSpan> type = type(span.getLevel());
        if (type == null) {
            return;
        }

        final int from = Runs.skipLineBreaks(input, spanStart);

        final int start;
        final int end;

        // from the start of the line: when the heading's text is found elsewhere too, the span
        // can start after the `#`s
        final int hash = atxStart(input, Runs.lineStart(input, from));
        if (hash >= 0) {
            start = hash;
            end = Runs.lineEnd(input, hash);
        } else {
            start = from;
            end = setextEnd(input, from);
        }

        if (end > start) {
            editable.setSpan(
                    persistedSpans.get(type),
                    start,
                    end,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            );
        }
    }

    @NonNull
    @Override
    public Class<HeadingSpan> markdownSpanType() {
        return HeadingSpan.class;
    }

    // the first `#` of the line, if only markers, such as `>`, come before it there
    private static int atxStart(@NonNull String input, int lineStart) {
        final int hash = Runs.findOnLine(input, lineStart, '#');
        if (hash < 0) {
            return -1;
        }
        for (int i = lineStart; i < hash; i++) {
            if (Character.isLetter(input.charAt(i))) {
                // `C# rocks` underlined with `=` is not a `#` heading
                return -1;
            }
        }
        return hash;
    }

    // end of the underline after the heading's text, or of its first line without one
    private static int setextEnd(@NonNull String input, int spanStart) {
        final int firstLineEnd = Runs.lineEnd(input, spanStart);
        int lineStart = firstLineEnd + 1;
        while (lineStart < input.length()) {
            final int lineEnd = Runs.lineEnd(input, lineStart);
            final int content = Runs.contentStart(input, lineStart, lineEnd);
            if (content == lineEnd) {
                // a blank line ends the heading's text
                break;
            }
            final char c = input.charAt(content);
            if ((c == '=' || c == '-')
                    && Runs.isBlank(input, content + Runs.length(input, content, c), lineEnd)) {
                return lineEnd;
            }
            lineStart = lineEnd + 1;
        }
        return firstLineEnd;
    }

    private static Class<? extends HeadingSpan> type(int level) {
        switch (level) {
            case 1:
                return Heading1.class;
            case 2:
                return Heading2.class;
            case 3:
                return Heading3.class;
            case 4:
                return Heading4.class;
            case 5:
                return Heading5.class;
            case 6:
                return Heading6.class;
            default:
                return null;
        }
    }

    private static class Heading1 extends HeadingSpan {
        Heading1(@NonNull MarkwonTheme theme) {
            super(theme, 1);
        }
    }

    private static class Heading2 extends HeadingSpan {
        Heading2(@NonNull MarkwonTheme theme) {
            super(theme, 2);
        }
    }

    private static class Heading3 extends HeadingSpan {
        Heading3(@NonNull MarkwonTheme theme) {
            super(theme, 3);
        }
    }

    private static class Heading4 extends HeadingSpan {
        Heading4(@NonNull MarkwonTheme theme) {
            super(theme, 4);
        }
    }

    private static class Heading5 extends HeadingSpan {
        Heading5(@NonNull MarkwonTheme theme) {
            super(theme, 5);
        }
    }

    private static class Heading6 extends HeadingSpan {
        Heading6(@NonNull MarkwonTheme theme) {
            super(theme, 6);
        }
    }
}
