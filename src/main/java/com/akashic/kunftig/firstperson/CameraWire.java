package com.akashic.kunftig.firstperson;

import java.nio.ByteBuffer;

/**
 * What the camera of 1.21.1 needs from the other side, on {@link #CHANNEL}: an op, then its fields (big-endian). The
 * channel's name and the numbers are from when it also carried the attack charge, now in Et Futurum Chrono: 2 and 3,
 * and
 * the rules 1 and 2, belonged to it and are not used again. No Minecraft state in here.
 */
public final class CameraWire {

    public static final String CHANNEL = "kunftig:combat";
    /** On join: a byte of {@code RULE_*} bits. */
    public static final byte RULES = 1;
    /** Where the hit that hurt the player came from: a float, degrees from where they look (0 is their right). */
    public static final byte HURT = 4;
    /** From the client, after {@link #RULE_SNEAK_EYES}: it lowers its eyes too. A byte, 1. */
    public static final byte SNEAK_EYES = 5;

    /** A sneaking player's eyes come down as in 1.21.1, for the clients that answer {@link #SNEAK_EYES}. */
    public static final int RULE_SNEAK_EYES = 4;

    /** A message read; the fields its op does not have are 0. */
    public static final class Message {

        public final byte op;
        /** {@link #RULES}. */
        public final int rules;
        /** {@link #HURT}. */
        public final float yaw;

        Message(byte op, int rules, float yaw) {
            this.op = op;
            this.rules = rules;
            this.yaw = yaw;
        }
    }

    private CameraWire() {}

    public static byte[] rules(int bits) {
        return new byte[] { RULES, (byte) bits };
    }

    public static byte[] hurt(float yaw) {
        return ByteBuffer.allocate(1 + Float.BYTES)
            .put(HURT)
            .putFloat(yaw)
            .array();
    }

    public static byte[] sneakEyes() {
        return new byte[] { SNEAK_EYES, 1 };
    }

    /** Server: whether a client's payload is {@link #SNEAK_EYES}. */
    public static boolean isSneakEyes(byte[] payload) {
        return payload != null && payload.length == 2 && payload[0] == SNEAK_EYES && payload[1] == 1;
    }

    /** Null when it is none of these, or cut short. */
    public static Message read(byte[] payload) {
        if (payload == null || payload.length < 2) {
            return null;
        }
        ByteBuffer in = ByteBuffer.wrap(payload);
        byte op = in.get();
        if (op == RULES) {
            return new Message(op, in.get(), 0.0F);
        }
        if (op != HURT || in.remaining() < Float.BYTES) {
            return null;
        }
        float yaw = in.getFloat();
        return Float.isNaN(yaw) || Float.isInfinite(yaw) ? null : new Message(op, 0, yaw);
    }
}
