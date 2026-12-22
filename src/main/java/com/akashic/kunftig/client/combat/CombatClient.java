package com.akashic.kunftig.client.combat;

import net.minecraft.client.Minecraft;

import com.akashic.kunftig.client.firstperson.CameraMotion;
import com.akashic.kunftig.combat.ChargeRule;
import com.akashic.kunftig.combat.CombatWire;
import com.akashic.kunftig.combat.WeaponDamage;

/** The server's words on {@link CombatWire#CHANNEL}, in the client's thread. */
public final class CombatClient {

    private CombatClient() {}

    /** A new connection: 1.7.10's rules until the server says otherwise. */
    public static void joined() {
        CameraMotion.hurtFrom(0.0F);
        rules(0);
    }

    public static void receive(byte[] payload) {
        CombatWire.Message message = CombatWire.read(payload);
        if (message == null || Minecraft.getMinecraft().theWorld == null && message.op != CombatWire.RULES) {
            return;
        }
        switch (message.op) {
            case CombatWire.RULES:
                rules(message.value);
                break;
            case CombatWire.SWEEP:
                CombatParticle.sweep(message.x, message.y, message.z);
                break;
            case CombatWire.HURT:
                CameraMotion.hurtFrom(message.yaw);
                break;
            default:
                CombatParticle.hearts(message.x, message.y, message.z, message.value);
        }
    }

    private static void rules(int bits) {
        CameraMotion.serverLowersEyes((bits & CombatWire.RULE_SNEAK_EYES) != 0);
        ChargeRule.setClient((bits & CombatWire.RULE_CHARGE) != 0);
        // A world of this computer has its server in here too, and the items are the same objects.
        if (!Minecraft.getMinecraft()
            .isIntegratedServerRunning()) {
            WeaponDamage.apply((bits & CombatWire.RULE_DAMAGE) != 0);
        }
    }
}
