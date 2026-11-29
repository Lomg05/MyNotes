package com.example.mynotes.ui.common;

import android.content.Context;

import androidx.annotation.Nullable;

import com.example.mynotes.R;
import com.example.mynotes.data.local.entity.PlanEntity;
import com.example.mynotes.data.local.entity.SubjectEntity;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Dropdown chọn Môn học / Kế hoạch, có mục "không chọn". */
public final class Pickers {

    private Pickers() {
    }

    /** Môn học đã lưu trữ bị ẩn, trừ khi đang được chọn (để không mất liên kết hiện có). */
    public static void bindSubjects(MaterialAutoCompleteTextView view, List<SubjectEntity> all,
                                    @Nullable Long selectedId, Consumer<Long> onChange) {
        Context c = view.getContext();
        List<SubjectEntity> options = new ArrayList<>();
        for (SubjectEntity s : all) {
            if (!s.archived || (selectedId != null && s.id == selectedId)) {
                options.add(s);
            }
        }
        List<String> labels = new ArrayList<>();
        labels.add(c.getString(R.string.picker_no_subject));
        int selected = 0;
        for (int i = 0; i < options.size(); i++) {
            SubjectEntity s = options.get(i);
            labels.add(s.archived ? c.getString(R.string.picker_archived_suffix, s.name) : s.name);
            if (selectedId != null && s.id == selectedId) {
                selected = i + 1;
            }
        }
        Forms.dropdown(view, labels, selected,
                position -> onChange.accept(position == 0 ? null : options.get(position - 1).id));
    }

    public static void bindPlans(MaterialAutoCompleteTextView view, List<PlanEntity> plans,
                                 @Nullable Long selectedId, Consumer<Long> onChange) {
        Context c = view.getContext();
        List<String> labels = new ArrayList<>();
        labels.add(c.getString(R.string.picker_no_plan));
        int selected = 0;
        for (int i = 0; i < plans.size(); i++) {
            PlanEntity p = plans.get(i);
            labels.add(p.name);
            if (selectedId != null && p.id == selectedId) {
                selected = i + 1;
            }
        }
        Forms.dropdown(view, labels, selected,
                position -> onChange.accept(position == 0 ? null : plans.get(position - 1).id));
    }
}
