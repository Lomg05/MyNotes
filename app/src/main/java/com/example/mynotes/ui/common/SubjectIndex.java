package com.example.mynotes.ui.common;

import androidx.annotation.Nullable;

import com.example.mynotes.data.local.entity.SubjectEntity;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Tra cứu nhanh môn học theo id để hiển thị tên/màu trong danh sách. */
public final class SubjectIndex {
    public static final SubjectIndex EMPTY = new SubjectIndex(Collections.emptyMap());

    private final Map<Long, SubjectEntity> byId;

    private SubjectIndex(Map<Long, SubjectEntity> byId) {
        this.byId = byId;
    }

    public static SubjectIndex of(@Nullable List<SubjectEntity> subjects) {
        if (subjects == null || subjects.isEmpty()) {
            return EMPTY;
        }
        Map<Long, SubjectEntity> map = new HashMap<>();
        for (SubjectEntity s : subjects) {
            map.put(s.id, s);
        }
        return new SubjectIndex(map);
    }

    @Nullable
    public SubjectEntity get(@Nullable Long id) {
        return id == null ? null : byId.get(id);
    }
}
