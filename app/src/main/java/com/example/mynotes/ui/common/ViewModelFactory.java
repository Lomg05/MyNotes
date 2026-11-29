package com.example.mynotes.ui.common;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import java.util.function.Supplier;

/** Factory nhẹ cho constructor injection: ViewModelFactory.of(() -> new XViewModel(app, id)). */
public final class ViewModelFactory {

    private ViewModelFactory() {
    }

    public static <VM extends ViewModel> ViewModelProvider.Factory of(Supplier<VM> creator) {
        return new ViewModelProvider.NewInstanceFactory() {
            @NonNull
            @Override
            @SuppressWarnings("unchecked")
            public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
                return (T) creator.get();
            }
        };
    }
}
