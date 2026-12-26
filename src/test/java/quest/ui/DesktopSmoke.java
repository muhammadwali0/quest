package quest.ui;

import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

import javax.imageio.ImageIO;

public final class DesktopSmoke {
    private static void select(String id, int value) {
        var box = (ComboBox<?>) scene.lookup("#" + id);
        int index = box.getItems().indexOf(value);
        if (index < 0) throw new AssertionError(id);
        box.getSelectionModel().select(index);
    }

    private static DialogPane form() {
        return javafx.stage.Window.getWindows().stream()
                .map(w -> w.getScene().getRoot())
                .filter(DialogPane.class::isInstance)
                .map(DialogPane.class::cast)
                .findFirst()
                .orElseThrow();
    }

    private static void confirm() {
        var form = form();
        var submit =
                form.getButtonTypes().stream()
                        .filter(t -> t.getButtonData().isDefaultButton())
                        .findFirst()
                        .orElseThrow();
        ((Button) form.lookupButton(submit)).fire();
    }

    private static void manualTransfers() throws Exception {
        press("New transfer");
        capture("transfer", () -> form().getScene());
        fx(
                () -> {
                    var amount = (TextField) form().lookup("#amount");
                    amount.setText("-25.99");
                    confirm();
                    if (form().lookupAll(".label").stream()
                            .noneMatch(
                                    n ->
                                            n instanceof Label l
                                                    && l.getText().contains("Enter an amount")))
                        throw new AssertionError("Missing form validation");
                    amount.setText("25.99");
                    ((TextField) form().lookup("#priority")).setText("100");
                });
        fx(DesktopSmoke::confirm);
        expect("T9 queued");
        press("Process queue", "Settle greedy");
        expect("4,974.01");
        expect("5,025.99");
        expect("SETTLED");
        press("New transfer");
        fx(
                () -> {
                    ((CheckBox) form().lookup("#preset")).fire();
                    confirm();
                });
        expect("Three transfers queued");
        press("Process queue", "Network Visualiser");
        expect("Score 9");
        press("Exact");
        expect("Score 12");
        press("Command Centre", "Reset");
    }

    private static void experimentState() throws Exception {
        fx(
                () -> {
                    select("qubits", 4);
                    if (((javafx.scene.layout.VBox) scene.lookup("#mapping")).getChildren().size()
                            != 4) throw new AssertionError("Prefix mapping");
                    find("Run QAOA").fire();
                    find("Cancel").fire();
                });
        expect("Circuit input");
        fx(
                () -> {
                    select("qubits", 8);
                    find("Run QAOA").fire();
                    find("Command Centre").fire();
                });
        press("Reset", "Process queue", "Quantum Laboratory");
        expect("Circuit input");
        press("Run QAOA");
        expect("Settlement comparison");
        fx(
                () -> {
                    var old = find("Settle sampled batch");
                    select("depth", 3);
                    if (find("Settle sampled batch") != null)
                        throw new AssertionError("Stale experiment");
                    old.fire();
                    select("depth", 2);
                });
        press("Command Centre");
        expect("8 reviewed");
        press("Quantum Laboratory");
        expect("Circuit input");
    }

    private static Stage window;
    private static Scene scene;
    private static final AtomicReference<Throwable> failure = new AtomicReference<>();

    private static void fx(Runnable operation) throws Exception {
        var task = new FutureTask<Void>(operation, null);
        Platform.runLater(task);
        task.get(30, TimeUnit.SECONDS);
        if (failure.get() != null) throw new AssertionError(failure.get());
    }

    private static Button find(String name) {
        return scene.getRoot().lookupAll(".button").stream()
                .filter(n -> n instanceof Button b && name.equals(b.getText()) && b.isVisible())
                .map(Button.class::cast)
                .findFirst()
                .orElse(null);
    }

    private static void await(BooleanSupplier ready, String description) throws Exception {
        for (int i = 0; i < 300; i++) {
            var check = new FutureTask<Boolean>(ready::getAsBoolean);
            Platform.runLater(check);
            if (check.get(10, TimeUnit.SECONDS)) return;
            Thread.sleep(100);
        }
        throw new AssertionError("Timed out waiting for " + description);
    }

    private static void press(String... buttons) throws Exception {
        for (String name : buttons) {
            await(() -> find(name) != null && !find(name).isDisabled(), name);
            fx(() -> find(name).fire());
        }
    }

    private static void expect(String text) throws Exception {
        await(
                () ->
                        scene.getRoot().lookupAll(".label").stream()
                                .anyMatch(
                                        node ->
                                                node instanceof Label l
                                                        && l.getText().contains(text)),
                text);
    }

    private static void capture(String name) throws Exception {
        capture(name, () -> scene);
    }

    private static void capture(String name, java.util.function.Supplier<Scene> source)
            throws Exception {
        Thread.sleep(900);
        var file = Path.of("target", "screens", name + ".png");
        Files.createDirectories(file.getParent());
        var capture =
                new FutureTask<BufferedImage>(
                        () -> {
                            var image = source.get().snapshot(null);
                            int w = (int) image.getWidth(), h = (int) image.getHeight();
                            int[] pixels = new int[w * h];
                            image.getPixelReader()
                                    .getPixels(
                                            0,
                                            0,
                                            w,
                                            h,
                                            javafx.scene.image.PixelFormat.getIntArgbInstance(),
                                            pixels,
                                            0,
                                            w);
                            var rgb = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
                            rgb.setRGB(0, 0, w, h, pixels, 0, w);
                            return rgb;
                        });
        Platform.runLater(capture);
        var rgb = capture.get(20, TimeUnit.SECONDS);
        ImageIO.write(rgb, "png", file.toFile());
        System.out.println(file + "   " + rgb.getWidth() + " × " + rgb.getHeight());
    }

    public static void main(String[] args) throws Exception {
        Thread.setDefaultUncaughtExceptionHandler(
                (thread, error) -> {
                    failure.compareAndSet(null, error);
                    error.printStackTrace();
                });
        Platform.startup(() -> {});
        try {
            var app = new Quest();
            app.init();
            fx(
                    () -> {
                        window = new Stage();
                        app.start(window);
                        scene = window.getScene();
                        window.setWidth(1366);
                        window.setHeight(768);
                    });
            manualTransfers();
            press("Review one");
            expect("1 reviewed");
            press("Reset", "Process queue");
            expect("1 flagged");
            capture("command");
            press(
                    "Structure Explorer",
                    "Insert",
                    "Rewind",
                    "Step",
                    "Play",
                    "Pause",
                    "Search",
                    "Delete");
            expect("removed");
            press(
                    "Linked queue",
                    "Enqueue",
                    "Dequeue",
                    "Max heap",
                    "Extract max",
                    "AVL tree",
                    "Insert",
                    "In-order");
            press("Rewind", "Step", "Step");
            capture("explorer");
            press("Restore examples");
            expect("Ready");
            press("Network Visualiser", "T3", "BFS", "Rewind", "Step");
            expect("Queue");
            capture("traversal");
            press("Exact");
            expect("Score 31");
            capture("network");
            press("DFS", "Rewind", "Step");
            expect("Call path");
            press("Play", "Quantum Laboratory");
            experimentState();
            press("Run QAOA");
            expect("Settlement comparison");
            press("Inspect");
            capture("quantum");
            press("Circuit Playground", "Bell", "Sample 512");
            expect("512 shots");
            capture("bell");
            press("GHZ", "Execute", "Sample 512");
            capture("playground");
            press(
                    "Interference",
                    "Reset circuit",
                    "H",
                    "RX",
                    "RZ",
                    "X",
                    "Z",
                    "Undo",
                    "Execute",
                    "Sample 512",
                    "Sample 512");
            expect("1,024 shots");
            press("Bell", "CNOT", "Execute", "Settlement Optimisation");
            expect("Settlement comparison");
            fx(
                    () -> {
                        window.setWidth(1920);
                        window.setHeight(1080);
                    });
            capture("quantum-wide");
            press("Settle sampled batch", "Command Centre");
            expect("Batch 1 settled");
            press("Benchmark Laboratory");
            fx(
                    () -> {
                        find("Run benchmark").fire();
                        find("Cancel").fire();
                    });
            expect("Experiment matrix");
            press("Run benchmark");
            expect("Processing rate");
            capture("benchmark");
            press("Timings");
            expect("Solver wall time");
            capture("timings");
            press("Index study");
            fx(() -> ((ComboBox<?>) scene.lookup("#statistic")).getSelectionModel().select(3));
            expect("16384");
            capture("indices");
            press("Command Centre", "Reset");
            expect("8 synthetic transfers queued");
        } finally {
            Platform.exit();
        }
    }
}
