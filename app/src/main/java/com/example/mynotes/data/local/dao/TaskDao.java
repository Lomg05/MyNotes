package com.example.mynotes.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.example.mynotes.data.local.entity.TaskEntity;
import com.example.mynotes.domain.model.TaskStatus;

import java.util.List;

@Dao
public interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY id DESC")
    LiveData<List<TaskEntity>> observeAll();

    @Query("SELECT * FROM tasks WHERE planId = :planId ORDER BY id ASC")
    LiveData<List<TaskEntity>> observeByPlan(long planId);

    @Query("SELECT * FROM tasks ORDER BY id ASC")
    List<TaskEntity> getAll();

    @Query("SELECT * FROM tasks WHERE planId IS NULL ORDER BY id DESC")
    List<TaskEntity> getUnassigned();

    @Query("SELECT * FROM tasks WHERE id = :id")
    TaskEntity getById(long id);

    @Insert
    long insert(TaskEntity task);

    @Update
    int update(TaskEntity task);

    @Query("DELETE FROM tasks WHERE id = :id")
    int deleteById(long id);

    @Query("UPDATE tasks SET status = :status, updatedAt = :now WHERE id = :id")
    int updateStatus(long id, TaskStatus status, long now);

    @Query("UPDATE tasks SET planId = :planId, updatedAt = :now WHERE id = :id")
    int setPlan(long id, Long planId, long now);

    @Query("UPDATE tasks SET planId = NULL, updatedAt = :now WHERE planId = :planId")
    int detachPlan(long planId, long now);

    @Query("UPDATE tasks SET subjectId = NULL WHERE subjectId = :subjectId")
    int detachSubject(long subjectId);

    @Insert
    void insertAll(List<TaskEntity> tasks);

    @Query("DELETE FROM tasks")
    void deleteAll();
}
