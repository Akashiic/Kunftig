package com.akashic.kunftig.mixin.mixins.names;

import net.minecraft.network.play.server.S3EPacketTeams;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import com.akashic.kunftig.names.NameServer;

/**
 * A team's prefix and suffix are cut to what the client reads only as they are written: until then the packet holds
 * them whole, and vanilla's client is never disconnected by a long one.
 */
@Mixin(S3EPacketTeams.class)
public abstract class S3EPacketTeamsMixin {

    private static final String WRITE = "Lnet/minecraft/network/PacketBuffer;writeStringToBuffer(Ljava/lang/String;)V";

    @ModifyArg(method = "writePacketData", at = @At(value = "INVOKE", target = WRITE, ordinal = 2))
    private String kunftig$prefix(String prefix) {
        return NameServer.fitPrefix(prefix);
    }

    @ModifyArg(method = "writePacketData", at = @At(value = "INVOKE", target = WRITE, ordinal = 3))
    private String kunftig$suffix(String suffix) {
        return NameServer.fitSuffix(suffix);
    }
}
