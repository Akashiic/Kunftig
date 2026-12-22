package com.akashic.kunftig.mixin.mixins.firstperson;

import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityClientPlayerMP;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.entity.EntityLivingBase;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.akashic.kunftig.KunftigConfig;
import com.akashic.kunftig.client.firstperson.CameraMotion;

/**
 * The camera of Minecraft 1.21.1 ({@code Camera} and {@code GameRenderer}) where 1.7.10's differs. Nothing here is
 * required: with another mod's camera in the way, that part stays as it is.
 */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererCameraMixin {

    @Shadow
    private Minecraft mc;

    @Shadow
    private int debugViewDirection;

    @Shadow
    private float smoothCamYaw;

    @Shadow
    private float smoothCamPitch;

    /** What of this tick's mouse movement (which vanilla adds up in the fields above) was already used. */
    @Unique
    private float kunftig$usedYaw;

    @Unique
    private float kunftig$usedPitch;

    @Unique
    private float kunftig$partial;

    @Inject(method = "updateRenderer", at = @At("HEAD"))
    private void kunftig$tickCamera(CallbackInfo ci) {
        CameraMotion.INSTANCE.tick();
    }

    @Inject(method = "updateRenderer", at = @At("RETURN"))
    private void kunftig$mouseOfTheTick(CallbackInfo ci) {
        kunftig$usedYaw = smoothCamYaw;
        kunftig$usedPitch = smoothCamPitch;
    }

    @Inject(method = "orientCamera", at = @At("HEAD"))
    private void kunftig$keepPartial(float partial, CallbackInfo ci) {
        kunftig$partial = partial;
    }

    /** The eyes come down smoothly to sneak ({@code Camera#eyeHeight}). */
    @Redirect(
        method = "orientCamera",
        at = @At(value = "FIELD", target = "Lnet/minecraft/entity/EntityLivingBase;yOffset:F", ordinal = 0),
        require = 0)
    private float kunftig$eyes(EntityLivingBase viewer) {
        return viewer.yOffset + CameraMotion.INSTANCE.lower(viewer, kunftig$partial);
    }

    /** 1.7.10 has the camera a tenth of a block behind the eyes. */
    @ModifyArg(
        method = "orientCamera",
        at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glTranslatef(FFF)V", ordinal = 3, remap = false),
        index = 2,
        require = 0)
    private float kunftig$atTheEyes(float z) {
        return CameraMotion.on() && z == -0.1F ? 0.0F : z;
    }

    /** 1.7.10 nods with every jump and fall. */
    @ModifyArg(
        method = "setupViewBobbing",
        at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glRotatef(FFFF)V", ordinal = 2, remap = false),
        index = 0,
        require = 0)
    private float kunftig$noNod(float pitch) {
        return CameraMotion.on() ? 0.0F : pitch;
    }

    @Redirect(
        method = "hurtCameraEffect",
        at = @At(value = "FIELD", target = "Lnet/minecraft/entity/EntityLivingBase;attackedAtYaw:F"),
        require = 0)
    private float kunftig$hurtSide(EntityLivingBase viewer) {
        return CameraMotion.hurtYaw(viewer, viewer.attackedAtYaw);
    }

    @ModifyArg(
        method = "hurtCameraEffect",
        at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glRotatef(FFFF)V", ordinal = 2, remap = false),
        index = 0,
        require = 0)
    private float kunftig$damageTilt(float roll) {
        return CameraMotion.on() ? roll * KunftigConfig.damageTilt : roll;
    }

    /** Lava narrows the view like water. */
    @Inject(method = "getFOVModifier", at = @At("RETURN"), cancellable = true, require = 0)
    private void kunftig$lavaFov(float partial, boolean settings, CallbackInfoReturnable<Float> cir) {
        if (CameraMotion.on() && debugViewDirection <= 0
            && ActiveRenderInfo.getBlockAtEntityViewpoint(mc.theWorld, mc.renderViewEntity, partial)
                .getMaterial() == Material.lava) {
            cir.setReturnValue(cir.getReturnValueF() * 60.0F / 70.0F);
        }
    }

    /** The cinematic camera (F8): filtered at each frame, not at each tick. Only its branch comes first. */
    @Redirect(
        method = "updateCameraAndRender",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/entity/EntityClientPlayerMP;setAngles(FF)V",
            ordinal = 0),
        require = 0)
    private void kunftig$cinematic(EntityClientPlayerMP player, float yaw, float pitch) {
        if (!CameraMotion.on()) {
            player.setAngles(yaw, pitch);
            return;
        }
        double[] turn = CameraMotion.INSTANCE
            .cinematic(smoothCamYaw - kunftig$usedYaw, smoothCamPitch - kunftig$usedPitch);
        kunftig$usedYaw = smoothCamYaw;
        kunftig$usedPitch = smoothCamPitch;
        player.setAngles((float) turn[0], (float) (mc.gameSettings.invertMouse ? -turn[1] : turn[1]));
    }
}
