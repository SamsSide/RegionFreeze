package net.samsside.regionfreeze.config;

import java.util.Map;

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

    /**
     * {@code &a} becomes {@code <green>}, {@code &#RRGGBB} becomes {@code <#RRGGBB>}, {@code §} counts
     * as {@code &}. Text inside an existing {@code <...>} tag is copied untouched, so a URL with
     * {@code &b=} in a click tag survives.
     */
    static String toMiniMessage(String raw) {
        StringBuilder out = new StringBuilder(raw.length() + 16);
        int i = 0;
        int n = raw.length();
        while (i < n) {
            char c = raw.charAt(i);
            if (c == '<') {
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
                    out.append("<#").append(raw, i + 2, i + 8).append('>');
                    i += 8;
                    continue;
                }
                String tag = CODES.get(Character.toLowerCase(next));
                if (tag != null) {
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
