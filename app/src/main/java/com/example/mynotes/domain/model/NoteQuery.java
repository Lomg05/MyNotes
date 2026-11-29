package com.example.mynotes.domain.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** Điều kiện tìm/lọc ghi chú. Bất biến. */
public final class NoteQuery {
    public static final NoteQuery DEFAULT = new NoteQuery("", null, null, false);

    @NonNull public final String text;
    @Nullable public final Long subjectId;
    @Nullable public final String tag;
    /** true: chỉ ghi chú đã lưu trữ; false: chỉ ghi chú đang dùng. */
    public final boolean archived;

    public NoteQuery(@Nullable String text, @Nullable Long subjectId, @Nullable String tag, boolean archived) {
        this.text = text == null ? "" : text;
        this.subjectId = subjectId;
        this.tag = tag;
        this.archived = archived;
    }

    public NoteQuery withText(@Nullable String value) {
        return new NoteQuery(value, subjectId, tag, archived);
    }

    public NoteQuery withSubject(@Nullable Long value) {
        return new NoteQuery(text, value, tag, archived);
    }

    public NoteQuery withTag(@Nullable String value) {
        return new NoteQuery(text, subjectId, value, archived);
    }

    public NoteQuery withArchived(boolean value) {
        return new NoteQuery(text, subjectId, tag, value);
    }

    public boolean hasFilters() {
        return !text.trim().isEmpty() || subjectId != null || tag != null;
    }
}
