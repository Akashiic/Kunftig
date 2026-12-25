package com.akashic.kunftig.firstperson;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CameraWireTest {

    @Test
    void rules() {
        CameraWire.Message message = CameraWire.read(CameraWire.rules(CameraWire.RULE_SNEAK_EYES));
        assertEquals(CameraWire.RULES, message.op);
        assertEquals(CameraWire.RULE_SNEAK_EYES, message.rules);
    }

    @Test
    void theSideOfAHit() {
        assertEquals(-135.5F, CameraWire.read(CameraWire.hurt(-135.5F)).yaw);
        assertNull(CameraWire.read(CameraWire.hurt(Float.NaN)));
        assertNull(CameraWire.read(new byte[] { CameraWire.HURT, 1, 2 }));
    }

    @Test
    void theAnswerOfTheClient() {
        assertTrue(CameraWire.isSneakEyes(CameraWire.sneakEyes()));
        assertFalse(CameraWire.isSneakEyes(CameraWire.rules(1)));
    }

    @Test
    void whatIsNotOneIsIgnored() {
        assertNull(CameraWire.read(null));
        assertNull(CameraWire.read(new byte[0]));
        assertNull(CameraWire.read(new byte[] { 9, 1 }));
        // The sweep and the hearts, from a server with a version that had the attack charge.
        assertNull(CameraWire.read(new byte[25]));
        byte[] sweep = new byte[25];
        sweep[0] = 2;
        assertNull(CameraWire.read(sweep));
    }
}
