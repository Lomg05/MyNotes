package com.example.mynotes.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.example.mynotes.data.local.entity.EventEntity;

import java.util.List;

@Dao
public interface EventDao {
    @Query("SELECT * FROM events ORDER BY startAt ASC")
    LiveData<List<EventEntity>> observeAll();

    @Query("SELECT * FROM events ORDER BY startAt ASC")
    List<EventEntity> getAll();

    @Query("SELECT * FROM events WHERE id = :id")
    EventEntity getById(long id);

    /** Sự kiện trùng khoảng [start, end), bỏ qua chính sự kiện đang sửa. */
    @Query("SELECT * FROM events WHERE startAt < :end AND endAt > :start AND id != :excludeId ORDER BY startAt ASC")
    List<EventEntity> findOverlapping(long start, long end, long excludeId);

    @Insert
    long insert(EventEntity event);

    @Update
    int update(EventEntity event);

    @Query("DELETE FROM events WHERE id = :id")
    int deleteById(long id);

    @Query("UPDATE events SET subjectId = NULL WHERE subjectId = :subjectId")
    int detachSubject(long subjectId);

    @Insert
    void insertAll(List<EventEntity> events);

    @Query("DELETE FROM events")
    void deleteAll();
}
