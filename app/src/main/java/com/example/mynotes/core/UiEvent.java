package com.example.mynotes.core;

import androidx.annotation.Nullable;

/** Sự kiện một lần cho UI (thông báo, điều hướng) – không lặp lại khi xoay màn hình. */
public final class UiEvent<T> {
    private final T content;
    private boolean handled;

    public UiEvent(T content) {
        this.content = content;
    }

    @Nullable
    public T consume() {
        if (handled) {
            return null;
        }
        handled = true;
        return content;
    }
}
