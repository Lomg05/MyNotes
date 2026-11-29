package com.example.mynotes.ui.screens.notes;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupMenu;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.MenuProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.mynotes.AppContainer;
import com.example.mynotes.R;
import com.example.mynotes.data.local.entity.SubjectEntity;
import com.example.mynotes.databinding.FragmentNotesBinding;
import com.example.mynotes.ui.common.EmptyStates;
import com.example.mynotes.ui.common.Forms;
import com.example.mynotes.ui.common.Screens;
import com.example.mynotes.ui.common.SubjectIndex;
import com.example.mynotes.ui.common.ViewModelFactory;

import java.util.ArrayList;
import java.util.List;

public class NotesFragment extends Fragment {
    private FragmentNotesBinding binding;
    private NotesViewModel vm;
    private NoteAdapter adapter;
    private List<SubjectEntity> subjects = new ArrayList<>();
    private List<String> tags = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentNotesBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        AppContainer app = AppContainer.from(requireContext());
        vm = new ViewModelProvider(this, ViewModelFactory.of(() -> new NotesViewModel(app)))
                .get(NotesViewModel.class);

        adapter = new NoteAdapter(app.clock, note -> Screens.openNote(this, note.id));
        binding.list.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.list.setAdapter(adapter);

        Forms.onTextChanged(binding.searchInput, vm::setText);
        binding.chipSubject.setOnClickListener(this::showSubjectMenu);
        binding.chipTag.setOnClickListener(this::showTagMenu);
        binding.chipArchived.setOnCheckedChangeListener((chip, checked) -> vm.setArchived(checked));
        binding.fabAdd.setOnClickListener(v -> Screens.openNote(this, 0L));

        vm.subjects().observe(getViewLifecycleOwner(), list -> {
            subjects = list == null ? new ArrayList<>() : list;
            adapter.setSubjects(SubjectIndex.of(subjects));
            NotesViewModel.State s = vm.state().getValue();
            if (s != null) renderChips(s);
        });
        vm.state().observe(getViewLifecycleOwner(), this::render);

        requireActivity().addMenuProvider(new MenuProvider() {
            @Override
            public void onCreateMenu(@NonNull Menu menu, @NonNull MenuInflater inflater) {
                inflater.inflate(R.menu.menu_notes, menu);
            }

            @Override
            public boolean onMenuItemSelected(@NonNull MenuItem item) {
                if (item.getItemId() == R.id.action_subjects) {
                    Screens.open(NotesFragment.this, R.id.subjectsFragment);
                    return true;
                }
                return false;
            }
        }, getViewLifecycleOwner(), Lifecycle.State.RESUMED);
    }

    private void render(@Nullable NotesViewModel.State state) {
        binding.progress.setVisibility(state == null ? View.VISIBLE : View.GONE);
        if (state == null) return;
        tags = state.allTags;
        renderChips(state);
        adapter.submitList(state.items);
        if (!state.items.isEmpty()) {
            EmptyStates.hide(binding.empty);
        } else if (state.totalInMode == 0 && !state.query.hasFilters()) {
            if (state.query.archived) {
                EmptyStates.show(binding.empty, R.drawable.ic_archive_24, R.string.notes_archived_empty_title,
                        R.string.notes_archived_empty_message, 0, null);
            } else {
                EmptyStates.show(binding.empty, R.drawable.ic_note_24, R.string.notes_empty_title,
                        R.string.notes_empty_message, R.string.notes_empty_action,
                        () -> Screens.openNote(this, 0L));
            }
        } else {
            EmptyStates.show(binding.empty, R.drawable.ic_search_24, R.string.notes_no_results_title,
                    R.string.notes_no_results_message, R.string.action_clear_filters, () -> {
                        binding.searchInput.setText("");
                        vm.clearFilters();
                    });
        }
    }

    private void renderChips(NotesViewModel.State state) {
        SubjectEntity selected = SubjectIndex.of(subjects).get(state.query.subjectId);
        binding.chipSubject.setText(selected == null
                ? getString(R.string.notes_filter_subject_all)
                : getString(R.string.notes_filter_subject, selected.name));
        binding.chipTag.setText(state.query.tag == null
                ? getString(R.string.notes_filter_tag_all)
                : getString(R.string.notes_filter_tag, state.query.tag));
        if (binding.chipArchived.isChecked() != state.query.archived) {
            binding.chipArchived.setChecked(state.query.archived);
        }
    }

    private void showSubjectMenu(View anchor) {
        PopupMenu popup = new PopupMenu(requireContext(), anchor);
        popup.getMenu().add(Menu.NONE, 0, 0, R.string.notes_all_subjects);
        for (int i = 0; i < subjects.size(); i++) {
            SubjectEntity s = subjects.get(i);
            String label = s.archived ? getString(R.string.picker_archived_suffix, s.name) : s.name;
            popup.getMenu().add(Menu.NONE, i + 1, i + 1, label);
        }
        popup.setOnMenuItemClickListener(item -> {
            int index = item.getItemId();
            vm.setSubject(index == 0 ? null : subjects.get(index - 1).id);
            return true;
        });
        popup.show();
    }

    private void showTagMenu(View anchor) {
        PopupMenu popup = new PopupMenu(requireContext(), anchor);
        popup.getMenu().add(Menu.NONE, 0, 0, R.string.notes_all_tags);
        if (tags.isEmpty()) {
            popup.getMenu().add(Menu.NONE, -1, 1, R.string.notes_no_tags).setEnabled(false);
        }
        for (int i = 0; i < tags.size(); i++) {
            popup.getMenu().add(Menu.NONE, i + 1, i + 1, "#" + tags.get(i));
        }
        popup.setOnMenuItemClickListener(item -> {
            int index = item.getItemId();
            if (index < 0) return false;
            vm.setTag(index == 0 ? null : tags.get(index - 1));
            return true;
        });
        popup.show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
