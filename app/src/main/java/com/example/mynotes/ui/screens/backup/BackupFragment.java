package com.example.mynotes.ui.screens.backup;

import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.mynotes.AppContainer;
import com.example.mynotes.R;
import com.example.mynotes.backup.BackupData;
import com.example.mynotes.databinding.FragmentBackupBinding;
import com.example.mynotes.ui.common.Dialogs;
import com.example.mynotes.ui.common.Formatters;
import com.example.mynotes.ui.common.MessageHost;
import com.example.mynotes.ui.common.ViewModelFactory;

import java.time.LocalDate;

/** Sao lưu/khôi phục bằng trình chọn tệp hệ thống (SAF) – không truy cập đường dẫn tùy ý. */
public class BackupFragment extends Fragment {
    private FragmentBackupBinding binding;
    private BackupViewModel vm;
    private AppContainer app;
    private ActivityResultLauncher<String> createDocument;
    private ActivityResultLauncher<String[]> openDocument;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        createDocument = registerForActivityResult(new ActivityResultContracts.CreateDocument("application/json"),
                uri -> {
                    if (uri != null) vm.export(uri);
                });
        openDocument = registerForActivityResult(new ActivityResultContracts.OpenDocument(),
                (Uri uri) -> {
                    if (uri != null) vm.preview(uri);
                });
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentBackupBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        app = AppContainer.from(requireContext());
        vm = new ViewModelProvider(this, ViewModelFactory.of(() -> new BackupViewModel(app)))
                .get(BackupViewModel.class);

        binding.exportButton.setOnClickListener(v -> createDocument.launch(
                getString(R.string.backup_file_name, LocalDate.now(app.clock).toString())));
        binding.importButton.setOnClickListener(v ->
                openDocument.launch(new String[]{"application/json", "text/plain", "application/octet-stream"}));
        binding.cancelButton.setOnClickListener(v -> vm.cancelPreview());
        binding.restoreButton.setOnClickListener(v -> confirmRestore());

        vm.state().observe(getViewLifecycleOwner(), this::render);
        vm.messages().observe(getViewLifecycleOwner(), e -> MessageHost.show(this, e.consume()));
    }

    private void render(BackupViewModel.State state) {
        binding.progress.setVisibility(state.busy ? View.VISIBLE : View.GONE);
        binding.exportButton.setEnabled(!state.busy);
        binding.importButton.setEnabled(!state.busy);
        binding.restoreButton.setEnabled(!state.busy);
        binding.cancelButton.setEnabled(!state.busy);

        binding.errorText.setVisibility(state.error == null ? View.GONE : View.VISIBLE);
        binding.errorText.setText(state.error);

        BackupData p = state.preview;
        binding.previewCard.setVisibility(p == null ? View.GONE : View.VISIBLE);
        if (p != null) {
            binding.previewDetails.setText(getString(R.string.backup_preview_details,
                    Formatters.dateTime(p.createdAt, app.clock.getZone()), p.schemaVersion,
                    p.subjects.size(), p.notes.size(), p.tasks.size(), p.events.size(), p.plans.size(),
                    p.reminders.size()));
        }
    }

    private void confirmRestore() {
        BackupViewModel.State state = vm.state().getValue();
        if (state == null || state.preview == null) return;
        Dialogs.confirm(requireContext(), R.string.backup_restore_confirm_title,
                getString(R.string.backup_restore_confirm_message, state.preview.totalItems()),
                R.string.backup_restore_action, vm::restore);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
