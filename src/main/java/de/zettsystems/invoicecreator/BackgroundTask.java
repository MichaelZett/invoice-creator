package de.zettsystems.invoicecreator;

import javax.swing.SwingWorker;
import java.awt.Component;
import java.awt.Cursor;
import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.ExecutionException;

/** Creates a file without freezing the window; creating and validating an invoice takes a few seconds. */
final class BackgroundTask extends SwingWorker<Path, Void> {
    private final Component window;
    private final Component trigger;
    private final Task task;
    private final Follower follower;

    /** Creates the file. */
    @FunctionalInterface
    interface Task {
        Path run() throws IOException;
    }

    /** Receives the finished file in the window's thread. */
    @FunctionalInterface
    interface Follower {
        void accept(Path file) throws IOException;
    }

    private BackgroundTask(Component window, Component trigger, Task task, Follower follower) {
        this.window = window;
        this.trigger = trigger;
        this.task = task;
        this.follower = follower;
    }

    /** Keeps the trigger disabled until the file is there, so that nobody creates an invoice twice. */
    static void start(Component window, Component trigger, Task task, Follower follower) {
        trigger.setEnabled(false);
        window.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new BackgroundTask(window, trigger, task, follower).execute();
    }

    @Override
    protected Path doInBackground() throws IOException {
        return task.run();
    }

    @Override
    protected void done() {
        trigger.setEnabled(true);
        window.setCursor(Cursor.getDefaultCursor());
        Ui.attempt(window, () -> follower.accept(result()));
    }

    private Path result() throws IOException {
        try {
            return get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException(e);
        } catch (ExecutionException e) {
            if (e.getCause() instanceof InputException input) {
                throw input;
            }
            throw new IOException(String.valueOf(e.getCause()), e);
        }
    }
}
