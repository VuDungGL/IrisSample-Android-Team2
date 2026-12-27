package com.iritech.irissample.database.face;

import com.iritech.irissample.face.FaceVector;

public final class R50Candidate {
    public final String entityId, userType, fullName;
    public final FaceVector vector;
    R50Candidate(String id, String type, String name, FaceVector vector) {
        this.entityId = id; this.userType = type; this.fullName = name; this.vector = vector;
    }
}
