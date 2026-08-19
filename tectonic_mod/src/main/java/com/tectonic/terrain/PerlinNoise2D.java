package com.tectonic.terrain;

import java.util.Random;

public class PerlinNoise2D {
    private final int[] perm = new int[512];
    private static final int[][] GRADS = {
        {1,1},{-1,1},{1,-1},{-1,-1},{1,0},{-1,0},{0,1},{0,-1}
    };

    public PerlinNoise2D(int seed) {
        int[] p = new int[256];
        for (int i = 0; i < 256; i++) p[i] = i;
        Random rng = new Random(seed);
        for (int i = 255; i > 0; i--) {
            int j = rng.nextInt(i + 1);
            int tmp = p[i]; p[i] = p[j]; p[j] = tmp;
        }
        for (int i = 0; i < 512; i++) perm[i] = p[i & 255];
    }

    private double fade(double t) { return t*t*t*(t*(t*6-15)+10); }
    private double lerp(double a, double b, double t) { return a + t*(b-a); }

    public double noise(double x, double y) {
        int X = ((int)Math.floor(x)) & 255;
        int Y = ((int)Math.floor(y)) & 255;
        x -= Math.floor(x);
        y -= Math.floor(y);
        double u = fade(x), v = fade(y);
        int aa = perm[perm[X] + Y] & 7;
        int ab = perm[perm[X] + Y + 1] & 7;
        int ba = perm[perm[X + 1] + Y] & 7;
        int bb = perm[perm[X + 1] + Y + 1] & 7;
        double x1 = lerp(GRADS[aa][0]*x + GRADS[aa][1]*y,
                         GRADS[ba][0]*(x-1) + GRADS[ba][1]*y, u);
        double x2 = lerp(GRADS[ab][0]*x + GRADS[ab][1]*(y-1),
                         GRADS[bb][0]*(x-1) + GRADS[bb][1]*(y-1), u);
        return lerp(x1, x2, v);
    }

    public double fbm(double x, double y, int octaves, double lacunarity, double gain) {
        double sum = 0, amp = 1, freq = 1, norm = 0;
        for (int i = 0; i < octaves; i++) {
            sum += amp * noise(x * freq, y * freq);
            norm += amp;
            amp *= gain;
            freq *= lacunarity;
        }
        return sum / norm;
    }
}
