package com.akashic.kunftig.suggest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class SuggestWireTest {

    @Test
    void questions() {
        assertEquals(42L, SuggestWire.readList(SuggestWire.list(42)));
        SuggestWire.Ask ask = SuggestWire.readAsk(SuggestWire.ask(7, "/dar açaí "));
        assertEquals(7, ask.id);
        assertEquals("/dar açaí ", ask.text);
        assertNull(SuggestWire.readAsk(SuggestWire.list(1)));
        assertNull(SuggestWire.readAsk(new byte[] { SuggestWire.ASK, 0 }));
        assertNull(SuggestWire.readAsk(SuggestWire.ask(1, new String(new char[2000]).replace('\0', 'a'))));
        assertNull(SuggestWire.readList(new byte[0]));
        assertNull(SuggestWire.readList(null));
    }

    @Test
    void answers() {
        byte[] data = SuggestWire
            .answer(3, 6, 7, Arrays.asList(new SuggestWire.Entry("a", null), new SuggestWire.Entry("b", "tip")));
        SuggestWire.Answer a = SuggestWire.readAnswer(data);
        assertEquals(3, a.id);
        assertEquals(6, a.start);
        assertEquals(7, a.end);
        assertEquals("a", a.entries.get(0).text);
        assertNull(a.entries.get(0).tooltip);
        assertEquals("tip", a.entries.get(1).tooltip);
        assertNull(SuggestWire.readAnswer(Arrays.copyOf(data, data.length - 1)));

        List<SuggestWire.Entry> many = new ArrayList<>();
        for (int i = 0; i < 5000; i++) {
            many.add(new SuggestWire.Entry("e" + i, null));
        }
        byte[] big = SuggestWire.answer(1, 0, 0, many);
        assertEquals(1000, SuggestWire.readAnswer(big).entries.size());
        assertTrue(big.length < 32000);
    }

    @Test
    void aLongListOfCommandsComesInParts() {
        Map<String, String> usages = new LinkedHashMap<>();
        for (int i = 0; i < 3000; i++) {
            usages.put("command" + i, i % 2 == 0 ? "" : "/command" + i + " <player> [amount]");
        }
        List<byte[]> parts = SuggestWire.commands(usages);
        assertTrue(parts.size() > 1);
        Map<String, String> read = new LinkedHashMap<>();
        for (int i = 0; i < parts.size(); i++) {
            assertTrue(parts.get(i).length < 32000);
            SuggestWire.Commands c = SuggestWire.readCommands(parts.get(i));
            assertEquals(i == 0, (c.flags & SuggestWire.FIRST) != 0);
            assertEquals(i == parts.size() - 1, (c.flags & SuggestWire.LAST) != 0);
            assertEquals(SuggestWire.hash(usages), c.hash);
            read.putAll(c.usages);
        }
        assertEquals(usages, read);
        read.put("command0", "x");
        assertNotEquals(SuggestWire.hash(usages), SuggestWire.hash(read));
        assertEquals(
            1,
            SuggestWire.commands(new LinkedHashMap<>())
                .size());
    }
}
