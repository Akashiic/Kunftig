package com.akashic.kunftig.dev;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiPlayerInfo;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;

import com.akashic.kunftig.Kunftig;
import com.akashic.kunftig.client.nametag.NametagClient;
import com.akashic.kunftig.client.nametag.RgbSupport;
import com.akashic.kunftig.common.protocol.KnpCodec;
import com.akashic.kunftig.common.protocol.KnpMessage;
import com.akashic.kunftig.common.protocol.KnpProtocol;
import com.akashic.kunftig.names.NameServer;
import com.akashic.kunftig.names.NameText;
import com.mojang.authlib.GameProfile;

import cpw.mods.fml.client.FMLClientHandler;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Development-only visual check of the long names (never in the release jar): {@code names} in the file
 * {@code kunftig-rod-harness} stands players in a flat world, puts them in teams of the integrated server with long and
 * 24-bit prefixes and suffixes, and saves {@code screenshots/names-*.png} of the names over the heads and of the tab
 * list, then quits. {@code names <host> <port> [ticks]}: on that server, looking at the players there, with a picture
 * of both every 5 seconds until the time is over.
 */
public final class NameHarness {

    private static final String WORLD = "kunftig-names";

    private final String host;
    private final int port;
    private final int length;
    private boolean launched;
    private int menuTicks;
    private int ticks;
    private String shot;

    private NameHarness(String host, int port, int length) {
        this.host = host;
        this.port = port;
        this.length = length;
    }

    static void install(String host, int port, int length) {
        FMLCommonHandler.instance()
            .bus()
            .register(new NameHarness(host, port, length));
        Kunftig.LOG.warn("Kunftig DEV NAME HARNESS enabled: this client will take screenshots and quit");
    }

    private static String hex(String rgb) {
        StringBuilder out = new StringBuilder("\u00a7x");
        for (char c : rgb.toCharArray()) {
            out.append('\u00a7')
                .append(c);
        }
        return out.toString();
    }

    private static String gradient(String text, int from, int to) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            float t = (float) i / Math.max(1, text.length() - 1);
            int rgb = 0;
            for (int shift = 16; shift >= 0; shift -= 8) {
                int a = from >> shift & 255;
                int b = to >> shift & 255;
                rgb |= Math.round(a + (b - a) * t) << shift;
            }
            out.append(hex(String.format("%06x", rgb)))
                .append(text.charAt(i));
        }
        return out.toString();
    }

    private void stand(int index, String name, String prefix, String suffix, String nick, String tab) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityOtherPlayerMP player = new EntityOtherPlayerMP(
            mc.theWorld,
            new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), name));
        double x = mc.thePlayer.posX + (index % 2 == 0 ? -1.7 : 1.7);
        double z = mc.thePlayer.posZ + 3.5 + index * 0.9;
        player.setPositionAndRotation(x, mc.thePlayer.posY - 1.62 + (index / 2) * 0.9, z, 180, 0);
        player.setPositionAndRotation2(x, mc.thePlayer.posY - 1.62 + (index / 2) * 0.9, z, 180, 0, 1);
        mc.theWorld.addEntityToWorld(-1000 - index, player);
        GuiPlayerInfo info = new GuiPlayerInfo(name);
        info.responseTime = index * 170;
        mc.thePlayer.sendQueue.playerInfoList.add(info);
        if (prefix != null) {
            Scoreboard board = MinecraftServer.getServer()
                .worldServerForDimension(0)
                .getScoreboard();
            ScorePlayerTeam team = board.getTeam("h" + index);
            if (team == null) {
                team = board.createTeam("h" + index);
            }
            team.setNamePrefix(prefix);
            team.setNameSuffix(suffix);
            board.func_151392_a(name, "h" + index);
        }
        if (nick != null || tab != null) {
            NametagClient.onCustomPayload(
                mc.thePlayer.sendQueue,
                KnpProtocol.CHANNEL,
                KnpCodec.encode(new KnpMessage.PlayerName(name, NameText.name(nick), NameText.name(tab), null)));
        }
    }

    private void people() {
        List<String> names = new ArrayList<>();
        stand(
            0,
            "Prefixo",
            "\u00a76[Administrador Geral do TEOF] \u00a7e",
            " \u00a77[CL\u00c3 DOS OBELISCOS]",
            null,
            null);
        stand(
            1,
            "Degrade",
            gradient("\u2605 Fundador Supremo \u2605 ", 0xFF0080, 0x40C0FF) + hex("40c0ff"),
            hex("ffb347") + " *",
            null,
            null);
        stand(2, "Curto", "\u00a75\u00a7lOBELISK\u00a79 ", " \u00a7c*", null, null);
        stand(
            3,
            "ContaDe16Letras_",
            "\u00a7a[VIP] ",
            " \u00a77<3",
            gradient("ApelidoMuitoMaisLongoQue16", 0xFFD700, 0xFF4500),
            null);
        stand(4, "Glifos", "\ue001\ue002 \u00a7bcom glifos do pacote ", "", "\u2694 Apelido sem cor", null);
        stand(5, "SemTime", null, null, null, hex("7fffd4") + "Linha inteira do tab, sem tocar na nametag");
        for (int i = 0; i < 18; i++) {
            names.add("Jogador" + i);
        }
        for (String name : names) {
            Minecraft.getMinecraft().thePlayer.sendQueue.playerInfoList.add(new GuiPlayerInfo(name));
        }
        NameServer.INSTANCE.setNick(
            Minecraft.getMinecraft().thePlayer.getUniqueID(),
            "\u00a7l" + gradient("EuMesmoComNickPeloServidor", 0x00FF99, 0x9933FF));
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
            if (host != null) {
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
        ticks++;
        if (ticks == 40) {
            mc.displayGuiScreen(null);
        }
        if (host != null) {
            if (length == 0) {
                return; // it only stands there
            }
            look(mc);
            int t = ticks % 100;
            KeyBinding.setKeyBindState(mc.gameSettings.keyBindPlayerList.getKeyCode(), t >= 50 && t < 95);
            if (t == 45 || t == 90) {
                shot = "servidor-" + ticks / 100 + (t == 45 ? "-nametag" : "-tab");
            }
            if (ticks > length) {
                mc.shutdown();
            }
            return;
        }
        mc.thePlayer.rotationYaw = 0;
        mc.thePlayer.rotationPitch = -6;
        switch (ticks) {
            case 60:
                people();
                break;
            case 100:
                Kunftig.LOG.info("NAME HARNESS: colors {}", RgbSupport.current());
                shot = "nametag";
                break;
            case 110:
                KeyBinding.setKeyBindState(mc.gameSettings.keyBindPlayerList.getKeyCode(), true);
                break;
            case 130:
                shot = "tab";
                break;
            case 140:
                mc.shutdown();
                break;
            default:
        }
    }

    /** At the nearest other player. */
    private static void look(Minecraft mc) {
        for (Object o : mc.theWorld.playerEntities) {
            net.minecraft.entity.player.EntityPlayer p = (net.minecraft.entity.player.EntityPlayer) o;
            if (p != mc.thePlayer) {
                double dx = p.posX - mc.thePlayer.posX;
                double dz = p.posZ - mc.thePlayer.posZ;
                mc.thePlayer.rotationYaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
                mc.thePlayer.rotationPitch = 0;
                return;
            }
        }
    }

    @SubscribeEvent
    public void onRender(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || shot == null) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        ScreenShotHelper.saveScreenshot(
            mc.mcDataDir,
            "names-" + shot + ".png",
            mc.displayWidth,
            mc.displayHeight,
            mc.getFramebuffer());
        shot = null;
    }
}
