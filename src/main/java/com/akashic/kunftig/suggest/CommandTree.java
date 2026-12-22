package com.akashic.kunftig.suggest;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;

/**
 * 1.7.10's commands as the Brigadier tree that a 1.13+ client gets from its server, so that parsing, colors, usages
 * and errors are Brigadier's own.
 * <p>
 * A path is words separated by spaces: {@code word} and {@code a|b} are literals, {@code <name>} is an argument of one
 * word, {@code <name...>} takes the rest of the line, and {@code [...]} around any of them says that the command can
 * end before it. Every argument asks {@code completions}.
 * <ul>
 * <li>vanilla's commands have their paths in {@link VanillaUsages};</li>
 * <li>a mod's command gets its arguments from its usage text, when that is a plain list of {@code <a>} and
 * {@code [b]} (its last argument takes the rest of the line: usages are not kept up to date);</li>
 * <li>any other command (a plugin's above all) is what Bukkit makes of it in 1.13+: {@code [<args>]}.</li>
 * </ul>
 */
public final class CommandTree {

    private static final String ANY = "[<args...>]";
    /** One {@code <argument>} or {@code [argument]} of a 1.7.10 usage text. */
    private static final Pattern USAGE_ARGUMENT = Pattern.compile("<([^<>\\[\\]]+)>|\\[<?([^<>\\[\\]]+)>?\\]");

    private CommandTree() {}

    /** A word: up to the next space, whatever it holds ({@code minecraft:stone}, {@code ~-1}). */
    private static final ArgumentType<String> WORD = new ArgumentType<String>() {

        @Override
        public String parse(StringReader reader) {
            int start = reader.getCursor();
            while (reader.canRead() && reader.peek() != ' ') {
                reader.skip();
            }
            return reader.getString()
                .substring(start, reader.getCursor());
        }
    };

    /**
     * Adds a command.
     *
     * @param usageKey  {@code ICommand#getCommandUsage}: a translation key, a text, or "" / null when unknown
     * @param usageText the usage, translated
     */
    public static <S> void add(CommandDispatcher<S> dispatcher, String name, String usageKey, String usageText,
        SuggestionProvider<S> completions) {
        String[] paths = usageKey == null ? null : VanillaUsages.of(usageKey);
        if (paths == null) {
            paths = new String[] { path(name, usageText) };
        }
        for (String path : paths) {
            LiteralArgumentBuilder<S> root = LiteralArgumentBuilder.literal(name);
            String[] words = path.isEmpty() ? new String[0] : path.split(" ");
            grow(root, words, 0, completions);
            dispatcher.register(root); // Brigadier merges the paths of one command
        }
    }

    private static <S> void grow(ArgumentBuilder<S, ?> parent, String[] words, int at,
        SuggestionProvider<S> completions) {
        if (at == words.length || words[at].charAt(0) == '[') {
            parent.executes(c -> 0); // the command may end here
        }
        if (at == words.length) {
            return;
        }
        String word = words[at];
        if (word.charAt(0) == '[') {
            word = word.substring(1, word.length() - 1);
        }
        if (word.charAt(0) == '<') {
            String arg = word.substring(1, word.length() - 1);
            boolean rest = arg.endsWith("...");
            RequiredArgumentBuilder<S, String> node = RequiredArgumentBuilder.argument(
                rest ? arg.substring(0, arg.length() - 3) : arg,
                rest ? StringArgumentType.greedyString() : WORD);
            node.suggests(completions);
            grow(node, words, at + 1, completions);
            parent.then(node);
        } else {
            for (String literal : word.split("\\|")) {
                LiteralArgumentBuilder<S> node = LiteralArgumentBuilder.literal(literal);
                grow(node, words, at + 1, completions);
                parent.then(node);
            }
        }
    }

    /** The path of a command from its usage text; {@link #ANY} when the text is not a plain list of arguments. */
    static String path(String name, String usage) {
        if (usage == null) {
            return ANY;
        }
        String text = usage.trim();
        int space = text.indexOf(' ');
        if (space < 0 || !text.startsWith("/") && !text.startsWith(name + " ")) {
            return ANY; // no arguments, or a sentence
        }
        text = text.substring(space)
            .trim(); // (the first word may be another of the command's names)
        List<String> names = new ArrayList<>();
        List<Boolean> optional = new ArrayList<>();
        Matcher m = USAGE_ARGUMENT.matcher(text);
        int end = 0;
        while (m.find()) {
            if (!text.substring(end, m.start())
                .trim()
                .isEmpty()) {
                return ANY;
            }
            end = m.end();
            boolean opt = m.group(1) == null;
            String arg = (opt ? m.group(2) : m.group(1)).replace("...", "")
                .trim()
                .replace(' ', '_');
            if (arg.isEmpty() || !opt && !optional.isEmpty() && optional.get(optional.size() - 1)) {
                return ANY; // "[target] <destination>": the order depends on how many there are
            }
            String unique = arg;
            for (int n = 2; names.contains(unique); n++) {
                unique = arg + n; // Brigadier keeps one argument of each name
            }
            names.add(unique);
            optional.add(opt);
        }
        if (names.isEmpty() || !text.substring(end)
            .trim()
            .isEmpty()) {
            return ANY;
        }
        StringBuilder path = new StringBuilder();
        for (int i = 0; i < names.size(); i++) {
            String arg = "<" + names.get(i) + (i == names.size() - 1 ? "...>" : ">");
            path.append(i == 0 ? "" : " ")
                .append(optional.get(i) ? "[" + arg + "]" : arg);
        }
        return path.toString();
    }
}
