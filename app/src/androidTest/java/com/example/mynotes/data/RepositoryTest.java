package com.example.mynotes.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.mynotes.core.OperationResult;
import com.example.mynotes.data.local.AppDatabase;
import com.example.mynotes.data.local.entity.EventEntity;
import com.example.mynotes.data.local.entity.NoteEntity;
import com.example.mynotes.data.local.entity.PlanEntity;
import com.example.mynotes.data.local.entity.ReminderEntity;
import com.example.mynotes.data.local.entity.SubjectEntity;
import com.example.mynotes.data.local.entity.TaskEntity;
import com.example.mynotes.data.repository.EventRepository;
import com.example.mynotes.data.repository.EventSaveResult;
import com.example.mynotes.data.repository.NoteRepository;
import com.example.mynotes.data.repository.PlanRepository;
import com.example.mynotes.data.repository.ReminderRepository;
import com.example.mynotes.data.repository.SubjectRepository;
import com.example.mynotes.data.repository.TaskRepository;
import com.example.mynotes.domain.model.EventDraft;
import com.example.mynotes.domain.model.NoteDraft;
import com.example.mynotes.domain.model.PlanDraft;
import com.example.mynotes.domain.model.ReminderOffset;
import com.example.mynotes.domain.model.ReminderOutcome;
import com.example.mynotes.domain.model.ReminderState;
import com.example.mynotes.domain.model.ReminderTargetType;
import com.example.mynotes.domain.model.TaskDraft;
import com.example.mynotes.domain.model.TaskStatus;
import com.example.mynotes.domain.usecase.TaskRules;
import com.example.mynotes.domain.validation.ValidationError;
import com.example.mynotes.domain.validation.ValidationResult;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;

/** Kiểm thử repository với Room in-memory, đồng hồ cố định và scheduler giả. */
@RunWith(AndroidJUnit4.class)
public class RepositoryTest {
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final Clock CLOCK = Clock.fixed(
            LocalDateTime.of(2026, 11, 30, 10, 0).atZone(ZONE).toInstant(), ZONE);
    private static final long NOW = CLOCK.millis();
    private static final long HOUR = 3_600_000L;

    private AppDatabase db;
    private FakeReminderScheduler scheduler;
    private boolean canPost;
    private ReminderRepository reminders;
    private SubjectRepository subjects;
    private NoteRepository notes;
    private TaskRepository tasks;
    private EventRepository events;
    private PlanRepository plans;

    @Before
    public void setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase.class).build();
        scheduler = new FakeReminderScheduler();
        canPost = true;
        reminders = new ReminderRepository(db, CLOCK, scheduler, () -> canPost, () -> true);
        subjects = new SubjectRepository(db, CLOCK);
        notes = new NoteRepository(db, CLOCK);
        tasks = new TaskRepository(db, CLOCK, reminders);
        events = new EventRepository(db, CLOCK, reminders);
        plans = new PlanRepository(db, CLOCK);
    }

    @After
    public void tearDown() {
        db.close();
    }

    private long subject(String name) {
        OperationResult<SubjectEntity> r = subjects.save(0, name, 0xFF000000);
        assertTrue(r.isSuccess());
        return r.getValue().id;
    }

    private TaskEntity createTask(String title, Long dueAt, ReminderOffset offset) {
        TaskDraft d = new TaskDraft();
        d.title = title;
        d.dueAt = dueAt;
        OperationResult<TaskEntity> r = tasks.save(d, offset);
        assertTrue(r.toString(), r.isSuccess());
        return r.getValue();
    }

    // ------------------------------------------------------------------ Subject

    @Test
    public void subject_duplicateName_rejectedCaseInsensitive() {
        long id = subject("Toán");
        OperationResult<SubjectEntity> dup = subjects.save(0, "  toán ", 0);
        assertEquals(OperationResult.Status.INVALID, dup.getStatus());
        assertEquals(ValidationError.NAME_DUPLICATE, dup.getValidation().get(ValidationResult.FIELD_NAME));
        assertTrue(subjects.save(id, "Toán", 0xFF111111).isSuccess()); // sửa chính nó
        assertTrue(subjects.save(0, "Toán học", 0).isSuccess());
        assertEquals(2, db.subjectDao().getAll().size());
    }

    @Test
    public void subject_blankName_rejected() {
        assertEquals(ValidationError.NAME_BLANK,
                subjects.save(0, "   ", 0).getValidation().get(ValidationResult.FIELD_NAME));
        assertTrue(db.subjectDao().getAll().isEmpty());
    }

    @Test
    public void subject_delete_detachesButKeepsNotesTasksEvents() {
        long subjectId = subject("Lý");
        NoteDraft n = new NoteDraft();
        n.title = "Động lực học";
        n.subjectId = subjectId;
        long noteId = notes.save(n).getValue().id;
        TaskDraft t = new TaskDraft();
        t.title = "Bài tập";
        t.subjectId = subjectId;
        long taskId = tasks.save(t, ReminderOffset.NONE).getValue().id;
        EventDraft e = new EventDraft();
        e.title = "Thi";
        e.startAt = NOW + HOUR;
        e.endAt = NOW + 2 * HOUR;
        e.subjectId = subjectId;
        long eventId = events.save(e, ReminderOffset.NONE, false).event.id;

        assertTrue(subjects.delete(subjectId).isSuccess());

        assertNull(db.subjectDao().getById(subjectId));
        assertNull(db.noteDao().getById(noteId).subjectId);
        assertNull(db.taskDao().getById(taskId).subjectId);
        assertNull(db.eventDao().getById(eventId).subjectId);
    }

    @Test
    public void subject_archive_keepsLinks() {
        long subjectId = subject("Hóa");
        NoteDraft n = new NoteDraft();
        n.title = "Phản ứng";
        n.subjectId = subjectId;
        long noteId = notes.save(n).getValue().id;
        assertTrue(subjects.setArchived(subjectId, true).isSuccess());
        assertTrue(db.subjectDao().getById(subjectId).archived);
        assertEquals(Long.valueOf(subjectId), db.noteDao().getById(noteId).subjectId);
    }

    // ------------------------------------------------------------------ Note

    @Test
    public void note_blankTitle_notInserted() {
        NoteDraft d = new NoteDraft();
        d.title = "   ";
        d.content = "Nội dung dài vẫn phải được giữ ở UI";
        OperationResult<NoteEntity> r = notes.save(d);
        assertEquals(OperationResult.Status.INVALID, r.getStatus());
        assertEquals(ValidationError.TITLE_BLANK, r.getValidation().get(ValidationResult.FIELD_TITLE));
        assertTrue(db.noteDao().getAll().isEmpty());
        assertEquals("Nội dung dài vẫn phải được giữ ở UI", d.content); // draft không bị thay đổi
    }

    @Test
    public void note_missingSubject_rejected() {
        NoteDraft d = new NoteDraft();
        d.title = "Ghi chú";
        d.subjectId = 999L;
        assertEquals(ValidationError.SUBJECT_NOT_FOUND,
                notes.save(d).getValidation().get(ValidationResult.FIELD_SUBJECT));
        assertTrue(db.noteDao().getAll().isEmpty());
    }

    @Test
    public void note_createThenUpdate_trimsTitle_normalizesTags_keepsCreatedAt() {
        NoteDraft d = new NoteDraft();
        d.title = "  Hàm số  ";
        d.tags = "ôn thi,#chương 1, Ôn thi";
        NoteEntity created = notes.save(d).getValue();
        assertEquals("Hàm số", created.title);
        assertEquals("ôn thi, chương 1", created.tags);

        NoteDraft edit = NoteDraft.from(created);
        edit.content = "Định nghĩa";
        NoteEntity updated = notes.save(edit).getValue();
        assertEquals(created.id, updated.id);
        assertEquals(created.createdAt, updated.createdAt);
        assertEquals("Định nghĩa", db.noteDao().getById(created.id).content);
        assertEquals(1, db.noteDao().getAll().size());
    }

    @Test
    public void note_archiveAndDelete() {
        NoteDraft d = new NoteDraft();
        d.title = "Tạm";
        long id = notes.save(d).getValue().id;
        assertTrue(notes.setArchived(id, true).getValue().isArchived());
        assertTrue(notes.delete(id).isSuccess());
        assertNull(db.noteDao().getById(id));
    }

    // ------------------------------------------------------------------ Task + Reminder

    @Test
    public void task_pastDeadlineAllowed_andShownOverdue() {
        TaskEntity t = createTask("Nộp muộn", NOW - 2 * HOUR, ReminderOffset.NONE);
        assertTrue(TaskRules.isOverdue(db.taskDao().getById(t.id), NOW));
    }

    @Test
    public void task_blankTitle_rejected() {
        TaskDraft d = new TaskDraft();
        d.title = "";
        assertEquals(OperationResult.Status.INVALID, tasks.save(d, ReminderOffset.NONE).getStatus());
        assertTrue(db.taskDao().getAll().isEmpty());
    }

    @Test
    public void task_invalidPlan_rejected() {
        TaskDraft d = new TaskDraft();
        d.title = "Việc";
        d.planId = 12345L;
        assertEquals(ValidationError.PLAN_NOT_FOUND,
                tasks.save(d, ReminderOffset.NONE).getValidation().get(ValidationResult.FIELD_PLAN));
    }

    @Test
    public void task_reminder_scheduledThenCancelledOnDone_restoredOnReopen() {
        TaskEntity t = createTask("Ôn bài", NOW + 3 * HOUR, ReminderOffset.HOURS_1);
        ReminderEntity r = reminders.latestForTarget(ReminderTargetType.TASK, t.id);
        assertNotNull(r);
        assertEquals(ReminderState.SCHEDULED, r.status);
        assertEquals(NOW + 2 * HOUR, r.remindAt);
        assertEquals(Long.valueOf(NOW + 2 * HOUR), scheduler.scheduled.get(r.id));

        assertEquals(TaskStatus.TODO, tasks.setStatus(t.id, TaskStatus.DONE).getValue());
        assertEquals(ReminderState.CANCELLED, db.reminderDao().getById(r.id).status);
        assertTrue(scheduler.scheduled.isEmpty());

        tasks.setStatus(t.id, TaskStatus.TODO);
        ReminderEntity restored = reminders.latestForTarget(ReminderTargetType.TASK, t.id);
        assertEquals(ReminderState.SCHEDULED, restored.status);
        assertEquals(NOW + 2 * HOUR, restored.remindAt);
    }

    @Test
    public void task_changeDeadline_reschedulesReminder() {
        TaskEntity t = createTask("Báo cáo", NOW + 3 * HOUR, ReminderOffset.MINUTES_30);
        long oldId = reminders.latestForTarget(ReminderTargetType.TASK, t.id).id;
        TaskDraft edit = TaskDraft.from(t);
        edit.dueAt = NOW + 5 * HOUR;
        OperationResult<TaskEntity> r = tasks.save(edit, ReminderOffset.MINUTES_30);
        assertEquals(ReminderOutcome.EXACT, r.getReminderOutcome());
        assertTrue(scheduler.cancelled.contains(oldId));
        ReminderEntity latest = reminders.latestForTarget(ReminderTargetType.TASK, t.id);
        assertEquals(NOW + 5 * HOUR - 30 * 60_000L, latest.remindAt);
    }

    @Test
    public void task_reminderInPast_rejected_andNothingSaved() {
        TaskDraft d = new TaskDraft();
        d.title = "Muộn";
        d.dueAt = NOW + 10 * 60_000L;      // 10 phút nữa
        OperationResult<TaskEntity> r = tasks.save(d, ReminderOffset.HOURS_1); // nhắc 50 phút trước
        assertEquals(ValidationError.REMINDER_IN_PAST, r.getValidation().get(ValidationResult.FIELD_REMINDER));
        assertTrue(db.taskDao().getAll().isEmpty());
    }

    @Test
    public void task_reminderWithoutDue_rejected() {
        TaskDraft d = new TaskDraft();
        d.title = "Không hạn";
        assertEquals(ValidationError.REMINDER_NEEDS_TIME,
                tasks.save(d, ReminderOffset.AT_TIME).getValidation().get(ValidationResult.FIELD_REMINDER));
    }

    @Test
    public void task_delete_cancelsAndRemovesReminder() {
        TaskEntity t = createTask("Xóa", NOW + 3 * HOUR, ReminderOffset.AT_TIME);
        long reminderId = reminders.latestForTarget(ReminderTargetType.TASK, t.id).id;
        assertTrue(tasks.delete(t.id).isSuccess());
        assertNull(db.taskDao().getById(t.id));
        assertNull(db.reminderDao().getById(reminderId));
        assertTrue(scheduler.cancelled.contains(reminderId));
    }

    @Test
    public void reminder_targetMustExist() {
        assertEquals(ReminderOutcome.FAILED,
                reminders.replaceForTarget(ReminderTargetType.TASK, 999, NOW + HOUR));
        assertEquals(ValidationError.REMINDER_TARGET_NOT_FOUND,
                reminders.validate(ReminderTargetType.EVENT, 999, NOW + HOUR).get(ValidationResult.FIELD_REMINDER));
        assertTrue(db.reminderDao().getAll().isEmpty());
        assertTrue(scheduler.scheduled.isEmpty());
    }

    @Test
    public void reminder_withoutNotificationPermission_reportsAndMarksFailed() {
        canPost = false;
        TaskDraft d = new TaskDraft();
        d.title = "Không quyền";
        d.dueAt = NOW + 3 * HOUR;
        OperationResult<TaskEntity> r = tasks.save(d, ReminderOffset.HOURS_1);
        assertTrue(r.isSuccess()); // task vẫn được lưu
        assertEquals(ReminderOutcome.NO_PERMISSION, r.getReminderOutcome());
        assertEquals(ReminderState.FAILED,
                reminders.latestForTarget(ReminderTargetType.TASK, r.getValue().id).status);
        assertTrue(scheduler.scheduled.isEmpty());
    }

    @Test
    public void reminder_rescheduleAll_cancelsForDoneTasks_andFiresMissedSoon() {
        TaskEntity active = createTask("Còn", NOW + 3 * HOUR, ReminderOffset.HOURS_1);
        TaskEntity done = createTask("Xong", NOW + 3 * HOUR, ReminderOffset.HOURS_1);
        long doneReminder = reminders.latestForTarget(ReminderTargetType.TASK, done.id).id;
        db.taskDao().updateStatus(done.id, TaskStatus.DONE, NOW); // bỏ qua repository để mô phỏng dữ liệu cũ
        scheduler.scheduled.clear();

        assertEquals(1, reminders.rescheduleAll(false));
        assertEquals(ReminderState.CANCELLED, db.reminderDao().getById(doneReminder).status);
        long activeReminder = reminders.latestForTarget(ReminderTargetType.TASK, active.id).id;
        assertEquals(Long.valueOf(NOW + 2 * HOUR), scheduler.scheduled.get(activeReminder));
    }

    // ------------------------------------------------------------------ Event

    private EventDraft eventDraft(String title, long start, long end) {
        EventDraft d = new EventDraft();
        d.title = title;
        d.startAt = start;
        d.endAt = end;
        return d;
    }

    @Test
    public void event_endBeforeStart_rejected() {
        EventSaveResult r = events.save(eventDraft("Sai giờ", NOW + 2 * HOUR, NOW + HOUR), ReminderOffset.NONE, false);
        assertEquals(EventSaveResult.Status.INVALID, r.status);
        assertEquals(ValidationError.END_NOT_AFTER_START, r.validation.get(ValidationResult.FIELD_END));
        assertTrue(db.eventDao().getAll().isEmpty());
    }

    @Test
    public void event_overlap_warnsFirst_thenSavesWhenConfirmed() {
        assertEquals(EventSaveResult.Status.SAVED,
                events.save(eventDraft("Toán", NOW + HOUR, NOW + 3 * HOUR), ReminderOffset.NONE, false).status);

        EventSaveResult warn = events.save(eventDraft("Lý", NOW + 2 * HOUR, NOW + 4 * HOUR), ReminderOffset.NONE, false);
        assertEquals(EventSaveResult.Status.OVERLAP, warn.status);
        assertEquals(1, warn.overlaps.size());
        assertEquals("Toán", warn.overlaps.get(0).title);
        assertEquals(1, db.eventDao().getAll().size()); // chưa lưu

        EventSaveResult confirmed = events.save(eventDraft("Lý", NOW + 2 * HOUR, NOW + 4 * HOUR), ReminderOffset.NONE, true);
        assertEquals(EventSaveResult.Status.SAVED, confirmed.status);
        assertEquals(2, db.eventDao().getAll().size());
    }

    @Test
    public void event_editingItself_isNotAnOverlap() {
        EventEntity e = events.save(eventDraft("Toán", NOW + HOUR, NOW + 2 * HOUR), ReminderOffset.NONE, false).event;
        EventDraft edit = EventDraft.from(e);
        edit.endAt = NOW + 3 * HOUR;
        assertEquals(EventSaveResult.Status.SAVED, events.save(edit, ReminderOffset.NONE, false).status);
    }

    @Test
    public void event_delete_cancelsReminder() {
        EventEntity e = events.save(eventDraft("Họp nhóm", NOW + 2 * HOUR, NOW + 3 * HOUR),
                ReminderOffset.MINUTES_15, false).event;
        long reminderId = reminders.latestForTarget(ReminderTargetType.EVENT, e.id).id;
        assertTrue(events.delete(e.id).isSuccess());
        assertTrue(scheduler.cancelled.contains(reminderId));
        assertTrue(db.reminderDao().getAll().isEmpty());
    }

    // ------------------------------------------------------------------ Plan

    @Test
    public void plan_delete_detachesTasks_notDeletes() {
        PlanDraft p = new PlanDraft();
        p.name = "Ôn thi";
        PlanEntity plan = plans.save(p).getValue();
        TaskEntity a = createTask("A", null, ReminderOffset.NONE);
        TaskEntity b = createTask("B", null, ReminderOffset.NONE);
        assertTrue(plans.addTasks(plan.id, Arrays.asList(a.id, b.id)).isSuccess());
        for (TaskEntity t : db.taskDao().getAll()) assertEquals(Long.valueOf(plan.id), t.planId);

        assertTrue(plans.delete(plan.id).isSuccess());
        assertNull(db.planDao().getById(plan.id));
        List<TaskEntity> all = db.taskDao().getAll();
        assertEquals(2, all.size());
        for (TaskEntity t : all) assertNull(t.planId);
    }

    @Test
    public void plan_endBeforeStart_rejected() {
        PlanDraft p = new PlanDraft();
        p.name = "Sai ngày";
        p.startDate = 20_000L;
        p.endDate = 19_999L;
        assertEquals(ValidationError.PLAN_END_BEFORE_START,
                plans.save(p).getValidation().get(ValidationResult.FIELD_END));
        assertTrue(db.planDao().getAll().isEmpty());
    }

    @Test
    public void task_removeFromPlan_keepsTask() {
        PlanDraft p = new PlanDraft();
        p.name = "Kế hoạch";
        long planId = plans.save(p).getValue().id;
        TaskEntity t = createTask("Việc", null, ReminderOffset.NONE);
        assertTrue(tasks.setPlan(t.id, planId).isSuccess());
        assertEquals(Long.valueOf(planId), db.taskDao().getById(t.id).planId);
        assertTrue(tasks.setPlan(t.id, null).isSuccess());
        assertNull(db.taskDao().getById(t.id).planId);
        assertFalse(db.taskDao().getAll().isEmpty());
    }
}
