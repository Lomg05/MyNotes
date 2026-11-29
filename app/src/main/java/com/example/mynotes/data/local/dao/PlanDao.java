package com.example.mynotes.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.example.mynotes.data.local.entity.PlanEntity;

import java.util.List;

@Dao
public interface PlanDao {
    @Query("SELECT * FROM plans ORDER BY createdAt DESC, id DESC")
    LiveData<List<PlanEntity>> observeAll();

    @Query("SELECT * FROM plans WHERE id = :id")
    LiveData<PlanEntity> observeById(long id);

    @Query("SELECT * FROM plans ORDER BY id ASC")
    List<PlanEntity> getAll();

    @Query("SELECT * FROM plans WHERE id = :id")
    PlanEntity getById(long id);

    @Insert
    long insert(PlanEntity plan);

    @Update
    int update(PlanEntity plan);

    @Query("DELETE FROM plans WHERE id = :id")
    int deleteById(long id);

    @Insert
    void insertAll(List<PlanEntity> plans);

    @Query("DELETE FROM plans")
    void deleteAll();
}
