package com.akashic.kunftig.mixin.mixins.firstperson;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityClientPlayerMP;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.item.ItemStack;

import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.akashic.kunftig.client.firstperson.CameraMotion;
import com.akashic.kunftig.client.firstperson.HandPlacer;
import com.akashic.kunftig.firstperson.HandTransform;
import com.akashic.kunftig.firstperson.Matrix;

/**
 * What the hand holds goes where Minecraft 1.21.1 puts it ({@code ItemInHandRenderer}): the game draws it as always,
 * with one more transform right before ({@link HandTransform}). A mod's off hand that draws through here mirrored
 * (Backhand) comes out as 1.21.1's left hand.
 */
@Mixin(ItemRenderer.class)
public abstract class ItemRendererHandMixin {

    @Shadow
    @Final
    private Minecraft mc;

    @Shadow
    private ItemStack itemToRender;

    @Shadow
    private float equippedProgress;

    @Shadow
    private float prevEquippedProgress;

    @Unique
    private boolean kunftig$placed;

    /** Arms of the map already drawn this time. */
    @Unique
    private int kunftig$arms;

    @Inject(method = "renderItemInFirstPerson", at = @At("HEAD"))
    private void kunftig$start(float partial, CallbackInfo ci) {
        kunftig$arms = 0;
    }

    @Inject(
        method = "renderItemInFirstPerson",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/ItemRenderer;renderItem(Lnet/minecraft/entity/EntityLivingBase;Lnet/minecraft/item/ItemStack;ILnet/minecraftforge/client/IItemRenderer$ItemRenderType;)V",
            remap = false),
        require = 0)
    private void kunftig$place(float partial, CallbackInfo ci) {
        Matrix matrix = HandPlacer.place(mc.thePlayer, itemToRender, partial);
        kunftig$placed = matrix != null;
        if (matrix != null) {
            GL11.glPushMatrix();
            GL11.glEnable(GL11.GL_NORMALIZE); // the drawn bow and the thin plates are scaled unevenly
            HandPlacer.multiply(matrix);
        }
    }

    @Inject(
        method = "renderItemInFirstPerson",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/ItemRenderer;renderItem(Lnet/minecraft/entity/EntityLivingBase;Lnet/minecraft/item/ItemStack;ILnet/minecraftforge/client/IItemRenderer$ItemRenderType;)V",
            shift = At.Shift.AFTER,
            remap = false),
        require = 0)
    private void kunftig$placeBack(float partial, CallbackInfo ci) {
        if (kunftig$placed) {
            kunftig$placed = false;
            GL11.glDisable(GL11.GL_NORMALIZE);
            GL11.glPopMatrix();
        }
    }

    @Unique
    private double kunftig$height(float partial) {
        return prevEquippedProgress + (equippedProgress - prevEquippedProgress) * partial;
    }

    @Unique
    private static double kunftig$pitch(EntityClientPlayerMP player, float partial) {
        return player.prevRotationPitch + (player.rotationPitch - player.prevRotationPitch) * partial;
    }

    @Inject(
        method = "renderItemInFirstPerson",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/RenderPlayer;renderFirstPersonArm(Lnet/minecraft/entity/player/EntityPlayer;)V",
            ordinal = 0),
        require = 0)
    private void kunftig$mapArm(float partial, CallbackInfo ci) {
        if (!HandPlacer.on()) {
            return;
        }
        EntityClientPlayerMP player = mc.thePlayer;
        boolean first = kunftig$arms++ == 0;
        Matrix matrix = HandTransform
            .mapArm(first, player.getSwingProgress(partial), kunftig$pitch(player, partial), kunftig$height(partial));
        if (player.isInvisible()) {
            matrix.scale(0.0D); // only the map is seen
        }
        HandPlacer.multiply(matrix);
        if (!first) {
            GL11.glFrontFace(GL11.GL_CW);
        }
    }

    @Inject(
        method = "renderItemInFirstPerson",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/RenderPlayer;renderFirstPersonArm(Lnet/minecraft/entity/player/EntityPlayer;)V",
            ordinal = 0,
            shift = At.Shift.AFTER),
        require = 0)
    private void kunftig$mapArmDone(float partial, CallbackInfo ci) {
        if (kunftig$arms > 1) {
            GL11.glFrontFace(GL11.GL_CCW);
        }
    }

    @Inject(
        method = "renderItemInFirstPerson",
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/client/renderer/ItemRenderer;RES_MAP_BACKGROUND:Lnet/minecraft/util/ResourceLocation;"),
        require = 0)
    private void kunftig$mapPaper(float partial, CallbackInfo ci) {
        if (HandPlacer.on()) {
            EntityClientPlayerMP player = mc.thePlayer;
            HandPlacer.multiply(
                HandTransform.mapPaper(
                    player.getSwingProgress(partial),
                    kunftig$pitch(player, partial),
                    kunftig$height(partial)));
        }
    }

    /** The water's texture over the screen is much fainter since 1.13. */
    @ModifyArg(
        method = "renderWarpedTextureOverlay",
        at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glColor4f(FFFF)V", ordinal = 0, remap = false),
        index = 3,
        require = 0)
    private float kunftig$clearWater(float alpha) {
        return CameraMotion.on() ? 0.1F : alpha;
    }
}
