package com.akashic.kunftig.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

class CombatWireTest {

    @Test
    void rules() {
        CombatWire.Message message = CombatWire.read(CombatWire.rules(CombatWire.RULE_CHARGE | CombatWire.RULE_DAMAGE));
        assertEquals(CombatWire.RULES, message.op);
        assertEquals(3, message.value);
    }

    @Test
    void places() {
        CombatWire.Message sweep = CombatWire.read(CombatWire.sweep(1.5D, 64.0D, -3.25D));
        assertEquals(CombatWire.SWEEP, sweep.op);
        assertEquals(-3.25D, sweep.z);
        CombatWire.Message hearts = CombatWire.read(CombatWire.hearts(1.5D, 64.0D, -3.25D, 1_000_000));
        assertEquals(CombatWire.HEARTS, hearts.op);
        assertEquals(64.0D, hearts.y);
        assertEquals(Short.MAX_VALUE, hearts.value);
    }

    @Test
    void theSideOfAHit() {
        assertEquals(-135.5F, CombatWire.read(CombatWire.hurt(-135.5F)).yaw);
        assertNull(CombatWire.read(CombatWire.hurt(Float.NaN)));
        assertNull(CombatWire.read(new byte[] { CombatWire.HURT, 1, 2 }));
        assertTrue(CombatWire.isSneakEyes(CombatWire.sneakEyes()));
        assertFalse(CombatWire.isSneakEyes(CombatWire.rules(1)));
    }

    @Test
    void whatIsNotOneIsIgnored() {
        byte[] hearts = CombatWire.hearts(0.0D, 0.0D, 0.0D, 3);
        assertNull(CombatWire.read(null));
        assertNull(CombatWire.read(new byte[0]));
        assertNull(CombatWire.read(new byte[] { 9, 1 }));
        assertNull(CombatWire.read(Arrays.copyOf(hearts, hearts.length - 1)));
    }
}
