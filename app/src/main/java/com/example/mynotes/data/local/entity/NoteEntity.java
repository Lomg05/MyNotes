package com.example.mynotes.data.local.entity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import java.util.Objects;

@Entity(tableName = "notes",
        foreignKeys = @ForeignKey(entity = SubjectEntity.class, parentColumns = "id",
                childColumns = "subjectId", onDelete = ForeignKey.SET_NULL),
        indices = {@Index("subjectId"), @Index("updatedAt")})
public class NoteEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String title = "";

    @NonNull
    public String content = "";

    @Nullable
    public Long subjectId;

    /** Danh sách thẻ đã chuẩn hóa, phân tách bằng ", ". */
    @NonNull
    public String tags = "";

    public long createdAt;

    public long updatedAt;

    @Nullable
    public Long archivedAt;

    public boolean isArchived() {
        return archivedAt != null;
    }

    public NoteEntity copy() {
        NoteEntity c = new NoteEntity();
        c.id = id;
        c.title = title;
        c.content = content;
        c.subjectId = subjectId;
        c.tags = tags;
        c.createdAt = createdAt;
        c.updatedAt = updatedAt;
        c.archivedAt = archivedAt;
        return c;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof NoteEntity)) return false;
        NoteEntity that = (NoteEntity) o;
        return id == that.id && createdAt == that.createdAt && updatedAt == that.updatedAt
                && title.equals(that.title) && content.equals(that.content)
                && Objects.equals(subjectId, that.subjectId) && tags.equals(that.tags)
                && Objects.equals(archivedAt, that.archivedAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, title, content, subjectId, tags, createdAt, updatedAt, archivedAt);
    }
}
