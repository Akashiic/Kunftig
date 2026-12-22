package com.akashic.kunftig.client.suggest;

import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiPlayerInfo;
import net.minecraft.client.gui.ScreenChatOptions;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.resources.I18n;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.network.play.client.C14PacketTabComplete;
import net.minecraft.network.play.client.C17PacketCustomPayload;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.client.event.GuiScreenEvent;

import com.akashic.kunftig.Kunftig;
import com.akashic.kunftig.KunftigConfig;
import com.akashic.kunftig.suggest.CommandTree;
import com.akashic.kunftig.suggest.SuggestWire;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.LiteralMessage;
import com.mojang.brigadier.context.StringRange;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * What the chat's suggestions know of the server: its commands and their completions.
 * <ul>
 * <li>A server with Kunftig tells them on {@link SuggestWire#CHANNEL}, with the usages.</li>
 * <li>Any other server, and the commands of a proxy, go through vanilla's Tab packets: completing {@code "/"} gives
 * the names. Those answers carry no id, so they are matched in order; and Spigot kicks for too many of them, so they
 * are kept under its limit.</li>
 * <li>Forge's client commands are completed here.</li>
 * </ul>
 * Client thread only.
 */
public final class SuggestClient {

    public static final SuggestClient INSTANCE = new SuggestClient();

    /**
     * Spigot adds 10 for each Tab packet and takes 1 per tick, in the same counter as the chat: sending a message or a
     * command adds 20 and kicks above 200. What is left is for the messages, and for a server slower than 20 ticks.
     */
    private static final int SPAM_PER_REQUEST = 10;
    private static final int SPAM_LIMIT = 100;
    /** Ticks after which a Tab packet is taken as never answered. */
    private static final int TIMEOUT = 200;
    /** Without Kunftig on the server, its commands are asked again when the chat opens after this long. */
    private static final int NAMES_AGE = 20 * 60;
    private static final int LIST_OF_NAMES = -1;
    private static final int OPTION_BUTTON = 0x4B5347;
    private static final Pattern PLAYER_NAME = Pattern.compile("\\w{1,16}");

    /** A Tab packet on its way. */
    private static final class Request {

        final int id;
        final String text;
        int sentAt;

        Request(int id, String text) {
            this.id = id;
            this.text = text;
        }
    }

    private NetHandlerPlayClient connection;
    private int tick;

    /** Commands of a server with Kunftig, name to usage; null until it speaks. */
    private Map<String, String> usages;
    private Map<String, String> receiving;
    private long hash;
    /** What vanilla's completion of "/" listed; null until it does. */
    private Set<String> names;
    private int namesAskedAt;

    private CommandDispatcher<Object> tree;
    private int clientCommands = -1;

    private int lastId;
    private String asked;
    private CompletableFuture<Suggestions> answer;
    private final Deque<Request> sent = new ArrayDeque<>();
    private Request waiting;
    private int spam;

    private SuggestClient() {}

    public static boolean disabled() {
        return Boolean.getBoolean("kunftig.suggestions.disable");
    }

    /** At the end of {@code handleJoinGame}: another server, or another one behind the proxy. */
    public void onJoinGame(NetHandlerPlayClient handler) {
        connection = handler;
        usages = null;
        receiving = null;
        hash = 0;
        names = null;
        tree = null;
        sent.clear();
        waiting = null;
        asked = null;
        answer = null;
        handler.addToSendQueue(
            new C17PacketCustomPayload("REGISTER", SuggestWire.CHANNEL.getBytes(StandardCharsets.UTF_8)));
        send(SuggestWire.list(0));
    }

    private void send(byte[] data) {
        connection.addToSendQueue(new C17PacketCustomPayload(SuggestWire.CHANNEL, data));
    }

    /** A chat opened: the server's commands again, since permissions change. */
    void onChatOpened() {
        if (connection == null) {
            return;
        }
        if (usages != null) {
            send(SuggestWire.list(hash));
        }
        if (names == null || usages == null && tick - namesAskedAt > NAMES_AGE) {
            namesAskedAt = tick;
            enqueue(new Request(LIST_OF_NAMES, "/"));
        }
        if (clientCommands != ClientCommandHandler.instance.getCommands()
            .size()) {
            tree = null;
        }
    }

    /** The commands as Brigadier knows them; null while the server has not told them. */
    CommandDispatcher<Object> commands() {
        if (tree == null && (usages != null || names != null)) {
            tree = build();
        }
        return tree;
    }

    private CommandDispatcher<Object> build() {
        CommandDispatcher<Object> d = new CommandDispatcher<>();
        ICommandSender player = Minecraft.getMinecraft().thePlayer;
        Map<String, ICommand> mine = clientCommands();
        clientCommands = mine.size();
        for (Map.Entry<String, ICommand> e : mine.entrySet()) {
            String usage;
            try {
                if (!e.getValue()
                    .canCommandSenderUseCommand(player)) {
                    continue;
                }
                usage = e.getValue()
                    .getCommandUsage(player);
            } catch (RuntimeException | LinkageError ex) {
                usage = null; // another mod's code
            }
            CommandTree.add(
                d,
                e.getKey(),
                usage,
                translate(usage),
                (context, builder) -> completeHere(context.getInput(), builder));
        }
        Set<String> all = new LinkedHashSet<>();
        if (usages != null) {
            all.addAll(usages.keySet());
        }
        if (names != null) {
            all.addAll(names);
        }
        for (String name : all) {
            if (mine.containsKey(name)) {
                continue; // Forge runs the client's
            }
            String usage = usages == null ? null : usages.get(name);
            CommandTree.add(d, name, usage, translate(usage), (context, builder) -> ask(context.getInput()));
        }
        return d;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, ICommand> clientCommands() {
        return ClientCommandHandler.instance.getCommands();
    }

    private static String translate(String usage) {
        return usage == null ? null : StatCollector.translateToLocal(usage);
    }

    private static CompletableFuture<Suggestions> completeHere(String text, SuggestionsBuilder builder) {
        List<?> found = null;
        try {
            found = ClientCommandHandler.instance
                .getPossibleCommands(Minecraft.getMinecraft().thePlayer, text.substring(1));
        } catch (RuntimeException | LinkageError e) {
            Kunftig.LOG.debug("Kunftig suggestions: a client command failed to complete {}", text, e);
        }
        return CompletableFuture.completedFuture(suggestions(text, found == null ? Collections.emptyList() : found));
    }

    /** Suggestions for the last word of {@code text}, as 1.13+ takes them from a Bukkit command. */
    private static Suggestions suggestions(String text, Collection<?> found) {
        SuggestionsBuilder builder = new SuggestionsBuilder(text, text.lastIndexOf(' ') + 1);
        for (Object o : found) {
            String s = o == null ? "" : EnumChatFormatting.getTextWithoutFormattingCodes(o.toString());
            if (!s.isEmpty()) {
                builder.suggest(s);
            }
        }
        return builder.build();
    }

    /** The server's completions of {@code text}. A new question makes the last one moot, as in 1.13+. */
    CompletableFuture<Suggestions> ask(String text) {
        if (answer != null && text.equals(asked)) {
            return answer; // several arguments of one command at the same place
        }
        if (answer != null) {
            answer.cancel(false);
        }
        CompletableFuture<Suggestions> mine = new CompletableFuture<>();
        asked = text;
        answer = mine;
        int id = ++lastId;
        if (connection == null) {
            return mine;
        }
        if (usages != null && (!text.startsWith("/") || usages.containsKey(commandOf(text)))) {
            send(SuggestWire.ask(id, text));
        } else {
            enqueue(new Request(id, text));
        }
        return mine;
    }

    private static String commandOf(String text) {
        int space = text.indexOf(' ');
        return text.substring(1, space < 0 ? text.length() : space);
    }

    private void complete(int id, Suggestions suggestions) {
        if (id == lastId && answer != null) {
            CompletableFuture<Suggestions> mine = answer;
            answer = null;
            asked = null;
            mine.complete(suggestions);
        }
    }

    // ---- vanilla's Tab packets

    private void enqueue(Request r) {
        if (waiting != null && waiting.id == LIST_OF_NAMES) {
            return; // the names first: nothing can be asked about without them
        }
        waiting = r;
        flush();
    }

    private void flush() {
        if (waiting == null || spam + SPAM_PER_REQUEST > SPAM_LIMIT) {
            return;
        }
        spam += SPAM_PER_REQUEST;
        waiting.sentAt = tick;
        sent.add(waiting);
        connection.addToSendQueue(new C14PacketTabComplete(waiting.text));
        waiting = null;
    }

    /** A Tab answer; false when it is not to one of our packets. */
    public boolean onTabComplete(String[] found) {
        while (!sent.isEmpty() && tick - sent.peek().sentAt > TIMEOUT) {
            sent.poll();
        }
        Request r = sent.poll();
        if (r == null) {
            return false;
        }
        if (r.id != LIST_OF_NAMES) {
            complete(r.id, suggestions(r.text, Arrays.asList(found)));
            return true;
        }
        Set<String> read = new LinkedHashSet<>();
        for (String s : found) {
            String name = EnumChatFormatting.getTextWithoutFormattingCodes(s);
            // with Kunftig on the server only a proxy's own commands are missing from its list
            if (name != null && name.length() > 1
                && name.startsWith("/")
                && name.indexOf(' ') < 0
                && (usages == null || !usages.containsKey(name.substring(1)))) {
                read.add(name.substring(1));
            }
        }
        if (!read.equals(names)) {
            names = read;
            tree = null;
        }
        return true;
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            tick++;
            spam = Math.max(0, spam - 1);
            if (connection != null) {
                flush();
            }
        }
    }

    // ---- Kunftig's channel

    /** A message on {@link SuggestWire#CHANNEL}. */
    public void onPayload(byte[] data) {
        switch (SuggestWire.op(data)) {
            case SuggestWire.COMMANDS: {
                SuggestWire.Commands c = SuggestWire.readCommands(data);
                if (c == null) {
                    return;
                }
                if ((c.flags & SuggestWire.FIRST) != 0) {
                    receiving = new LinkedHashMap<>();
                }
                if (receiving == null) {
                    return;
                }
                receiving.putAll(c.usages);
                if ((c.flags & SuggestWire.LAST) != 0) {
                    if (names != null) {
                        names.removeAll(receiving.keySet()); // only a proxy's commands stay there
                    }
                    usages = receiving;
                    receiving = null;
                    hash = c.hash;
                    tree = null;
                }
                return;
            }
            case SuggestWire.ANSWER: {
                SuggestWire.Answer a = SuggestWire.readAnswer(data);
                if (a == null || asked == null || a.end > asked.length()) {
                    return;
                }
                List<Suggestion> list = new ArrayList<>();
                StringRange range = StringRange.between(a.start, a.end);
                String replaced = asked.substring(a.start, a.end);
                for (SuggestWire.Entry e : a.entries) {
                    if (!e.text.equals(replaced)) {
                        list.add(
                            new Suggestion(range, e.text, e.tooltip == null ? null : new LiteralMessage(e.tooltip)));
                    }
                }
                complete(a.id, Suggestions.create(asked, list));
                return;
            }
            default:
        }
    }

    // ---- a message's words, and the option

    /** The players of the player list (without what a server draws there that is no name). */
    Collection<String> playerNames() {
        List<String> out = new ArrayList<>();
        if (connection != null) {
            for (Object o : connection.playerInfoList) {
                String name = EnumChatFormatting.getTextWithoutFormattingCodes(((GuiPlayerInfo) o).name);
                if (name != null && PLAYER_NAME.matcher(name)
                    .matches()) {
                    out.add(name);
                }
            }
        }
        return out;
    }

    /** "Command Suggestions" in the chat settings, as in 1.13+: in the place 1.7.10's screen leaves free. */
    @SubscribeEvent
    @SuppressWarnings("unchecked")
    public void onOptions(GuiScreenEvent.InitGuiEvent.Post event) {
        if (event.gui instanceof ScreenChatOptions) {
            event.buttonList.add(
                new GuiButton(
                    OPTION_BUTTON,
                    event.gui.width / 2 + 5,
                    event.gui.height / 6 + 24 * 4,
                    150,
                    20,
                    optionText()));
        }
    }

    @SubscribeEvent
    public void onOption(GuiScreenEvent.ActionPerformedEvent.Post event) {
        if (event.gui instanceof ScreenChatOptions && event.button.id == OPTION_BUTTON) {
            KunftigConfig.setChatSuggestions(!KunftigConfig.chatSuggestions);
            event.button.displayString = optionText();
        }
    }

    private static String optionText() {
        return I18n.format("kunftig.options.autoSuggestCommands") + ": "
            + I18n.format(KunftigConfig.chatSuggestions ? "options.on" : "options.off");
    }
}
