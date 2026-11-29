package com.example.mynotes.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.mynotes.data.local.AppDatabase;
import com.example.mynotes.data.local.entity.EventEntity;
import com.example.mynotes.data.local.entity.NoteEntity;
import com.example.mynotes.data.local.entity.PlanEntity;
import com.example.mynotes.data.local.entity.ReminderEntity;
import com.example.mynotes.data.local.entity.SubjectEntity;
import com.example.mynotes.data.local.entity.TaskEntity;
import com.example.mynotes.domain.model.ReminderState;
import com.example.mynotes.domain.model.TaskPriority;
import com.example.mynotes.domain.model.TaskStatus;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.util.List;

/**
 * App crash khi mở trên máy từng cài bản Kotlin: file "mynotes.db" ở version 5 trong khi bản Java
 * khai báo version 1 → Room báo "A migration from 5 to 1 was required". Test này tái hiện các trạng thái
 * CSDL có thể gặp trên máy người dùng và kiểm tra app mở được, dữ liệu được giữ.
 */
@RunWith(AndroidJUnit4.class)
public class MigrationTest {
    private static final String DB = "migration-test.db";
    private Context context;
    private AppDatabase room;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        context.deleteDatabase(DB);
    }

    @After
    public void tearDown() {
        if (room != null) room.close();
        context.deleteDatabase(DB);
    }

    private SQLiteDatabase raw() {
        File file = context.getDatabasePath(DB);
        //noinspection ResultOfMethodCallIgnored
        file.getParentFile().mkdirs();
        return SQLiteDatabase.openOrCreateDatabase(file, null);
    }

    private AppDatabase open() {
        room = AppDatabase.builder(context, DB).allowMainThreadQueries().build();
        return room;
    }

    /** Schema đúng như bản Kotlin v5 tạo ra (lấy từ CSDL thực trên emulator). */
    private static void createKotlinV5(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE `subjects` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `color` INTEGER NOT NULL, `isArchived` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE `notes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `content` TEXT NOT NULL, `subjectId` INTEGER, `tags` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `archivedAt` INTEGER, FOREIGN KEY(`subjectId`) REFERENCES `subjects`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )");
        db.execSQL("CREATE INDEX `index_notes_subjectId` ON `notes` (`subjectId`)");
        db.execSQL("CREATE TABLE `tasks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `description` TEXT NOT NULL, `dueAt` INTEGER, `priority` TEXT NOT NULL, `status` TEXT NOT NULL, `subjectId` INTEGER, `planId` INTEGER, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, FOREIGN KEY(`subjectId`) REFERENCES `subjects`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )");
        db.execSQL("CREATE INDEX `index_tasks_subjectId` ON `tasks` (`subjectId`)");
        db.execSQL("CREATE INDEX `index_tasks_planId` ON `tasks` (`planId`)");
        db.execSQL("CREATE INDEX `index_tasks_dueAt` ON `tasks` (`dueAt`)");
        db.execSQL("CREATE INDEX `index_tasks_status` ON `tasks` (`status`)");
        db.execSQL("CREATE TABLE `events` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `startAt` INTEGER NOT NULL, `endAt` INTEGER NOT NULL, `subjectId` INTEGER, `location` TEXT NOT NULL, `description` TEXT NOT NULL, `color` INTEGER, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, FOREIGN KEY(`subjectId`) REFERENCES `subjects`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )");
        db.execSQL("CREATE INDEX `index_events_subjectId` ON `events` (`subjectId`)");
        db.execSQL("CREATE INDEX `index_events_startAt` ON `events` (`startAt`)");
        db.execSQL("CREATE INDEX `index_events_endAt` ON `events` (`endAt`)");
        db.execSQL("CREATE TABLE `plans` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `goal` TEXT NOT NULL, `startDate` INTEGER, `endDate` INTEGER, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE `reminders` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `targetType` TEXT NOT NULL, `targetId` INTEGER NOT NULL, `remindAt` INTEGER NOT NULL, `status` TEXT NOT NULL, `notificationId` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)");
        db.execSQL("CREATE INDEX `index_reminders_targetType_targetId` ON `reminders` (`targetType`, `targetId`)");
        db.execSQL("CREATE INDEX `index_reminders_remindAt` ON `reminders` (`remindAt`)");
        db.execSQL("CREATE INDEX `index_reminders_status` ON `reminders` (`status`)");
        db.execSQL("CREATE TABLE room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)");
        db.execSQL("INSERT INTO room_master_table VALUES (42, 'kotlin-v5-hash')");
        db.setVersion(5);
    }

    @Test
    public void kotlinV5Database_opensAndKeepsData() {
        SQLiteDatabase db = raw();
        createKotlinV5(db);
        long day = 20_784L;                       // 27/11/2026
        long dayMillis = day * 86_400_000L;
        // Màu lưu kiểu Long không dấu của Kotlin.
        db.execSQL("INSERT INTO subjects VALUES (1, 'Toán', " + (0xFF4355B9L & 0xFFFFFFFFL) + ", 1, 100)");
        db.execSQL("INSERT INTO plans VALUES (7, 'Ôn thi', 'Mục tiêu', " + dayMillis + ", " + (dayMillis + 3 * 86_400_000L) + ", 100, 100)");
        db.execSQL("INSERT INTO notes VALUES (1, 'Ghi chú cũ', 'Nội dung', 1, 'ôn thi', 100, 200, NULL)");
        db.execSQL("INSERT INTO notes VALUES (2, 'Môn đã mất', '', 99, '', 100, 300, NULL)");
        db.execSQL("INSERT INTO tasks VALUES (1, 'Việc trong plan', '', 5000, 'URGENT', 'IN_PROGRESS', 1, 7, 100, 100)");
        db.execSQL("INSERT INTO tasks VALUES (2, 'Plan đã mất', '', NULL, 'WEIRD', 'DONE', NULL, 55, 100, 100)");
        db.execSQL("INSERT INTO events VALUES (1, 'Thi', 1000, 2000, 1, '', 'mô tả', NULL, 100, 100)");
        db.execSQL("INSERT INTO events VALUES (2, 'Họp', 3000, 3000, NULL, ' Phòng A ', '', 4294901760, 100, 100)");
        db.execSQL("INSERT INTO reminders VALUES (1, 'TASK', 1, 4000, 'SCHEDULED', 1001, 100, 100)");
        db.execSQL("INSERT INTO reminders VALUES (2, 'TASK', 999, 4000, 'SCHEDULED', 1002, 100, 100)");
        db.close();

        AppDatabase app = open();

        List<SubjectEntity> subjects = app.subjectDao().getAll();
        assertEquals(1, subjects.size());
        assertTrue(subjects.get(0).archived);
        assertEquals(0xFF4355B9, subjects.get(0).color);

        PlanEntity plan = app.planDao().getById(7);
        assertEquals(Long.valueOf(day), plan.startDate);
        assertEquals(Long.valueOf(day + 3), plan.endDate);

        NoteEntity kept = app.noteDao().getById(1);
        assertEquals("Ghi chú cũ", kept.title);
        assertEquals(Long.valueOf(1), kept.subjectId);           // liên kết môn học được giữ
        assertNull(app.noteDao().getById(2).subjectId);          // liên kết hỏng được bỏ

        TaskEntity t1 = app.taskDao().getById(1);
        assertEquals(TaskPriority.URGENT, t1.priority);
        assertEquals(TaskStatus.IN_PROGRESS, t1.status);
        assertEquals(Long.valueOf(7), t1.planId);
        assertEquals(Long.valueOf(1), t1.subjectId);
        TaskEntity t2 = app.taskDao().getById(2);
        assertEquals(TaskPriority.NORMAL, t2.priority);          // giá trị enum lạ → mặc định
        assertNull(t2.planId);

        EventEntity e1 = app.eventDao().getById(1);
        assertNull(e1.location);
        assertEquals(0xFF4355B9, e1.color);
        EventEntity e2 = app.eventDao().getById(2);
        assertEquals("Phòng A", e2.location);
        assertEquals(0xFFFF0000, e2.color);
        assertTrue(e2.endAt > e2.startAt);                        // sự kiện cũ end == start được sửa

        List<ReminderEntity> reminders = app.reminderDao().getAll();
        assertEquals(1, reminders.size());                        // nhắc trỏ tới task không tồn tại bị xóa
        assertEquals(ReminderState.SCHEDULED, reminders.get(0).status);

        // Ghi tiếp bình thường sau migration (FK tới plans hoạt động).
        TaskEntity t = new TaskEntity();
        t.title = "Mới";
        t.planId = 7L;
        assertTrue(app.taskDao().insert(t) > 2);
    }

    @Test
    public void javaV1Database_opensAndKeepsData() {
        SQLiteDatabase db = raw();
        // Schema bản Java v1 (giống v6).
        db.execSQL("CREATE TABLE `subjects` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `color` INTEGER NOT NULL, `archived` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE `notes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `content` TEXT NOT NULL, `subjectId` INTEGER, `tags` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `archivedAt` INTEGER, FOREIGN KEY(`subjectId`) REFERENCES `subjects`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )");
        db.execSQL("CREATE INDEX `index_notes_subjectId` ON `notes` (`subjectId`)");
        db.execSQL("CREATE INDEX `index_notes_updatedAt` ON `notes` (`updatedAt`)");
        db.execSQL("CREATE TABLE `plans` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `goal` TEXT NOT NULL, `startDate` INTEGER, `endDate` INTEGER, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE `tasks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `description` TEXT NOT NULL, `dueAt` INTEGER, `priority` TEXT NOT NULL, `status` TEXT NOT NULL, `subjectId` INTEGER, `planId` INTEGER, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, FOREIGN KEY(`subjectId`) REFERENCES `subjects`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL , FOREIGN KEY(`planId`) REFERENCES `plans`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )");
        db.execSQL("CREATE INDEX `index_tasks_subjectId` ON `tasks` (`subjectId`)");
        db.execSQL("CREATE INDEX `index_tasks_planId` ON `tasks` (`planId`)");
        db.execSQL("CREATE INDEX `index_tasks_dueAt` ON `tasks` (`dueAt`)");
        db.execSQL("CREATE TABLE `events` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `startAt` INTEGER NOT NULL, `endAt` INTEGER NOT NULL, `subjectId` INTEGER, `location` TEXT, `description` TEXT NOT NULL, `color` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, FOREIGN KEY(`subjectId`) REFERENCES `subjects`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )");
        db.execSQL("CREATE INDEX `index_events_subjectId` ON `events` (`subjectId`)");
        db.execSQL("CREATE INDEX `index_events_startAt` ON `events` (`startAt`)");
        db.execSQL("CREATE INDEX `index_events_endAt` ON `events` (`endAt`)");
        db.execSQL("CREATE TABLE `reminders` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `targetType` TEXT NOT NULL, `targetId` INTEGER NOT NULL, `remindAt` INTEGER NOT NULL, `status` TEXT NOT NULL, `notificationId` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)");
        db.execSQL("CREATE INDEX `index_reminders_targetType_targetId` ON `reminders` (`targetType`, `targetId`)");
        db.execSQL("CREATE INDEX `index_reminders_status` ON `reminders` (`status`)");
        db.execSQL("CREATE TABLE room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)");
        db.execSQL("INSERT INTO notes VALUES (1, 'Ghi chú v1', '', NULL, '', 1, 2, NULL)");
        db.setVersion(1);
        db.close();

        assertEquals("Ghi chú v1", open().noteDao().getById(1).title);
    }

    @Test
    public void veryOldKotlinVersion_isRecreatedInsteadOfCrashing() {
        SQLiteDatabase db = raw();
        db.execSQL("CREATE TABLE notes (id INTEGER PRIMARY KEY, body TEXT)");
        db.setVersion(3);
        db.close();
        assertTrue(open().noteDao().getAll().isEmpty());
    }

    @Test
    public void newerDatabaseVersion_isRecreatedInsteadOfCrashing() {
        SQLiteDatabase db = raw();
        db.execSQL("CREATE TABLE notes (id INTEGER PRIMARY KEY)");
        db.setVersion(AppDatabase.VERSION + 3);
        db.close();
        assertTrue(open().subjectDao().getAll().isEmpty());
    }
}
