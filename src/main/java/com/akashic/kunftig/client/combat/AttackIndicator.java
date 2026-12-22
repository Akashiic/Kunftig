package com.akashic.kunftig.client.combat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityClientPlayerMP;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent.ElementType;

import org.lwjgl.opengl.GL11;

import com.akashic.kunftig.KunftigConfig;
import com.akashic.kunftig.combat.AttackCharge;
import com.akashic.kunftig.combat.AttackSpeeds;
import com.akashic.kunftig.combat.ChargeRule;
import com.akashic.kunftig.combat.IndicatorPosition;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * The attack indicator: {@code Hud#extractCrosshair} and {@code Hud#extractItemHotbar} of Minecraft 26.4.1, at the same
 * places of the screen, with its sprites at its paths (so a recent resource pack's work too). Drawn after the
 * crosshair and the hotbar, and so hidden with them.
 */
public final class AttackIndicator {

    public static final AttackIndicator INSTANCE = new AttackIndicator();

    private static final ResourceLocation CROSSHAIR_FULL = sprite("crosshair_attack_indicator_full");
    private static final ResourceLocation CROSSHAIR_BACKGROUND = sprite("crosshair_attack_indicator_background");
    private static final ResourceLocation CROSSHAIR_PROGRESS = sprite("crosshair_attack_indicator_progress");
    private static final ResourceLocation HOTBAR_BACKGROUND = sprite("hotbar_attack_indicator_background");
    private static final ResourceLocation HOTBAR_PROGRESS = sprite("hotbar_attack_indicator_progress");
    /** Weapons faster than this do not show that they are ready. */
    private static final float MIN_DELAY = 5.0F;

    /** Of the local player, refreshed each tick. */
    private float delay = MIN_DELAY;

    private AttackIndicator() {}

    private static ResourceLocation sprite(String name) {
        return new ResourceLocation("textures/gui/sprites/hud/" + name + ".png");
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player == Minecraft.getMinecraft().thePlayer) {
            ChargeRule.tick(event.player);
            delay = AttackSpeeds.delay(event.player);
        }
    }

    /** The local player attacked, missed or let go of a block. */
    public static void restart() {
        EntityClientPlayerMP player = Minecraft.getMinecraft().thePlayer;
        AttackCharge charge = player == null ? null : AttackCharge.of(player);
        if (charge != null) {
            charge.reset();
        }
    }

    /** The next tick's height of the hand (0 to 1): it follows the cube of the charge, at most 0.4 a tick. */
    public static float handHeight(float height) {
        EntityClientPlayerMP player = Minecraft.getMinecraft().thePlayer;
        AttackCharge charge = player == null ? null : AttackCharge.of(player);
        float scale = charge == null ? 1.0F : charge.scale(1.0F, INSTANCE.delay);
        return height + MathHelper.clamp_float(scale * scale * scale - height, -0.4F, 0.4F);
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post event) {
        boolean crosshair = event.type == ElementType.CROSSHAIRS
            && KunftigConfig.attackIndicator == IndicatorPosition.CROSSHAIR;
        boolean hotbar = event.type == ElementType.HOTBAR && KunftigConfig.attackIndicator == IndicatorPosition.HOTBAR;
        if (!crosshair && !hotbar) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        AttackCharge charge = mc.thePlayer == null ? null : AttackCharge.of(mc.thePlayer);
        if (charge == null) {
            return;
        }
        int width = event.resolution.getScaledWidth();
        int height = event.resolution.getScaledHeight();
        float scale = charge.scale(0.0F, delay);
        if (crosshair) {
            drawAtCrosshair(mc, scale, width, height);
        } else {
            drawAtHotbar(mc, scale, width, height);
        }
    }

    private void drawAtCrosshair(Minecraft mc, float scale, int width, int height) {
        // With F3 open 1.21.1 draws the axes there instead, and no indicator.
        if (mc.gameSettings.thirdPersonView != 0 || mc.gameSettings.showDebugInfo) {
            return;
        }
        boolean ready = scale >= 1.0F && delay > MIN_DELAY
            && mc.pointedEntity instanceof EntityLivingBase
            && mc.pointedEntity.isEntityAlive();
        if (!ready && scale >= 1.0F) {
            return;
        }
        int x = width / 2 - 8;
        int y = height / 2 - 7 + 16;
        // Inverts what is behind it, like the crosshair.
        begin(GL11.GL_ONE_MINUS_DST_COLOR, GL11.GL_ONE_MINUS_SRC_COLOR);
        if (ready) {
            blit(mc, CROSSHAIR_FULL, x, y, 0, 16, 16, 16, 16);
        } else {
            blit(mc, CROSSHAIR_BACKGROUND, x, y, 0, 16, 4, 16, 4);
            blit(mc, CROSSHAIR_PROGRESS, x, y, 0, (int) (scale * 17.0F), 4, 16, 4);
        }
        end(mc);
    }

    private static void drawAtHotbar(Minecraft mc, float scale, int width, int height) {
        if (scale >= 1.0F) {
            return;
        }
        int x = width / 2 + 91 + 6;
        int y = height - 20;
        int progress = (int) (scale * 19.0F);
        begin(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        blit(mc, HOTBAR_BACKGROUND, x, y, 0, 18, 18, 18, 18);
        blit(mc, HOTBAR_PROGRESS, x, y + 18 - progress, 18 - progress, 18, progress, 18, 18);
        end(mc);
    }

    private static void begin(int source, int destination) {
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_BLEND);
        OpenGlHelper.glBlendFunc(source, destination, 1, 0);
    }

    private static void end(Minecraft mc) {
        OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
        GL11.glDisable(GL11.GL_BLEND);
        mc.getTextureManager()
            .bindTexture(Gui.icons); // what the rest of the HUD expects bound
    }

    private static void blit(Minecraft mc, ResourceLocation sprite, int x, int y, int v, int width, int height,
        int spriteWidth, int spriteHeight) {
        if (width > 0 && height > 0) {
            mc.getTextureManager()
                .bindTexture(sprite);
            Gui.func_146110_a(x, y, 0, v, width, height, spriteWidth, spriteHeight);
        }
    }
}
