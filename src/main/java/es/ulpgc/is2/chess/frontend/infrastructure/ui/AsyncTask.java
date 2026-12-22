package es.ulpgc.is2.chess.frontend.infrastructure.ui;

import javax.swing.*;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/** Runs blocking work outside the Swing thread and delivers the outcome back on it. */
final class AsyncTask {
    private AsyncTask() {
    }

    static <T> void run(Callable<T> task, Consumer<T> onSuccess, Consumer<String> onError) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return task.call();
            }

            @Override
            protected void done() {
                T result;
                try {
                    result = get();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                } catch (ExecutionException e) {
                    onError.accept(e.getCause().getMessage());
                    return;
                }
                onSuccess.accept(result);
            }
        }.execute();
    }
}
