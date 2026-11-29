package com.example.mynotes.ui.common;

import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;

import androidx.annotation.Nullable;

import com.example.mynotes.domain.validation.ValidationError;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputLayout;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

public final class Forms {

    private Forms() {
    }

    public static String text(EditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString();
    }

    /** Đặt nội dung chỉ khi khác, để không làm nhảy con trỏ. */
    public static void setText(EditText editText, @Nullable String value) {
        String v = value == null ? "" : value;
        if (!v.equals(text(editText))) {
            editText.setText(v);
        }
    }

    public static void onTextChanged(EditText editText, Consumer<String> listener) {
        editText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                listener.accept(s.toString());
            }
        });
    }

    public static void setError(TextInputLayout layout, @Nullable ValidationError error) {
        Context c = layout.getContext();
        layout.setError(error == null ? null : Labels.error(c, error));
    }

    /** Dropdown dạng Material exposed menu; vị trí chọn trả về qua onSelected. */
    public static void dropdown(MaterialAutoCompleteTextView view, List<String> labels, int selectedIndex,
                                IntConsumer onSelected) {
        view.setSimpleItems(labels.toArray(new String[0]));
        if (selectedIndex >= 0 && selectedIndex < labels.size()) {
            view.setText(labels.get(selectedIndex), false);
        }
        view.setOnItemClickListener((parent, v, position, id) -> onSelected.accept(position));
    }
}
