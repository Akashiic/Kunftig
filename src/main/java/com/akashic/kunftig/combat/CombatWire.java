package com.akashic.kunftig.combat;

import java.nio.ByteBuffer;

/**
 * What the server tells Kunftig clients about combat, on {@link #CHANNEL}: an op, then its fields (big-endian).
 * No Minecraft state in here.
 */
public final class CombatWire {

    public static final String CHANNEL = "kunftig:combat";
    /** On join: a byte of {@code RULE_*} bits. */
    public static final byte RULES = 1;
    /** A sword's sweep: its place. */
    public static final byte SWEEP = 2;
    /** The hearts a strong hit takes out: their place and how many. */
    public static final byte HEARTS = 3;

    /** The attack charge weighs on the damage. */
    public static final int RULE_CHARGE = 1;
    /** The game's weapons do 1.21.1's damage. */
    public static final int RULE_DAMAGE = 2;

    private static final int PLACE = 3 * Double.BYTES;

    /** A message read; the fields its op does not have are 0. */
    public static final class Message {

        public final byte op;
        public final int value;
        public final double x;
        public final double y;
        public final double z;

        Message(byte op, int value, double x, double y, double z) {
            this.op = op;
            this.value = value;
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    private CombatWire() {}

    public static byte[] rules(int bits) {
        return new byte[] { RULES, (byte) bits };
    }

    public static byte[] sweep(double x, double y, double z) {
        return place(ByteBuffer.allocate(1 + PLACE), SWEEP, x, y, z).array();
    }

    public static byte[] hearts(double x, double y, double z, int count) {
        return place(ByteBuffer.allocate(1 + PLACE + Short.BYTES), HEARTS, x, y, z)
            .putShort((short) Math.min(count, Short.MAX_VALUE))
            .array();
    }

    private static ByteBuffer place(ByteBuffer out, byte op, double x, double y, double z) {
        return out.put(op)
            .putDouble(x)
            .putDouble(y)
            .putDouble(z);
    }

    /** Null when it is none of these, or cut short. */
    public static Message read(byte[] payload) {
        if (payload == null || payload.length < 2) {
            return null;
        }
        ByteBuffer in = ByteBuffer.wrap(payload);
        byte op = in.get();
        if (op == RULES) {
            return new Message(op, in.get(), 0.0D, 0.0D, 0.0D);
        }
        int size = op == SWEEP ? PLACE : PLACE + Short.BYTES;
        if (op != SWEEP && op != HEARTS || in.remaining() < size) {
            return null;
        }
        double x = in.getDouble();
        double y = in.getDouble();
        double z = in.getDouble();
        return new Message(op, op == HEARTS ? in.getShort() : 0, x, y, z);
    }
}
