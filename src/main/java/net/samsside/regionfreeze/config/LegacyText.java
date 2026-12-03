package net.samsside.regionfreeze.config;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** Rewrites legacy {@code &} colour codes into MiniMessage tags so one string can mix both. */
final class LegacyText {

    private static final Map<Character, String> CODES = Map.ofEntries(
            Map.entry('0', "black"), Map.entry('1', "dark_blue"), Map.entry('2', "dark_green"),
            Map.entry('3', "dark_aqua"), Map.entry('4', "dark_red"), Map.entry('5', "dark_purple"),
            Map.entry('6', "gold"), Map.entry('7', "gray"), Map.entry('8', "dark_gray"),
            Map.entry('9', "blue"), Map.entry('a', "green"), Map.entry('b', "aqua"),
            Map.entry('c', "red"), Map.entry('d', "light_purple"), Map.entry('e', "yellow"),
            Map.entry('f', "white"), Map.entry('k', "obfuscated"), Map.entry('l', "bold"),
            Map.entry('m', "strikethrough"), Map.entry('n', "underlined"), Map.entry('o', "italic"),
            Map.entry('r', "reset"));

    private LegacyText() {
    }

    private static final Set<String> DECORATIONS =
            Set.of("obfuscated", "bold", "strikethrough", "underlined", "italic");

    /**
     * {@code &a} becomes {@code <green>}, {@code &#RRGGBB} becomes {@code <#RRGGBB>}, {@code §} counts
     * as {@code &}. A colour code also closes the legacy decorations still open ({@code &c&lX &7y}
     * leaves {@code y} plain), as legacy chat does. A {@code <} only starts a MiniMessage tag when it
     * is followed by a letter, {@code #}, {@code !}, {@code /}, {@code _} or {@code ?}; text inside a
     * tag is copied untouched, so a URL with {@code &b=} in a click tag survives.
     */
    static String toMiniMessage(String raw) {
        StringBuilder out = new StringBuilder(raw.length() + 16);
        Set<String> open = new LinkedHashSet<>();
        int i = 0;
        int n = raw.length();
        while (i < n) {
            char c = raw.charAt(i);
            if (c == '<' && i + 1 < n && startsTag(raw.charAt(i + 1))) {
                int close = raw.indexOf('>', i);
                if (close > i) {
                    out.append(raw, i, close + 1);
                    i = close + 1;
                    continue;
                }
            }
            if ((c == '&' || c == '§') && i + 1 < n) {
                char next = raw.charAt(i + 1);
                if (next == '#' && isHex(raw, i + 2, i + 8)) {
                    closeDecorations(out, open);
                    out.append("<#").append(raw, i + 2, i + 8).append('>');
                    i += 8;
                    continue;
                }
                String tag = CODES.get(Character.toLowerCase(next));
                if (tag != null) {
                    if (DECORATIONS.contains(tag)) {
                        open.add(tag);
                    } else if (tag.equals("reset")) {
                        open.clear();
                    } else {
                        closeDecorations(out, open);
                    }
                    out.append('<').append(tag).append('>');
                    i += 2;
                    continue;
                }
            }
            out.append(c);
            i++;
        }
        return out.toString();
    }

    private static boolean startsTag(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || c == '#' || c == '!' || c == '/'
                || c == '_' || c == '?';
    }

    private static void closeDecorations(StringBuilder out, Set<String> open) {
        for (String decoration : open) {
            out.append("<!").append(decoration).append('>');
        }
        open.clear();
    }

    private static boolean isHex(String s, int from, int to) {
        if (to > s.length()) {
            return false;
        }
        for (int k = from; k < to; k++) {
            if (Character.digit(s.charAt(k), 16) < 0) {
                return false;
            }
        }
        return true;
    }
}
