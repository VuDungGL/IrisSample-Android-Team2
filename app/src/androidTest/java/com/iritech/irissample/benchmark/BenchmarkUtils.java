package com.iritech.irissample.benchmark;

import android.util.Log;

import java.util.Arrays;
import java.util.Locale;
import java.util.Random;

public final class BenchmarkUtils {
    public static final String TAG = "AI_BENCHMARK";

    public interface Task {
        void run() throws Exception;
    }

    public static float[] createVector(int d, Random r) {
        float[] v = new float[d];
        double s = 0;
        for (int i = 0; i < d; i++) {
            v[i] = r.nextFloat() * 2 - 1;
            s += v[i] * v[i];
        }
        if (s == 0) throw new IllegalStateException();
        for (int i = 0; i < d; i++) v[i] /= Math.sqrt(s);
        return v;
    }

    static double percentile(double[] a, double p) {
        double k = (a.length - 1) * p;
        int i = (int) k;
        return a[i] + (k - i) * (a[(int) Math.ceil(k)] - a[i]);
    }

    public static void report(String name, double[] a) {
        a = a.clone();
        Arrays.sort(a);
        double s = 0;
        for (double x : a) s += x;
        Log.i(TAG, String.format(Locale.US, "%s,samples=%d,mean_ms=%.6f,p50_ms=%.6f,p95_ms=%.6f,min_ms=%.6f,max_ms=%.6f", name, a.length, s / a.length, percentile(a, .5), percentile(a, .95), a[0], a[a.length - 1]));
    }

    public static void measure(String name, Task task) throws Exception {
        measure(name, 1, task);
    }

    public static void measure(String name, int batch, Task task) throws Exception {
        for (int i = 0; i < 20; i++) task.run();
        double[] a = new double[300];
        for (int s = 0; s < 3; s++) {
            for (int i = 0; i < 100; i++) {
                long t = System.nanoTime();
                task.run();
                a[s * 100 + i] = (System.nanoTime() - t) / 1e6 / batch;
            }
            report(name + "_session_" + (s + 1), Arrays.copyOfRange(a, s * 100, s * 100 + 100));
        }
        report(name, a);
    }
}
