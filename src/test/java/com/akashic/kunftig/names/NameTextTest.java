package com.akashic.kunftig.names;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.akashic.kunftig.client.nametag.TeamStyleState;
import com.akashic.kunftig.common.protocol.KnpMessage;
import com.akashic.kunftig.common.protocol.KnpProtocol;
import com.akashic.kunftig.common.text.ColorMode;
import com.akashic.kunftig.common.text.ComponentJson;

/** From the server's strings to what the client draws. */
class NameTextTest {

    private static final String HEX = "\u00a7x\u00a71\u00a72\u00a7a\u00a7b\u00a7c\u00a7d";

    private static String drawn(String prefix, String name, String suffix) throws Exception {
        KnpMessage.TeamStyle s = NameText.team("t", prefix, suffix);
        TeamStyleState state = new TeamStyleState(
            ComponentJson.parse(s.prefixJson),
            ComponentJson.parse(s.suffixJson),
            s.nameStyle,
            s.visibility);
        return state.prefix("", ColorMode.RGB) + name + state.suffix("", ColorMode.RGB);
    }

    @Test
    void theNameTakesTheFormatThePrefixEndsWith() throws Exception {
        assertEquals(
            "\u00a75\u00a7lOBELISK SUPREMO \u00a7r\u00a79Nome\u00a7r\u00a79 [CLAN]",
            drawn("\u00a75\u00a7lOBELISK SUPREMO \u00a79", "Nome", " [CLAN]"));
    }

    @Test
    void colorsAreNotRounded() throws Exception {
        assertEquals(
            HEX + "[Fundador] \u00a7r" + HEX + "Nome\u00a7r\u00a7c *",
            drawn(HEX + "[Fundador] ", "Nome", "\u00a7c *"));
    }

    @Test
    void glyphsOfAResourcePackStay() throws Exception {
        assertTrue(drawn("\ue001\ue002 \u00a7aprefixo comprido ", "Nome", "").startsWith("\ue001\ue002 \u00a7a"));
    }

    @Test
    void aBlankNameIsNone() {
        assertNull(NameText.name(null));
        assertNull(NameText.name("\u00a7c \u00a7l"));
    }

    @Test
    void anAbsurdTextIsCutToTheProtocolsLimit() {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < 2000; i++) {
            s.append(HEX)
                .append("\u00a7l\ue001\u00a7c");
        }
        assertTrue(
            NameText.name(s.toString())
                .length() <= KnpProtocol.MAX_COMPONENT_JSON);
    }
}
