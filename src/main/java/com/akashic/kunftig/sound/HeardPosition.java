package com.akashic.kunftig.sound;

/** Where something that moves is heard between two ticks: exactly where it is drawn. Pure. */
public final class HeardPosition {

    private HeardPosition() {}

    /** Along one axis, {@code partialTicks} (0 to 1) into the current tick. */
    public static double between(double previous, double current, float partialTicks) {
        return previous + (current - previous) * partialTicks;
    }

    /**
     * The feet's height. {@code posY} is not always at the feet (the client's own player keeps it at the eyes), so
     * the distance to the bottom of the bounding box comes off it.
     */
    public static double feet(double previousY, double currentY, double boxBottom, float partialTicks) {
        return between(previousY, currentY, partialTicks) - (currentY - boxBottom);
    }
}
