package com.censorcraft.paper;

/**
 * Streaming 48 kHz -> 16 kHz (3:1) decimator with a windowed-sinc low-pass filter.
 * One instance per speaker (it keeps filter history between packets).
 */
public final class Resampler {

    private static final int FACTOR = 3;
    private static final int TAPS = 33;
    private static final float[] H = design();

    private final float[] history = new float[TAPS - 1];
    private int phase;

    private static float[] design() {
        double fc = 7000.0 / 48000.0; // cutoff, normalised to the input rate
        int m = (TAPS - 1) / 2;
        float[] h = new float[TAPS];
        double sum = 0;
        for (int i = 0; i < TAPS; i++) {
            double x = i - m;
            double sinc = x == 0 ? 2 * fc : Math.sin(2 * Math.PI * fc * x) / (Math.PI * x);
            double window = 0.54 - 0.46 * Math.cos(2 * Math.PI * i / (TAPS - 1));
            h[i] = (float) (sinc * window);
            sum += h[i];
        }
        for (int i = 0; i < TAPS; i++) h[i] /= (float) sum;
        return h;
    }

    /** @param in 48 kHz mono PCM16 samples @return 16 kHz samples normalised to [-1, 1] */
    public float[] process(short[] in) {
        int h1 = TAPS - 1;
        int n = in.length;
        float[] x = new float[h1 + n];
        System.arraycopy(history, 0, x, 0, h1);
        for (int i = 0; i < n; i++) x[h1 + i] = in[i] / 32768f;

        int outCount = n <= phase ? 0 : (n - phase + FACTOR - 1) / FACTOR;
        float[] out = new float[outCount];
        int pos = phase;
        for (int k = 0; k < outCount; k++, pos += FACTOR) {
            float acc = 0;
            for (int t = 0; t < TAPS; t++) acc += H[t] * x[h1 + pos - t];
            out[k] = acc;
        }
        phase = pos - n;

        System.arraycopy(x, x.length - h1, history, 0, h1);
        return out;
    }
}
