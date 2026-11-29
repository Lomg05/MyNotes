package com.example.mynotes.domain.usecase;

import com.example.mynotes.data.local.entity.NoteEntity;
import com.example.mynotes.domain.model.NoteQuery;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Tìm ghi chú theo tiêu đề/nội dung + lọc môn học, thẻ, lưu trữ. Không thay đổi dữ liệu. */
public final class NoteSearch {

    /** updatedAt giảm dần, cùng thời điểm thì id giảm dần. */
    public static final Comparator<NoteEntity> NEWEST_FIRST = (a, b) -> {
        int byUpdated = Long.compare(b.updatedAt, a.updatedAt);
        return byUpdated != 0 ? byUpdated : Long.compare(b.id, a.id);
    };

    private NoteSearch() {
    }

    public static List<NoteEntity> apply(List<NoteEntity> notes, NoteQuery query) {
        List<String> keywords = TextMatcher.keywords(query.text);
        List<NoteEntity> result = new ArrayList<>();
        for (NoteEntity note : notes) {
            if (note.isArchived() != query.archived) continue;
            if (query.subjectId != null && !query.subjectId.equals(note.subjectId)) continue;
            if (!Tags.hasTag(note.tags, query.tag)) continue;
            if (!TextMatcher.matchesAll(note.title + "\n" + note.content, keywords)) continue;
            result.add(note);
        }
        result.sort(NEWEST_FIRST);
        return result;
    }

    /** Số ghi chú trong chế độ hiện tại (đang dùng / lưu trữ), bỏ qua các bộ lọc khác. */
    public static int countInMode(List<NoteEntity> notes, boolean archived) {
        int count = 0;
        for (NoteEntity note : notes) {
            if (note.isArchived() == archived) count++;
        }
        return count;
    }
}
