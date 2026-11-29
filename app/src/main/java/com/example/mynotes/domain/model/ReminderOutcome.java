package com.example.mynotes.domain.model;

/** Kết quả đặt nhắc nhở, để UI báo đúng cho người dùng (không hứa nhắc chính xác tuyệt đối). */
public enum ReminderOutcome {
    /** Không có nhắc nhở nào được đặt (người dùng chọn "Không nhắc"). */
    NONE,
    /** Đã đặt báo thức chính xác. */
    EXACT,
    /** Đã đặt nhưng hệ thống có thể trì hoãn vài phút. */
    INEXACT,
    /** Nhắc nhở vẫn giữ nguyên như trước (không thay đổi thời điểm). */
    UNCHANGED,
    /** Không có quyền gửi thông báo. */
    NO_PERMISSION,
    /** Người dùng đã tắt nhắc nhở trong Cài đặt. */
    DISABLED,
    /** Lỗi nền tảng khi đặt báo thức. */
    FAILED
}
