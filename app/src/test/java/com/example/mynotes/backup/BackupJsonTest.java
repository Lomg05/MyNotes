package com.example.mynotes.backup;

import static com.example.mynotes.testutil.Fixtures.HOUR;
import static com.example.mynotes.testutil.Fixtures.NOW;
import static com.example.mynotes.testutil.Fixtures.event;
import static com.example.mynotes.testutil.Fixtures.note;
import static com.example.mynotes.testutil.Fixtures.plan;
import static com.example.mynotes.testutil.Fixtures.task;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.fail;

import com.example.mynotes.data.local.entity.EventEntity;
import com.example.mynotes.data.local.entity.NoteEntity;
import com.example.mynotes.data.local.entity.ReminderEntity;
import com.example.mynotes.data.local.entity.SubjectEntity;
import com.example.mynotes.data.local.entity.TaskEntity;
import com.example.mynotes.domain.model.ReminderState;
import com.example.mynotes.domain.model.ReminderTargetType;
import com.example.mynotes.domain.model.TaskPriority;
import com.example.mynotes.domain.model.TaskStatus;

import org.json.JSONObject;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

public class BackupJsonTest {

    static BackupData sample() {
        BackupData d = new BackupData();
        d.createdAt = NOW;
        SubjectEntity s = new SubjectEntity();
        s.id = 1;
        s.name = "Toán";
        s.color = 0xFF4355B9;
        s.createdAt = NOW;
        d.subjects.add(s);
        d.plans.add(plan(1, "Ôn thi cuối kỳ", 20_000L, 20_010L));
        NoteEntity n = note(1, "Đạo hàm", "Nội dung \"có ngoặc\"\nvà xuống dòng", NOW);
        n.subjectId = 1L;
        n.tags = "ôn thi";
        d.notes.add(n);
        TaskEntity t = task(1, "Bài tập", NOW + HOUR, TaskStatus.IN_PROGRESS, TaskPriority.URGENT);
        t.subjectId = 1L;
        t.planId = 1L;
        d.tasks.add(t);
        d.tasks.add(task(2, null, TaskStatus.TODO));
        EventEntity e = event(1, "Thi giữa kỳ", NOW + 2 * HOUR, NOW + 3 * HOUR);
        e.location = "Phòng A1";
        d.events.add(e);
        ReminderEntity r = new ReminderEntity();
        r.id = 1;
        r.targetType = ReminderTargetType.TASK;
        r.targetId = 1;
        r.remindAt = NOW + HOUR / 2;
        r.status = ReminderState.SCHEDULED;
        r.notificationId = 1001;
        d.reminders.add(r);
        return d;
    }

    @Test
    public void encodeDecode_roundTripPreservesAllFields() throws Exception {
        BackupData original = sample();
        BackupData decoded = BackupJson.decode(BackupJson.encode(original));
        assertEquals(BackupJson.SCHEMA_VERSION, decoded.schemaVersion);
        assertEquals(original.createdAt, decoded.createdAt);
        assertEquals(original.subjects, decoded.subjects);
        assertEquals(original.plans, decoded.plans);
        assertEquals(original.notes, decoded.notes);
        assertEquals(original.tasks, decoded.tasks);
        assertEquals(original.events, decoded.events);
        assertEquals(original.reminders, decoded.reminders);
        assertNull(decoded.tasks.get(1).dueAt);
        BackupValidator.validate(decoded);
    }

    @Test
    public void readAndValidate_acceptsValidStream() throws Exception {
        byte[] bytes = BackupJson.encode(sample()).getBytes(StandardCharsets.UTF_8);
        BackupData data = BackupRepository.readAndValidate(new ByteArrayInputStream(bytes));
        assertEquals(2, data.tasks.size());
    }

    private static void expect(BackupException.Reason reason, String json) {
        try {
            BackupData data = BackupJson.decode(json);
            BackupValidator.validate(data);
            fail("Phải từ chối backup: " + reason);
        } catch (BackupException e) {
            assertEquals(reason, e.reason);
        }
    }

    @Test
    public void rejects_invalidJson() {
        expect(BackupException.Reason.INVALID_JSON, "{ không phải json");
        expect(BackupException.Reason.INVALID_JSON, "");
    }

    @Test
    public void rejects_missingFormatOrVersion() throws Exception {
        expect(BackupException.Reason.NOT_A_BACKUP, "{\"hello\": 1}");
        JSONObject root = new JSONObject(BackupJson.encode(sample()));
        root.remove("schemaVersion");
        expect(BackupException.Reason.NOT_A_BACKUP, root.toString());
    }

    @Test
    public void rejects_unsupportedVersion() throws Exception {
        JSONObject root = new JSONObject(BackupJson.encode(sample()));
        root.put("schemaVersion", 99);
        try {
            BackupJson.decode(root.toString());
            fail();
        } catch (BackupException e) {
            assertEquals(BackupException.Reason.UNSUPPORTED_VERSION, e.reason);
            assertEquals("99", e.detail);
        }
    }

    @Test
    public void rejects_missingArrayOrWrongType() throws Exception {
        JSONObject root = new JSONObject(BackupJson.encode(sample()));
        root.remove("tasks");
        expect(BackupException.Reason.INVALID_DATA, root.toString());

        root = new JSONObject(BackupJson.encode(sample()));
        root.getJSONArray("notes").getJSONObject(0).put("title", 123);
        expect(BackupException.Reason.INVALID_DATA, root.toString());
    }

    @Test
    public void rejects_unknownEnum() throws Exception {
        JSONObject root = new JSONObject(BackupJson.encode(sample()));
        root.getJSONArray("tasks").getJSONObject(0).put("status", "FINISHED");
        try {
            BackupJson.decode(root.toString());
            fail();
        } catch (BackupException e) {
            assertEquals(BackupException.Reason.INVALID_DATA, e.reason);
            assertEquals("tasks[0].status", e.detail);
        }
    }

    @Test
    public void validator_rejectsBrokenForeignKey() {
        BackupData d = sample();
        d.notes.get(0).subjectId = 999L;
        assertInvalid(d, "notes[0].subjectId");
    }

    @Test
    public void validator_rejectsDuplicateIds() {
        BackupData d = sample();
        d.tasks.get(1).id = 1;
        assertInvalid(d, "tasks[1].id");
    }

    @Test
    public void validator_rejectsEventEndBeforeStart() {
        BackupData d = sample();
        d.events.get(0).endAt = d.events.get(0).startAt;
        assertInvalid(d, "events[0].endAt");
    }

    @Test
    public void validator_rejectsBlankTitle() {
        BackupData d = sample();
        d.tasks.get(0).title = "  ";
        assertInvalid(d, "tasks[0].title");
    }

    @Test
    public void validator_rejectsReminderWithMissingTarget() {
        BackupData d = sample();
        d.reminders.get(0).targetType = ReminderTargetType.EVENT;
        d.reminders.get(0).targetId = 42;
        assertInvalid(d, "reminders[0].targetId");
    }

    private static void assertInvalid(BackupData d, String detail) {
        try {
            BackupValidator.validate(d);
            fail("Phải từ chối: " + detail);
        } catch (BackupException e) {
            assertEquals(BackupException.Reason.INVALID_DATA, e.reason);
            assertEquals(detail, e.detail);
        }
    }
}
