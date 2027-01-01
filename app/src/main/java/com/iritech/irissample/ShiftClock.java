package com.iritech.irissample;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.util.*;

/** Match a scan to the latest shift that started before it on the same class day. */
final class ShiftClock {
    private final TreeMap<String, String> starts = new TreeMap<>();

    ShiftClock(SQLiteDatabase db, String subject) {
        try (Cursor c = db.rawQuery("SELECT day FROM local_class_sessions WHERE subject_id=?", new String[]{subject})) {
            while (c.moveToNext()) {
                String slot = c.getString(0);
                if (slot.length() == 14) starts.put(rank(slot.substring(0,8), slot.substring(9)), slot);
            }
        }
    }

    String rank(String day, String clock) {
        if (clock == null || clock.length() < 5) return day;
        return day + clock;
    }

    String slot(String day, String clock) {
        Map.Entry<String,String> match = starts.floorEntry(rank(day, clock));
        return match == null || !match.getValue().startsWith(day) ? day : match.getValue();
    }

    String previous(String slot) {
        String day = slot.substring(0,8);
        Map.Entry<String,String> match = starts.lowerEntry(rank(day, slot.substring(9)));
        return match == null || !match.getValue().startsWith(day) ? day : match.getValue();
    }
}
