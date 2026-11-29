package com.example.mynotes.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.example.mynotes.data.local.entity.NoteEntity;

import java.util.List;

@Dao
public interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY updatedAt DESC, id DESC")
    LiveData<List<NoteEntity>> observeAll();

    @Query("SELECT * FROM notes ORDER BY updatedAt DESC, id DESC")
    List<NoteEntity> getAll();

    @Query("SELECT * FROM notes WHERE id = :id")
    NoteEntity getById(long id);

    @Insert
    long insert(NoteEntity note);

    @Update
    int update(NoteEntity note);

    @Query("DELETE FROM notes WHERE id = :id")
    int deleteById(long id);

    @Query("UPDATE notes SET subjectId = NULL WHERE subjectId = :subjectId")
    int detachSubject(long subjectId);

    @Insert
    void insertAll(List<NoteEntity> notes);

    @Query("DELETE FROM notes")
    void deleteAll();
}
