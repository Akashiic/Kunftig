package com.akashic.kunftig.suggest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.Arrays;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.mojang.brigadier.CommandDispatcher;

class CommandTreeTest {

    @Test
    void usageTexts() {
        assertEquals("<player> [<amount...>]", CommandTree.path("pay", "/pay <player> [amount]"));
        assertEquals("<player> [<amount...>]", CommandTree.path("p", "/pay <player> [<amount>]")); // an alias
        assertEquals("<the_player...>", CommandTree.path("pay", "pay <the player>"));
        assertEquals("<message...>", CommandTree.path("say", "/say <message ...>"));
        assertEquals("<x> <y> <x2> <y2...>", CommandTree.path("fill", "/fill <x> <y> <x> <y>"));
        for (String odd : new String[] { null, "", "/forge", "/forge <tps|track> or help", "/tp [a] <b>", "Does it",
            "/x a <b>", "/x <a> b", "/x <a>\n/x <b> c" }) {
            assertEquals("[<args...>]", CommandTree.path("x", odd), String.valueOf(odd));
        }
    }

    @Test
    void everyVanillaTreeBuilds() {
        assertEquals(
            47,
            VanillaUsages.all()
                .size()); // the usages that 1.7.10's commands return
        for (Map.Entry<String, String[]> e : VanillaUsages.all()
            .entrySet()) {
            CommandDispatcher<Object> d = new CommandDispatcher<>();
            CommandTree.add(d, "c", e.getKey(), e.getKey(), null);
            assertFalse(
                Arrays.asList(d.getAllUsage(d.getRoot(), this, false))
                    .isEmpty(),
                e.getKey());
        }
    }

    @Test
    void pathsOfOneCommandAreMerged() {
        CommandDispatcher<Object> d = new CommandDispatcher<>();
        CommandTree.add(d, "spawnpoint", "commands.spawnpoint.usage", "", null);
        assertEquals(
            Arrays.asList("spawnpoint", "spawnpoint <player>", "spawnpoint <player> <x> <y> <z>"),
            Arrays.asList(d.getAllUsage(d.getRoot(), this, false)));
    }
}
