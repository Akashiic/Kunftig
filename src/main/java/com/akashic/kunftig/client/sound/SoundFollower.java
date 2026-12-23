package com.akashic.kunftig.client.sound;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.SoundManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import com.akashic.kunftig.Kunftig;
import com.akashic.kunftig.mixin.mixins.sound.SoundHandlerAccessor;
import com.akashic.kunftig.mixin.mixins.sound.SoundManagerAccessor;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import paulscode.sound.SoundSystem;

/**
 * Moves the sounds of {@link EntitySound} every frame. The game moves a sound 20 times a second but the listener every
 * frame, so at speed a sound that only follows by the tick jumps up to a block around the player. Client thread.
 */
public final class SoundFollower {

    public static final SoundFollower INSTANCE = new SoundFollower();

    /** Sounds moved every frame; older ones still move once per tick. */
    private static final int MAX_FOLLOWED = 64;

    private final List<EntitySound> playing = new ArrayList<>();
    private Field systemField;
    private boolean failed;

    private SoundFollower() {}

    public static boolean disabled() {
        return Boolean.getBoolean("kunftig.sounds.disable");
    }

    public boolean play(ResourceLocation name, Entity entity, float volume, float pitch) {
        if (disabled()) {
            return false;
        }
        EntitySound sound = new EntitySound(name, entity, volume, pitch);
        Minecraft.getMinecraft()
            .getSoundHandler()
            .playSound(sound);
        if (playing.size() >= MAX_FOLLOWED) {
            playing.remove(0);
        }
        playing.add(sound);
        return true;
    }

    /** After the game placed the listener for this frame. */
    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START || playing.isEmpty() || failed) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null) {
            playing.clear();
            return;
        }
        SoundManager manager = ((SoundHandlerAccessor) mc.getSoundHandler()).kunftig$getSndManager();
        if (manager == null || !((SoundManagerAccessor) manager).kunftig$isLoaded()) {
            return;
        }
        SoundSystem system;
        try {
            system = system(manager);
        } catch (ReflectiveOperationException | RuntimeException e) {
            failed = true;
            Kunftig.LOG.warn("Sounds on entities move once per tick only: {}", e.toString());
            return;
        }
        if (system == null) {
            return;
        }
        Map<ISound, String> channels = ((SoundManagerAccessor) manager).kunftig$getInvPlayingSounds();
        for (Iterator<EntitySound> it = playing.iterator(); it.hasNext();) {
            EntitySound sound = it.next();
            String channel = channels.get(sound);
            // Not in the map: it finished, or never started (volume 0).
            if (channel == null || !sound.following()) {
                it.remove();
                continue;
            }
            if (sound.moving()) {
                double[] at = sound.drawnAt(event.renderTickTime);
                system.setPosition(channel, (float) at[0], (float) at[1], (float) at[2]);
            }
        }
    }

    /**
     * {@code SoundManager.sndSystem}, found by type: its class is private to the game, so an accessor cannot name it.
     */
    private SoundSystem system(SoundManager manager) throws ReflectiveOperationException {
        if (systemField == null) {
            for (Field field : SoundManager.class.getDeclaredFields()) {
                if (SoundSystem.class.isAssignableFrom(field.getType())) {
                    field.setAccessible(true);
                    systemField = field;
                    break;
                }
            }
            if (systemField == null) {
                throw new NoSuchFieldException("SoundManager has no SoundSystem");
            }
        }
        return (SoundSystem) systemField.get(manager);
    }
}
