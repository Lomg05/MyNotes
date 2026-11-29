package com.example.mynotes.domain.model;

import androidx.annotation.Nullable;

import com.example.mynotes.data.local.entity.EventEntity;

import java.util.Objects;

public final class EventDraft {
    public long id;
    public String title = "";
    public long startAt;
    public long endAt;
    @Nullable public Long subjectId;
    public String location = "";
    public String description = "";
    public int color;

    public static EventDraft from(EventEntity e) {
        EventDraft d = new EventDraft();
        d.id = e.id;
        d.title = e.title;
        d.startAt = e.startAt;
        d.endAt = e.endAt;
        d.subjectId = e.subjectId;
        d.location = e.location == null ? "" : e.location;
        d.description = e.description;
        d.color = e.color;
        return d;
    }

    public EventDraft copy() {
        EventDraft d = new EventDraft();
        d.id = id;
        d.title = title;
        d.startAt = startAt;
        d.endAt = endAt;
        d.subjectId = subjectId;
        d.location = location;
        d.description = description;
        d.color = color;
        return d;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof EventDraft)) return false;
        EventDraft d = (EventDraft) o;
        return id == d.id && startAt == d.startAt && endAt == d.endAt && color == d.color
                && Objects.equals(title, d.title) && Objects.equals(subjectId, d.subjectId)
                && Objects.equals(location, d.location) && Objects.equals(description, d.description);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, title, startAt, endAt, subjectId, location, description, color);
    }
}
