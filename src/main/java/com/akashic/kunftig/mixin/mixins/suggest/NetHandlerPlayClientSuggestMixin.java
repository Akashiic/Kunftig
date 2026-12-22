package com.akashic.kunftig.mixin.mixins.suggest;

import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.network.play.server.S01PacketJoinGame;
import net.minecraft.network.play.server.S3APacketTabComplete;
import net.minecraft.network.play.server.S3FPacketCustomPayload;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.akashic.kunftig.client.suggest.SuggestClient;
import com.akashic.kunftig.suggest.SuggestWire;

/** The suggestions channel, and the answers to the Tab packets that the suggestions sent. */
@Mixin(NetHandlerPlayClient.class)
public abstract class NetHandlerPlayClientSuggestMixin {

    @Inject(method = "handleJoinGame", at = @At("TAIL"))
    private void kunftig$suggestJoinGame(S01PacketJoinGame packet, CallbackInfo ci) {
        SuggestClient.INSTANCE.onJoinGame((NetHandlerPlayClient) (Object) this);
    }

    @Inject(method = "handleCustomPayload", at = @At("HEAD"), cancellable = true)
    private void kunftig$suggestPayload(S3FPacketCustomPayload packet, CallbackInfo ci) {
        if (SuggestWire.CHANNEL.equals(packet.func_149169_c())) {
            SuggestClient.INSTANCE.onPayload(packet.func_149168_d());
            ci.cancel();
        }
    }

    @Inject(method = "handleTabComplete", at = @At("HEAD"), cancellable = true)
    private void kunftig$tabComplete(S3APacketTabComplete packet, CallbackInfo ci) {
        if (SuggestClient.INSTANCE.onTabComplete(packet.func_149630_c())) {
            ci.cancel();
        }
    }
}
