package com.akashic.kunftig.mixin.mixins.names;

import net.minecraft.network.play.server.S3EPacketTeams;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The team packet's fields (its getters are only in the client's jar). */
@Mixin(S3EPacketTeams.class)
public interface S3EPacketTeamsAccessor {

    @Accessor("field_149320_a")
    String kunftig$team();

    @Accessor("field_149319_c")
    String kunftig$prefix();

    @Accessor("field_149316_d")
    String kunftig$suffix();

    @Accessor("field_149314_f")
    int kunftig$mode();
}
