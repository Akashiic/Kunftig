package com.akashic.kunftig.mixin.mixins.combat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemRenderer;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.akashic.kunftig.client.combat.AttackIndicator;

/**
 * The hand sinks after an attack and rises with the charge, as in {@code ItemInHandRenderer#tick} of Minecraft 1.21.1
 * (current versions do it only for a change of item).
 */
@Mixin(ItemRenderer.class)
public abstract class ItemRendererChargeMixin {

    @Shadow
    @Final
    private Minecraft mc;

    @Shadow
    private float equippedProgress;

    @Shadow
    private float prevEquippedProgress;

    @Inject(method = "updateEquippedItem", at = @At("RETURN"))
    private void kunftig$riseWithCharge(CallbackInfo ci) {
        // Only the main hand: a mod's off hand may have a renderer of its own.
        if (mc.entityRenderer == null || mc.entityRenderer.itemRenderer != (Object) this) {
            return;
        }
        // Vanilla lowers the hand only while it changes items, and that stays as it is.
        boolean sameItem = equippedProgress > 0.0F && equippedProgress >= prevEquippedProgress;
        if (sameItem) {
            equippedProgress = AttackIndicator.handHeight(prevEquippedProgress);
        }
    }
}
