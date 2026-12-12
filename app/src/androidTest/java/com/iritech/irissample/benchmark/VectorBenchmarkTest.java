package com.iritech.irissample.benchmark;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.iritech.irissample.database.face.FaceSimilarityCalculator;
import com.iritech.irissample.database.face.Mbf512SimilarityCalculator;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Random;

@RunWith(AndroidJUnit4.class)
public class VectorBenchmarkTest {
    static volatile double sink;

    static double cosine(float[] a, float[] b) {
        return a.length == 192 ? FaceSimilarityCalculator.calculateCosineSimilarity(a, b) : Mbf512SimilarityCalculator.calculateCosineSimilarity(a, b);
    }

    @Test
    public void compare192() throws Exception {
        compare(192);
    }

    @Test
    public void compare512() throws Exception {
        compare(512);
    }

    @Test
    public void search192() throws Exception {
        search(192);
    }

    @Test
    public void search512() throws Exception {
        search(512);
    }

    void compare(int d) throws Exception {
        Random r = new Random(42);
        float[] q = BenchmarkUtils.createVector(d, r);
        float[][] v = new float[100][];
        for (int i = 0; i < 100; i++) v[i] = BenchmarkUtils.createVector(d, r);
        BenchmarkUtils.measure("COMPARE_1_1_" + d, 10000, () -> {
            double sum = 0;
            for (int i = 0; i < 10000; i++) sum += cosine(q, v[i % 100]);
            sink = sum;
        });
    }

    void search(int d) throws Exception {
        Random r = new Random(42);
        float[] q = BenchmarkUtils.createVector(d, r);
        float[][] v = new float[100][];
        for (int i = 0; i < 100; i++) v[i] = BenchmarkUtils.createVector(d, r);
        for (int n : new int[]{1, 5, 10, 30, 50, 100})
            BenchmarkUtils.measure("RAM_SCAN_" + d + "_N_" + n, () -> {
                double best = -Double.MAX_VALUE;
                for (int i = 0; i < n; i++) best = Math.max(best, cosine(q, v[i]));
                sink = best;
            });
    }
}
