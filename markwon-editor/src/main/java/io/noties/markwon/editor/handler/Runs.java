package io.noties.markwon.editor.handler;

import androidx.annotation.NonNull;

// Finds markdown delimiters and lines in the editor's input
abstract class Runs {

    // where to look for a span's markdown: the diff that gives the span's start can begin with
    // line breaks that come before the span's line, for example after an underlined heading
    static int skipLineBreaks(@NonNull String input, int index) {
        while (index < input.length() && input.charAt(index) == '\n') {
            index += 1;
        }
        return index;
    }

    // length of the run of `c` that starts at `start`
    static int length(@NonNull String input, int start, char c) {
        int end = start;
        while (end < input.length() && input.charAt(end) == c) {
            end += 1;
        }
        return end - start;
    }

    // start of the first run of `c` at `from` or after, on the same line, or -1
    static int findOnLine(@NonNull String input, int from, char c) {
        final int index = input.indexOf(c, from);
        return index >= 0 && index < lineEnd(input, from)
                ? index
                : -1;
    }

    // start of the next run of exactly `length` characters `c` at `from` or after, or -1
    static int find(@NonNull String input, int from, char c, int length) {
        int i = input.indexOf(c, from);
        while (i >= 0) {
            final int run = length(input, i, c);
            if (run == length) {
                return i;
            }
            i = input.indexOf(c, i + run);
        }
        return -1;
    }

    static int lineStart(@NonNull String input, int index) {
        return input.lastIndexOf('\n', index - 1) + 1;
    }

    // index of the new line character that ends the line, or the input length
    static int lineEnd(@NonNull String input, int index) {
        final int end = input.indexOf('\n', index);
        return end < 0
                ? input.length()
                : end;
    }

    // first index of the line after indentation and block quote markers
    static int contentStart(@NonNull String input, int lineStart, int lineEnd) {
        int i = lineStart;
        while (i < lineEnd) {
            final char c = input.charAt(i);
            if (c != ' ' && c != '\t' && c != '>') {
                break;
            }
            i += 1;
        }
        return i;
    }

    static boolean isBlank(@NonNull String input, int start, int end) {
        for (int i = start; i < end; i++) {
            if (!Character.isWhitespace(input.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    private Runs() {
    }
}
