package com.iritech.irissample;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/** All required capability fields must be present; no MBF protocol fallback. */
final class QrCapabilities {
    private QrCapabilities() { }
    static String error(JsonObject data) {
        JsonElement enabled = data == null ? null : data.get("enabled");
        if (enabled == null || !enabled.isJsonPrimitive() || !enabled.getAsJsonPrimitive().isBoolean())
            return "QR_UNSUPPORTED";
        if (!enabled.getAsBoolean()) return "QR_DISABLED";
        String[][] required = {{"protocol", "IRIAEGIS_QR_V1"},
                {"capture_contract", "LOCAL_ACTIVE_PASSIVE_PHOTO_V1"},
                {"verification_contract", "SERVER_R50_PHOTO_V1"}, {"face_model", "r50"},
                {"checkin_content_type", "multipart/form-data"}, {"context_contract", "IRIAEGIS_CONTEXT_V1"}};
        for (String[] field : required) {
            JsonElement value = data.get(field[0]);
            if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()
                    || !field[1].equals(value.getAsString())) return "QR_UNSUPPORTED";
        }
        return null;
    }
}
