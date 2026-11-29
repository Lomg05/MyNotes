package com.example.mynotes.ui.screens.backup;

import android.content.ContentResolver;
import android.net.Uri;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.mynotes.AppContainer;
import com.example.mynotes.R;
import com.example.mynotes.backup.BackupData;
import com.example.mynotes.backup.BackupException;
import com.example.mynotes.backup.BackupRepository;
import com.example.mynotes.ui.common.BaseViewModel;

import org.json.JSONException;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/** Xuất / xem trước / khôi phục backup qua Storage Access Framework (Uri do người dùng chọn). */
public class BackupViewModel extends BaseViewModel {

    public static final class State {
        public final boolean busy;
        @Nullable public final BackupData preview;
        @Nullable public final String error;

        State(boolean busy, @Nullable BackupData preview, @Nullable String error) {
            this.busy = busy;
            this.preview = preview;
            this.error = error;
        }
    }

    private static final class ReadResult {
        final BackupData data;
        final String error;

        ReadResult(BackupData data, String error) {
            this.data = data;
            this.error = error;
        }
    }

    private final MutableLiveData<State> state = new MutableLiveData<>(new State(false, null, null));

    public BackupViewModel(AppContainer app) {
        super(app);
    }

    public LiveData<State> state() {
        return state;
    }

    private boolean isBusy() {
        State s = state.getValue();
        return s != null && s.busy;
    }

    public void export(Uri uri) {
        if (isBusy()) return;
        state.setValue(new State(true, null, null));
        ContentResolver resolver = app.context.getContentResolver();
        runAsync(() -> {
            try {
                BackupData data = app.backup.snapshot();
                String json = com.example.mynotes.backup.BackupJson.encode(data);
                try (OutputStream out = openForWrite(resolver, uri)) {
                    if (out == null) return -1;
                    out.write(json.getBytes(StandardCharsets.UTF_8));
                }
                return data.totalItems();
            } catch (IOException | JSONException | SecurityException e) {
                return -1;
            }
        }, count -> {
            state.setValue(new State(false, null, null));
            message(count >= 0 ? str(R.string.backup_exported, count) : str(R.string.backup_export_failed));
        });
    }

    private static OutputStream openForWrite(ContentResolver resolver, Uri uri) throws FileNotFoundException {
        try {
            return resolver.openOutputStream(uri, "wt");
        } catch (IllegalArgumentException | FileNotFoundException e) {
            // Một số nhà cung cấp không hỗ trợ "wt".
            return resolver.openOutputStream(uri, "w");
        }
    }

    /** Đọc + kiểm tra tệp, KHÔNG thay đổi database. */
    public void preview(Uri uri) {
        if (isBusy()) return;
        state.setValue(new State(true, null, null));
        ContentResolver resolver = app.context.getContentResolver();
        runAsync(() -> {
            try (InputStream in = resolver.openInputStream(uri)) {
                if (in == null) return new ReadResult(null, str(R.string.backup_read_failed));
                return new ReadResult(BackupRepository.readAndValidate(in), null);
            } catch (BackupException e) {
                return new ReadResult(null, describe(e));
            } catch (IOException | SecurityException e) {
                return new ReadResult(null, str(R.string.backup_read_failed));
            }
        }, result -> state.setValue(new State(false, result.data, result.error)));
    }

    private String describe(BackupException e) {
        switch (e.reason) {
            case INVALID_JSON:
                return str(R.string.backup_error_invalid_json);
            case NOT_A_BACKUP:
                return str(R.string.backup_error_not_backup);
            case UNSUPPORTED_VERSION:
                return str(R.string.backup_error_version, e.detail);
            case TOO_LARGE:
                return str(R.string.backup_error_too_large);
            case INVALID_DATA:
            default:
                return str(R.string.backup_error_invalid_data, e.detail);
        }
    }

    public void cancelPreview() {
        state.setValue(new State(false, null, null));
    }

    public void restore() {
        State current = state.getValue();
        if (current == null || current.preview == null || current.busy) return;
        BackupData data = current.preview;
        state.setValue(new State(true, data, null));
        runAsync(() -> app.backup.restore(data), result -> {
            if (result.isSuccess()) {
                state.setValue(new State(false, null, null));
                message(str(R.string.backup_restored));
            } else {
                state.setValue(new State(false, data, str(R.string.backup_restore_failed)));
            }
        });
    }

    @Override
    protected void onFailure() {
        State s = state.getValue();
        state.setValue(new State(false, s == null ? null : s.preview, null));
    }
}
