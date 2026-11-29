package com.example.mynotes.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.mynotes.backup.BackupData;
import com.example.mynotes.backup.BackupJson;
import com.example.mynotes.backup.BackupRepository;
import com.example.mynotes.core.OperationResult;
import com.example.mynotes.data.local.AppDatabase;
import com.example.mynotes.data.local.entity.ReminderEntity;
import com.example.mynotes.data.repository.EventRepository;
import com.example.mynotes.data.repository.NoteRepository;
import com.example.mynotes.data.repository.ReminderRepository;
import com.example.mynotes.data.repository.SubjectRepository;
import com.example.mynotes.data.repository.TaskRepository;
import com.example.mynotes.domain.model.EventDraft;
import com.example.mynotes.domain.model.NoteDraft;
import com.example.mynotes.domain.model.ReminderOffset;
import com.example.mynotes.domain.model.ReminderState;
import com.example.mynotes.domain.model.TaskDraft;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;

/** Export → restore khôi phục đúng dữ liệu; restore lỗi giữa chừng không làm hỏng database hiện tại. */
@RunWith(AndroidJUnit4.class)
public class BackupRestoreTest {
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final Clock CLOCK = Clock.fixed(
            LocalDateTime.of(2026, 11, 30, 10, 0).atZone(ZONE).toInstant(), ZONE);
    private static final long NOW = CLOCK.millis();
    private static final long HOUR = 3_600_000L;

    private AppDatabase db;
    private FakeReminderScheduler scheduler;
    private BackupRepository backup;
    private NoteRepository notes;

    @Before
    public void setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase.class).build();
        scheduler = new FakeReminderScheduler();
        ReminderRepository reminders = new ReminderRepository(db, CLOCK, scheduler, () -> true, () -> true);
        notes = new NoteRepository(db, CLOCK);
        backup = new BackupRepository(db, CLOCK, reminders, scheduler);

        long subjectId = new SubjectRepository(db, CLOCK).save(0, "Toán", 0xFF4355B9).getValue().id;
        NoteDraft n = new NoteDraft();
        n.title = "Ghi chú gốc";
        n.subjectId = subjectId;
        notes.save(n);
        TaskDraft t = new TaskDraft();
        t.title = "Việc gốc";
        t.dueAt = NOW + 3 * HOUR;
        new TaskRepository(db, CLOCK, reminders).save(t, ReminderOffset.HOURS_1);
        EventDraft e = new EventDraft();
        e.title = "Sự kiện gốc";
        e.startAt = NOW + HOUR;
        e.endAt = NOW + 2 * HOUR;
        new EventRepository(db, CLOCK, reminders).save(e, ReminderOffset.NONE, false);
    }

    @After
    public void tearDown() {
        db.close();
    }

    @Test
    public void exportThenRestore_replacesDataWithBackupContent() throws Exception {
        BackupData exported = BackupJson.decode(BackupJson.encode(backup.snapshot()));

        NoteDraft extra = new NoteDraft();
        extra.title = "Ghi chú thêm sau khi sao lưu";
        notes.save(extra);
        assertEquals(2, db.noteDao().getAll().size());

        OperationResult<Void> result = backup.restore(exported);
        assertTrue(result.isSuccess());
        assertEquals(exported.notes, db.noteDao().getAll());
        assertEquals(exported.subjects, db.subjectDao().getAll());
        assertEquals(exported.tasks, db.taskDao().getAll());
        assertEquals(exported.events, db.eventDao().getAll());
        // Nhắc nhở còn ở tương lai được đặt lại.
        ReminderEntity r = db.reminderDao().getAll().get(0);
        assertEquals(ReminderState.SCHEDULED, r.status);
        assertTrue(scheduler.scheduled.containsKey(r.id));
    }

    @Test
    public void failingRestore_rollsBack_andKeepsCurrentData() {
        BackupData before = backup.snapshot();

        // Dữ liệu vượt qua BackupValidator nhưng vi phạm ràng buộc NOT NULL khi insert reminder
        // (bước cuối của transaction) → phải rollback toàn bộ, kể cả các lệnh xóa trước đó.
        BackupData broken = backup.snapshot();
        broken.notes.get(0).title = "Không được xuất hiện";
        ReminderEntity bad = broken.reminders.get(0);
        bad.targetType = null;
        bad.targetId = broken.events.get(0).id;

        OperationResult<Void> result = backup.restore(broken);
        assertFalse(result.isSuccess());
        assertEquals(before.notes, db.noteDao().getAll());
        assertEquals(before.subjects, db.subjectDao().getAll());
        assertEquals(before.tasks, db.taskDao().getAll());
        assertEquals(before.events, db.eventDao().getAll());
        assertEquals(before.reminders, db.reminderDao().getAll());
    }

    @Test
    public void invalidBackup_rejectedBeforeTouchingDatabase() {
        BackupData before = backup.snapshot();
        BackupData invalid = backup.snapshot();
        invalid.notes.get(0).subjectId = 777L; // khóa ngoại không tồn tại
        assertFalse(backup.restore(invalid).isSuccess());
        assertEquals(before.notes, db.noteDao().getAll());
    }
}
