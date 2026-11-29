package com.example.mynotes.ui.screens.notes;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.mynotes.AppContainer;
import com.example.mynotes.data.local.entity.NoteEntity;
import com.example.mynotes.data.local.entity.SubjectEntity;
import com.example.mynotes.domain.model.NoteQuery;
import com.example.mynotes.domain.usecase.NoteSearch;
import com.example.mynotes.domain.usecase.Tags;
import com.example.mynotes.ui.common.BaseViewModel;

import java.util.ArrayList;
import java.util.List;

public class NotesViewModel extends BaseViewModel {

    /** Trạng thái màn danh sách ghi chú. null = đang tải. */
    public static final class State {
        public final List<NoteEntity> items;
        /** Số ghi chú trong chế độ hiện tại (đang dùng/lưu trữ) trước khi áp bộ lọc. */
        public final int totalInMode;
        public final List<String> allTags;
        public final NoteQuery query;

        State(List<NoteEntity> items, int totalInMode, List<String> allTags, NoteQuery query) {
            this.items = items;
            this.totalInMode = totalInMode;
            this.allTags = allTags;
            this.query = query;
        }
    }

    private final LiveData<List<NoteEntity>> notes;
    private final LiveData<List<SubjectEntity>> subjects;
    private final MutableLiveData<NoteQuery> query = new MutableLiveData<>(NoteQuery.DEFAULT);
    private final MediatorLiveData<State> state = new MediatorLiveData<>();

    public NotesViewModel(AppContainer app) {
        super(app);
        notes = app.notes.observeAll();
        subjects = app.subjects.observeAll();
        state.addSource(notes, n -> recompute());
        state.addSource(query, q -> recompute());
    }

    public LiveData<State> state() {
        return state;
    }

    public LiveData<List<SubjectEntity>> subjects() {
        return subjects;
    }

    private void recompute() {
        List<NoteEntity> all = notes.getValue();
        NoteQuery q = query.getValue();
        if (all == null || q == null) {
            return;
        }
        List<String> stored = new ArrayList<>();
        for (NoteEntity n : all) stored.add(n.tags);
        state.setValue(new State(NoteSearch.apply(all, q), NoteSearch.countInMode(all, q.archived),
                Tags.collect(stored), q));
    }

    private NoteQuery current() {
        NoteQuery q = query.getValue();
        return q == null ? NoteQuery.DEFAULT : q;
    }

    public void setText(String text) {
        if (!text.equals(current().text)) query.setValue(current().withText(text));
    }

    public void setSubject(@Nullable Long subjectId) {
        query.setValue(current().withSubject(subjectId));
    }

    public void setTag(@Nullable String tag) {
        query.setValue(current().withTag(tag));
    }

    public void setArchived(boolean archived) {
        if (archived != current().archived) query.setValue(current().withArchived(archived));
    }

    public void clearFilters() {
        query.setValue(new NoteQuery("", null, null, current().archived));
    }
}
