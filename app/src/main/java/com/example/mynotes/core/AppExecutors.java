package com.example.mynotes.core;

import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/** io(): một luồng nền duy nhất cho mọi thao tác ghi để tránh tranh chấp; main(): luồng UI. */
public final class AppExecutors {
    private final Executor io;
    private final Executor main;

    public AppExecutors() {
        this(Executors.newSingleThreadExecutor(r -> new Thread(r, "mynotes-io")), new MainThreadExecutor());
    }

    public AppExecutors(Executor io, Executor main) {
        this.io = io;
        this.main = main;
    }

    public Executor io() {
        return io;
    }

    public Executor main() {
        return main;
    }

    private static final class MainThreadExecutor implements Executor {
        private final Handler handler = new Handler(Looper.getMainLooper());

        @Override
        public void execute(Runnable command) {
            handler.post(command);
        }
    }
}
