package com.akashic.kunftig.mixin.mixins.combat;

import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.util.MovingObjectPosition;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.akashic.kunftig.client.combat.AttackIndicator;

/** A click on nothing restarts the attack charge ({@code Minecraft#startAttack} of 1.9+, the MISS case). */
@Mixin(Minecraft.class)
public abstract class MinecraftChargeMixin {

    @Shadow
    public MovingObjectPosition objectMouseOver;

    @Shadow
    public WorldClient theWorld;

    @Inject(
        method = "func_147116_af",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/EntityClientPlayerMP;swingItem()V"))
    private void kunftig$missRestartsCharge(CallbackInfo ci) {
        MovingObjectPosition over = objectMouseOver;
        if (over == null) {
            return;
        }
        boolean air = over.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK
            && theWorld.getBlock(over.blockX, over.blockY, over.blockZ)
                .getMaterial() == Material.air;
        if (air || over.typeOfHit == MovingObjectPosition.MovingObjectType.MISS) {
            AttackIndicator.restart();
        }
    }
}
