package com.example.mynotes.ui.screens.notes;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.MenuProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.ViewModelProvider;

import com.example.mynotes.AppContainer;
import com.example.mynotes.R;
import com.example.mynotes.data.local.entity.NoteEntity;
import com.example.mynotes.data.local.entity.SubjectEntity;
import com.example.mynotes.databinding.FragmentNoteEditorBinding;
import com.example.mynotes.domain.validation.ValidationResult;
import com.example.mynotes.ui.common.Dialogs;
import com.example.mynotes.ui.common.EditorState;
import com.example.mynotes.ui.common.EmptyStates;
import com.example.mynotes.ui.common.Formatters;
import com.example.mynotes.ui.common.Forms;
import com.example.mynotes.ui.common.MessageHost;
import com.example.mynotes.ui.common.Pickers;
import com.example.mynotes.ui.common.Screens;
import com.example.mynotes.ui.common.UnsavedChangesGuard;
import com.example.mynotes.ui.common.ViewModelFactory;

import java.util.ArrayList;
import java.util.List;

public class NoteEditorFragment extends Fragment {
    private FragmentNoteEditorBinding binding;
    private NoteEditorViewModel vm;
    private AppContainer app;
    private boolean populated;
    private List<SubjectEntity> subjects = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentNoteEditorBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        app = AppContainer.from(requireContext());
        long noteId = Screens.argLong(this, Screens.ARG_NOTE_ID);
        vm = new ViewModelProvider(this, ViewModelFactory.of(() -> new NoteEditorViewModel(app, noteId)))
                .get(NoteEditorViewModel.class);
        Screens.setTitle(this, noteId == 0 ? R.string.title_note_new : R.string.title_note_edit);
        UnsavedChangesGuard.install(this, vm::isDirty);

        Forms.onTextChanged(binding.titleInput, vm::setTitle);
        Forms.onTextChanged(binding.contentInput, vm::setContent);
        Forms.onTextChanged(binding.tagsInput, vm::setTags);
        binding.saveButton.setOnClickListener(v -> vm.save());

        vm.state().observe(getViewLifecycleOwner(), this::renderState);
        vm.subjects().observe(getViewLifecycleOwner(), list -> {
            subjects = list == null ? new ArrayList<>() : list;
            bindSubjectPicker();
        });
        vm.errors().observe(getViewLifecycleOwner(), errors -> {
            Forms.setError(binding.titleLayout, errors.get(ValidationResult.FIELD_TITLE));
            Forms.setError(binding.subjectLayout, errors.get(ValidationResult.FIELD_SUBJECT));
        });
        vm.saving().observe(getViewLifecycleOwner(), saving -> {
            binding.saveButton.setEnabled(!saving);
            binding.saveButton.setText(saving ? R.string.action_saving : R.string.action_save);
        });
        vm.persisted().observe(getViewLifecycleOwner(), this::renderPersisted);
        vm.messages().observe(getViewLifecycleOwner(), e -> MessageHost.show(this, e.consume()));
        vm.close().observe(getViewLifecycleOwner(), e -> {
            if (e.consume() != null) Screens.nav(this).popBackStack();
        });

        requireActivity().addMenuProvider(new MenuProvider() {
            @Override
            public void onCreateMenu(@NonNull Menu menu, @NonNull MenuInflater inflater) {
                inflater.inflate(R.menu.menu_note_editor, menu);
            }

            @Override
            public void onPrepareMenu(@NonNull Menu menu) {
                NoteEntity note = vm.persisted().getValue();
                MenuItem archive = menu.findItem(R.id.action_archive);
                archive.setVisible(note != null);
                archive.setTitle(note != null && note.isArchived() ? R.string.action_unarchive : R.string.action_archive);
                menu.findItem(R.id.action_delete).setVisible(note != null);
            }

            @Override
            public boolean onMenuItemSelected(@NonNull MenuItem item) {
                if (item.getItemId() == R.id.action_archive) {
                    vm.toggleArchive();
                    return true;
                }
                if (item.getItemId() == R.id.action_delete) {
                    confirmDelete();
                    return true;
                }
                return false;
            }
        }, getViewLifecycleOwner(), Lifecycle.State.RESUMED);
    }

    private void renderState(EditorState state) {
        binding.progress.setVisibility(state == EditorState.LOADING ? View.VISIBLE : View.GONE);
        binding.content.setVisibility(state == EditorState.READY ? View.VISIBLE : View.INVISIBLE);
        if (state == EditorState.NOT_FOUND) {
            EmptyStates.show(binding.notFound, R.drawable.ic_note_24, R.string.note_not_found_title,
                    R.string.note_not_found_message, R.string.action_back,
                    () -> Screens.nav(this).popBackStack());
        } else {
            EmptyStates.hide(binding.notFound);
        }
        if (state == EditorState.READY && !populated) {
            populated = true;
            Forms.setText(binding.titleInput, vm.draft().title);
            Forms.setText(binding.contentInput, vm.draft().content);
            Forms.setText(binding.tagsInput, vm.draft().tags);
            bindSubjectPicker();
            if (vm.isNew()) binding.titleInput.requestFocus();
        }
    }

    private void bindSubjectPicker() {
        Pickers.bindSubjects(binding.subjectInput, subjects, vm.draft().subjectId, vm::setSubject);
    }

    private void renderPersisted(@Nullable NoteEntity note) {
        requireActivity().invalidateMenu();
        if (note == null) {
            binding.archivedBanner.setVisibility(View.GONE);
            binding.metaText.setVisibility(View.GONE);
            return;
        }
        binding.archivedBanner.setVisibility(note.isArchived() ? View.VISIBLE : View.GONE);
        binding.metaText.setVisibility(View.VISIBLE);
        binding.metaText.setText(getString(R.string.note_meta,
                Formatters.dateTime(note.createdAt, app.clock.getZone()),
                Formatters.dateTime(note.updatedAt, app.clock.getZone())));
    }

    private void confirmDelete() {
        Dialogs.confirm(requireContext(), R.string.note_delete_title,
                getString(R.string.note_delete_message, vm.draft().title), R.string.action_delete, vm::delete);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        populated = false;
        binding = null;
    }
}
