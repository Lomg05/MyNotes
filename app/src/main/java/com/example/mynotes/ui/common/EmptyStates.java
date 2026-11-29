package com.example.mynotes.ui.common;

import android.view.View;

import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.example.mynotes.databinding.ViewEmptyStateBinding;

/** Empty state có CTA (không hiển thị như lỗi). */
public final class EmptyStates {

    private EmptyStates() {
    }

    public static void show(ViewEmptyStateBinding b, @DrawableRes int icon, @StringRes int title,
                            @StringRes int message, @StringRes int actionText, @Nullable Runnable action) {
        b.getRoot().setVisibility(View.VISIBLE);
        b.emptyIcon.setImageResource(icon);
        b.emptyTitle.setText(title);
        b.emptyMessage.setText(message);
        if (action != null && actionText != 0) {
            b.emptyAction.setVisibility(View.VISIBLE);
            b.emptyAction.setText(actionText);
            b.emptyAction.setOnClickListener(v -> action.run());
        } else {
            b.emptyAction.setVisibility(View.GONE);
            b.emptyAction.setOnClickListener(null);
        }
    }

    public static void hide(ViewEmptyStateBinding b) {
        b.getRoot().setVisibility(View.GONE);
    }
}
