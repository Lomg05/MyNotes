package com.example.mynotes.ui.common;

import androidx.activity.OnBackPressedCallback;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.mynotes.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.function.BooleanSupplier;

/** Hỏi trước khi rời màn hình soạn thảo có thay đổi chưa lưu (cả nút Back và nút mũi tên trên toolbar). */
public final class UnsavedChangesGuard {

    private UnsavedChangesGuard() {
    }

    public static void install(Fragment fragment, BooleanSupplier isDirty) {
        OnBackPressedCallback callback = new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (!isDirty.getAsBoolean()) {
                    leave();
                    return;
                }
                new MaterialAlertDialogBuilder(fragment.requireContext())
                        .setTitle(R.string.unsaved_title)
                        .setMessage(R.string.unsaved_message)
                        .setPositiveButton(R.string.unsaved_discard, (d, w) -> leave())
                        .setNegativeButton(R.string.unsaved_keep_editing, null)
                        .show();
            }

            private void leave() {
                setEnabled(false);
                NavHostFragment.findNavController(fragment).popBackStack();
            }
        };
        fragment.requireActivity().getOnBackPressedDispatcher()
                .addCallback(fragment.getViewLifecycleOwner(), callback);
    }
}
