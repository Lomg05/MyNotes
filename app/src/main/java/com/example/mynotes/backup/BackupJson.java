package com.example.mynotes.backup;

import androidx.annotation.Nullable;

import com.example.mynotes.data.local.entity.EventEntity;
import com.example.mynotes.data.local.entity.NoteEntity;
import com.example.mynotes.data.local.entity.PlanEntity;
import com.example.mynotes.data.local.entity.ReminderEntity;
import com.example.mynotes.data.local.entity.SubjectEntity;
import com.example.mynotes.data.local.entity.TaskEntity;
import com.example.mynotes.domain.model.ReminderState;
import com.example.mynotes.domain.model.ReminderTargetType;
import com.example.mynotes.domain.model.TaskPriority;
import com.example.mynotes.domain.model.TaskStatus;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Định dạng backup JSON:
 * <pre>
 * { "format": "mynotes-backup", "schemaVersion": 1, "createdAt": &lt;millis&gt;,
 *   "subjects": [...], "notes": [...], "plans": [...], "tasks": [...], "events": [...], "reminders": [...] }
 * </pre>
 * decode() kiểm tra cấu trúc + kiểu dữ liệu, sau đó BackupValidator kiểm tra ràng buộc nghiệp vụ.
 */
public final class BackupJson {
    public static final String FORMAT = "mynotes-backup";
    public static final int SCHEMA_VERSION = 1;

    private BackupJson() {
    }

    // ---------------------------------------------------------------- encode

    public static String encode(BackupData data) throws JSONException {
        JSONObject root = new JSONObject();
        root.put("format", FORMAT);
        root.put("schemaVersion", data.schemaVersion);
        root.put("createdAt", data.createdAt);

        JSONArray subjects = new JSONArray();
        for (SubjectEntity s : data.subjects) {
            subjects.put(new JSONObject()
                    .put("id", s.id)
                    .put("name", s.name)
                    .put("color", s.color)
                    .put("archived", s.archived)
                    .put("createdAt", s.createdAt));
        }
        root.put("subjects", subjects);

        JSONArray notes = new JSONArray();
        for (NoteEntity n : data.notes) {
            notes.put(new JSONObject()
                    .put("id", n.id)
                    .put("title", n.title)
                    .put("content", n.content)
                    .put("subjectId", nullable(n.subjectId))
                    .put("tags", n.tags)
                    .put("createdAt", n.createdAt)
                    .put("updatedAt", n.updatedAt)
                    .put("archivedAt", nullable(n.archivedAt)));
        }
        root.put("notes", notes);

        JSONArray plans = new JSONArray();
        for (PlanEntity p : data.plans) {
            plans.put(new JSONObject()
                    .put("id", p.id)
                    .put("name", p.name)
                    .put("goal", p.goal)
                    .put("startDate", nullable(p.startDate))
                    .put("endDate", nullable(p.endDate))
                    .put("createdAt", p.createdAt)
                    .put("updatedAt", p.updatedAt));
        }
        root.put("plans", plans);

        JSONArray tasks = new JSONArray();
        for (TaskEntity t : data.tasks) {
            tasks.put(new JSONObject()
                    .put("id", t.id)
                    .put("title", t.title)
                    .put("description", t.description)
                    .put("dueAt", nullable(t.dueAt))
                    .put("priority", t.priority.name())
                    .put("status", t.status.name())
                    .put("subjectId", nullable(t.subjectId))
                    .put("planId", nullable(t.planId))
                    .put("createdAt", t.createdAt)
                    .put("updatedAt", t.updatedAt));
        }
        root.put("tasks", tasks);

        JSONArray events = new JSONArray();
        for (EventEntity e : data.events) {
            events.put(new JSONObject()
                    .put("id", e.id)
                    .put("title", e.title)
                    .put("startAt", e.startAt)
                    .put("endAt", e.endAt)
                    .put("subjectId", nullable(e.subjectId))
                    .put("location", e.location == null ? JSONObject.NULL : e.location)
                    .put("description", e.description)
                    .put("color", e.color)
                    .put("createdAt", e.createdAt)
                    .put("updatedAt", e.updatedAt));
        }
        root.put("events", events);

        JSONArray reminders = new JSONArray();
        for (ReminderEntity r : data.reminders) {
            reminders.put(new JSONObject()
                    .put("id", r.id)
                    .put("targetType", r.targetType.name())
                    .put("targetId", r.targetId)
                    .put("remindAt", r.remindAt)
                    .put("status", r.status.name())
                    .put("notificationId", r.notificationId)
                    .put("createdAt", r.createdAt)
                    .put("updatedAt", r.updatedAt));
        }
        root.put("reminders", reminders);
        return root.toString(2);
    }

    private static Object nullable(@Nullable Long value) {
        return value == null ? JSONObject.NULL : value;
    }

    // ---------------------------------------------------------------- decode

    public static BackupData decode(String json) throws BackupException {
        JSONObject root;
        try {
            root = new JSONObject(json);
        } catch (JSONException e) {
            throw new BackupException(BackupException.Reason.INVALID_JSON, "root");
        }
        if (!root.has("schemaVersion") || !FORMAT.equals(root.optString("format", null))) {
            throw new BackupException(BackupException.Reason.NOT_A_BACKUP, "format/schemaVersion");
        }
        int version = root.optInt("schemaVersion", -1);
        if (version != SCHEMA_VERSION) {
            throw new BackupException(BackupException.Reason.UNSUPPORTED_VERSION, String.valueOf(version));
        }
        BackupData data = new BackupData();
        data.schemaVersion = version;
        data.createdAt = requireLong(root, "createdAt", "createdAt");

        JSONArray subjects = requireArray(root, "subjects");
        for (int i = 0; i < subjects.length(); i++) {
            String path = "subjects[" + i + "]";
            JSONObject o = requireObject(subjects, i, path);
            SubjectEntity s = new SubjectEntity();
            s.id = requireLong(o, "id", path);
            s.name = requireString(o, "name", path);
            s.color = (int) requireLong(o, "color", path);
            s.archived = requireBoolean(o, "archived", path);
            s.createdAt = requireLong(o, "createdAt", path);
            data.subjects.add(s);
        }

        JSONArray notes = requireArray(root, "notes");
        for (int i = 0; i < notes.length(); i++) {
            String path = "notes[" + i + "]";
            JSONObject o = requireObject(notes, i, path);
            NoteEntity n = new NoteEntity();
            n.id = requireLong(o, "id", path);
            n.title = requireString(o, "title", path);
            n.content = requireString(o, "content", path);
            n.subjectId = optionalLong(o, "subjectId", path);
            n.tags = requireString(o, "tags", path);
            n.createdAt = requireLong(o, "createdAt", path);
            n.updatedAt = requireLong(o, "updatedAt", path);
            n.archivedAt = optionalLong(o, "archivedAt", path);
            data.notes.add(n);
        }

        JSONArray plans = requireArray(root, "plans");
        for (int i = 0; i < plans.length(); i++) {
            String path = "plans[" + i + "]";
            JSONObject o = requireObject(plans, i, path);
            PlanEntity p = new PlanEntity();
            p.id = requireLong(o, "id", path);
            p.name = requireString(o, "name", path);
            p.goal = requireString(o, "goal", path);
            p.startDate = optionalLong(o, "startDate", path);
            p.endDate = optionalLong(o, "endDate", path);
            p.createdAt = requireLong(o, "createdAt", path);
            p.updatedAt = requireLong(o, "updatedAt", path);
            data.plans.add(p);
        }

        JSONArray tasks = requireArray(root, "tasks");
        for (int i = 0; i < tasks.length(); i++) {
            String path = "tasks[" + i + "]";
            JSONObject o = requireObject(tasks, i, path);
            TaskEntity t = new TaskEntity();
            t.id = requireLong(o, "id", path);
            t.title = requireString(o, "title", path);
            t.description = requireString(o, "description", path);
            t.dueAt = optionalLong(o, "dueAt", path);
            t.priority = requireEnum(o, "priority", TaskPriority.class, path);
            t.status = requireEnum(o, "status", TaskStatus.class, path);
            t.subjectId = optionalLong(o, "subjectId", path);
            t.planId = optionalLong(o, "planId", path);
            t.createdAt = requireLong(o, "createdAt", path);
            t.updatedAt = requireLong(o, "updatedAt", path);
            data.tasks.add(t);
        }

        JSONArray events = requireArray(root, "events");
        for (int i = 0; i < events.length(); i++) {
            String path = "events[" + i + "]";
            JSONObject o = requireObject(events, i, path);
            EventEntity e = new EventEntity();
            e.id = requireLong(o, "id", path);
            e.title = requireString(o, "title", path);
            e.startAt = requireLong(o, "startAt", path);
            e.endAt = requireLong(o, "endAt", path);
            e.subjectId = optionalLong(o, "subjectId", path);
            e.location = optionalString(o, "location", path);
            e.description = requireString(o, "description", path);
            e.color = (int) requireLong(o, "color", path);
            e.createdAt = requireLong(o, "createdAt", path);
            e.updatedAt = requireLong(o, "updatedAt", path);
            data.events.add(e);
        }

        JSONArray reminders = requireArray(root, "reminders");
        for (int i = 0; i < reminders.length(); i++) {
            String path = "reminders[" + i + "]";
            JSONObject o = requireObject(reminders, i, path);
            ReminderEntity r = new ReminderEntity();
            r.id = requireLong(o, "id", path);
            r.targetType = requireEnum(o, "targetType", ReminderTargetType.class, path);
            r.targetId = requireLong(o, "targetId", path);
            r.remindAt = requireLong(o, "remindAt", path);
            r.status = requireEnum(o, "status", ReminderState.class, path);
            r.notificationId = (int) requireLong(o, "notificationId", path);
            r.createdAt = requireLong(o, "createdAt", path);
            r.updatedAt = requireLong(o, "updatedAt", path);
            data.reminders.add(r);
        }
        return data;
    }

    private static BackupException invalid(String path) {
        return new BackupException(BackupException.Reason.INVALID_DATA, path);
    }

    private static JSONArray requireArray(JSONObject root, String key) throws BackupException {
        JSONArray array = root.optJSONArray(key);
        if (array == null) throw invalid(key);
        return array;
    }

    private static JSONObject requireObject(JSONArray array, int index, String path) throws BackupException {
        JSONObject object = array.optJSONObject(index);
        if (object == null) throw invalid(path);
        return object;
    }

    private static long requireLong(JSONObject o, String key, String path) throws BackupException {
        Object value = o.opt(key);
        if (!(value instanceof Number)) throw invalid(path + "." + key);
        return ((Number) value).longValue();
    }

    @Nullable
    private static Long optionalLong(JSONObject o, String key, String path) throws BackupException {
        if (o.isNull(key)) return null;
        return requireLong(o, key, path);
    }

    private static String requireString(JSONObject o, String key, String path) throws BackupException {
        Object value = o.opt(key);
        if (!(value instanceof String)) throw invalid(path + "." + key);
        return (String) value;
    }

    @Nullable
    private static String optionalString(JSONObject o, String key, String path) throws BackupException {
        if (o.isNull(key)) return null;
        return requireString(o, key, path);
    }

    private static boolean requireBoolean(JSONObject o, String key, String path) throws BackupException {
        Object value = o.opt(key);
        if (!(value instanceof Boolean)) throw invalid(path + "." + key);
        return (Boolean) value;
    }

    private static <E extends Enum<E>> E requireEnum(JSONObject o, String key, Class<E> type, String path)
            throws BackupException {
        String value = requireString(o, key, path);
        try {
            return Enum.valueOf(type, value);
        } catch (IllegalArgumentException e) {
            throw invalid(path + "." + key);
        }
    }
}
