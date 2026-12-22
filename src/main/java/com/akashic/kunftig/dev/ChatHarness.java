package com.akashic.kunftig.dev;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiSleepMP;
import net.minecraft.client.gui.ScreenChatOptions;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import com.akashic.kunftig.Kunftig;
import com.akashic.kunftig.client.suggest.SuggestingScreen;
import com.akashic.kunftig.suggest.SuggestServer;

import cpw.mods.fml.client.FMLClientHandler;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.ReflectionHelper;

/**
 * Development-only visual check of the chat suggestions (never in the release jar): {@code chat} in the file
 * {@code kunftig-rod-harness} types in the chat of a flat world and saves {@code screenshots/chat-*.png}, then quits.
 * {@code chat vanilla}: the server does not answer on Kunftig's channel, so the client completes with vanilla's Tab.
 * {@code chat <host> <port>}: on that server instead of a new world; each further line of the file is then typed, in
 * place of the usual steps ({@code <tab>} at its end presses Tab).
 */
public final class ChatHarness {

    private static final String WORLD = "kunftig-chat";
    private static final int WAIT = 14;

    private final List<String> names = new ArrayList<>();
    private final List<Runnable> actions = new ArrayList<>();
    private final boolean vanilla;
    private final String host;
    private final int port;
    private boolean launched;
    private int menuTicks;
    private int index = -1;
    private int ticks;
    private boolean shot;
    /** Ticks until a Tab that waits for the server's answer. */
    private int tabIn;
    private GuiScreen screen;

    private ChatHarness(boolean vanilla, String host, int port, String[] texts) {
        this.vanilla = vanilla;
        this.host = host;
        this.port = port;
        for (String text : texts) {
            boolean tab = text.endsWith("<tab>");
            String typed = tab ? text.substring(0, text.length() - 5) : text;
            step(typed.replaceAll("[^A-Za-z0-9]+", "_") + (tab ? "-tab" : ""), () -> retype(typed));
            if (tab) {
                actions.set(actions.size() - 1, () -> {
                    retype(typed);
                    tabIn = WAIT;
                });
            }
        }
        if (texts.length > 0) {
            return;
        }
        step("aberto-com-barra", () -> open("/"));
        step("tab-abre", () -> key(Keyboard.KEY_TAB));
        step("filtro", () -> retype("/ga"));
        step("seta", () -> key(Keyboard.KEY_DOWN));
        step("tab-completa", () -> key(Keyboard.KEY_TAB));
        step("tab-cicla", () -> key(Keyboard.KEY_TAB));
        step("argumento", () -> retype("/gamemode "));
        step("fantasma", () -> retype("/gamemode c"));
        step("lista-longa", () -> retype("/give @p minecraft:"));
        step("lista-longa-fim", () -> key(Keyboard.KEY_UP));
        step("mouse", () -> mouse(130, 60));
        step("uso", () -> retype("/say "));
        step("uso-mod", () -> retype("/harness Steve "));
        step("cores", () -> retype("/give Steve minecraft:stone 1 0 {display:{Name:x}}"));
        step("cursor-no-meio", () -> {
            for (int i = 0; i < 24; i++) {
                key(Keyboard.KEY_LEFT);
            }
        });
        step("desconhecido", () -> retype("/naoexiste"));
        step("argumento-a-mais", () -> retype("/seed agora"));
        step("cliente", () -> retype("/kunftigclient "));
        step("mensagem", () -> retype("oi "));
        step("mensagem-tab", () -> key(Keyboard.KEY_TAB));
        step("historico", () -> {
            retype("/time set day");
            key(Keyboard.KEY_RETURN);
            open("");
            key(Keyboard.KEY_UP);
        });
        step("esc-fecha-a-lista", () -> {
            retype("/ga");
            key(Keyboard.KEY_ESCAPE);
        });
        step("esc-fecha-o-chat", () -> {
            key(Keyboard.KEY_ESCAPE);
            screen = null;
        });
        step("cama-esc", () -> {
            show(new GuiSleepMP());
            for (char c : "/ga".toCharArray()) {
                type(c, 0);
            }
            key(Keyboard.KEY_ESCAPE);
            boolean open = ((SuggestingScreen) screen).kunftig$suggestionKey(Keyboard.KEY_ESCAPE);
            Kunftig.LOG.info("CHAT HARNESS: in bed, Esc {} the list", open ? "DID NOT CLOSE" : "closed");
            screen = null;
        });
        step("opcoes", () -> show(new ScreenChatOptions(null, Minecraft.getMinecraft().gameSettings)));
    }

    static void install(boolean vanilla, String host, int port, String[] texts) {
        FMLCommonHandler.instance()
            .bus()
            .register(new ChatHarness(vanilla, host, port, texts));
        Kunftig.LOG.warn("Kunftig DEV CHAT HARNESS enabled: this client will take screenshots and quit");
    }

    private void step(String name, Runnable action) {
        names.add(name);
        actions.add(action);
    }

    private void show(GuiScreen s) {
        screen = s;
        Minecraft.getMinecraft()
            .displayGuiScreen(s);
    }

    private void open(String text) {
        show(new GuiChat(text));
    }

    private void retype(String text) {
        open("");
        for (char c : text.toCharArray()) {
            type(c, 0);
        }
    }

    private void key(int key) {
        type('\0', key);
    }

    private void type(char c, int key) {
        try {
            Method m = ReflectionHelper
                .findMethod(GuiScreen.class, null, new String[] { "keyTyped", "func_73869_a" }, char.class, int.class);
            m.invoke(screen, c, key);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Puts the mouse at a point of the scaled screen, from the bottom left. */
    private void mouse(int x, int fromBottom) {
        Minecraft mc = Minecraft.getMinecraft();
        int scale = mc.displayWidth / screen.width;
        Mouse.setCursorPosition(x * scale, fromBottom * scale);
    }

    /** A mod's command with a plain usage. */
    private static final class Harness extends CommandBase {

        @Override
        public String getCommandName() {
            return "harness";
        }

        @Override
        public String getCommandUsage(ICommandSender sender) {
            return "/harness <player> <amount> [reason]";
        }

        @Override
        public void processCommand(ICommandSender sender, String[] args) {}
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (!launched && mc.theWorld == null
            && (mc.currentScreen instanceof GuiMainMenu || mc.currentScreen != null && ++menuTicks > 60)) {
            launched = true;
            mc.gameSettings.pauseOnLostFocus = false;
            mc.gameSettings.guiScale = 2;
            if (vanilla) {
                FMLCommonHandler.instance()
                    .bus()
                    .unregister(SuggestServer.INSTANCE);
            }
            if (host != null) {
                // Forge's own way in: without it the handshake with a modded server fails
                FMLClientHandler.instance()
                    .setupServerList();
                FMLClientHandler.instance()
                    .connectToServer(new GuiMainMenu(), new ServerData("kunftig", host + ":" + port));
                return;
            }
            mc.launchIntegratedServer(
                WORLD,
                WORLD,
                new WorldSettings(1L, WorldSettings.GameType.CREATIVE, false, false, WorldType.FLAT).enableCommands());
            return;
        }
        if (mc.thePlayer == null || mc.theWorld == null) {
            return;
        }
        if (tabIn > 0) {
            if (--tabIn == 0) {
                key(Keyboard.KEY_TAB);
            }
            return;
        }
        ticks++;
        if (index < 0) {
            if (ticks == 20 && host == null) {
                ((net.minecraft.command.CommandHandler) MinecraftServer.getServer()
                    .getCommandManager()).registerCommand(new Harness());
            }
            if (ticks < 60) {
                return;
            }
        } else if (ticks < WAIT || shot) {
            return;
        }
        if (mc.currentScreen != screen && index >= 0 && screen != null) {
            Kunftig.LOG.warn("CHAT HARNESS: {} replaced the screen", mc.currentScreen);
        }
        ticks = 0;
        if (++index == actions.size()) {
            mc.shutdown();
            return;
        }
        if (index == 0) {
            mc.displayGuiScreen(null);
        }
        actions.get(index)
            .run();
        shot = true;
    }

    @SubscribeEvent
    public void onRender(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !shot || ticks < WAIT - 2) {
            return;
        }
        shot = false;
        Minecraft mc = Minecraft.getMinecraft();
        ScreenShotHelper.saveScreenshot(
            mc.mcDataDir,
            String.format(
                "chat-%s%02d-%s.png",
                vanilla ? "vanilla-" : host != null ? "servidor-" : "",
                index,
                names.get(index)),
            mc.displayWidth,
            mc.displayHeight,
            mc.getFramebuffer());
    }
}
