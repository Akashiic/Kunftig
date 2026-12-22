package com.akashic.kunftig.mixin.mixins.combat;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.play.client.C0APacketAnimation;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.akashic.kunftig.combat.AttackCharge;

/** The player's arm swing restarts the attack charge ({@code handlePunch} of 1.9+). */
@Mixin(NetHandlerPlayServer.class)
public abstract class NetHandlerPlayServerChargeMixin {

    @Shadow
    public EntityPlayerMP playerEntity;

    @Inject(method = "processAnimation", at = @At("HEAD"))
    private void kunftig$chargeSwing(C0APacketAnimation packet, CallbackInfo ci) {
        AttackCharge charge = AttackCharge.of(playerEntity);
        if (charge != null && packet.func_149421_d() == 1) {
            charge.swing();
        }
    }
}
