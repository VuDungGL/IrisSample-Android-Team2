package com.iritech.irissample.benchmark;

import static org.junit.Assert.assertEquals;

import android.content.Context;

import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.iritech.irissample.database.StudentDao;
import com.iritech.irissample.database.StudentEntity;
import com.iritech.irissample.database.face.FaceDatabase;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Random;

@RunWith(AndroidJUnit4.class)
public class RoomBenchmarkTest {
    Context context;
    FaceDatabase db;
    StudentDao dao;
    static volatile Object sink;
    static final String NAME = "benchmark_room.db";

    @Before
    public void setup() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        context.deleteDatabase(NAME);
        db = Room.databaseBuilder(context, FaceDatabase.class, NAME).setJournalMode(RoomDatabase.JournalMode.TRUNCATE).build();
        dao = db.studentDao();
        db.getOpenHelper().getWritableDatabase();
    }

    @After
    public void cleanup() {
        if (db != null) db.close();
        if (context != null) context.deleteDatabase(NAME);
    }

    StudentEntity student(String id, int d, Random r) {
        float[] v = BenchmarkUtils.createVector(d, r);
        StudentEntity s = new StudentEntity(id, "Benchmark " + id, null, null, null, null, d == 192 ? v : null, d == 512 ? v : null);
        s.uuid = "benchmark-" + id;
        s.updatedAt = System.currentTimeMillis();
        return s;
    }

    @Test
    public void insert192() throws Exception {
        insert(192);
    }

    @Test
    public void insert512() throws Exception {
        insert(512);
    }

    @Test
    public void search192() throws Exception {
        search(192);
    }

    @Test
    public void search512() throws Exception {
        search(512);
    }

    void insert(int d) throws Exception {
        Random r = new Random(42);
        StudentEntity[] rows = new StudentEntity[320];
        for (int i = 0; i < rows.length; i++) rows[i] = student("SV" + i, d, r);
        int[] i = {0};
        BenchmarkUtils.measure("ROOM_INSERT_" + d, () -> dao.insert(rows[i[0]++]));
        StudentEntity s = dao.getById("SV0");
        assertEquals(d, (d == 192 ? s.embedding : s.embedding512).length);
    }

    void search(int d) throws Exception {
        Random r = new Random(42);
        float[] q = BenchmarkUtils.createVector(d, r);
        int count = 0;
        for (int n : new int[]{1, 5, 10, 30, 50, 100}) {
            while (count < n) {
                dao.insert(student("SV" + count, d, r));
                count++;
            }
            assertEquals(n, dao.getAll().size());
            if (n == 1)
                BenchmarkUtils.measure("ROOM_READ_SINGLE_" + d, () -> sink = dao.getById("SV0"));
            BenchmarkUtils.measure("ROOM_READ_" + d + "_N_" + n, () -> sink = dao.getAll());
            BenchmarkUtils.measure("TOTAL_SEARCH_" + d + "_N_" + n, () -> {
                double best = -Double.MAX_VALUE;
                for (StudentEntity s : dao.getAll())
                    best = Math.max(best, VectorBenchmarkTest.cosine(q, d == 192 ? s.embedding : s.embedding512));
                sink = best;
            });
        }
    }
}
