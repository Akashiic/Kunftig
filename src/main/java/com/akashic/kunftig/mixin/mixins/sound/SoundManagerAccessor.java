package com.akashic.kunftig.mixin.mixins.sound;

import java.util.Map;

import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.SoundManager;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SoundManager.class)
public interface SoundManagerAccessor {

    @Accessor("loaded")
    boolean kunftig$isLoaded();

    /** Each playing sound and the name of its source in the sound engine. */
    @Accessor("invPlayingSounds")
    Map<ISound, String> kunftig$getInvPlayingSounds();
}
