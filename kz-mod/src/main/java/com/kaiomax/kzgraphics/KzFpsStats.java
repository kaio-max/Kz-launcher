package com.kaiomax.kzgraphics;

/** FPS dos últimos ~3 segundos, amostrado a cada tick (cerca de 20 por segundo). Só dados reais do jogo. */
public final class KzFpsStats {
    private static final int SIZE = 60;
    private static final int[] samples = new int[SIZE];
    private static int count = 0;
    private static int next = 0;

    private KzFpsStats() {
    }

    public static void sample(int fps) {
        samples[next] = fps;
        next = (next + 1) % SIZE;
        if (count < SIZE) {
            count++;
        }
    }

    public static int min() {
        if (count == 0) return 0;
        int m = Integer.MAX_VALUE;
        for (int i = 0; i < count; i++) m = Math.min(m, samples[i]);
        return m;
    }

    public static int avg() {
        if (count == 0) return 0;
        long sum = 0;
        for (int i = 0; i < count; i++) sum += samples[i];
        return (int) (sum / count);
    }
}
