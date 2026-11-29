package com.example.mynotes.ui.common;

import android.util.Log;

import androidx.annotation.StringRes;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.mynotes.AppContainer;
import com.example.mynotes.R;
import com.example.mynotes.core.UiEvent;

import java.util.function.Consumer;
import java.util.function.Supplier;

/** Chạy việc nặng trên luồng nền, trả kết quả về luồng UI; phát thông báo một lần. */
public abstract class BaseViewModel extends ViewModel {
    private static final String TAG = "MyNotesVM";

    protected final AppContainer app;
    private final MutableLiveData<UiEvent<String>> messages = new MutableLiveData<>();

    protected BaseViewModel(AppContainer app) {
        this.app = app;
    }

    public LiveData<UiEvent<String>> messages() {
        return messages;
    }

    protected String str(@StringRes int res, Object... args) {
        return app.context.getString(res, args);
    }

    /** Chỉ gọi trên luồng UI. */
    protected void message(String text) {
        messages.setValue(new UiEvent<>(text));
    }

    protected <T> void runAsync(Supplier<T> work, Consumer<T> onResult) {
        app.executors.io().execute(() -> {
            try {
                T result = work.get();
                app.executors.main().execute(() -> onResult.accept(result));
            } catch (RuntimeException e) {
                // Không ghi log nội dung dữ liệu người dùng – chỉ loại lỗi.
                Log.w(TAG, "Background operation failed: " + e.getClass().getSimpleName());
                app.executors.main().execute(() -> {
                    message(str(R.string.error_generic));
                    onFailure();
                });
            }
        });
    }

    /** Gọi trên luồng UI khi tác vụ nền ném lỗi ngoài dự kiến (ví dụ để tắt trạng thái đang lưu). */
    protected void onFailure() {
    }
}
