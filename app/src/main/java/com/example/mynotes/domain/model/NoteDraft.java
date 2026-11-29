package com.example.mynotes.domain.model;

import androidx.annotation.Nullable;

import com.example.mynotes.data.local.entity.NoteEntity;

import java.util.Objects;

/** Dữ liệu đang soạn của Note; giữ nguyên khi lưu lỗi. */
public final class NoteDraft {
    public long id;
    public String title = "";
    public String content = "";
    @Nullable public Long subjectId;
    public String tags = "";

    public static NoteDraft from(NoteEntity n) {
        NoteDraft d = new NoteDraft();
        d.id = n.id;
        d.title = n.title;
        d.content = n.content;
        d.subjectId = n.subjectId;
        d.tags = n.tags;
        return d;
    }

    public NoteDraft copy() {
        NoteDraft d = new NoteDraft();
        d.id = id;
        d.title = title;
        d.content = content;
        d.subjectId = subjectId;
        d.tags = tags;
        return d;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof NoteDraft)) return false;
        NoteDraft d = (NoteDraft) o;
        return id == d.id && Objects.equals(title, d.title) && Objects.equals(content, d.content)
                && Objects.equals(subjectId, d.subjectId) && Objects.equals(tags, d.tags);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, title, content, subjectId, tags);
    }
}
