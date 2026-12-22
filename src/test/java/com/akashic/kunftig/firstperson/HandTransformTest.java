package com.akashic.kunftig.firstperson;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import org.junit.jupiter.api.Test;

import com.akashic.kunftig.firstperson.HandTransform.Shape;
import com.akashic.kunftig.firstperson.HandTransform.Use;

/** 1.7.10's transforms and then ours must land where 1.21.1's chain lands. */
class HandTransformTest {

    private static final double[][] CORNERS = { { 0, 0, 0 }, { 1, 0, 0 }, { 0, 1, 0 }, { 0.3, 0.7, 0.4 } };

    private static void same(Matrix expected, Matrix actual) {
        for (double[] p : CORNERS) {
            assertArrayEquals(expected.apply(p[0], p[1], p[2]), actual.apply(p[0], p[1], p[2]), 1.0E-6D);
        }
    }

    @Test
    void aMatrixUndoesItself() {
        Matrix m = new Matrix().translate(1, 2, 3)
            .rotateX(30)
            .rotateY(-50)
            .rotateZ(110)
            .scale(1, 2, 0.5D);
        same(
            new Matrix(),
            m.inverse()
                .multiply(m));
        assertArrayEquals(
            new double[] { 0, 0, -1 },
            new Matrix().rotateY(90)
                .apply(1, 0, 0),
            1.0E-9D);
        assertArrayEquals(
            new double[] { 0, 1, 0 },
            new Matrix().rotateZ(90)
                .apply(1, 0, 0),
            1.0E-9D);
        assertArrayEquals(
            new double[] { 0, 0, 1 },
            new Matrix().rotateX(90)
                .apply(0, 1, 0),
            1.0E-9D);
    }

    /** A point of the icon, x and y from its lower left corner as seen from the front: 1.7.10 draws it at 1 - x. */
    @Test
    void theIconLandsOnTheModel() {
        for (Use use : Use.values()) {
            for (double swing : new double[] { 0.0D, 0.35D, 0.8D }) {
                Matrix drawn = HandTransform.vanillaHand(use, swing, 13.5D, false)
                    .multiply(HandTransform.item(Shape.FLAT, use, swing, 13.5D, false, 0.0D, 0.0D))
                    .multiply(HandTransform.vanillaIcon());
                Matrix model = HandTransform.modernHand(use, swing, 13.5D)
                    .translate(1.13D / 16, 3.2D / 16, 1.13D / 16)
                    .rotateY(-90)
                    .rotateZ(25)
                    .scale(0.68D)
                    .translate(-0.5D, -0.5D, -0.5D);
                assertArrayEquals(model.apply(0.2D, 0.9D, 7.5D / 16), drawn.apply(0.8D, 0.9D, 0.0D), 1.0E-6D);
                assertArrayEquals(model.apply(0.2D, 0.9D, 8.5D / 16), drawn.apply(0.8D, 0.9D, -1.0D / 16), 1.0E-6D);
            }
        }
    }

    @Test
    void aBlockAtRestStaysWhereItWas() {
        same(new Matrix(), HandTransform.item(Shape.BLOCK, Use.NOTHING, 0.0D, 0.0D, false, 0.0D, 0.0D));
    }

    @Test
    void theRodIsTurnedBack() {
        Matrix drawn = HandTransform.vanillaHand(Use.NOTHING, 0.4D, 0.0D, true)
            .multiply(HandTransform.item(Shape.ROD, Use.NOTHING, 0.4D, 0.0D, true, 0.0D, 0.0D))
            .multiply(HandTransform.vanillaIcon());
        Matrix model = HandTransform.modernHand(Use.NOTHING, 0.4D, 0.0D)
            .translate(0, 0.1D, 0.05D)
            .rotateY(90)
            .rotateZ(25)
            .scale(0.68D)
            .translate(-0.5D, -0.5D, -0.5D);
        assertArrayEquals(model.apply(0.0D, 1.0D, 7.5D / 16), drawn.apply(1.0D, 1.0D, 0.0D), 1.0E-6D);
    }

    @Test
    void theLineStartsAtTheLowerRight() {
        double[] tip = HandTransform.lineStart(70.0D, 16.0D / 9.0D);
        assertArrayEquals(new double[] { -0.4481D, -0.0480D, 0.6857D }, tip, 1.0E-3D);
    }
}
