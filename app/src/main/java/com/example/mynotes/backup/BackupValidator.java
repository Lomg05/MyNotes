package com.example.mynotes.backup;

import androidx.annotation.Nullable;

import com.example.mynotes.data.local.entity.EventEntity;
import com.example.mynotes.data.local.entity.NoteEntity;
import com.example.mynotes.data.local.entity.PlanEntity;
import com.example.mynotes.data.local.entity.ReminderEntity;
import com.example.mynotes.data.local.entity.SubjectEntity;
import com.example.mynotes.data.local.entity.TaskEntity;
import com.example.mynotes.domain.model.ReminderTargetType;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Kiểm tra ràng buộc nghiệp vụ của backup trước khi khôi phục: ID dương và duy nhất,
 * khóa ngoại tồn tại, tiêu đề không rỗng, startAt &lt; endAt, reminder trỏ đúng target.
 */
public final class BackupValidator {

    private BackupValidator() {
    }

    public static void validate(BackupData data) throws BackupException {
        Set<Long> subjectIds = new HashSet<>();
        Set<String> subjectNames = new HashSet<>();
        for (int i = 0; i < data.subjects.size(); i++) {
            SubjectEntity s = data.subjects.get(i);
            String path = "subjects[" + i + "]";
            requireId(s.id, subjectIds, path);
            if (s.name.trim().isEmpty()) throw invalid(path + ".name");
            if (!subjectNames.add(s.name.trim().toLowerCase(Locale.ROOT))) throw invalid(path + ".name");
        }

        Set<Long> planIds = new HashSet<>();
        for (int i = 0; i < data.plans.size(); i++) {
            PlanEntity p = data.plans.get(i);
            String path = "plans[" + i + "]";
            requireId(p.id, planIds, path);
            if (p.name.trim().isEmpty()) throw invalid(path + ".name");
            if (p.startDate != null && p.endDate != null && p.endDate < p.startDate) {
                throw invalid(path + ".endDate");
            }
        }

        Set<Long> noteIds = new HashSet<>();
        for (int i = 0; i < data.notes.size(); i++) {
            NoteEntity n = data.notes.get(i);
            String path = "notes[" + i + "]";
            requireId(n.id, noteIds, path);
            if (n.title.trim().isEmpty()) throw invalid(path + ".title");
            requireRef(n.subjectId, subjectIds, path + ".subjectId");
        }

        Set<Long> taskIds = new HashSet<>();
        for (int i = 0; i < data.tasks.size(); i++) {
            TaskEntity t = data.tasks.get(i);
            String path = "tasks[" + i + "]";
            requireId(t.id, taskIds, path);
            if (t.title.trim().isEmpty()) throw invalid(path + ".title");
            requireRef(t.subjectId, subjectIds, path + ".subjectId");
            requireRef(t.planId, planIds, path + ".planId");
        }

        Set<Long> eventIds = new HashSet<>();
        for (int i = 0; i < data.events.size(); i++) {
            EventEntity e = data.events.get(i);
            String path = "events[" + i + "]";
            requireId(e.id, eventIds, path);
            if (e.title.trim().isEmpty()) throw invalid(path + ".title");
            if (e.endAt <= e.startAt) throw invalid(path + ".endAt");
            requireRef(e.subjectId, subjectIds, path + ".subjectId");
        }

        Set<Long> reminderIds = new HashSet<>();
        Set<Integer> notificationIds = new HashSet<>();
        for (int i = 0; i < data.reminders.size(); i++) {
            ReminderEntity r = data.reminders.get(i);
            String path = "reminders[" + i + "]";
            requireId(r.id, reminderIds, path);
            Set<Long> targets = r.targetType == ReminderTargetType.TASK ? taskIds : eventIds;
            if (!targets.contains(r.targetId)) throw invalid(path + ".targetId");
            if (!notificationIds.add(r.notificationId)) throw invalid(path + ".notificationId");
        }
    }

    private static void requireId(long id, Set<Long> seen, String path) throws BackupException {
        if (id <= 0 || !seen.add(id)) throw invalid(path + ".id");
    }

    private static void requireRef(@Nullable Long ref, Set<Long> ids, String path) throws BackupException {
        if (ref != null && !ids.contains(ref)) throw invalid(path);
    }

    private static BackupException invalid(String path) {
        return new BackupException(BackupException.Reason.INVALID_DATA, path);
    }
}
