package com.akashic.kunftig.mixin.mixins.suggest;

import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.play.client.C17PacketCustomPayload;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.akashic.kunftig.suggest.SuggestServer;
import com.akashic.kunftig.suggest.SuggestWire;

/** The suggestions channel on the server (with or without Bukkit: no plugin has to listen to it). */
@Mixin(NetHandlerPlayServer.class)
public abstract class NetHandlerPlayServerSuggestMixin {

    @Inject(method = "processVanilla250Packet", at = @At("HEAD"), cancellable = true)
    private void kunftig$suggestPayload(C17PacketCustomPayload packet, CallbackInfo ci) {
        if (SuggestWire.CHANNEL.equals(packet.func_149559_c())) {
            SuggestServer.INSTANCE.onPayload((NetHandlerPlayServer) (Object) this, packet.func_149558_e());
            ci.cancel();
        }
    }
}
