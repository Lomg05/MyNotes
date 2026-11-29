package com.example.mynotes.ui.common;

import android.content.Context;

import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;

import com.example.mynotes.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public final class Dialogs {

    private Dialogs() {
    }

    public static AlertDialog confirm(Context context, @StringRes int title, CharSequence message,
                                      @StringRes int positive, Runnable onConfirm) {
        return new MaterialAlertDialogBuilder(context)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(positive, (d, w) -> onConfirm.run())
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }
}
