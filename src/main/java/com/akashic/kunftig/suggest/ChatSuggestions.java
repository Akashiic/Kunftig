package com.akashic.kunftig.suggest;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.context.ParsedArgument;
import com.mojang.brigadier.context.SuggestionContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;

/**
 * The chat's suggestions of recent Minecraft (checked against {@code CommandSuggestions}, {@code ChatScreen} and
 * {@code EditBox} of 26.4.1): which list is open, what is selected, what each key and click does, the colors of a
 * command, the grey rest of the selected suggestion, and the usage and error lines. It decides and measures; drawing
 * and Minecraft are behind {@link Host}. Client thread only.
 * <p>
 * Behavior that looks odd and is the original's: the list opens by itself for commands only (in a message, Tab opens
 * the players' names), not for a text the chat was opened with nor for one of the history, and moving the cursor does
 * not update it.
 *
 * @param <S> what the command tree is made for
 */
public final class ChatSuggestions<S> {

    /** Height of a line of the list and of the usage. */
    public static final int LINE = 12;
    /** Lines of the list. */
    public static final int LIMIT = 10;
    /** Behind the list and the usage. */
    public static final int BACKGROUND = 0xD0000000;
    public static final int SELECTED = 0xFFFFFF00;
    public static final int UNSELECTED = 0xFFAAAAAA;
    public static final int GHOST = 0xFF808080;

    private static final Pattern WHITESPACE = Pattern.compile("(\\s+)");
    private static final String SPLITTERS = "._/";
    private static final char LITERAL_COLOR = '7';
    private static final char UNPARSED_COLOR = 'c';
    private static final char USAGE_COLOR = '7';
    /** Aqua, yellow, green, light purple, gold. */
    private static final String ARGUMENT_COLORS = "bead6";

    /** The chat screen, its text field and what the client knows of the server. */
    public interface Host<S> {

        String text();

        int cursor();

        /** Sets the text and puts the cursor, with nothing selected, at {@code cursor}. */
        void setText(String text, int cursor);

        int fontWidth(String s);

        /** Where the field's text begins. */
        int fieldX();

        int fieldWidth();

        int screenHeight();

        /** The commands, or null while the server has not told them. */
        CommandDispatcher<S> commands();

        S source();

        /** The names a message can complete. */
        Collection<String> names();

        /** Completions of a message by the server, for when no name fits. */
        CompletableFuture<Suggestions> askServer(String text);

        /** The option "Command Suggestions". */
        boolean opensByItself();

        String unknownCommand();

        String incorrectArgument();

        String separatorExpected();

        String errorAt(String message, int position, String context);
    }

    private final Host<S> host;
    private String seen;
    private CommandDispatcher<S> parsedWith;
    private ParseResults<S> parse;
    private CompletableFuture<Suggestions> pending;
    private Popup popup;
    private String ghost;
    private boolean allowed;
    private boolean keep;
    private final List<String> usage = new ArrayList<>();
    private int usageX;
    private int usageWidth;

    /** For a chat that was just opened; its text does not open the list. */
    public ChatSuggestions(Host<S> host) {
        this.host = host;
        this.seen = host.text();
        update();
    }

    // ---- what happens to the chat

    /** To be called after anything that may have changed the text. */
    public void poll() {
        if (!host.text()
            .equals(seen)) {
            edited();
        } else if (parsedWith != host.commands() && popup == null) {
            // the server's commands arrived, or changed, with the chat open
            parse = null;
            update();
        }
    }

    private void edited() {
        seen = host.text();
        allowed = true;
        update();
    }

    /** After {@link #poll()}, when the text came from the history: it does not open the list. */
    public void fromHistory() {
        allowed = false;
        popup = null;
    }

    public boolean up() {
        return move(-1);
    }

    public boolean down() {
        return move(1);
    }

    private boolean move(int by) {
        if (popup == null) {
            return false;
        }
        popup.cycle(by);
        popup.tabCycles = false;
        return true;
    }

    /** Tab: takes the selected suggestion, then goes through the others; opens the list when it is closed. */
    public void tab(boolean shift) {
        if (popup == null) {
            show();
            if (popup == null) {
                askForMessage();
            }
            return;
        }
        if (popup.tabCycles) {
            popup.cycle(shift ? -1 : 1);
        }
        popup.use();
    }

    public boolean escape() {
        if (popup == null) {
            return false;
        }
        popup = null;
        ghost = null;
        return true;
    }

    /** A left click. */
    public boolean click(int x, int y) {
        if (popup == null || !popup.contains(x, y)) {
            return false;
        }
        int line = (y - popup.y) / LINE + popup.offset;
        if (line >= 0 && line < popup.list.size()) {
            popup.select(line);
            popup.use();
        }
        return true;
    }

    /** One notch of the wheel, positive up. */
    public boolean scroll(int x, int y, int notch) {
        if (popup == null || !popup.contains(x, y)) {
            return false;
        }
        popup.offset = clamp(popup.offset - notch, 0, popup.lastOffset());
        return true;
    }

    // ---- what to draw

    /** The open list, or null. */
    public Popup popup() {
        return popup;
    }

    /** The rest of the selected suggestion, drawn after the text; or null. */
    public String ghost() {
        return ghost;
    }

    /** The usage and error lines, from the bottom up, drawn when the list is closed. */
    public List<String> usage() {
        return usage;
    }

    public int usageX() {
        return usageX;
    }

    public int usageWidth() {
        return usageWidth;
    }

    /** {@code part} of the text, which begins at {@code offset}, in the colors of the parsed command. */
    public String format(String part, int offset) {
        if (parse == null || !parse.getReader()
            .getString()
            .equals(host.text())) {
            return part;
        }
        StringBuilder out = new StringBuilder();
        int done = 0;
        int color = -1;
        for (ParsedArgument<S, ?> argument : parse.getContext()
            .getLastChild()
            .getArguments()
            .values()) {
            color = (color + 1) % ARGUMENT_COLORS.length();
            int start = Math.max(
                argument.getRange()
                    .getStart() - offset,
                0);
            if (start >= part.length()) {
                break;
            }
            int end = Math.min(
                argument.getRange()
                    .getEnd() - offset,
                part.length());
            if (end > 0) {
                paint(out, LITERAL_COLOR, part.substring(done, start));
                paint(out, ARGUMENT_COLORS.charAt(color), part.substring(start, end));
                done = end;
            }
        }
        if (parse.getReader()
            .canRead()) {
            int start = Math.max(
                parse.getReader()
                    .getCursor() - offset,
                0);
            if (start < part.length()) {
                paint(out, LITERAL_COLOR, part.substring(done, start));
                paint(out, UNPARSED_COLOR, part.substring(start));
                done = part.length();
            }
        }
        paint(out, LITERAL_COLOR, part.substring(done));
        return out.toString();
    }

    private static void paint(StringBuilder out, char color, String s) {
        if (!s.isEmpty()) {
            out.append('\u00a7')
                .append(color)
                .append(s);
        }
    }

    // ---- the list, the parse and the usage

    private void show() {
        if (pending == null || !pending.isDone() || pending.isCompletedExceptionally()) {
            return;
        }
        Suggestions suggestions = pending.join();
        if (suggestions.isEmpty()) {
            return;
        }
        int width = 0;
        for (Suggestion s : suggestions.getList()) {
            width = Math.max(width, host.fontWidth(s.getText()));
        }
        int x = screenX(
            suggestions.getRange()
                .getStart(),
            width);
        popup = new Popup(x, width, sorted(suggestions));
        popup.select(0);
    }

    /**
     * Tab in a message that no name of the player list fits: plugins may complete it (1.7.10 has no list of custom
     * completions as 1.19.1+), and the player list of a server may show something other than names.
     */
    private void askForMessage() {
        String text = host.text();
        if (text.trim()
            .isEmpty() || text.startsWith("/")
            || pending == null
            || !pending.isDone()) {
            return;
        }
        String asked = text.substring(0, host.cursor());
        CompletableFuture<Suggestions> answer = host.askServer(asked);
        answer.thenAccept(s -> {
            if (popup == null && host.text()
                .equals(text) && host.cursor() == asked.length()) {
                pending = answer;
                show();
            }
        });
    }

    private int screenX(int index, int width) {
        String text = host.text();
        int x = index > text.length() ? host.fieldX()
            : host.fieldX() + host.fontWidth(text.substring(0, Math.max(index, 0)));
        return clamp(x, 0, Math.max(host.fieldX() + host.fieldWidth() - width, 0));
    }

    /** What begins with the word being typed comes first. */
    private List<Suggestion> sorted(Suggestions suggestions) {
        String before = host.text()
            .substring(0, host.cursor());
        String word = before.substring(lastWord(before))
            .toLowerCase(Locale.ROOT);
        List<Suggestion> first = new ArrayList<>();
        List<Suggestion> rest = new ArrayList<>();
        for (Suggestion s : suggestions.getList()) {
            boolean begins = s.getText()
                .startsWith(word)
                || s.getText()
                    .startsWith("minecraft:" + word);
            (begins ? first : rest).add(s);
        }
        first.addAll(rest);
        return first;
    }

    private void update() {
        String text = host.text();
        if (parse != null && !parse.getReader()
            .getString()
            .equals(text)) {
            parse = null;
        }
        if (!keep) {
            ghost = null;
            popup = null;
        }
        usage.clear();
        parsedWith = host.commands();
        int cursor = host.cursor();
        if (text.startsWith("/")) {
            if (parsedWith == null) {
                pending = null; // poll() comes back when they arrive
                return;
            }
            if (parse == null) {
                StringReader reader = new StringReader(text);
                reader.skip();
                parse = parsedWith.parse(reader, host.source());
            }
            if (cursor >= 1 && (popup == null || !keep)) {
                CompletableFuture<Suggestions> mine = parsedWith.getCompletionSuggestions(parse, cursor);
                pending = mine;
                mine.thenAccept(s -> {
                    if (pending == mine && parse != null) {
                        updateUsage(s);
                    }
                });
            }
        } else if (!text.trim()
            .isEmpty()) {
                String before = text.substring(0, cursor);
                pending = suggest(host.names(), new SuggestionsBuilder(before, lastWord(before)));
                usageWidth = 0;
                usageX = 0;
            } else {
                pending = null;
            }
    }

    private void updateUsage(Suggestions suggestions) {
        ParseResults<S> parse = this.parse;
        boolean trailing = false;
        if (host.cursor() == host.text()
            .length()) {
            if (suggestions.isEmpty() && !parse.getExceptions()
                .isEmpty()) {
                boolean literal = false;
                for (CommandSyntaxException e : parse.getExceptions()
                    .values()) {
                    if (e.getType() == CommandSyntaxException.BUILT_IN_EXCEPTIONS.literalIncorrect()) {
                        literal = true;
                    } else {
                        usage.add(message(e));
                    }
                }
                if (literal) {
                    usage.add(
                        message(
                            CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownArgument()
                                .createWithContext(parse.getReader())));
                }
            } else if (parse.getReader()
                .canRead()) {
                    trailing = true;
                }
        }
        SuggestionContext<S> at = parse.getContext()
            .findSuggestionContext(host.cursor());
        if (usage.isEmpty()) {
            for (Map.Entry<CommandNode<S>, String> e : parsedWith.getSmartUsage(at.parent, host.source())
                .entrySet()) {
                if (!(e.getKey() instanceof LiteralCommandNode)) {
                    usage.add("\u00a7" + USAGE_COLOR + e.getValue());
                }
            }
            if (usage.isEmpty() && trailing) {
                usage.add(message(parseError(parse)));
            }
        }
        usageWidth = 0;
        for (String line : usage) {
            usageWidth = Math.max(usageWidth, host.fontWidth(line));
        }
        usageX = usage.isEmpty() ? 0 : screenX(at.startPos, usageWidth);
        popup = null;
        if (allowed && host.opensByItself()) {
            show();
        }
    }

    private static CommandSyntaxException parseError(ParseResults<?> parse) {
        if (parse.getExceptions()
            .size() == 1) {
            return parse.getExceptions()
                .values()
                .iterator()
                .next();
        }
        return (parse.getContext()
            .getRange()
            .isEmpty() ? CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownCommand()
                : CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownArgument())
                    .createWithContext(parse.getReader());
    }

    private String message(CommandSyntaxException e) {
        String message;
        if (e.getType() == CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownCommand()) {
            message = host.unknownCommand();
        } else if (e.getType() == CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownArgument()) {
            message = host.incorrectArgument();
        } else if (e.getType() == CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherExpectedArgumentSeparator()) {
            message = host.separatorExpected();
        } else {
            message = e.getRawMessage()
                .getString();
        }
        String context = e.getContext();
        return context == null ? message : host.errorAt(message, e.getCursor(), context);
    }

    // ---- words

    static int lastWord(String text) {
        int at = 0;
        Matcher m = WHITESPACE.matcher(text);
        while (m.find()) {
            at = m.end();
        }
        return at;
    }

    static CompletableFuture<Suggestions> suggest(Collection<String> values, SuggestionsBuilder builder) {
        String prefix = builder.getRemaining()
            .toLowerCase(Locale.ROOT);
        for (String value : values) {
            if (matches(prefix, value.toLowerCase(Locale.ROOT))) {
                builder.suggest(value);
            }
        }
        return builder.buildFuture();
    }

    /** Whether {@code input}, or a part of it after a {@code . _ /}, begins with {@code pattern}. */
    static boolean matches(String pattern, String input) {
        for (int at = 0; !input.startsWith(pattern, at); at++) {
            while (at < input.length() && SPLITTERS.indexOf(input.charAt(at)) < 0) {
                at++;
            }
            if (at >= input.length()) {
                return false;
            }
        }
        return true;
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    /** The open list: up to {@link #LIMIT} lines right above the text field. */
    public final class Popup {

        public final int x;
        public final int y;
        public final int width;
        public final int height;
        public final List<Suggestion> list;
        private final String original;
        private int offset;
        private int current;
        private boolean tabCycles;
        private int mouseX;
        private int mouseY;

        private Popup(int x, int width, List<Suggestion> list) {
            this.x = x - 1;
            this.width = width + 1;
            this.height = Math.min(list.size(), LIMIT) * LINE;
            this.y = host.screenHeight() - 12 - 3 - height;
            this.list = list;
            this.original = host.text();
        }

        /** The first line shown. */
        public int offset() {
            return offset;
        }

        public int current() {
            return current;
        }

        private int lastOffset() {
            return Math.max(list.size() - LIMIT, 0);
        }

        boolean contains(int px, int py) {
            return px >= x && px <= x + width && py >= y && py <= y + height;
        }

        /**
         * The mouse of this frame: a line it moved onto is selected. Returns whether it is on a line (its tooltip
         * is the selected one's, then).
         */
        public boolean hover(int px, int py) {
            boolean moved = mouseX != px || mouseY != py;
            mouseX = px;
            mouseY = py;
            int lines = Math.min(list.size(), LIMIT);
            for (int i = 0; i < lines; i++) {
                if (px > x && px < x + width && py > y + LINE * i && py < y + LINE * i + LINE) {
                    if (moved) {
                        select(i + offset);
                    }
                    return true;
                }
            }
            return false;
        }

        private void cycle(int by) {
            select(current + by);
            if (current < offset) {
                offset = clamp(current, 0, lastOffset());
            } else if (current > offset + LIMIT - 1) {
                offset = clamp(current + 1 - LIMIT, 0, lastOffset());
            }
        }

        private void select(int index) {
            current = index < 0 ? index + list.size() : index >= list.size() ? index - list.size() : index;
            String text = host.text();
            String applied = list.get(current)
                .apply(original);
            ghost = applied.startsWith(text) ? applied.substring(text.length()) : null;
        }

        private void use() {
            Suggestion s = list.get(current);
            keep = true;
            host.setText(
                s.apply(original),
                s.getRange()
                    .getStart()
                    + s.getText()
                        .length());
            edited();
            select(current);
            keep = false;
            tabCycles = true;
        }
    }
}
