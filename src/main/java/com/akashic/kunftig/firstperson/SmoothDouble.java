package com.akashic.kunftig.firstperson;

/** {@code SmoothDouble} of Minecraft 1.21.1: the cinematic camera's filter, once a frame. */
public final class SmoothDouble {

    private double target;
    private double done;
    private double last;

    /** The turn to make now, for a mouse movement and a share of what is left (the frame's time by the sensitivity). */
    public double next(double movement, double share) {
        target += movement;
        double left = target - done;
        double eased = last + 0.5D * (left - last);
        double sign = Math.signum(left);
        if (sign * left > sign * last) {
            left = eased;
        }
        last = eased;
        done += left * share;
        return left * share;
    }

    public void reset() {
        target = 0.0D;
        done = 0.0D;
        last = 0.0D;
    }
}
