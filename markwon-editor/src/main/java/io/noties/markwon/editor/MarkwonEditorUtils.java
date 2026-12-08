package io.noties.markwon.editor;

import android.text.Spanned;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.commonmark.text.Characters;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @since 4.2.0
 */
public abstract class MarkwonEditorUtils {

    @NonNull
    public static Map<Class<?>, List<Object>> extractSpans(@NonNull Spanned spanned, @NonNull Collection<Class<?>> types) {

        final Object[] spans = spanned.getSpans(0, spanned.length(), Object.class);
        final Map<Class<?>, List<Object>> map = new HashMap<>(3);

        Class<?> type;

        for (Object span : spans) {
            type = span.getClass();
            if (types.contains(type)) {
                List<Object> list = map.get(type);
                if (list == null) {
                    list = new ArrayList<>(3);
                    map.put(type, list);
                }
                list.add(span);
            }
        }

        return map;
    }

    public interface Match {

        @NonNull
        String delimiter();

        int start();

        int end();
    }

    /**
     * Finds the first part of {@code input}, at or after {@code startFrom}, that is enclosed
     * by {@code delimiter}.
     * <p>
     * An emphasis delimiter ({@code *}, {@code **}, {@code _} or {@code __}) is matched as
     * CommonMark matches emphasis, see {@link #findDelimited(String, int, String, String)}.
     */
    @Nullable
    public static Match findDelimited(@NonNull String input, int startFrom, @NonNull String delimiter) {
        if (isEmphasisDelimiter(delimiter)) {
            return findEmphasis(input, startFrom, delimiter, delimiter);
        }
        final int start = input.indexOf(delimiter, startFrom);
        if (start > -1) {
            final int length = delimiter.length();
            final int end = input.indexOf(delimiter, start + length);
            if (end > -1) {
                return new MatchImpl(delimiter, start, end + length);
            }
        }
        return null;
    }

    /**
     * Finds the first part of {@code input}, at or after {@code start}, that is enclosed by
     * {@code delimiter1} or {@code delimiter2}.
     * <p>
     * When both are emphasis delimiters ({@code *}, {@code **}, {@code _} or {@code __}),
     * delimiter runs are matched as CommonMark matches emphasis: a run such as {@code ***}
     * holds both {@code *} and {@code **}, a run that can neither open nor close emphasis
     * (such as {@code *} between spaces or {@code _} inside a word) is skipped, an escaped
     * delimiter is skipped, and nested emphasis with the same character is closed first.
     * The match covers the whole opening and closing runs.
     */
    @Nullable
    public static Match findDelimited(
            @NonNull String input,
            int start,
            @NonNull String delimiter1,
            @NonNull String delimiter2) {

        if (isEmphasisDelimiter(delimiter1) && isEmphasisDelimiter(delimiter2)) {
            return findEmphasis(input, start, delimiter1, delimiter2);
        }

        final int l1 = delimiter1.length();
        final int l2 = delimiter2.length();

        final char c1 = delimiter1.charAt(0);
        final char c2 = delimiter2.charAt(0);

        char c;
        char previousC = 0;

        Match match;

        for (int i = start, length = input.length(); i < length; i++) {
            c = input.charAt(i);

            // if this char is the same as previous (and we obviously have no match) -> skip
            if (c == previousC) {
                continue;
            }

            if (c == c1) {
                match = matchDelimiter(input, i, length, delimiter1, l1);
                if (match != null) {
                    return match;
                }
            } else if (c == c2) {
                match = matchDelimiter(input, i, length, delimiter2, l2);
                if (match != null) {
                    return match;
                }
            }

            previousC = c;
        }

        return null;
    }

    // This method assumes that first char is matched already
    @Nullable
    private static Match matchDelimiter(
            @NonNull String input,
            int start,
            int length,
            @NonNull String delimiter,
            int delimiterLength) {

        if (start + delimiterLength < length) {

            boolean result = true;

            for (int i = 1; i < delimiterLength; i++) {
                if (input.charAt(start + i) != delimiter.charAt(i)) {
                    result = false;
                    break;
                }
            }

            if (result) {
                // find end
                final int end = input.indexOf(delimiter, start + delimiterLength);
                // it's important to check if match has content
                if (end > -1 && (end - start) > delimiterLength) {
                    return new MatchImpl(delimiter, start, end + delimiterLength);
                }
            }
        }

        return null;
    }

    private static boolean isEmphasisDelimiter(@NonNull String delimiter) {
        return "*".equals(delimiter)
                || "**".equals(delimiter)
                || "_".equals(delimiter)
                || "__".equals(delimiter);
    }

    @Nullable
    private static Match findEmphasis(
            @NonNull String input,
            int start,
            @NonNull String delimiter1,
            @NonNull String delimiter2) {

        final int length = input.length();

        int i = start;
        while (i < length) {
            final char c = input.charAt(i);
            if (c == '\\') {
                // an escaped character is never a delimiter
                i += 2;
                continue;
            }

            final String delimiter;
            if (c == delimiter1.charAt(0)) {
                delimiter = delimiter1;
            } else if (c == delimiter2.charAt(0)) {
                delimiter = delimiter2;
            } else {
                i += 1;
                continue;
            }

            final DelimiterRun opener = DelimiterRun.at(input, i);
            if (opener.canOpen) {
                final int end = findCloser(input, opener, delimiter.length());
                if (end > -1) {
                    return new MatchImpl(delimiter, opener.start, end);
                }
            }
            i = opener.end;
        }

        return null;
    }

    /**
     * Processes the delimiter runs that follow {@code opener}, as CommonMark processes emphasis,
     * until {@code opener} has been used up.
     *
     * @return the end of the closing run that closes {@code delimiterLength} characters of
     * {@code opener}, or -1 if no run does
     */
    private static int findCloser(@NonNull String input, @NonNull DelimiterRun opener, int delimiterLength) {

        final char c = input.charAt(opener.start);

        // openers not used up yet, with the one we look for at the bottom
        final List<DelimiterRun> openers = new ArrayList<>(3);
        openers.add(opener);

        int i = opener.end;
        final int length = input.length();

        while (i < length) {
            final char ch = input.charAt(i);
            if (ch == '\\') {
                i += 2;
                continue;
            }
            if (ch != c) {
                i += 1;
                continue;
            }

            final DelimiterRun closer = DelimiterRun.at(input, i);
            i = closer.end;

            if (closer.canClose) {
                int index = openers.size() - 1;
                while (closer.remaining > 0 && index >= 0) {
                    final DelimiterRun candidate = openers.get(index);
                    if (isMultipleOfThree(candidate, closer)) {
                        index -= 1;
                        continue;
                    }
                    final int use = candidate.remaining >= 2 && closer.remaining >= 2 ? 2 : 1;
                    if (candidate == opener && use == delimiterLength) {
                        return closer.end;
                    }
                    candidate.remaining -= use;
                    closer.remaining -= use;
                    // openers between the matched one and the closer can't be closed anymore
                    while (openers.size() > index + 1) {
                        openers.remove(openers.size() - 1);
                    }
                    if (candidate.remaining == 0) {
                        if (candidate == opener) {
                            return -1;
                        }
                        openers.remove(index);
                    }
                    index = openers.size() - 1;
                }
            }

            if (closer.remaining > 0 && closer.canOpen) {
                openers.add(closer);
            }
        }

        return -1;
    }

    // CommonMark's "multiple of 3" rule: when one of the runs can both open and close, it doesn't
    //  match if the sum of their lengths is a multiple of 3, unless both lengths are
    private static boolean isMultipleOfThree(@NonNull DelimiterRun opener, @NonNull DelimiterRun closer) {
        return (opener.canClose || closer.canOpen)
                && closer.originalLength % 3 != 0
                && (opener.originalLength + closer.originalLength) % 3 == 0;
    }

    private static final class DelimiterRun {

        @NonNull
        static DelimiterRun at(@NonNull String input, int start) {

            final char c = input.charAt(start);
            final int length = input.length();

            int end = start + 1;
            while (end < length && input.charAt(end) == c) {
                end += 1;
            }

            // the start and the end of the input count as whitespace
            final int before = start > 0 ? input.codePointBefore(start) : '\n';
            final int after = end < length ? input.codePointAt(end) : '\n';

            final boolean beforeIsWhitespace = Characters.isWhitespaceCodePoint(before);
            final boolean beforeIsPunctuation = Characters.isPunctuationCodePoint(before);
            final boolean afterIsWhitespace = Characters.isWhitespaceCodePoint(after);
            final boolean afterIsPunctuation = Characters.isPunctuationCodePoint(after);

            final boolean leftFlanking = !afterIsWhitespace
                    && (!afterIsPunctuation || beforeIsWhitespace || beforeIsPunctuation);
            final boolean rightFlanking = !beforeIsWhitespace
                    && (!beforeIsPunctuation || afterIsWhitespace || afterIsPunctuation);

            final boolean canOpen;
            final boolean canClose;
            if (c == '_') {
                canOpen = leftFlanking && (!rightFlanking || beforeIsPunctuation);
                canClose = rightFlanking && (!leftFlanking || afterIsPunctuation);
            } else {
                canOpen = leftFlanking;
                canClose = rightFlanking;
            }

            return new DelimiterRun(start, end, canOpen, canClose);
        }

        final int start;
        final int end;
        final int originalLength;
        final boolean canOpen;
        final boolean canClose;

        // characters not matched yet
        int remaining;

        private DelimiterRun(int start, int end, boolean canOpen, boolean canClose) {
            this.start = start;
            this.end = end;
            this.originalLength = end - start;
            this.canOpen = canOpen;
            this.canClose = canClose;
            this.remaining = originalLength;
        }
    }

    private MarkwonEditorUtils() {
    }

    private static class MatchImpl implements Match {

        private final String delimiter;
        private final int start;
        private final int end;

        MatchImpl(@NonNull String delimiter, int start, int end) {
            this.delimiter = delimiter;
            this.start = start;
            this.end = end;
        }

        @NonNull
        @Override
        public String delimiter() {
            return delimiter;
        }

        @Override
        public int start() {
            return start;
        }

        @Override
        public int end() {
            return end;
        }

        @Override
        @NonNull
        public String toString() {
            return "MatchImpl{" +
                    "delimiter='" + delimiter + '\'' +
                    ", start=" + start +
                    ", end=" + end +
                    '}';
        }
    }
}
