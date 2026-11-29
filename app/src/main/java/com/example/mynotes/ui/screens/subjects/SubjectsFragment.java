package com.example.mynotes.ui.screens.subjects;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupMenu;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.mynotes.AppContainer;
import com.example.mynotes.R;
import com.example.mynotes.core.OperationResult;
import com.example.mynotes.data.local.entity.SubjectEntity;
import com.example.mynotes.databinding.DialogSubjectBinding;
import com.example.mynotes.databinding.FragmentSubjectsBinding;
import com.example.mynotes.domain.validation.ValidationError;
import com.example.mynotes.domain.validation.ValidationResult;
import com.example.mynotes.ui.common.ColorSwatches;
import com.example.mynotes.ui.common.Dialogs;
import com.example.mynotes.ui.common.EmptyStates;
import com.example.mynotes.ui.common.Forms;
import com.example.mynotes.ui.common.Labels;
import com.example.mynotes.ui.common.MessageHost;
import com.example.mynotes.ui.common.ViewModelFactory;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** CRUD môn học. Lưu trữ/xóa không xóa Note/Task/Event liên quan. */
public class SubjectsFragment extends Fragment {
    private FragmentSubjectsBinding binding;
    private SubjectsViewModel vm;
    private AlertDialog activeDialog;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentSubjectsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        AppContainer app = AppContainer.from(requireContext());
        vm = new ViewModelProvider(this, ViewModelFactory.of(() -> new SubjectsViewModel(app)))
                .get(SubjectsViewModel.class);

        SubjectAdapter adapter = new SubjectAdapter(new SubjectAdapter.Listener() {
            @Override
            public void onEdit(SubjectEntity subject) {
                showEditor(subject);
            }

            @Override
            public void onMore(View anchor, SubjectEntity subject) {
                showItemMenu(anchor, subject);
            }
        });
        binding.list.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.list.setAdapter(adapter);
        binding.fabAdd.setOnClickListener(v -> showEditor(null));

        vm.subjects().observe(getViewLifecycleOwner(), list -> {
            binding.progress.setVisibility(list == null ? View.VISIBLE : View.GONE);
            if (list == null) return;
            adapter.submitList(list);
            if (list.isEmpty()) {
                EmptyStates.show(binding.empty, R.drawable.ic_school_24, R.string.subject_empty_title,
                        R.string.subject_empty_message, R.string.subject_new, () -> showEditor(null));
            } else {
                EmptyStates.hide(binding.empty);
            }
        });
        vm.messages().observe(getViewLifecycleOwner(), e -> MessageHost.show(this, e.consume()));
    }

    private void showItemMenu(View anchor, SubjectEntity subject) {
        PopupMenu popup = new PopupMenu(requireContext(), anchor);
        popup.inflate(R.menu.menu_subject_item);
        popup.getMenu().findItem(R.id.action_archive)
                .setTitle(subject.archived ? R.string.action_unarchive : R.string.action_archive);
        popup.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.action_edit) {
                showEditor(subject);
            } else if (id == R.id.action_archive) {
                if (subject.archived) {
                    vm.setArchived(subject, false);
                } else {
                    Dialogs.confirm(requireContext(), R.string.subject_archive_title,
                            getString(R.string.subject_archive_message, subject.name),
                            R.string.action_archive, () -> vm.setArchived(subject, true));
                }
            } else if (id == R.id.action_delete) {
                Dialogs.confirm(requireContext(), R.string.subject_delete_title,
                        getString(R.string.subject_delete_message, subject.name),
                        R.string.action_delete, () -> vm.delete(subject));
            } else {
                return false;
            }
            return true;
        });
        popup.show();
    }

    /** Dialog thêm/sửa: lỗi (tên trống, trùng tên) hiện ngay trong dialog, dữ liệu nhập được giữ lại. */
    private void showEditor(@Nullable SubjectEntity existing) {
        DialogSubjectBinding d = DialogSubjectBinding.inflate(getLayoutInflater());
        int[] color = {existing != null ? existing.color : ColorSwatches.DEFAULT};
        if (existing != null) {
            d.nameInput.setText(existing.name);
        }
        ColorSwatches.bind(d.colorContainer, color[0], c -> color[0] = c);
        Forms.onTextChanged(d.nameInput, s -> d.nameLayout.setError(null));

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(existing == null ? R.string.subject_new : R.string.subject_edit)
                .setView(d.getRoot())
                .setPositiveButton(R.string.action_save, null)
                .setNegativeButton(R.string.action_cancel, null)
                .create();
        dialog.setOnShowListener(x -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            v.setEnabled(false);
            vm.save(existing == null ? 0L : existing.id, Forms.text(d.nameInput), color[0], result -> {
                if (!isAdded() || !dialog.isShowing()) return;
                v.setEnabled(true);
                if (result.isSuccess()) {
                    dialog.dismiss();
                } else if (result.getStatus() == OperationResult.Status.INVALID) {
                    ValidationError error = result.getValidation().get(ValidationResult.FIELD_NAME);
                    if (error == null) error = result.getValidation().get(ValidationResult.FIELD_GENERAL);
                    d.nameLayout.setError(error == null ? null : Labels.error(requireContext(), error));
                } else {
                    d.nameLayout.setError(getString(R.string.error_save_failed));
                }
            });
        }));
        dialog.show();
        activeDialog = dialog;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (activeDialog != null && activeDialog.isShowing()) {
            activeDialog.dismiss();
        }
        activeDialog = null;
        binding = null;
    }
}
