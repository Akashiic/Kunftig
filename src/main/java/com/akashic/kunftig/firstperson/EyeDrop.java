package com.akashic.kunftig.firstperson;

/**
 * How far a sneaking player's eyes come down: 0.35 of a block in 1.21.1 (1.62 to 1.27), next to nothing in 1.7.10.
 * Each player has one, on each side; it keeps what it added to the eye height the game and other mods set.
 */
public final class EyeDrop {

    public static final float SNEAKING = 0.35F;
    /** What 1.7.10's client lowers itself by. */
    public static final float OLD_SNEAKING = 0.08F;

    /** Implemented by every player. */
    public interface Holder {

        EyeDrop kunftig$eyeDrop();
    }

    private float base;
    private float added;

    /**
     * The eye height to have from now on.
     *
     * @param now   the one there is
     * @param extra what to add to the one others set
     */
    public float apply(float now, float extra) {
        if (added == 0.0F || now != base + added) {
            base = now; // someone else's, or not touched yet
        }
        added = extra;
        return base + added;
    }

    public float added() {
        return added;
    }
}
