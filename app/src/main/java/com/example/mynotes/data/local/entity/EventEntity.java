package com.example.mynotes.data.local.entity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import java.util.Objects;

@Entity(tableName = "events",
        foreignKeys = @ForeignKey(entity = SubjectEntity.class, parentColumns = "id",
                childColumns = "subjectId", onDelete = ForeignKey.SET_NULL),
        indices = {@Index("subjectId"), @Index("startAt"), @Index("endAt")})
public class EventEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String title = "";

    /** Epoch millis (UTC). Hiển thị theo múi giờ thiết bị. */
    public long startAt;

    public long endAt;

    @Nullable
    public Long subjectId;

    @Nullable
    public String location;

    @NonNull
    public String description = "";

    public int color;

    public long createdAt;

    public long updatedAt;

    public EventEntity copy() {
        EventEntity c = new EventEntity();
        c.id = id;
        c.title = title;
        c.startAt = startAt;
        c.endAt = endAt;
        c.subjectId = subjectId;
        c.location = location;
        c.description = description;
        c.color = color;
        c.createdAt = createdAt;
        c.updatedAt = updatedAt;
        return c;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof EventEntity)) return false;
        EventEntity that = (EventEntity) o;
        return id == that.id && startAt == that.startAt && endAt == that.endAt
                && color == that.color && createdAt == that.createdAt && updatedAt == that.updatedAt
                && title.equals(that.title) && Objects.equals(subjectId, that.subjectId)
                && Objects.equals(location, that.location) && description.equals(that.description);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, title, startAt, endAt, subjectId, location, description, color,
                createdAt, updatedAt);
    }
}
