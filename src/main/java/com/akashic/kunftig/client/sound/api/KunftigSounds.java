package com.akashic.kunftig.client.sound.api;

import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import com.akashic.kunftig.client.sound.SoundFollower;
import com.akashic.kunftig.sound.HeardPosition;

/**
 * Sounds that stay on an entity, as in Minecraft 1.21.1, for other Forge mods. Client only, client thread.
 * <p>
 * A mod whose sound goes through the game's sound engine uses {@link #play}. One with OpenAL sources of its own (a
 * radio's stream) asks {@link #position} every frame and moves its source there; the source is never stopped or made
 * again because it moved.
 * <p>
 * Kunftig may be missing or older than this class: call it only from a class loaded after checking for it.
 */
public final class KunftigSounds {

    private KunftigSounds() {}

    /** False when the player turned this off ({@code -Dkunftig.sounds.disable=true}): {@link #play} does nothing. */
    public static boolean available() {
        return !SoundFollower.disabled();
    }

    /**
     * Where an entity is heard this frame: its feet, at the place where it is drawn. The game also places the listener
     * by the frame, so a sound put here does not shake beside a player who walks along.
     *
     * @param partialTicks the frame's {@code renderTickTime}
     * @param out          receives x, y and z
     */
    public static void position(Entity entity, float partialTicks, double[] out) {
        out[0] = HeardPosition.between(entity.prevPosX, entity.posX, partialTicks);
        out[1] = HeardPosition.feet(entity.prevPosY, entity.posY, entity.boundingBox.minY, partialTicks);
        out[2] = HeardPosition.between(entity.prevPosZ, entity.posZ, partialTicks);
    }

    /**
     * Plays a {@code sounds.json} event on an entity. It follows the entity to the end, and finishes where the entity
     * was last if that leaves the world.
     *
     * @return false when nothing was played because this is turned off
     */
    public static boolean play(ResourceLocation sound, Entity entity, float volume, float pitch) {
        return SoundFollower.INSTANCE.play(sound, entity, volume, pitch);
    }
}
