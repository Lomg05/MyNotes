package com.example.mynotes.backup;

import androidx.annotation.NonNull;

/** Backup không đọc được hoặc không hợp lệ. {@link #detail} chỉ chứa vị trí kỹ thuật, không chứa nội dung người dùng. */
public class BackupException extends Exception {

    public enum Reason {
        INVALID_JSON,
        NOT_A_BACKUP,
        UNSUPPORTED_VERSION,
        INVALID_DATA,
        TOO_LARGE
    }

    @NonNull public final Reason reason;
    @NonNull public final String detail;

    public BackupException(@NonNull Reason reason, @NonNull String detail) {
        super(reason + ": " + detail);
        this.reason = reason;
        this.detail = detail;
    }
}
