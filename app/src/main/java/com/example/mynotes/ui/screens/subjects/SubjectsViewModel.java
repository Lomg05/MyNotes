package com.example.mynotes.ui.screens.subjects;

import androidx.lifecycle.LiveData;

import com.example.mynotes.AppContainer;
import com.example.mynotes.R;
import com.example.mynotes.core.OperationResult;
import com.example.mynotes.data.local.entity.SubjectEntity;
import com.example.mynotes.ui.common.BaseViewModel;

import java.util.List;
import java.util.function.Consumer;

public class SubjectsViewModel extends BaseViewModel {
    private final LiveData<List<SubjectEntity>> subjects;

    public SubjectsViewModel(AppContainer app) {
        super(app);
        subjects = app.subjects.observeAll();
    }

    public LiveData<List<SubjectEntity>> subjects() {
        return subjects;
    }

    /** Kết quả trả về cho dialog để hiện lỗi inline mà không đóng dialog. */
    public void save(long id, String name, int color, Consumer<OperationResult<SubjectEntity>> onResult) {
        runAsync(() -> app.subjects.save(id, name, color), result -> {
            if (result.isSuccess()) message(str(R.string.subject_saved));
            onResult.accept(result);
        });
    }

    public void setArchived(SubjectEntity subject, boolean archived) {
        runAsync(() -> app.subjects.setArchived(subject.id, archived), result -> message(result.isSuccess()
                ? str(archived ? R.string.subject_archived : R.string.subject_unarchived)
                : str(R.string.error_action_failed)));
    }

    public void delete(SubjectEntity subject) {
        runAsync(() -> app.subjects.delete(subject.id), result -> message(result.isSuccess()
                ? str(R.string.subject_deleted)
                : str(R.string.error_action_failed)));
    }
}
