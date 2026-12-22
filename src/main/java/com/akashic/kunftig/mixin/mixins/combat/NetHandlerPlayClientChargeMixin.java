package com.akashic.kunftig.mixin.mixins.combat;

import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.network.play.server.S01PacketJoinGame;
import net.minecraft.network.play.server.S3FPacketCustomPayload;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.akashic.kunftig.combat.ChargeRule;

/** Client: whether this server weighs the attack charge ({@link ChargeRule}). */
@Mixin(NetHandlerPlayClient.class)
public abstract class NetHandlerPlayClientChargeMixin {

    @Inject(method = "handleJoinGame", at = @At("HEAD"))
    private void kunftig$chargeJoinGame(S01PacketJoinGame packet, CallbackInfo ci) {
        ChargeRule.resetClient();
    }

    @Inject(method = "handleCustomPayload", at = @At("HEAD"), cancellable = true)
    private void kunftig$chargePayload(S3FPacketCustomPayload packet, CallbackInfo ci) {
        if (ChargeRule.CHANNEL.equals(packet.func_149169_c())) {
            ChargeRule.receive(packet.func_149168_d());
            ci.cancel();
        }
    }
}
