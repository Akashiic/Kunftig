package com.akashic.kunftig.firstperson;

/**
 * An affine transform built call by call like the fixed pipeline's matrix (each one applies before those already
 * there), so that a chain of {@code GL11} calls can be written down, undone and tested without a screen. Angles are in
 * degrees.
 */
public final class Matrix {

    /** Three rows of four; the last row is always 0 0 0 1. */
    private final double[] m = { 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0 };

    public Matrix translate(double x, double y, double z) {
        for (int r = 0; r < 12; r += 4) {
            m[r + 3] += m[r] * x + m[r + 1] * y + m[r + 2] * z;
        }
        return this;
    }

    public Matrix scale(double x, double y, double z) {
        for (int r = 0; r < 12; r += 4) {
            m[r] *= x;
            m[r + 1] *= y;
            m[r + 2] *= z;
        }
        return this;
    }

    public Matrix scale(double s) {
        return scale(s, s, s);
    }

    public Matrix rotateX(double degrees) {
        return rotate(1, 2, degrees);
    }

    public Matrix rotateY(double degrees) {
        return rotate(2, 0, degrees);
    }

    public Matrix rotateZ(double degrees) {
        return rotate(0, 1, degrees);
    }

    /** Turns axis {@code a} toward axis {@code b}. */
    private Matrix rotate(int a, int b, double degrees) {
        double cos = Math.cos(Math.toRadians(degrees));
        double sin = Math.sin(Math.toRadians(degrees));
        for (int r = 0; r < 12; r += 4) {
            double x = m[r + a];
            double y = m[r + b];
            m[r + a] = x * cos + y * sin;
            m[r + b] = y * cos - x * sin;
        }
        return this;
    }

    public Matrix multiply(Matrix other) {
        double[] o = other.m;
        for (int r = 0; r < 12; r += 4) {
            double x = m[r];
            double y = m[r + 1];
            double z = m[r + 2];
            for (int c = 0; c < 4; c++) {
                m[r + c] = x * o[c] + y * o[4 + c] + z * o[8 + c] + (c == 3 ? m[r + 3] : 0.0D);
            }
        }
        return this;
    }

    /** What undoes this one. */
    public Matrix inverse() {
        double c0 = m[5] * m[10] - m[6] * m[9];
        double c1 = m[6] * m[8] - m[4] * m[10];
        double c2 = m[4] * m[9] - m[5] * m[8];
        double det = m[0] * c0 + m[1] * c1 + m[2] * c2;
        Matrix out = new Matrix();
        double[] o = out.m;
        o[0] = c0 / det;
        o[1] = (m[2] * m[9] - m[1] * m[10]) / det;
        o[2] = (m[1] * m[6] - m[2] * m[5]) / det;
        o[4] = c1 / det;
        o[5] = (m[0] * m[10] - m[2] * m[8]) / det;
        o[6] = (m[2] * m[4] - m[0] * m[6]) / det;
        o[8] = c2 / det;
        o[9] = (m[1] * m[8] - m[0] * m[9]) / det;
        o[10] = (m[0] * m[5] - m[1] * m[4]) / det;
        for (int r = 0; r < 12; r += 4) {
            o[r + 3] = -(o[r] * m[3] + o[r + 1] * m[7] + o[r + 2] * m[11]);
        }
        return out;
    }

    /** Where a point goes. */
    public double[] apply(double x, double y, double z) {
        double[] out = new double[3];
        for (int r = 0; r < 3; r++) {
            out[r] = m[r * 4] * x + m[r * 4 + 1] * y + m[r * 4 + 2] * z + m[r * 4 + 3];
        }
        return out;
    }

    /** Column by column, as OpenGL reads it. */
    public float[] columns() {
        float[] out = new float[16];
        for (int c = 0; c < 4; c++) {
            for (int r = 0; r < 3; r++) {
                out[c * 4 + r] = (float) m[r * 4 + c];
            }
        }
        out[15] = 1.0F;
        return out;
    }
}
