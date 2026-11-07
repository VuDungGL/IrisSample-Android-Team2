package com.iritech.irissample.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;
import java.util.List;

@Dao
public interface StudentDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(StudentEntity student);

    @Update
    int update(StudentEntity student);

    @Query("SELECT * FROM students WHERE student_id = :id LIMIT 1")
    StudentEntity getById(String id);

    @Query("SELECT * FROM students ORDER BY full_name")
    List<StudentEntity> getAll();

    @Query("SELECT * FROM students WHERE embedding IS NOT NULL")
    List<StudentEntity> getAllWithEmbedding();

    @Query("UPDATE students SET embedding = :embedding WHERE student_id = :id")
    int updateEmbedding(String id, float[] embedding);

    @Query("DELETE FROM students WHERE student_id = :id")
    int deleteById(String id);
}
