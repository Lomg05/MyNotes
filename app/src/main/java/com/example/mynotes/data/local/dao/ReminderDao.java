package com.example.mynotes.data.local.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.example.mynotes.data.local.entity.ReminderEntity;
import com.example.mynotes.domain.model.ReminderState;
import com.example.mynotes.domain.model.ReminderTargetType;

import java.util.List;

@Dao
public interface ReminderDao {
    @Query("SELECT * FROM reminders WHERE targetType = :type AND targetId = :targetId ORDER BY id DESC")
    List<ReminderEntity> getForTarget(ReminderTargetType type, long targetId);

    @Query("SELECT * FROM reminders WHERE id = :id")
    ReminderEntity getById(long id);

    @Query("SELECT * FROM reminders WHERE status = :status ORDER BY remindAt ASC")
    List<ReminderEntity> getByStatus(ReminderState status);

    @Query("SELECT * FROM reminders ORDER BY id ASC")
    List<ReminderEntity> getAll();

    @Insert
    long insert(ReminderEntity reminder);

    @Update
    int update(ReminderEntity reminder);

    @Query("UPDATE reminders SET status = :status, updatedAt = :now WHERE id = :id")
    int updateStatus(long id, ReminderState status, long now);

    @Query("DELETE FROM reminders WHERE targetType = :type AND targetId = :targetId")
    int deleteForTarget(ReminderTargetType type, long targetId);

    @Insert
    void insertAll(List<ReminderEntity> reminders);

    @Query("DELETE FROM reminders")
    void deleteAll();
}
