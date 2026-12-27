package com.iritech.irissample;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.Test;
import static org.junit.Assert.*;

public class QrCapabilitiesTest {
    private JsonObject capability() {
        return new JsonParser().parse("{\"enabled\":true,\"protocol\":\"IRIAEGIS_QR_V1\",\"capture_contract\":\"LOCAL_ACTIVE_PASSIVE_PHOTO_V1\","
                + "\"verification_contract\":\"SERVER_R50_PHOTO_V1\",\"face_model\":\"r50\",\"checkin_content_type\":\"multipart/form-data\","
                + "\"context_contract\":\"IRIAEGIS_CONTEXT_V1\"}").getAsJsonObject();
    }
    @Test public void completeR50PhotoCapabilityIsAccepted() { assertNull(QrCapabilities.error(capability())); }
    @Test public void explicitDisabledIsHandled() { JsonObject c = capability(); c.addProperty("enabled", false); assertEquals("QR_DISABLED", QrCapabilities.error(c)); }
    @Test public void everyRequiredFieldMustBePresentAndCorrectlyTyped() {
        for (String field : new String[]{"enabled","protocol","capture_contract","verification_contract","face_model","checkin_content_type","context_contract"}) {
            JsonObject c = capability(); c.remove(field); assertEquals(field, "QR_UNSUPPORTED", QrCapabilities.error(c));
            c = capability(); c.addProperty(field, 1); assertEquals(field, "QR_UNSUPPORTED", QrCapabilities.error(c));
        }
        assertEquals("QR_UNSUPPORTED", QrCapabilities.error(null));
    }
    @Test public void oldMbfOrJsonProtocolCannotBeUsedAsFallback() {
        JsonObject c = capability(); c.addProperty("verification_contract", "SERVER_FACE512_LIVENESS_V1");
        assertEquals("QR_UNSUPPORTED", QrCapabilities.error(c));
        c = capability(); c.addProperty("face_model", "mbf"); assertEquals("QR_UNSUPPORTED", QrCapabilities.error(c));
        c = capability(); c.addProperty("checkin_content_type", "application/json"); assertEquals("QR_UNSUPPORTED", QrCapabilities.error(c));
    }
}
