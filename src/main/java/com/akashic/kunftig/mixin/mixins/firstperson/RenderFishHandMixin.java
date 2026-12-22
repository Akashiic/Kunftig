package com.akashic.kunftig.mixin.mixins.firstperson;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.RenderFish;
import net.minecraft.util.Vec3;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.akashic.kunftig.client.firstperson.HandPlacer;
import com.akashic.kunftig.firstperson.EyeDrop;
import com.akashic.kunftig.firstperson.HandTransform;

/**
 * The line leaves the tip of the rod where 1.21.1's hand holds it ({@code FishingHookRenderer}). The 3D rods draw their
 * own.
 */
@Mixin(RenderFish.class)
public abstract class RenderFishHandMixin {

    private static final String DO_RENDER = "doRender(Lnet/minecraft/entity/projectile/EntityFishHook;DDDFF)V";

    /** Used only in the first person: vanilla works out another place for every other view. */
    @Redirect(
        method = DO_RENDER,
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/util/Vec3;createVectorHelper(DDD)Lnet/minecraft/util/Vec3;",
            ordinal = 0),
        require = 0)
    private Vec3 kunftig$tip(double x, double y, double z) {
        if (HandPlacer.on()) {
            Minecraft mc = Minecraft.getMinecraft();
            double[] tip = HandTransform
                .lineStart(mc.gameSettings.fovSetting, (double) mc.displayWidth / Math.max(1, mc.displayHeight));
            return Vec3.createVectorHelper(tip[0], tip[1], tip[2]);
        }
        return Vec3.createVectorHelper(x, y, z);
    }

    /** The last turn of that vector: then come the eyes, lower to sneak. */
    @Redirect(
        method = DO_RENDER,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Vec3;rotateAroundX(F)V", ordinal = 1),
        require = 0)
    private void kunftig$fromTheEyes(Vec3 vector, float angle) {
        vector.rotateAroundX(angle);
        Object player = Minecraft.getMinecraft().thePlayer;
        if (HandPlacer.on() && player instanceof EyeDrop.Holder) {
            vector.yCoord += ((EyeDrop.Holder) player).kunftig$eyeDrop()
                .added();
        }
    }
}
