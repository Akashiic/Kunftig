package com.akashic.kunftig.firstperson;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CameraMathTest {

    @Test
    void theEyesComeBackToWhereTheyWere() {
        EyeDrop drop = new EyeDrop();
        float eyes = 1.62F;
        for (int i = 0; i < 1000; i++) {
            eyes = drop.apply(eyes, -EyeDrop.SNEAKING);
            assertEquals(1.27F, eyes, 1.0E-6F);
            eyes = drop.apply(eyes, 0.0F);
        }
        assertEquals(1.62F, eyes);
    }

    @Test
    void anotherModsEyeHeightIsKept() {
        EyeDrop drop = new EyeDrop();
        drop.apply(1.62F, -0.35F);
        assertEquals(0.45F, drop.apply(0.8F, -0.35F), 1.0E-6F); // shrunk while sneaking
        assertEquals(0.8F, drop.apply(0.8F - 0.35F, 0.0F), 1.0E-6F);
    }

    @Test
    void theCinematicCameraTurnsAsMuchAsTheMouse() {
        SmoothDouble smooth = new SmoothDouble();
        double turned = smooth.next(100.0D, 0.1D);
        assertEquals(5.0D, turned, 1.0E-9D); // half of the way counts at first
        for (int i = 0; i < 400; i++) {
            turned += smooth.next(0.0D, 0.1D);
        }
        assertEquals(100.0D, turned, 1.0E-3D);
    }
}
