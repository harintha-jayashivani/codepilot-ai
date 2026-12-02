package com.codepilot.analysis.staticanalysis;

import com.codepilot.common.Language;

/**
 * Replaces comments with spaces while preserving string literals, offsets and line breaks,
 * so that regex rules do not fire on commented-out code and reported line numbers stay exact.
 */
final class CommentStripper {

    private CommentStripper() {
    }

    static String strip(String source, Language language) {
        return language == Language.PYTHON ? stripHash(source) : stripCStyle(source);
    }

    private static String stripCStyle(String s) {
        StringBuilder out = new StringBuilder(s.length());
        int i = 0;
        int n = s.length();
        while (i < n) {
            char c = s.charAt(i);
            char next = i + 1 < n ? s.charAt(i + 1) : '\0';
            if (c == '"' || c == '\'' || c == '`') {
                i = copyString(s, i, c, out);
            } else if (c == '/' && next == '/') {
                while (i < n && s.charAt(i) != '\n') {
                    out.append(' ');
                    i++;
                }
            } else if (c == '/' && next == '*') {
                out.append("  ");
                i += 2;
                while (i < n && !(s.charAt(i) == '*' && i + 1 < n && s.charAt(i + 1) == '/')) {
                    out.append(s.charAt(i) == '\n' ? '\n' : ' ');
                    i++;
                }
                if (i < n) {
                    out.append("  ");
                    i += 2;
                }
            } else {
                out.append(c);
                i++;
            }
        }
        return out.toString();
    }

    private static String stripHash(String s) {
        StringBuilder out = new StringBuilder(s.length());
        int i = 0;
        int n = s.length();
        while (i < n) {
            char c = s.charAt(i);
            if (c == '"' || c == '\'') {
                i = copyString(s, i, c, out);
            } else if (c == '#') {
                while (i < n && s.charAt(i) != '\n') {
                    out.append(' ');
                    i++;
                }
            } else {
                out.append(c);
                i++;
            }
        }
        return out.toString();
    }

    /** Copies a string literal verbatim (handles escapes; single-line unless backtick/triple-quoted). */
    private static int copyString(String s, int start, char quote, StringBuilder out) {
        int n = s.length();
        boolean triple = quote != '`' && start + 2 < n && s.charAt(start + 1) == quote && s.charAt(start + 2) == quote;
        int i = start;
        if (triple) {
            out.append(quote).append(quote).append(quote);
            i += 3;
            while (i < n) {
                if (s.charAt(i) == '\\' && i + 1 < n) {
                    out.append(s, i, i + 2);
                    i += 2;
                    continue;
                }
                if (i + 2 < n && s.charAt(i) == quote && s.charAt(i + 1) == quote && s.charAt(i + 2) == quote) {
                    out.append(quote).append(quote).append(quote);
                    return i + 3;
                }
                out.append(s.charAt(i++));
            }
            return i;
        }
        out.append(quote);
        i++;
        while (i < n) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < n) {
                out.append(s, i, i + 2);
                i += 2;
                continue;
            }
            out.append(c);
            i++;
            if (c == quote) {
                return i;
            }
            if (c == '\n' && quote != '`') {
                return i;
            }
        }
        return i;
    }
}
