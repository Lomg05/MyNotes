package com.example.mynotes.ui.screens.tasks;

import com.example.mynotes.domain.model.TaskStatus;

/** Thay đổi trạng thái vừa thực hiện, dùng cho Snackbar "Hoàn tác". */
public final class StatusChange {
    public final long taskId;
    public final String title;
    public final TaskStatus previous;
    public final TaskStatus current;

    public StatusChange(long taskId, String title, TaskStatus previous, TaskStatus current) {
        this.taskId = taskId;
        this.title = title;
        this.previous = previous;
        this.current = current;
    }
}
