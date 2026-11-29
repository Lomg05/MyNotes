package com.example.mynotes.domain.usecase;

import com.example.mynotes.data.local.entity.EventEntity;

import java.util.ArrayList;
import java.util.List;

/** Hai khoảng [start, end) trùng nhau khi aStart &lt; bEnd và bStart &lt; aEnd (chạm mép không tính). */
public final class EventOverlap {

    private EventOverlap() {
    }

    public static boolean overlaps(long aStart, long aEnd, long bStart, long bEnd) {
        return aStart < bEnd && bStart < aEnd;
    }

    public static List<EventEntity> find(List<EventEntity> events, long start, long end, long excludeId) {
        List<EventEntity> result = new ArrayList<>();
        for (EventEntity e : events) {
            if (e.id != excludeId && overlaps(start, end, e.startAt, e.endAt)) {
                result.add(e);
            }
        }
        result.sort((a, b) -> Long.compare(a.startAt, b.startAt));
        return result;
    }
}
