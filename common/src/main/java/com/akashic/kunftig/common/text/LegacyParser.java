package com.akashic.kunftig.common.text;

import java.util.ArrayList;
import java.util.List;

/**
 * Reads legacy {@code §}-formatted strings (including Spigot's {@code §x§r§r§g§g§b§b}) into components, with the
 * rules of 1.7.10's font renderer: a color code ends every decoration, {@code §r} ends everything. An unknown code
 * is dropped.
 */
public final class LegacyParser {

    /** The components of a string, and the style that text appended to it would have. */
    public static final class Parsed {

        public final Component component;
        public final Style endStyle;

        Parsed(Component component, Style endStyle) {
            this.component = component;
            this.endStyle = endStyle;
        }
    }

    private LegacyParser() {}

    /** Parses {@code s} as text that continues {@code start}: every run carries its whole style. */
    public static Parsed parse(String s, Style start) {
        return parse(s, start, false);
    }

    /**
     * Parses {@code s} as a component to put inside another: what comes before its first color inherits the parent's
     * style, a color ends the parent's decorations, and {@code §r} goes back to the parent's style.
     */
    public static Component parseRelative(String s) {
        return parse(s, Style.EMPTY, true).component;
    }

    private static Parsed parse(String s, Style start, boolean relative) {
        List<Component> runs = new ArrayList<Component>();
        StringBuilder text = new StringBuilder();
        Style style = start;
        int i = 0;
        while (i < s.length()) {
            int length = LegacyText.atomLength(s, i);
            if (!LegacyText.isFormattingAtom(s, i)) {
                text.append(s, i, i + length);
                i += length;
                continue;
            }
            Style next = length == 1 ? style : apply(s, i, length, style, relative);
            if (!next.equals(style)) {
                if (text.length() > 0) {
                    runs.add(Component.text(text.toString(), style));
                    text.setLength(0);
                }
                style = next;
            }
            i += length;
        }
        if (text.length() > 0) {
            runs.add(Component.text(text.toString(), style));
        }
        Component component = runs.isEmpty() ? Component.EMPTY
            : runs.size() == 1 ? runs.get(0) : Component.of("", Style.EMPTY, runs);
        return new Parsed(component, style);
    }

    private static Style apply(String s, int index, int length, Style style, boolean relative) {
        if (length == LegacyText.HEX_SEQUENCE_LENGTH) {
            int rgb = 0;
            for (int digit = 0; digit < 6; digit++) {
                rgb = rgb << 4 | Character.digit(s.charAt(index + 3 + digit * 2), 16);
            }
            return colored(TextColor.rgb(rgb), relative);
        }
        char code = Character.toLowerCase(s.charAt(index + 1));
        TextColor color = TextColor.legacy(code);
        if (color != null) {
            return colored(color, relative);
        }
        if (code == 'r') {
            return Style.EMPTY;
        }
        TextDecoration decoration = TextDecoration.byLegacyCode(code);
        return decoration == null ? style : style.withDecoration(decoration, Boolean.TRUE);
    }

    private static Style colored(TextColor color, boolean relative) {
        Style style = Style.EMPTY.withColor(color);
        if (relative) {
            for (TextDecoration decoration : TextDecoration.all()) {
                style = style.withDecoration(decoration, Boolean.FALSE);
            }
        }
        return style;
    }
}
