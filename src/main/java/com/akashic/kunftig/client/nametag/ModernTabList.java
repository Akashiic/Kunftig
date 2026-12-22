package com.akashic.kunftig.client.nametag;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiPlayerInfo;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.scoreboard.IScoreObjectiveCriteria;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderGameOverlayEvent;

import org.lwjgl.opengl.GL11;

import com.akashic.kunftig.KunftigConfig;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * The tab list of recent versions (measured from 1.21.1's {@code PlayerTabOverlay}), where 1.7.10's columns have a
 * fixed width that a long name runs out of: columns as wide as the longest name, sorted by team and name, only the
 * players that are there, with their heads. A mod that draws its own (NecroTempus) cancels the event before.
 */
public final class ModernTabList extends Gui {

    public static final ModernTabList INSTANCE = new ModernTabList();

    private static final int MAX_PLAYERS = 80;
    private static final int MAX_ROWS = 20;
    private static final int BACKGROUND = Integer.MIN_VALUE;
    private static final int CELL = 0x20FFFFFF;

    /** One line, with what is measured before anything is drawn. */
    private static final class Line {

        final GuiPlayerInfo info;
        final String name;
        final String team;
        String text;
        int score;
        String scoreText;
        int scoreWidth;

        Line(GuiPlayerInfo info, String name, String team) {
            this.info = info;
            this.name = name;
            this.team = team;
        }
    }

    private static final Comparator<Line> ORDER = Comparator.comparing((Line l) -> l.team)
        .thenComparing(l -> l.name, String::compareToIgnoreCase);

    private final Map<String, HeartState> hearts = new HashMap<>();
    private long lastDrawn;

    private ModernTabList() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onOverlay(RenderGameOverlayEvent.Pre event) {
        if (event.type == RenderGameOverlayEvent.ElementType.PLAYER_LIST && KunftigConfig.modernTabList) {
            event.setCanceled(true);
            draw(event.resolution.getScaledWidth());
        }
    }

    private void draw(int width) {
        Minecraft mc = Minecraft.getMinecraft();
        FontRenderer font = mc.fontRenderer;
        Scoreboard scoreboard = mc.theWorld.getScoreboard();
        ScoreObjective objective = scoreboard.func_96539_a(0);
        boolean health = objective != null && objective.getCriteria() == IScoreObjectiveCriteria.health;
        long now = mc.ingameGUI.getUpdateCounter();
        if (now - lastDrawn > 1 || now < lastDrawn) {
            hearts.clear(); // it was closed
        }
        lastDrawn = now;

        List<Line> lines = lines(mc, scoreboard);
        int nameWidth = 0;
        int scoreWidth = 0;
        for (Line line : lines) {
            line.text = NametagClient.tabLine(line.info.name);
            nameWidth = Math.max(nameWidth, font.getStringWidth(line.text));
            if (objective != null) {
                line.score = scoreboard.func_96529_a(line.info.name, objective)
                    .getScorePoints();
                if (!health) {
                    line.scoreText = EnumChatFormatting.YELLOW.toString() + line.score;
                    line.scoreWidth = font.getStringWidth(line.scoreText);
                    scoreWidth = Math.max(scoreWidth, font.getStringWidth(" ") + line.scoreWidth);
                }
            }
        }
        if (health) {
            scoreWidth = 90;
        }

        int count = lines.size();
        int columns = TabLayout.columns(count, MAX_ROWS);
        int rows = TabLayout.rows(count, columns);
        int column = TabLayout.columnWidth(columns, nameWidth, scoreWidth, width);
        int total = column * columns + (columns - 1) * 5;
        int left = width / 2 - total / 2;
        int top = 10;
        drawRect(width / 2 - total / 2 - 1, top - 1, width / 2 + total / 2 + 1, top + rows * 9, BACKGROUND);
        for (int i = 0; i < count; i++) {
            Line line = lines.get(i);
            int x = left + i / rows * (column + 5);
            int y = top + i % rows * 9;
            drawRect(x, y, x + column, y + 8, CELL);
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            head(mc, line.name, x, y);
            int textX = x + 9;
            font.drawStringWithShadow(line.text, textX, y, -1);
            int scoreLeft = textX + nameWidth + 1;
            int scoreRight = scoreLeft + scoreWidth;
            if (objective != null && scoreRight - scoreLeft > 5) {
                if (health) {
                    hearts(mc, line, y, scoreLeft, scoreRight, now);
                } else {
                    font.drawStringWithShadow(line.scoreText, scoreRight - line.scoreWidth, y, 0xFFFFFF);
                }
            }
            ping(mc, line.info.responseTime, x + column - 11, y);
        }
        GL11.glColor4f(1, 1, 1, 1);
    }

    private static List<Line> lines(Minecraft mc, Scoreboard scoreboard) {
        List<Line> lines = new ArrayList<>();
        for (Object o : mc.thePlayer.sendQueue.playerInfoList) {
            GuiPlayerInfo info = (GuiPlayerInfo) o;
            ScorePlayerTeam team = scoreboard.getPlayersTeam(info.name);
            lines.add(new Line(info, NametagClient.accountOf(info.name), team == null ? "" : team.getRegisteredName()));
        }
        lines.sort(ORDER);
        return lines.size() > MAX_PLAYERS ? lines.subList(0, MAX_PLAYERS) : lines;
    }

    /** The skin's face and hat. (1.7.10 is only told the skins of the players around: the others get Steve's.) */
    private static void head(Minecraft mc, String name, int x, int y) {
        EntityPlayer player = mc.theWorld.getPlayerEntityByName(name);
        ResourceLocation skin = player instanceof AbstractClientPlayer
            ? ((AbstractClientPlayer) player).getLocationSkin()
            : AbstractClientPlayer.locationStevePng;
        mc.getTextureManager()
            .bindTexture(skin);
        // 64x32 in 1.7.10; a mod may bring the square skins of later versions
        int w = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH);
        int h = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT);
        int height = w > 0 && h == w ? 64 : 32;
        func_152125_a(x, y, 8, 8, 8, 8, 8, 8, 64, height);
        func_152125_a(x, y, 40, 8, 8, 8, 8, 8, 64, height);
    }

    private void ping(Minecraft mc, int ping, int x, int y) {
        int bars = ping < 0 ? 5 : ping < 150 ? 0 : ping < 300 ? 1 : ping < 600 ? 2 : ping < 1000 ? 3 : 4;
        GL11.glColor4f(1, 1, 1, 1);
        mc.getTextureManager()
            .bindTexture(icons);
        zLevel += 100;
        drawTexturedModalRect(x, y, 0, 176 + bars * 8, 10, 8);
        zLevel -= 100;
    }

    private void hearts(Minecraft mc, Line line, int y, int left, int right, long now) {
        int score = line.score;
        HeartState state = hearts.computeIfAbsent(line.name, n -> new HeartState(score));
        state.update(score, now);
        int filled = (Math.max(score, state.displayed()) + 1) / 2;
        int containers = Math.max(score, Math.max(state.displayed(), 20)) / 2;
        if (filled <= 0) {
            return;
        }
        int step = MathHelper.floor_float(Math.min((float) (right - left - 4) / containers, 9));
        if (step <= 3) {
            float full = MathHelper.clamp_float(score / 20F, 0, 1);
            int color = (int) ((1 - full) * 255) << 16 | (int) (full * 255) << 8;
            String text = score / 2F + "hp";
            if (right - mc.fontRenderer.getStringWidth(text) < left) {
                text = Float.toString(score / 2F);
            }
            mc.fontRenderer
                .drawStringWithShadow(text, (right + left - mc.fontRenderer.getStringWidth(text)) / 2, y, color);
            return;
        }
        GL11.glColor4f(1, 1, 1, 1);
        mc.getTextureManager()
            .bindTexture(icons);
        boolean blinking = state.blinking(now);
        for (int i = filled; i < containers; i++) {
            drawTexturedModalRect(left + i * step, y, blinking ? 25 : 16, 0, 9, 9);
        }
        for (int i = 0; i < filled; i++) {
            int x = left + i * step;
            drawTexturedModalRect(x, y, blinking ? 25 : 16, 0, 9, 9);
            if (blinking) {
                half(x, y, i, state.displayed(), 70);
            }
            half(x, y, i, score, i >= 10 ? 160 : 52);
        }
    }

    /** Heart {@code i} of {@code health}: whole at {@code u} of the texture, half next to it. */
    private void half(int x, int y, int i, int health, int u) {
        if (i * 2 + 1 < health) {
            drawTexturedModalRect(x, y, u, 0, 9, 9);
        } else if (i * 2 + 1 == health) {
            drawTexturedModalRect(x, y, u + 9, 0, 9, 9);
        }
    }

    /** A player's hearts as they change: they blink, and what was lost stays for a second. */
    static final class HeartState {

        private int last;
        private int displayed;
        private long changed;
        private long blinkUntil;

        HeartState(int health) {
            last = health;
            displayed = health;
        }

        void update(int health, long now) {
            if (health != last) {
                blinkUntil = now + (health < last ? 20 : 10);
                last = health;
                changed = now;
            }
            if (now - changed > 20) {
                displayed = health;
            }
        }

        int displayed() {
            return displayed;
        }

        boolean blinking(long now) {
            return blinkUntil > now && (blinkUntil - now) % 6 >= 3;
        }
    }
}
