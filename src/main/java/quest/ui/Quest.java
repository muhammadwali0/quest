package quest.ui;

import static quest.ui.Ui.*;

import javafx.application.Application;
import javafx.beans.binding.Bindings;
import javafx.geometry.Insets;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.image.WritableImage;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

import quest.statistics.RiskModel;

import java.util.Objects;
import java.util.function.Supplier;

public final class Quest extends Application {
    private final VBox navigation = new VBox(6);
    private final ScrollPane scroll = new ScrollPane();
    private Session session;
    private Button active;

    @Override
    public void init() {
        session = new Session(new RiskModel(27));
    }

    @Override
    public void start(Stage stage) {
        var command = new Command(session);
        var home =
                page(
                        "Command Centre",
                        "M2 2 H9 V9 H2 Z M13 2 H20 V9 H13 Z M2 13 H9 V20 H2 Z M13 13 H20 V20 H13 Z",
                        command::view);
        var explorer = new Explorer();
        page(
                "Structure Explorer",
                "M8 1 H14 V7 H8 Z M11 7 V12 H4 V15 M11 12 H18 V15 M1 15 H7 V21 H1 Z M15 15 H21 V21"
                        + " H15 Z",
                explorer::view);
        var network = new Network(session);
        page(
                "Network Visualiser",
                "M5 6 L10 15 M17 6 L12 15 M7 4 H15 M1 4 A3 3 0 1 1 7 4 A3 3 0 1 1 1 4 M15 4 A3 3 0"
                        + " 1 1 21 4 A3 3 0 1 1 15 4 M8 18 A3 3 0 1 1 14 18 A3 3 0 1 1 8 18",
                network::view);
        var lab = new QuantumLab(session);
        page(
                "Quantum Laboratory",
                "M1 6 H6 M12 6 H21 M1 16 H12 M18 16 H21 M6 3 H12 V9 H6 Z M12 13 H18 V19 H12 Z M15 6"
                        + " V13 M15 5 V7",
                lab::page);
        var benchmarks = new BenchmarkLab();
        page(
                "Benchmark Laboratory",
                "M2 1 V20 H21 M6 16 V10 M12 16 V4 M18 16 V8",
                benchmarks::view);
        var name = label("QUEST", "brand");
        var brand = row(logo(), name);
        brand.setPadding(new Insets(4, 8, 34, 8));
        var space = new Region();
        VBox.setVgrow(space, Priority.ALWAYS);
        var rail =
                new VBox(
                        15,
                        brand,
                        label("   WORKSPACE", "eyebrow"),
                        navigation,
                        space,
                        label("   ●   Local simulation", "cyan"),
                        label("   JDK 27    /    v1.0.0", "muted"));
        rail.getStyleClass().add("rail");
        rail.setMinWidth(Region.USE_PREF_SIZE);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.setPannable(false);
        var root = new BorderPane(scroll, null, null, null, rail);
        var scene = new Scene(root, 1320, 760);
        scene.getStylesheets()
                .add(Objects.requireNonNull(getClass().getResource("/quest.css")).toExternalForm());
        var narrow = scene.widthProperty().lessThan(1280);
        rail.prefWidthProperty().bind(Bindings.when(narrow).then(68).otherwise(224));
        name.visibleProperty().bind(narrow.not());
        name.managedProperty().bind(name.visibleProperty());
        for (var child : rail.getChildren())
            if (child instanceof Label) child.visibleProperty().bind(narrow.not());
        int number = 1;
        for (var node : navigation.getChildren()) {
            var nav = (Button) node;
            String shortcut = "Ctrl+" + number++;
            hint(nav, nav.getText() + "    /    " + shortcut);
            nav.contentDisplayProperty()
                    .bind(
                            Bindings.when(narrow)
                                    .then(ContentDisplay.GRAPHIC_ONLY)
                                    .otherwise(ContentDisplay.LEFT));
            scene.getAccelerators().put(KeyCombination.keyCombination(shortcut), nav::fire);
        }
        stage.setScene(scene);
        stage.setTitle("QUEST  /  Settlement engine");
        stage.setMinWidth(1024);
        stage.setMinHeight(620);
        var params = new SnapshotParameters();
        params.setFill(Color.TRANSPARENT);
        stage.getIcons().add(logo().snapshot(params, new WritableImage(36, 36)));
        home.fire();
        stage.setOnHidden(e -> Job.cancel());
        stage.show();
    }

    private Button page(String title, String icon, Supplier<Node> content) {
        var nav = new Button(title, path(icon, MUTED));
        nav.getStyleClass().add("nav");
        nav.setMaxWidth(Double.MAX_VALUE);
        navigation.getChildren().add(nav);
        nav.setOnAction(
                e -> {
                    Job.cancel();
                    if (active != null) active.getStyleClass().remove("active");
                    active = nav;
                    nav.getStyleClass().add("active");
                    var header =
                            row(
                                    label(title, "title"),
                                    spring(),
                                    label(
                                            "SYNTHETIC   /   LEDGER SEED " + Session.SEED,
                                            "eyebrow"));
                    var body = new VBox(19, header, content.get());
                    body.setPadding(new Insets(25, 28, 30, 28));
                    body.setMinWidth(990);
                    scroll.setContent(body);
                    scroll.setHvalue(0);
                    scroll.setVvalue(0);
                    reveal(body);
                });
        return nav;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
