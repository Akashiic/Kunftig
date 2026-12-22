package com.akashic.kunftig.names;

import java.nio.charset.StandardCharsets;
import java.util.Collections;

import com.akashic.kunftig.common.protocol.KnpMessage;
import com.akashic.kunftig.common.protocol.KnpProtocol;
import com.akashic.kunftig.common.text.Component;
import com.akashic.kunftig.common.text.ComponentJson;
import com.akashic.kunftig.common.text.LegacyParser;
import com.akashic.kunftig.common.text.LegacyText;
import com.akashic.kunftig.common.text.NameStyle;
import com.akashic.kunftig.common.text.Style;
import com.akashic.kunftig.common.text.TextColor;

/** The server's formatted strings ({@code §}, with {@code §x} for 24-bit colors) as what the clients are told. */
public final class NameText {

    private NameText() {}

    /**
     * A team's style from its whole prefix and suffix. As in 1.7.10, the name goes on in the format the prefix ends
     * with, and the suffix in the name's: said explicitly, so that a nick with its own colors changes neither.
     */
    public static KnpMessage.TeamStyle team(String team, String prefix, String suffix) {
        Style name = LegacyParser.parse(prefix, Style.EMPTY).endStyle;
        return new KnpMessage.TeamStyle(
            team,
            json(prefix, s -> LegacyParser.parse(s, Style.EMPTY).component),
            json(suffix, s -> LegacyParser.parse(s, name).component),
            NameStyle.of(
                name.enabledMask(),
                name.color() == null ? Collections.<TextColor>emptyList() : Collections.singletonList(name.color())),
            null);
    }

    /** A nick or a tab list name, or {@code null} for none. */
    public static String name(String legacy) {
        return legacy == null || LegacyText.strip(legacy)
            .trim()
            .isEmpty() ? null : json(legacy, LegacyParser::parseRelative);
    }

    private interface Parser {

        Component parse(String s);
    }

    /** (The protocol has a limit, far above what fits on a screen: what is over it is cut.) */
    private static String json(String legacy, Parser parser) {
        String s = legacy;
        while (true) {
            String json = ComponentJson.write(parser.parse(s));
            if (json.getBytes(StandardCharsets.UTF_8).length <= KnpProtocol.MAX_COMPONENT_JSON) {
                return json;
            }
            s = LegacyText.truncate(s, s.length() * 3 / 4);
        }
    }
}
