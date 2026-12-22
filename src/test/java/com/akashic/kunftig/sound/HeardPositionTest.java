package com.akashic.kunftig.sound;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class HeardPositionTest {

    @Test
    void goesFromOneTickToTheNext() {
        assertEquals(10.0, HeardPosition.between(10.0, 11.1, 0.0F), 1e-9);
        assertEquals(10.55, HeardPosition.between(10.0, 11.1, 0.5F), 1e-6);
        assertEquals(11.1, HeardPosition.between(10.0, 11.1, 1.0F), 1e-9);
    }

    @Test
    void feetOfAPlayerWhosePositionIsAtTheEyes() {
        // The client's own player: posY 65.62, box from 64. Rising 0.4 in this tick.
        assertEquals(63.8, HeardPosition.feet(65.22, 65.62, 64.0, 0.5F), 1e-6);
    }

    @Test
    void feetOfAnyOtherEntity() {
        assertEquals(64.0, HeardPosition.feet(64.0, 64.0, 64.0, 0.3F), 1e-9);
    }
}
