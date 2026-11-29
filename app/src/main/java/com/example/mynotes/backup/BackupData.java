package com.example.mynotes.backup;

import com.example.mynotes.data.local.entity.EventEntity;
import com.example.mynotes.data.local.entity.NoteEntity;
import com.example.mynotes.data.local.entity.PlanEntity;
import com.example.mynotes.data.local.entity.ReminderEntity;
import com.example.mynotes.data.local.entity.SubjectEntity;
import com.example.mynotes.data.local.entity.TaskEntity;

import java.util.ArrayList;
import java.util.List;

/** Toàn bộ dữ liệu của một bản sao lưu. */
public final class BackupData {
    public int schemaVersion = BackupJson.SCHEMA_VERSION;
    public long createdAt;
    public List<SubjectEntity> subjects = new ArrayList<>();
    public List<NoteEntity> notes = new ArrayList<>();
    public List<PlanEntity> plans = new ArrayList<>();
    public List<TaskEntity> tasks = new ArrayList<>();
    public List<EventEntity> events = new ArrayList<>();
    public List<ReminderEntity> reminders = new ArrayList<>();

    public int totalItems() {
        return subjects.size() + notes.size() + plans.size() + tasks.size() + events.size() + reminders.size();
    }
}
