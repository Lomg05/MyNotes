package com.example.mynotes.ui.screens.tasks;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.mynotes.AppContainer;
import com.example.mynotes.core.OperationResult;
import com.example.mynotes.core.UiEvent;
import com.example.mynotes.data.local.entity.TaskEntity;
import com.example.mynotes.domain.model.TaskStatus;

/** Đánh dấu hoàn thành / hoàn tác, dùng chung cho danh sách Công việc và Chi tiết kế hoạch. */
public final class TaskStatusActions {
    private final AppContainer app;
    private final MutableLiveData<UiEvent<StatusChange>> changes = new MutableLiveData<>();
    private final MutableLiveData<UiEvent<Boolean>> failures = new MutableLiveData<>();

    public TaskStatusActions(AppContainer app) {
        this.app = app;
    }

    public LiveData<UiEvent<StatusChange>> changes() {
        return changes;
    }

    /** Phát ra khi đổi trạng thái thất bại – UI vẽ lại checkbox và báo lỗi. */
    public LiveData<UiEvent<Boolean>> failures() {
        return failures;
    }

    public void toggleDone(TaskEntity task, boolean done) {
        TaskStatus target = done ? TaskStatus.DONE : TaskStatus.TODO;
        if (task.status == target) return;
        run(() -> {
            OperationResult<TaskStatus> result = app.tasks.setStatus(task.id, target);
            app.executors.main().execute(() -> {
                if (result.isSuccess() && result.getValue() != null) {
                    changes.setValue(new UiEvent<>(new StatusChange(task.id, task.title, result.getValue(), target)));
                } else {
                    failures.setValue(new UiEvent<>(true));
                }
            });
        });
    }

    public void undo(StatusChange change) {
        run(() -> {
            OperationResult<TaskStatus> result = app.tasks.setStatus(change.taskId, change.previous);
            if (!result.isSuccess()) {
                app.executors.main().execute(() -> failures.setValue(new UiEvent<>(true)));
            }
        });
    }

    private void run(Runnable work) {
        app.executors.io().execute(() -> {
            try {
                work.run();
            } catch (RuntimeException e) {
                Log.w("TaskStatusActions", "Không thể đổi trạng thái: " + e.getClass().getSimpleName());
                app.executors.main().execute(() -> failures.setValue(new UiEvent<>(true)));
            }
        });
    }
}
