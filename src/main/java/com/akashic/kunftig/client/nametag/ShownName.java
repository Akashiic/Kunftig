package com.akashic.kunftig.client.nametag;

import java.util.Collections;

import com.akashic.kunftig.common.text.ColorMode;
import com.akashic.kunftig.common.text.Component;
import com.akashic.kunftig.common.text.LegacyParser;
import com.akashic.kunftig.common.text.LegacyRenderer;
import com.akashic.kunftig.common.text.Style;

/**
 * What the server shows in place of one player's name, as the formatted strings 1.7.10 draws. As in recent versions,
 * a nick stands where the name does, between the team's prefix and suffix and in the team's color where it has none
 * of its own, and a tab list name is the whole line. Client thread only: the last texts are kept.
 */
final class ShownName {

    private final Component nick;
    private final Component tab;

    private String prefix;
    private String suffix;
    private ColorMode mode;
    private String composed;
    private ColorMode tabMode;
    private String tabText;

    ShownName(Component nick, Component tab) {
        this.nick = nick;
        this.tab = tab;
    }

    boolean hasNick() {
        return nick != null;
    }

    /** The nick between a team's prefix and suffix (as {@code getColorPrefix} and {@code getColorSuffix} give them). */
    String nick(String teamPrefix, String teamSuffix, ColorMode colors) {
        if (composed == null || mode != colors || !teamPrefix.equals(prefix) || !teamSuffix.equals(suffix)) {
            prefix = teamPrefix;
            suffix = teamSuffix;
            mode = colors;
            composed = compose(teamPrefix, nick, teamSuffix, colors);
        }
        return composed;
    }

    static String compose(String prefix, Component nick, String suffix, ColorMode colors) {
        Style team = LegacyParser.parse(prefix, Style.EMPTY).endStyle;
        LegacyRenderer out = new LegacyRenderer(colors);
        if (!prefix.isEmpty()) {
            out.assumeUnknownStyle();
        }
        out.append(Component.of("", team, Collections.singletonList(nick)));
        if (!suffix.isEmpty()) {
            out.applyStyle(team); // the suffix goes on from the team's format, not from the nick's
        }
        return prefix + out + suffix;
    }

    /** The whole line of the tab list, or null when the server gave none. */
    String tab(ColorMode colors) {
        if (tab == null) {
            return null;
        }
        if (tabText == null || tabMode != colors) {
            tabMode = colors;
            tabText = LegacyRenderer.render(tab, colors);
        }
        return tabText;
    }
}
