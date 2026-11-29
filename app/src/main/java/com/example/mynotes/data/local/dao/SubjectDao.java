package com.example.mynotes.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.example.mynotes.data.local.entity.SubjectEntity;

import java.util.List;

@Dao
public interface SubjectDao {
    @Query("SELECT * FROM subjects ORDER BY archived ASC, name COLLATE NOCASE ASC")
    LiveData<List<SubjectEntity>> observeAll();

    @Query("SELECT * FROM subjects ORDER BY name COLLATE NOCASE ASC")
    List<SubjectEntity> getAll();

    @Query("SELECT * FROM subjects WHERE id = :id")
    SubjectEntity getById(long id);

    @Insert
    long insert(SubjectEntity subject);

    @Update
    int update(SubjectEntity subject);

    @Query("DELETE FROM subjects WHERE id = :id")
    int deleteById(long id);

    @Insert
    void insertAll(List<SubjectEntity> subjects);

    @Query("DELETE FROM subjects")
    void deleteAll();
}
