package com.example.mynotes.data.local.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

import java.util.Objects;

@Entity(tableName = "subjects")
public class SubjectEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String name = "";

    /** Màu ARGB. */
    public int color;

    public boolean archived;

    public long createdAt;

    public SubjectEntity copy() {
        SubjectEntity c = new SubjectEntity();
        c.id = id;
        c.name = name;
        c.color = color;
        c.archived = archived;
        c.createdAt = createdAt;
        return c;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SubjectEntity)) return false;
        SubjectEntity that = (SubjectEntity) o;
        return id == that.id && color == that.color && archived == that.archived
                && createdAt == that.createdAt && name.equals(that.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name, color, archived, createdAt);
    }
}
