package com.akashic.kunftig.firstperson;

/**
 * Where the first-person hand holds things in Minecraft 1.21.1 ({@code ItemInHandRenderer} and the {@code display} of
 * the item models), as what is left to apply over 1.7.10's own transforms: the game's code, and every mod that hooks
 * it, still runs, and the result lands where 1.21.1 would put it. No Minecraft state in here.
 * <p>
 * Every result goes right before the item is drawn, after {@code ItemRenderer#renderItemInFirstPerson} has placed it.
 */
public final class HandTransform {

    /** How the item is drawn, and so which display of 1.21.1 it takes. */
    public enum Shape {
        /** {@code item/generated} and {@code item/handheld}, the same in the first person. */
        FLAT,
        /** {@code item/handheld_rod}. */
        ROD,
        /** {@code block/block}. */
        BLOCK
    }

    /** What the hand is doing with the item. */
    public enum Use {
        NOTHING,
        /** Eating, drinking and whatever has no pose of its own: the swing is not shown. */
        HOLD,
        BLOCK,
        BOW
    }

    private static final double PIXEL = 1.0D / 16.0D;

    private HandTransform() {}

    /**
     * @param swing     progress of the swing, 0 to 1
     * @param drawn     ticks the bow has been drawn
     * @param turned    whether 1.7.10 turns the item around ({@code shouldRotateAroundWhenRendering})
     * @param blockYaw  degrees between 1.7.10's drawing of the block and 1.21.1's model
     * @param blockLift height added to the block, in its own units
     */
    public static Matrix item(Shape shape, Use use, double swing, double drawn, boolean turned, double blockYaw,
        double blockLift) {
        Matrix out = vanillaHand(use, swing, drawn, turned).inverse()
            .multiply(modernHand(use, swing, drawn));
        if (shape == Shape.BLOCK) {
            return out.rotateY(45.0D)
                .scale(0.4D)
                .translate(0.0D, blockLift, 0.0D)
                .rotateY(blockYaw);
        }
        if (shape == Shape.ROD) {
            display(out, 0.0D, 1.6D, 0.8D, 90.0D);
        } else {
            display(out, 1.13D, 3.2D, 1.13D, -90.0D);
        }
        // 1.7.10 draws the icon mirrored, from 0 back to -1/16; the model has it in the middle of its block.
        return out.translate(-0.5D, -0.5D, -0.5D)
            .translate(1.0D, 0.0D, 7.5D * PIXEL)
            .rotateY(180.0D)
            .multiply(vanillaIcon().inverse());
    }

    private static void display(Matrix m, double x, double y, double z, double yaw) {
        m.translate(x * PIXEL, y * PIXEL, z * PIXEL)
            .rotateY(yaw)
            .rotateZ(25.0D)
            .scale(0.68D);
    }

    private static double swingTurn(double swing) {
        return Math.sin(swing * swing * Math.PI);
    }

    private static double swingReach(double swing) {
        return Math.sin(Math.sqrt(swing) * Math.PI);
    }

    /** 0 to 1, how far the bow is drawn. */
    static double pull(double drawn) {
        double seconds = drawn / 20.0D;
        return Math.min(1.0D, (seconds * seconds + seconds * 2.0D) / 3.0D);
    }

    /** 1.7.10's, from where the hand is to where the item is drawn. */
    static Matrix vanillaHand(Use use, double swing, double drawn, boolean turned) {
        double reach = swingReach(swing);
        Matrix m = new Matrix().rotateY(45.0D)
            .rotateY(-20.0D * swingTurn(swing))
            .rotateZ(-20.0D * reach)
            .rotateX(-80.0D * reach)
            .scale(0.4D);
        if (use == Use.BLOCK) {
            m.translate(-0.5D, 0.2D, 0.0D)
                .rotateY(30.0D)
                .rotateX(-80.0D)
                .rotateY(60.0D);
        } else if (use == Use.BOW) {
            m.rotateZ(-18.0D)
                .rotateY(-12.0D)
                .rotateX(-8.0D)
                .translate(-0.9D, 0.2D, 0.0D);
            double pull = pull(drawn);
            if (pull > 0.1D) {
                m.translate(0.0D, Math.sin((drawn - 0.1D) * 1.3D) * 0.01D * (pull - 0.1D), 0.0D);
            }
            m.translate(0.0D, 0.0D, pull * 0.1D)
                .rotateZ(-335.0D)
                .rotateY(-50.0D)
                .translate(0.0D, 0.5D, 0.0D)
                .scale(1.0D, 1.0D, 1.0D + pull * 0.2D)
                .translate(0.0D, -0.5D, 0.0D)
                .rotateY(50.0D)
                .rotateZ(335.0D);
        }
        return turned ? m.rotateY(180.0D) : m;
    }

    /** What 1.7.10 does to an icon before drawing it ({@code ItemRenderer#renderItem}). */
    static Matrix vanillaIcon() {
        return new Matrix().translate(0.0D, -0.3D, 0.0D)
            .scale(1.5D)
            .rotateY(50.0D)
            .rotateZ(335.0D)
            .translate(-0.9375D, -0.0625D, 0.0D);
    }

    /** 1.21.1's, from where the hand is to where the model's display starts. */
    static Matrix modernHand(Use use, double swing, double drawn) {
        Matrix m = new Matrix();
        switch (use) {
            case NOTHING:
                double reach = swingReach(swing);
                return m.rotateY(45.0D - 20.0D * swingTurn(swing))
                    .rotateZ(-20.0D * reach)
                    .rotateX(-80.0D * reach)
                    .rotateY(-45.0D);
            case BLOCK:
                // 1.21.1 has no sword that blocks: the pose current versions give to one.
                return m.translate(-0.14142136D, 0.08D, 0.14142136D)
                    .rotateX(-102.25D)
                    .rotateY(13.365D)
                    .rotateZ(78.05D);
            case BOW:
                m.translate(-0.2785682D, 0.18344387D, 0.15731531D)
                    .rotateX(-13.935D)
                    .rotateY(35.3D)
                    .rotateZ(-9.785D);
                double pull = pull(drawn);
                if (pull > 0.1D) {
                    m.translate(0.0D, Math.sin((drawn - 0.1D) * 1.3D) * (pull - 0.1D) * 0.004D, 0.0D);
                }
                return m.translate(0.0D, 0.0D, pull * 0.04D)
                    .scale(1.0D, 1.0D, 1.0D + pull * 0.2D)
                    .rotateY(-45.0D);
            default:
                return m;
        }
    }

    // The map, held with both hands.

    private static double mapTilt(double pitch) {
        double tilt = Math.max(0.0D, Math.min(1.0D, 1.0D - pitch / 45.0D + 0.1D));
        return 0.5D - 0.5D * Math.cos(tilt * Math.PI);
    }

    private static Matrix vanillaMap(double swing, double pitch, double height) {
        double tilt = mapTilt(pitch);
        return new Matrix()
            .translate(
                -0.4D * swingReach(swing),
                0.2D * Math.sin(Math.sqrt(swing) * Math.PI * 2.0D),
                -0.2D * Math.sin(swing * Math.PI))
            .translate(0.0D, 0.04D - (1.0D - height) * 1.2D - tilt * 0.5D, -0.72D)
            .rotateY(90.0D)
            .rotateZ(-85.0D * tilt);
    }

    private static Matrix modernMap(double swing, double pitch, double height) {
        double tilt = mapTilt(pitch);
        return new Matrix().translate(0.0D, 0.1D * Math.sin(swing * Math.PI), -0.4D * swingReach(swing))
            .translate(0.0D, 0.04D - (1.0D - height) * 1.2D - tilt * 0.5D, -0.72D)
            .rotateX(-85.0D * tilt);
    }

    /**
     * One of the arms that hold the map, over 1.7.10's; 1.7.10 only draws the right arm, so the left one comes mirrored
     * (its faces turn the other way).
     *
     * @param first  whether it is the first arm 1.7.10 draws
     * @param height of the hand, 0 to 1
     */
    public static Matrix mapArm(boolean first, double swing, double pitch, double height) {
        double side = first ? -1.0D : 1.0D;
        Matrix vanilla = vanillaMap(swing, pitch, height).translate(0.0D, -0.6D, 1.1D * side)
            .rotateX(-45.0D * side)
            .rotateZ(-90.0D)
            .rotateZ(59.0D)
            .rotateY(-65.0D * side);
        double arm = first ? 1.0D : -1.0D;
        return vanilla.inverse()
            .multiply(modernMap(swing, pitch, height))
            .rotateY(90.0D)
            .rotateY(92.0D)
            .rotateX(45.0D)
            .rotateZ(-41.0D * arm)
            .translate(0.3D * arm, -1.1D, 0.45D)
            .scale(arm, 1.0D, 1.0D);
    }

    /** The map itself, in its pixels, over 1.7.10's. */
    public static Matrix mapPaper(double swing, double pitch, double height) {
        double reach = swingReach(swing);
        Matrix vanilla = vanillaMap(swing, pitch, height).rotateY(-20.0D * swingTurn(swing))
            .rotateZ(-20.0D * reach)
            .rotateX(-80.0D * reach)
            .scale(0.38D)
            .rotateY(90.0D)
            .rotateZ(180.0D)
            .translate(-1.0D, -1.0D, 0.0D)
            .scale(0.015625D);
        return vanilla.inverse()
            .multiply(modernMap(swing, pitch, height))
            .rotateX(20.0D * reach)
            .scale(2.0D)
            .rotateY(180.0D)
            .rotateZ(180.0D)
            .scale(0.38D)
            .translate(-0.5D, -0.5D, 0.0D)
            .scale(0.0078125D);
    }

    /**
     * Where the fishing line leaves the rod ({@code FishingHookRenderer#getPlayerHandPos}), in the view's axes of
     * 1.7.10: x to the left, y up, z ahead.
     */
    public static double[] lineStart(double fov, double aspect) {
        double up = Math.tan(Math.toRadians(fov) / 2.0D) * 0.05D;
        double scale = 960.0D / fov;
        return new double[] { -0.525D * up * aspect * scale, -0.1D * up * scale, 0.05D * scale };
    }
}
