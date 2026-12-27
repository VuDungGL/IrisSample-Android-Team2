package com.iritech.irissample.database.face;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;

/** Separate Room table. MBF and 192D rows/columns are never interpreted as R50. */
@Entity(tableName = "face_embeddings_r50", primaryKeys = {"entity_id", "user_type"},
        indices = @Index(value = "user_type", name = "index_face_embeddings_r50_user_type"))
public class R50EmbeddingEntity {
    @NonNull @ColumnInfo(name = "entity_id") public String entityId = "";
    @NonNull @ColumnInfo(name = "user_type") public String userType = "";
    @ColumnInfo(name = "full_name") public String fullName;
    @NonNull @ColumnInfo(name = "photo_path") public String photoPath = "";
    @NonNull @ColumnInfo(name = "source_sha256") public String sourceSha256 = "";
    @NonNull @ColumnInfo(name = "model_key") public String modelKey = "";
    @NonNull @ColumnInfo(name = "model_sha256") public String modelSha256 = "";
    @NonNull @ColumnInfo(name = "embedding_blob", typeAffinity = ColumnInfo.BLOB) public byte[] embeddingBlob = new byte[0];
    @ColumnInfo(name = "updated_at") public long updatedAt;
}
