package com.example.mynotes.data.local;

import androidx.annotation.NonNull;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

/**
 * Lịch sử phiên bản CSDL "mynotes.db":
 * <ul>
 *   <li>v2–v5: bản Kotlin/Compose trước đây (cùng tên file). v5 có schema gần giống hiện tại.</li>
 *   <li>v1: bản Java đầu tiên (schema giống v6).</li>
 *   <li>v6: schema hiện tại.</li>
 * </ul>
 * Không có migration thì Room ném IllegalStateException ngay khi mở → app crash trên máy từng cài bản cũ.
 */
public final class Migrations {

    private Migrations() {
    }

    /** Bản Java v1 → v6: schema không đổi, chỉ nâng số phiên bản để vượt qua v5 của bản Kotlin. */
    public static final Migration MIGRATION_1_6 = new Migration(1, 6) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            // Không thay đổi schema.
        }
    };

    /**
     * Bản Kotlin v5 → v6, GIỮ dữ liệu người dùng. Khác biệt cần chuyển:
     * subjects.isArchived → archived; màu lưu Long không dấu → int có dấu; plans.startDate/endDate
     * từ epoch millis → epochDay; events.location "" → NULL, events.color NULL → màu mặc định;
     * tasks thêm FK planId → plans; bỏ các index không còn dùng; bỏ liên kết/nhắc nhở trỏ tới dữ liệu không tồn tại.
     *
     * Không phụ thuộc trạng thái PRAGMA foreign_keys: bảng con được chép ra bảng tạm và xóa trước khi
     * dựng lại bảng cha, để việc DROP bảng cha không kích hoạt ON DELETE SET NULL trên dữ liệu đã chép.
     */
    public static final Migration MIGRATION_5_6 = new Migration(5, 6) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            // 1) Chép bảng con ra bảng tạm (không có khóa ngoại), rồi xóa bảng con.
            db.execSQL("CREATE TEMP TABLE tmp_notes AS SELECT * FROM notes");
            db.execSQL("CREATE TEMP TABLE tmp_tasks AS SELECT * FROM tasks");
            db.execSQL("CREATE TEMP TABLE tmp_events AS SELECT * FROM events");
            db.execSQL("DROP TABLE notes");
            db.execSQL("DROP TABLE tasks");
            db.execSQL("DROP TABLE events");

            // 2) subjects: đổi tên cột isArchived → archived, chuẩn hóa màu về int 32-bit có dấu.
            db.execSQL("CREATE TABLE `subjects_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                    + "`name` TEXT NOT NULL, `color` INTEGER NOT NULL, `archived` INTEGER NOT NULL, "
                    + "`createdAt` INTEGER NOT NULL)");
            db.execSQL("INSERT INTO subjects_new (id, name, color, archived, createdAt) "
                    + "SELECT id, name, " + signedColor("color") + ", isArchived, createdAt FROM subjects");
            db.execSQL("DROP TABLE subjects");
            db.execSQL("ALTER TABLE subjects_new RENAME TO subjects");

            // 3) plans: ngày từ epoch millis (nửa đêm UTC của DatePicker) → epochDay. Không cần dựng lại bảng.
            db.execSQL("UPDATE plans SET "
                    + "startDate = CASE WHEN startDate IS NULL THEN NULL ELSE startDate / 86400000 END, "
                    + "endDate = CASE WHEN endDate IS NULL THEN NULL ELSE endDate / 86400000 END");

            // 4) Dựng lại bảng con theo schema v6 và chép dữ liệu về, bỏ liên kết tới bản ghi không tồn tại.
            db.execSQL("CREATE TABLE IF NOT EXISTS `notes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                    + "`title` TEXT NOT NULL, `content` TEXT NOT NULL, `subjectId` INTEGER, `tags` TEXT NOT NULL, "
                    + "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `archivedAt` INTEGER, "
                    + "FOREIGN KEY(`subjectId`) REFERENCES `subjects`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )");
            db.execSQL("INSERT INTO notes (id, title, content, subjectId, tags, createdAt, updatedAt, archivedAt) "
                    + "SELECT id, title, content, " + validRef("subjectId", "subjects") + ", tags, createdAt, "
                    + "updatedAt, archivedAt FROM tmp_notes");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_subjectId` ON `notes` (`subjectId`)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_updatedAt` ON `notes` (`updatedAt`)");

            db.execSQL("CREATE TABLE IF NOT EXISTS `tasks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                    + "`title` TEXT NOT NULL, `description` TEXT NOT NULL, `dueAt` INTEGER, `priority` TEXT NOT NULL, "
                    + "`status` TEXT NOT NULL, `subjectId` INTEGER, `planId` INTEGER, `createdAt` INTEGER NOT NULL, "
                    + "`updatedAt` INTEGER NOT NULL, "
                    + "FOREIGN KEY(`subjectId`) REFERENCES `subjects`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL , "
                    + "FOREIGN KEY(`planId`) REFERENCES `plans`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )");
            db.execSQL("INSERT INTO tasks (id, title, description, dueAt, priority, status, subjectId, planId, "
                    + "createdAt, updatedAt) SELECT id, title, description, dueAt, "
                    + enumOr("priority", "'LOW','NORMAL','HIGH','URGENT'", "NORMAL") + ", "
                    + enumOr("status", "'TODO','IN_PROGRESS','DONE'", "TODO") + ", "
                    + validRef("subjectId", "subjects") + ", " + validRef("planId", "plans")
                    + ", createdAt, updatedAt FROM tmp_tasks");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_subjectId` ON `tasks` (`subjectId`)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_planId` ON `tasks` (`planId`)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_dueAt` ON `tasks` (`dueAt`)");

            db.execSQL("CREATE TABLE IF NOT EXISTS `events` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                    + "`title` TEXT NOT NULL, `startAt` INTEGER NOT NULL, `endAt` INTEGER NOT NULL, `subjectId` INTEGER, "
                    + "`location` TEXT, `description` TEXT NOT NULL, `color` INTEGER NOT NULL, "
                    + "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, "
                    + "FOREIGN KEY(`subjectId`) REFERENCES `subjects`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )");
            db.execSQL("INSERT INTO events (id, title, startAt, endAt, subjectId, location, description, color, "
                    + "createdAt, updatedAt) SELECT id, title, startAt, "
                    // Sự kiện cũ không hợp lệ (end ≤ start) được kéo dài 1 giờ để không vi phạm quy tắc hiện tại.
                    + "CASE WHEN endAt > startAt THEN endAt ELSE startAt + 3600000 END, "
                    + validRef("subjectId", "subjects") + ", NULLIF(TRIM(location), ''), description, "
                    + "COALESCE(" + signedColor("color") + ", " + DEFAULT_EVENT_COLOR + "), createdAt, updatedAt "
                    + "FROM tmp_events");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_events_subjectId` ON `events` (`subjectId`)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_events_startAt` ON `events` (`startAt`)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_events_endAt` ON `events` (`endAt`)");

            db.execSQL("DROP TABLE tmp_notes");
            db.execSQL("DROP TABLE tmp_tasks");
            db.execSQL("DROP TABLE tmp_events");

            // 5) reminders: schema cột giống nhau; bỏ index thừa, xóa nhắc nhở có target không hợp lệ.
            db.execSQL("DROP INDEX IF EXISTS `index_reminders_remindAt`");
            db.execSQL("DELETE FROM reminders WHERE targetType NOT IN ('TASK','EVENT') "
                    + "OR status NOT IN ('SCHEDULED','SENT','CANCELLED','FAILED') "
                    + "OR (targetType = 'TASK' AND targetId NOT IN (SELECT id FROM tasks)) "
                    + "OR (targetType = 'EVENT' AND targetId NOT IN (SELECT id FROM events))");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_reminders_targetType_targetId` ON `reminders` (`targetType`, `targetId`)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_reminders_status` ON `reminders` (`status`)");
        }
    };

    /** Màu mặc định của sự kiện (ColorSwatches.DEFAULT = 0xFF4355B9) dạng int có dấu. */
    static final int DEFAULT_EVENT_COLOR = 0xFF4355B9;

    /** Long không dấu (0..2^32-1) → int 32-bit có dấu, giữ nguyên NULL. */
    private static String signedColor(String column) {
        return "(CASE WHEN " + column + " IS NULL THEN NULL WHEN " + column + " > 2147483647 THEN "
                + column + " - 4294967296 ELSE " + column + " END)";
    }

    private static String validRef(String column, String parent) {
        return "(CASE WHEN " + column + " IN (SELECT id FROM " + parent + ") THEN " + column + " ELSE NULL END)";
    }

    private static String enumOr(String column, String allowed, String fallback) {
        return "(CASE WHEN " + column + " IN (" + allowed + ") THEN " + column + " ELSE '" + fallback + "' END)";
    }
}
