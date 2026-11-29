package com.example.mynotes;

import static org.junit.Assume.assumeTrue;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.mynotes.domain.model.EventDraft;
import com.example.mynotes.domain.model.NoteDraft;
import com.example.mynotes.domain.model.PlanDraft;
import com.example.mynotes.domain.model.ReminderOffset;
import com.example.mynotes.domain.model.TaskDraft;
import com.example.mynotes.domain.model.TaskPriority;
import com.example.mynotes.domain.model.TaskStatus;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;

/**
 * Dữ liệu demo TÙY CHỌN để xem thử giao diện – không nằm trong app production.
 * Chỉ chạy khi truyền tham số: adb shell am instrument -w -e seedDemo true
 *   -e class com.example.mynotes.DemoDataSeed com.example.mynotes.test/androidx.test.runner.AndroidJUnitRunner
 * Xóa dữ liệu demo bằng cách xóa dữ liệu ứng dụng hoặc khôi phục một bản sao lưu.
 */
@RunWith(AndroidJUnit4.class)
public class DemoDataSeed {

    @Test
    public void seed() {
        assumeTrue("true".equals(InstrumentationRegistry.getArguments().getString("seedDemo")));
        AppContainer app = AppContainer.from(ApplicationProvider.getApplicationContext());
        app.database.clearAllTables();
        ZoneId zone = app.clock.getZone();
        LocalDate today = LocalDate.now(app.clock);

        long toan = app.subjects.save(0, "Toán cao cấp", 0xFF4355B9).getValue().id;
        long ly = app.subjects.save(0, "Vật lý", 0xFF00897B).getValue().id;
        long anh = app.subjects.save(0, "Tiếng Anh", 0xFFFB8C00).getValue().id;

        note("Đạo hàm và vi phân", "Quy tắc chuỗi: (f∘g)' = f'(g)·g'. Ôn lại ví dụ 3.2 trang 45.", toan, "ôn thi, chương 3");
        note("Định luật Newton", "F = m·a. Bài tập 5–9 cuối chương.", ly, "chương 2");
        note("Từ vựng Unit 7", "environment, sustainable, renewable…", anh, "từ vựng");
        note("Ý tưởng đề tài nhóm", "Ứng dụng nhắc lịch học cho sinh viên.", null, "");

        long planId = app.plans.save(plan("Ôn thi cuối kỳ", today.minusDays(3), today.plusDays(14))).getValue().id;

        task("Nộp bài tập Giải tích", at(today.minusDays(1), 17, 0, zone), TaskPriority.URGENT, TaskStatus.TODO, toan, planId);
        task("Đọc chương 4 Vật lý", at(today, 21, 0, zone), TaskPriority.HIGH, TaskStatus.IN_PROGRESS, ly, planId);
        task("Luyện đề Tiếng Anh", at(today.plusDays(2), 20, 0, zone), TaskPriority.NORMAL, TaskStatus.TODO, anh, planId);
        long done = task("Tổng hợp công thức", at(today.minusDays(2), 9, 0, zone), TaskPriority.LOW, TaskStatus.TODO, toan, planId);
        app.tasks.setStatus(done, TaskStatus.DONE);
        task("Mua giáo trình", null, TaskPriority.LOW, TaskStatus.TODO, null, null);

        event("Giải tích – lý thuyết", at(today, 13, 0, zone), at(today, 15, 0, zone), toan, "Phòng B2-301", 0xFF4355B9);
        event("Học nhóm Vật lý", at(today, 14, 30, zone), at(today, 16, 0, zone), ly, "Thư viện", 0xFF00897B);
        event("Thi giữa kỳ Tiếng Anh", at(today.plusDays(3), 8, 0, zone), at(today.plusDays(3), 9, 30, zone), anh, "Hội trường A", 0xFFE53935);
        event("Câu lạc bộ", at(today.plusDays(5), 18, 0, zone), at(today.plusDays(5), 20, 0, zone), null, null, 0xFF8E24AA);
    }

    private static AppContainer app() {
        return AppContainer.from(ApplicationProvider.getApplicationContext());
    }

    private static long at(LocalDate day, int h, int m, ZoneId zone) {
        return day.atTime(LocalTime.of(h, m)).atZone(zone).toInstant().toEpochMilli();
    }

    private static void note(String title, String content, Long subjectId, String tags) {
        NoteDraft d = new NoteDraft();
        d.title = title;
        d.content = content;
        d.subjectId = subjectId;
        d.tags = tags;
        app().notes.save(d);
    }

    private static PlanDraft plan(String name, LocalDate start, LocalDate end) {
        PlanDraft d = new PlanDraft();
        d.name = name;
        d.goal = "Đạt từ 8 điểm trở lên ở cả ba môn.";
        d.startDate = start.toEpochDay();
        d.endDate = end.toEpochDay();
        return d;
    }

    private static long task(String title, Long due, TaskPriority priority, TaskStatus status, Long subjectId, Long planId) {
        TaskDraft d = new TaskDraft();
        d.title = title;
        d.dueAt = due;
        d.priority = priority;
        d.status = status;
        d.subjectId = subjectId;
        d.planId = planId;
        return app().tasks.save(d, ReminderOffset.NONE).getValue().id;
    }

    private static void event(String title, long start, long end, Long subjectId, String location, int color) {
        EventDraft d = new EventDraft();
        d.title = title;
        d.startAt = start;
        d.endAt = end;
        d.subjectId = subjectId;
        d.location = location == null ? "" : location;
        d.color = color;
        app().events.save(d, ReminderOffset.NONE, true);
    }
}
