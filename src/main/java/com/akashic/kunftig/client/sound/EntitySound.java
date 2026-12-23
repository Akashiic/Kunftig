package com.akashic.kunftig.client.sound;

import net.minecraft.client.audio.MovingSound;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import com.akashic.kunftig.client.sound.api.KunftigSounds;

/**
 * 1.21.1's {@code EntityBoundSoundInstance}: a sound whose source stays the same and goes where its entity goes. The
 * game moves it once per tick, as 1.21.1 does; {@link SoundFollower} also moves it every frame.
 * <p>
 * Unlike 1.21.1, it is not cut when the entity leaves: it finishes where the entity was last (1.7.10 plays death sounds
 * while the body is being removed).
 */
final class EntitySound extends MovingSound {

    private final Entity entity;
    private final double[] at = new double[3];
    private boolean left;

    EntitySound(ResourceLocation sound, Entity entity, float volume, float pitch) {
        super(sound);
        this.entity = entity;
        this.volume = volume;
        this.field_147663_c = pitch;
        place(1.0F);
    }

    @Override
    public void update() {
        if (!left && (entity.isDead || entity.worldObj == null)) {
            left = true;
        }
        if (!left) {
            place(1.0F);
        }
    }

    private void place(float partialTicks) {
        KunftigSounds.position(entity, partialTicks, at);
        xPosF = (float) at[0];
        yPosF = (float) at[1];
        zPosF = (float) at[2];
    }

    boolean following() {
        return !left;
    }

    /** False for an entity that stood still during the last tick: the tick already put the sound in its place. */
    boolean moving() {
        return entity.prevPosX != entity.posX || entity.prevPosY != entity.posY || entity.prevPosZ != entity.posZ;
    }

    /** Where the sound goes this frame; the array is reused by the next call. */
    double[] drawnAt(float partialTicks) {
        KunftigSounds.position(entity, partialTicks, at);
        return at;
    }
}
