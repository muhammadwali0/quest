package quest.ui;

import static quest.ui.Ui.*;

import javafx.concurrent.Task;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;

import java.util.function.*;

final class Job {
    private Job() {}

    static <T> void start(
            HBox controls,
            int total,
            Function<IntConsumer, T> work,
            Consumer<T> done,
            Runnable cancelled) {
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
                .setAll(
                        label("Computing", "cyan"),
                        bar,
                        button("Cancel", "quiet", () -> task.cancel(true)));
        task.setOnSucceeded(e -> done.accept(task.getValue()));
        task.setOnCancelled(e -> cancelled.run());
        task.setOnFailed(
                e ->
                        controls.getChildren()
                                .setAll(
                                        label(
                                                "Failed   /   " + task.getException().getMessage(),
                                                "amber"),
                                        button("Return", "secondary", cancelled)));
        Thread.ofPlatform().daemon().start(task);
    }
}
