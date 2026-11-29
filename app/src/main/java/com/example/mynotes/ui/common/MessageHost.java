package com.example.mynotes.ui.common;

import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

/** Activity hiển thị Snackbar ở mức activity để thông báo vẫn thấy được sau khi màn hình đóng. */
public interface MessageHost {

    void showMessage(CharSequence text, @Nullable CharSequence actionText, @Nullable Runnable action);

    static void show(Fragment fragment, @Nullable CharSequence text) {
        show(fragment, text, null, null);
    }

    static void show(Fragment fragment, @Nullable CharSequence text, @Nullable CharSequence actionText,
                     @Nullable Runnable action) {
        if (text == null || text.length() == 0) {
            return;
        }
        if (fragment.getActivity() instanceof MessageHost) {
            ((MessageHost) fragment.getActivity()).showMessage(text, actionText, action);
        }
    }
}
