package com.example.mynotes.backup;

import com.example.mynotes.core.OperationResult;
import com.example.mynotes.data.local.AppDatabase;
import com.example.mynotes.data.local.entity.ReminderEntity;
import com.example.mynotes.data.repository.ReminderRepository;
import com.example.mynotes.domain.model.ReminderState;
import com.example.mynotes.notification.ReminderScheduler;

import org.json.JSONException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.List;

/** exportBackup / restoreBackup. Chạy đồng bộ trên luồng nền. */
public class BackupRepository {
    /** Giới hạn kích thước tệp để tránh hết bộ nhớ khi chọn nhầm tệp lớn. */
    public static final int MAX_BACKUP_BYTES = 20 * 1024 * 1024;

    private final AppDatabase db;
    private final Clock clock;
    private final ReminderRepository reminders;
    private final ReminderScheduler scheduler;

    public BackupRepository(AppDatabase db, Clock clock, ReminderRepository reminders,
                            ReminderScheduler scheduler) {
        this.db = db;
        this.clock = clock;
        this.reminders = reminders;
        this.scheduler = scheduler;
    }

    /** Ảnh chụp nhất quán của toàn bộ dữ liệu. */
    public BackupData snapshot() {
        return db.runInTransaction(() -> {
            BackupData data = new BackupData();
            data.createdAt = clock.millis();
            data.subjects = db.subjectDao().getAll();
            data.notes = db.noteDao().getAll();
            data.plans = db.planDao().getAll();
            data.tasks = db.taskDao().getAll();
            data.events = db.eventDao().getAll();
            data.reminders = db.reminderDao().getAll();
            return data;
        });
    }

    public String exportJson() throws JSONException {
        return BackupJson.encode(snapshot());
    }

    /** Đọc + kiểm tra tệp backup. Không chạm vào database. */
    public static BackupData readAndValidate(InputStream input) throws IOException, BackupException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] chunk = new byte[8192];
        int total = 0;
        int read;
        while ((read = input.read(chunk)) != -1) {
            total += read;
            if (total > MAX_BACKUP_BYTES) {
                throw new BackupException(BackupException.Reason.TOO_LARGE, String.valueOf(MAX_BACKUP_BYTES));
            }
            buffer.write(chunk, 0, read);
        }
        String json = new String(buffer.toByteArray(), StandardCharsets.UTF_8);
        BackupData data = BackupJson.decode(json);
        BackupValidator.validate(data);
        return data;
    }

    /**
     * Thay toàn bộ dữ liệu bằng backup trong MỘT transaction. Nếu bất kỳ bước nào lỗi,
     * transaction rollback và database giữ nguyên như trước.
     * Sau khi commit: hủy báo thức cũ, đặt lại báo thức cho nhắc nhở còn ở tương lai.
     */
    public OperationResult<Void> restore(BackupData data) {
        List<ReminderEntity> oldScheduled;
        try {
            BackupValidator.validate(data);
            oldScheduled = db.reminderDao().getByStatus(ReminderState.SCHEDULED);
            db.runInTransaction(() -> {
                db.reminderDao().deleteAll();
                db.noteDao().deleteAll();
                db.taskDao().deleteAll();
                db.eventDao().deleteAll();
                db.planDao().deleteAll();
                db.subjectDao().deleteAll();

                db.subjectDao().insertAll(data.subjects);
                db.planDao().insertAll(data.plans);
                db.noteDao().insertAll(data.notes);
                db.taskDao().insertAll(data.tasks);
                db.eventDao().insertAll(data.events);
                db.reminderDao().insertAll(data.reminders);
            });
        } catch (BackupException | RuntimeException e) {
            return OperationResult.error(e);
        }
        for (ReminderEntity old : oldScheduled) {
            try {
                scheduler.cancel(old);
            } catch (RuntimeException ignored) {
                // Báo thức cũ sẽ tự bị bỏ qua vì reminder không còn ở trạng thái SCHEDULED.
            }
        }
        try {
            reminders.rescheduleAll(true);
        } catch (RuntimeException ignored) {
            // Dữ liệu đã khôi phục; nhắc nhở sẽ được đặt lại khi khởi động lại máy.
        }
        return OperationResult.success(null);
    }
}
