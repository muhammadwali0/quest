package quest.ui;

import static quest.ui.Ui.*;

import javafx.animation.*;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.util.Duration;

import java.util.function.IntConsumer;

final class Playback extends HBox {
    private int index, total;
    private final Timeline clock =
            new Timeline(new KeyFrame(Duration.millis(780), e -> show(index + 1)));
    private final Label counter = label("", "mono");
    private final Button play = button("Play", "secondary", this::play);
    private final Button pause = button("Pause", "quiet", this::pause);
    private final Button next = button("Step", "secondary", () -> seek(index + 1));
    private IntConsumer render;

    Playback() {
        var speed = new Slider(.5, 3, 1);
        speed.setPrefWidth(112);
        speed.setAccessibleText("Playback speed");
        clock.rateProperty().bind(speed.valueProperty());
        clock.setCycleCount(Animation.INDEFINITE);
        var rate = label("", "mono");
        rate.textProperty().bind(speed.valueProperty().asString("%.1f×"));
        var rewind = button("Rewind", "quiet", () -> seek(0));
        hint(rewind, "Return to the first recorded step without changing the structure");
        hint(speed, "Playback speed from half to triple speed");
        getChildren()
                .addAll(
                        play,
                        pause,
                        next,
                        rewind,
                        counter,
                        spring(),
                        label("Speed", "muted"),
                        speed,
                        rate);
        setSpacing(9);
        setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        sceneProperty()
                .addListener(
                        (o, old, scene) -> {
                            if (scene == null) pause();
                        });
    }

    void start(int frames, IntConsumer render) {
        clock.stop();
        this.render = render;
        total = frames;
        show(0);
        setDisable(total < 2);
        if (total > 1) play();
    }

    void clear() {
        pause();
        render = null;
        clock.stop();
    }

    private void seek(int frame) {
        pause();
        show(frame);
    }

    private void show(int frame) {
        if (render == null || frame >= total) return;
        index = frame;
        render.accept(index);
        counter.setText((index + 1) + " / " + total);
        next.setDisable(index + 1 == total);
        if (index + 1 == total) pause();
    }

    private void play() {
        if (index + 1 == total) show(0);
        play.setDisable(true);
        pause.setDisable(false);
        clock.stop();
        clock.play();
    }

    private void pause() {
        clock.pause();
        play.setDisable(total < 2);
        pause.setDisable(true);
    }
}
