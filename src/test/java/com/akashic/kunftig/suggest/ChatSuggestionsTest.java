package com.akashic.kunftig.suggest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;

/** The behavior of 26.4.1's chat, case by case. The font is 6 pixels per character and the screen 240 high. */
class ChatSuggestionsTest implements ChatSuggestions.Host<Object> {

    private String text = "";
    private int cursor;
    private CommandDispatcher<Object> commands;
    private boolean opens = true;
    private final List<String> players = new ArrayList<>(Arrays.asList("Steve", "Alex", "the_Steward"));
    private final List<String> asked = new ArrayList<>();
    private CompletableFuture<Suggestions> answer;
    private ChatSuggestions<Object> chat;

    @BeforeEach
    void open() {
        commands = new CommandDispatcher<>();
        for (String[] c : new String[][] { { "gamemode", "commands.gamemode.usage" }, { "gamerule", "" },
            { "give", "commands.give.usage" }, { "time", "commands.time.usage" }, { "seed", "commands.seed.usage" },
            { "warp", "" }, { "tp", "commands.tp.usage" } }) {
            CommandTree.add(commands, c[0], c[1], c[1], (context, b) -> askServer(context.getInput()));
        }
        chat = new ChatSuggestions<>(this);
    }

    private void type(String s) {
        for (char c : s.toCharArray()) {
            text = text.substring(0, cursor) + c + text.substring(cursor);
            cursor++;
            chat.poll();
        }
    }

    private void reply(String... found) {
        String q = asked.get(asked.size() - 1);
        SuggestionsBuilder b = new SuggestionsBuilder(q, q.lastIndexOf(' ') + 1);
        for (String s : found) {
            b.suggest(s);
        }
        CompletableFuture<Suggestions> f = answer;
        answer = null;
        f.complete(b.build());
    }

    private List<String> list() {
        return chat.popup() == null ? null
            : chat.popup().list.stream()
                .map(Suggestion::getText)
                .collect(Collectors.toList());
    }

    @Test
    void slashOpensTheListAndTypingFiltersIt() {
        type("/");
        assertEquals(Arrays.asList("gamemode", "gamerule", "give", "seed", "time", "tp", "warp"), list());
        assertEquals("gamemode", chat.ghost());
        type("ga");
        assertEquals(Arrays.asList("gamemode", "gamerule"), list());
        assertEquals("memode", chat.ghost());
        // right above the field: 240 - 12 - 3 - 2 lines; under the word: 4 + "/" - 1
        assertEquals(240 - 15 - 24, chat.popup().y);
        assertEquals(4 + 6 - 1, chat.popup().x);
        assertEquals(8 * 6 + 1, chat.popup().width);
    }

    @Test
    void tabTakesTheSelectedThenCycles() {
        type("/ga");
        chat.tab(false);
        assertEquals("/gamemode", text);
        assertEquals(9, cursor);
        assertEquals("", chat.ghost());
        assertEquals(Arrays.asList("gamemode", "gamerule"), list());
        chat.tab(false);
        assertEquals("/gamerule", text);
        chat.poll(); // what the list writes is not an edit
        assertNotNull(chat.popup());
        chat.tab(false);
        assertEquals("/gamemode", text);
        chat.tab(true);
        assertEquals("/gamerule", text);
        chat.up(); // an arrow only selects, and the next Tab takes what it selected
        assertEquals("/gamerule", text);
        assertNull(chat.ghost());
        chat.tab(false);
        assertEquals("/gamemode", text);
    }

    @Test
    void arrowsWrapAround() {
        type("/ga");
        assertTrue(chat.up());
        assertEquals(
            1,
            chat.popup()
                .current());
        assertEquals("merule", chat.ghost());
        assertTrue(chat.down());
        assertEquals(
            0,
            chat.popup()
                .current());
        assertTrue(chat.escape());
        assertNull(chat.popup());
        assertNull(chat.ghost());
        assertFalse(chat.escape());
        assertFalse(chat.up());
    }

    @Test
    void argumentsAreAskedToTheServerAndSorted() {
        type("/give ");
        assertNull(chat.popup());
        assertEquals("/give ", asked.get(asked.size() - 1));
        reply("Steve", "alex", "Bob");
        assertEquals(Arrays.asList("alex", "Bob", "Steve"), list());
        type("s");
        reply("steve2", "Steve", "Alexs"); // what begins with the word, in its case, comes first
        assertEquals(Arrays.asList("steve2", "Alexs", "Steve"), list());
        chat.tab(false);
        assertEquals("/give steve2", text);
    }

    @Test
    void usageShowsWhenThereIsNoList() {
        type("/give ");
        reply();
        assertEquals(Arrays.asList("\u00a77<player> <item> [<amount>]"), chat.usage());
        assertEquals(4 + 6 * 6, chat.usageX());
        type("Steve ");
        reply();
        assertEquals(Arrays.asList("\u00a77<item> [<amount>]"), chat.usage());
        type("stone ");
        reply();
        assertEquals(Arrays.asList("\u00a77[<amount>] [<data>]"), chat.usage());
    }

    @Test
    void pluginCommandsAreWhatBukkitMakesOfThem() {
        type("/warp ");
        reply();
        assertEquals(Arrays.asList("\u00a77[<args>]"), chat.usage());
        type("spawn now");
        assertEquals("\u00a77/warp \u00a7bspawn now", chat.format(text, 0));
        assertEquals("/warp spawn now", asked.get(asked.size() - 1));
        reply("nowhere");
        chat.tab(false);
        assertEquals("/warp spawn nowhere", text);
    }

    @Test
    void errors() {
        type("/x");
        assertEquals(Arrays.asList("unknown at 1: /<--[HERE]"), chat.usage());
        assertEquals("\u00a77/\u00a7cx", chat.format(text, 0));
        text = "";
        cursor = 0;
        type("/seed now");
        assertEquals(Arrays.asList("incorrect at 6: /seed <--[HERE]"), chat.usage());
        assertEquals("\u00a77/seed \u00a7cnow", chat.format(text, 0));
    }

    @Test
    void colorsOfTheArguments() {
        type("/give Steve minecraft:stone 1 0 {a: 1}");
        String all = "\u00a77/give \u00a7bSteve\u00a77 \u00a7eminecraft:stone\u00a77 \u00a7a1\u00a77 \u00a7d0\u00a77 \u00a76{a: 1}";
        assertEquals(all, chat.format(text, 0));
        // scrolled, and split at the cursor as the text field does
        assertEquals("\u00a7bve\u00a77 \u00a7emi", chat.format("ve mi", 9));
        text = "hi";
        cursor = 2;
        chat.poll();
        assertEquals("hi", chat.format("hi", 0));
    }

    @Test
    void literalsOfVanillaCommands() {
        type("/time ");
        assertEquals(Arrays.asList("add", "set"), list());
        assertTrue(asked.isEmpty());
        type("set ");
        reply("0");
        assertEquals(Arrays.asList("0", "day", "night"), list());
        type("day");
        assertEquals("\u00a77/time set day", chat.format(text, 0));
    }

    @Test
    void messagesCompleteNamesOnTabOnly() {
        type("hi st");
        assertNull(chat.popup());
        chat.tab(false);
        assertEquals(Arrays.asList("Steve", "the_Steward"), list());
        assertNull(chat.ghost()); // "hi Steve" does not begin with "hi st"
        chat.tab(false);
        assertEquals("hi Steve", text);
        chat.tab(false);
        assertEquals("hi the_Steward", text);
        assertTrue(asked.isEmpty());
    }

    @Test
    void aMessageNoNameFitsIsAskedToTheServerOnTab() {
        type("oi @s");
        chat.tab(false);
        assertEquals("oi @s", asked.get(0));
        reply("@staff");
        assertEquals(Arrays.asList("@staff"), list());
    }

    @Test
    void theTextTheChatOpensWithAndTheHistoryDoNotOpenTheList() {
        text = "/";
        cursor = 1;
        chat = new ChatSuggestions<>(this);
        assertNull(chat.popup());
        chat.tab(false);
        assertNotNull(chat.popup());
        text = "/ga";
        cursor = 3;
        chat.poll();
        chat.fromHistory();
        assertNull(chat.popup());
        chat.poll();
        assertNull(chat.popup());
        type("m");
        assertNotNull(chat.popup());
    }

    @Test
    void optionOffOpensOnTab() {
        opens = false;
        type("/ga");
        assertNull(chat.popup());
        chat.tab(false);
        assertEquals("/ga", text);
        chat.tab(false);
        assertEquals("/gamemode", text);
    }

    @Test
    void aLongListScrolls() {
        type("/warp ");
        String[] many = new String[25];
        for (int i = 0; i < 25; i++) {
            many[i] = String.format("w%02d", i);
        }
        reply(many);
        ChatSuggestions<Object>.Popup p = chat.popup();
        assertEquals(120, p.height);
        for (int i = 0; i < 10; i++) {
            chat.down();
        }
        assertEquals(1, p.offset());
        assertTrue(chat.scroll(p.x + 1, p.y + 1, -1));
        assertEquals(2, p.offset());
        assertFalse(chat.scroll(p.x - 1, p.y + 1, -1));
        assertEquals(10, p.current());
        for (int i = 0; i < 11; i++) {
            chat.up();
        }
        assertEquals(24, p.current());
        assertEquals(15, p.offset());
        // the third line, by the mouse
        assertTrue(p.hover(p.x + 2, p.y + 25));
        assertEquals(17, p.current());
        chat.up();
        assertTrue(p.hover(p.x + 2, p.y + 25)); // it did not move: the keyboard's choice stays
        assertEquals(16, p.current());
        assertTrue(chat.click(p.x + 2, p.y + 25));
        assertEquals("/warp w17", text);
        assertFalse(chat.click(0, 0));
    }

    @Test
    void completesInTheMiddle() {
        type("/give Steve stone");
        cursor = 8; // "/give St|eve stone": only an edit looks at the suggestions again
        chat.poll();
        type("e");
        assertEquals("/give Ste", asked.get(asked.size() - 1));
        reply("Stella");
        assertNull(chat.ghost());
        chat.tab(false);
        assertEquals("/give Stellaeve stone", text);
        assertEquals(12, cursor);
    }

    @Test
    void aLateAnswerToAnotherTextIsDropped() {
        type("/give a");
        CompletableFuture<Suggestions> old = answer;
        answer = null;
        type("b");
        old.complete(
            new SuggestionsBuilder("/give a", 6).suggest("abc")
                .build());
        assertNull(chat.popup());
    }

    @Test
    void commandsThatArriveWithTheChatOpen() {
        CommandDispatcher<Object> later = commands;
        commands = null;
        type("/ga");
        assertNull(chat.popup());
        assertTrue(
            chat.usage()
                .isEmpty());
        assertEquals("/ga", chat.format(text, 0));
        commands = later;
        chat.poll();
        assertEquals(Arrays.asList("gamemode", "gamerule"), list());
    }

    @Test
    void ambiguousArgumentsAskOnce() {
        type("/tp ");
        assertEquals(
            1,
            asked.stream()
                .filter("/tp "::equals)
                .count());
        reply("Steve");
        assertEquals(Arrays.asList("Steve"), list());
    }

    @Test
    void partsOfAWord() {
        assertTrue(ChatSuggestions.matches("st", "the_steward"));
        assertTrue(ChatSuggestions.matches("", "x"));
        assertTrue(ChatSuggestions.matches("c", "a.b/c"));
        assertFalse(ChatSuggestions.matches("tew", "the_steward"));
        assertFalse(ChatSuggestions.matches("x", "a_"));
        assertEquals(5, ChatSuggestions.lastWord("a  b c"));
        assertEquals(2, ChatSuggestions.lastWord("a "));
    }

    // ---- the screen

    @Override
    public String text() {
        return text;
    }

    @Override
    public int cursor() {
        return cursor;
    }

    @Override
    public void setText(String text, int cursor) {
        this.text = text;
        this.cursor = cursor;
    }

    @Override
    public int fontWidth(String s) {
        return s.replaceAll("\u00a7.", "")
            .length() * 6;
    }

    @Override
    public int fieldX() {
        return 4;
    }

    @Override
    public int fieldWidth() {
        return 400;
    }

    @Override
    public int screenHeight() {
        return 240;
    }

    @Override
    public CommandDispatcher<Object> commands() {
        return commands;
    }

    @Override
    public Object source() {
        return this;
    }

    @Override
    public Collection<String> names() {
        return players;
    }

    @Override
    public CompletableFuture<Suggestions> askServer(String q) {
        if (answer != null && q.equals(asked.get(asked.size() - 1))) {
            return answer; // as SuggestClient
        }
        asked.add(q);
        answer = new CompletableFuture<>();
        return answer;
    }

    @Override
    public boolean opensByItself() {
        return opens;
    }

    @Override
    public String unknownCommand() {
        return "unknown";
    }

    @Override
    public String incorrectArgument() {
        return "incorrect";
    }

    @Override
    public String separatorExpected() {
        return "separator";
    }

    @Override
    public String errorAt(String message, int position, String context) {
        return message + " at " + position + ": " + context;
    }
}
