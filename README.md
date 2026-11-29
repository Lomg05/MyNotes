# MyNotes – Ghi chú & thời gian biểu học tập (Java)

Ứng dụng Android native, offline/local-first, giao diện tiếng Việt cho học sinh, sinh viên:
ghi chú, môn học, công việc, lịch học, kế hoạch học tập, nhắc nhở, sao lưu/khôi phục.

## Stack
- **Java 17**, Android Gradle Plugin 9.5, minSdk 24, targetSdk 37 (desugaring cho `java.time`)
- **View system + Material Components 3**, ViewBinding, Navigation Component, bottom navigation 5 mục
- **MVVM**: `ViewModel` + `LiveData` (Java không có Flow); UI chỉ render state và gửi action
- **Room** (annotationProcessor), repository làm việc đồng bộ trên một luồng nền duy nhất
- **AlarmManager** cho nhắc nhở; DI thủ công qua `AppContainer`

## Cấu trúc
```
app/src/main/java/com/example/mynotes/
├── AppContainer, MyNotesApplication      DI thủ công
├── core/          OperationResult, UiEvent, AppExecutors, DeviceClock
├── domain/
│   ├── model/     enum (TaskStatus, TaskPriority, ReminderState…), draft, query, summary
│   ├── usecase/   TaskRules, NoteSearch, PlanProgressCalculator, EventOverlap,
│   │              CalendarRanges, DashboardAggregator, Tags, TextMatcher
│   └── validation/Validators, ValidationResult, ValidationError
├── data/local/    Room entity, DAO, AppDatabase, Converters
├── data/repository/ Subject/Note/Task/Event/Plan/Reminder repository
├── notification/  AlarmReminderScheduler, ReminderReceiver, RescheduleReceiver, NotificationHelper
├── backup/        BackupJson (encode/decode), BackupValidator, BackupRepository
├── settings/      SettingsRepository (SharedPreferences)
└── ui/            MainActivity, common/, navigation/, screens/{dashboard,notes,subjects,
                   tasks,calendar,plans,settings,backup}
```

## Chạy
- Android Studio: mở thư mục, Sync, Run `app`.
- Dòng lệnh (Windows; biến môi trường thứ hai tránh lỗi "Unable to establish loopback connection"):
```powershell
$env:JAVA_HOME="D:\Android Studio\jbr"; $env:JAVA_TOOL_OPTIONS="-Djdk.net.unixdomain.tmpdir=D:\gtmp"
.\gradlew.bat assembleDebug testDebugUnitTest      # build + 67 unit test
.\gradlew.bat connectedDebugAndroidTest            # 35 instrumented test (cần emulator/thiết bị)
```
- Dữ liệu demo **tùy chọn** (không nằm trong app production, ghi đè dữ liệu hiện có):
```powershell
.\gradlew.bat installDebug installDebugAndroidTest
adb shell am instrument -w -e seedDemo true -e class com.example.mynotes.DemoDataSeed com.example.mynotes.test/androidx.test.runner.AndroidJUnitRunner
```

## Quy tắc nghiệp vụ chính
- Tiêu đề/tên được trim, không được rỗng; tên môn học không trùng (không phân biệt hoa/thường).
- Xóa/lưu trữ môn học **không** xóa Note/Task/Event (bỏ liên kết). Xóa kế hoạch **tách** task ra, không xóa task.
- Quá hạn = `dueAt < now && status != DONE` (tính toán, không lưu). Tiến độ kế hoạch = done/total·100 (làm tròn xuống, rỗng = 0%), cũng là dữ liệu dẫn xuất.
- Event: `startAt < endAt`; trùng lịch → cảnh báo, cho sửa lại hoặc "Vẫn lưu".
- Reminder trỏ tới đúng một Task/Event còn tồn tại, thời điểm ở tương lai. Sửa/xóa target sẽ đặt lại/hủy nhắc nhở; task DONE → hủy, mở lại → khôi phục.
- Lưu lỗi → không ghi gì, draft được giữ (ViewModel), có hỏi "Bỏ thay đổi?" khi rời màn hình.
- Backup JSON có `format`, `schemaVersion`, `createdAt`; được kiểm tra trước khi xem trước; khôi phục trong **một transaction**, lỗi thì database giữ nguyên.

## Nhắc nhở – giới hạn nền tảng
- Dùng AlarmManager thay vì WorkManager vì WorkManager không đảm bảo giờ cụ thể.
- Có quyền báo thức chính xác → `setExactAndAllowWhileIdle`; không có (Android 12+ người dùng có thể tắt, Android 14+ mặc định tắt) → `setAndAllowWhileIdle`, hệ thống **có thể nhắc trễ vài phút**. Ứng dụng báo rõ điều này, không hứa nhắc chính xác tuyệt đối.
- Android 13+ cần quyền POST_NOTIFICATIONS; bị từ chối → giải thích, cho mở Cài đặt hoặc tiếp tục không nhắc.
- Báo thức mất khi khởi động lại máy/cập nhật app → `RescheduleReceiver` đặt lại từ database.
