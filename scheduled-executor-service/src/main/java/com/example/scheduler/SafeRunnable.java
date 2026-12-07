package com.example.scheduler;

import java.util.function.Consumer;

/**
 * Wraps a repeating task so an exception is reported and the schedule keeps going.
 * Without this, the first exception cancels every future run and nothing is printed.
 */
public final class SafeRunnable implements Runnable {

    private final Runnable task;
    private final Consumer<Exception> onError;

    private SafeRunnable(Runnable task, Consumer<Exception> onError) {
        this.task = task;
        this.onError = onError;
    }

    public static Runnable wrap(Runnable task, Consumer<Exception> onError) {
        return new SafeRunnable(task, onError);
    }

    @Override
    public void run() {
        try {
            task.run();
        } catch (Exception e) {
            // Catch Exception, not Throwable: an Error such as OutOfMemoryError should still surface.
            onError.accept(e);
        }
    }
}
