package com.iritech.irissample.database;

import androidx.room.TypeConverter;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class Converters {
    @TypeConverter
    public static float[] fromByteArray(byte[] bytes) {
        if (bytes == null) return null;
        ByteBuffer buffer = ByteBuffer.wrap(bytes).order(ByteOrder.nativeOrder());
        float[] floats = new float[bytes.length / 4];
        buffer.asFloatBuffer().get(floats);
        return floats;
    }

    @TypeConverter
    public static byte[] toByteArray(float[] floats) {
        if (floats == null) return null;
        ByteBuffer buffer = ByteBuffer.allocate(floats.length * 4).order(ByteOrder.nativeOrder());
        buffer.asFloatBuffer().put(floats);
        return buffer.array();
    }
}
