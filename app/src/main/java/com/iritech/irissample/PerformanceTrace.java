package com.iritech.irissample;

import android.util.Log;

public final class PerformanceTrace {
    private PerformanceTrace() {
    }

    public static long start() {
        return System.nanoTime();
    }

    public static void end(String name, long start) {
        if (BuildConfig.DEBUG)
            Log.i("APP_PERFORMANCE", name + ",time_ms=" + (System.nanoTime() - start) / 1e6);
    }
}
