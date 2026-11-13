package com.iritech.irissample;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

/** Idempotent data-only upgrade before custom backup and before committing a restored DB. */
public final class CheckinPasswordMigration {
    private CheckinPasswordMigration() {}
    public static void upgrade(SQLiteDatabase db) {
        // Clear replaced credential cells rather than leaving recoverable text in free space.
        try (Cursor setting = db.rawQuery("PRAGMA secure_delete=ON", null)) { setting.moveToFirst(); }
        db.beginTransaction();
        try (Cursor rows = db.rawQuery("SELECT student_id,checkin_password FROM students", null)) {
            while (rows.moveToNext()) {
                String stored = rows.getString(1);
                if (stored == null || stored.isEmpty() || CheckinPassword.isEncoded(stored)) continue;
                ContentValues values = new ContentValues();
                values.put("checkin_password", CheckinPassword.hash(stored));
                db.update("students", values, "student_id=? AND checkin_password=?",
                        new String[]{rows.getString(0), stored});
            }
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
    }
}
