package quest.ui;

import static quest.ui.Ui.*;

import javafx.concurrent.Task;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;

import java.util.function.*;

final class Job {
    private Job() {}

    // The shell displays one experiment at a time. Only the FX thread changes its owner.
    private static Runnable stop;

    static void cancel() {
        if (stop != null) stop.run();
    }

    static <T> void start(
            HBox controls,
            int total,
            Function<IntConsumer, T> work,
            Consumer<T> done,
            Runnable cancelled) {
        cancel();
        var task =
                new Task<T>() {
                    @Override
                    protected T call() {
                        return work.apply(i -> updateProgress(i, total));
                    }
                };
        var bar = new ProgressBar();
        bar.progressProperty().bind(task.progressProperty());
        controls.getChildren()
                .setAll(label("Computing", "cyan"), bar, button("Cancel", "quiet", Job::cancel));
        stop =
                () -> {
                    stop = null;
                    task.setOnSucceeded(null);
                    task.setOnFailed(null);
                    task.cancel(true);
                    cancelled.run();
                };
        task.setOnSucceeded(
                e -> {
                    stop = null;
                    done.accept(task.getValue());
                });
        task.setOnFailed(
                e -> {
                    stop = null;
                    cancelled.run();
                    new Alert(
                                    Alert.AlertType.ERROR,
                                    "Computation failed. " + task.getException().getMessage())
                            .show();
                });
        Thread.ofPlatform().daemon().start(task);
    }
}
