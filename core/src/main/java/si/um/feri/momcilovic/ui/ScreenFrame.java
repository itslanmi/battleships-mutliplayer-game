package si.um.feri.momcilovic.ui;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.viewport.ExtendViewport;

/**
 * Stage for the board screens. The water background always fills the whole window, and the
 * 1280x960 layout ({@link BoardLayout}) is kept centered in a {@link #content} group. Nothing is
 * cropped or stretched on other window sizes or aspect ratios.
 */
public class ScreenFrame implements Disposable {

    public final ExtendViewport viewport;
    public final Stage stage;
    /** Everything laid out in {@link BoardLayout} coordinates goes in here. */
    public final Group content;
    private final Image background;

    public ScreenFrame(Batch batch, TextureRegion backgroundRegion) {
        viewport = new ExtendViewport(BoardLayout.WIDTH, BoardLayout.HEIGHT);
        stage = new Stage(viewport, batch);
        background = new Image(backgroundRegion);
        content = new Group();
        content.setSize(BoardLayout.WIDTH, BoardLayout.HEIGHT);
        stage.addActor(background);
        stage.addActor(content);
        layout();
    }

    public void resize(int width, int height) {
        viewport.update(width, height, true);
        layout();
    }

    private void layout() {
        float worldWidth = viewport.getWorldWidth();
        float worldHeight = viewport.getWorldHeight();
        background.setSize(worldWidth, worldHeight);
        content.setPosition((worldWidth - BoardLayout.WIDTH) / 2f, (worldHeight - BoardLayout.HEIGHT) / 2f);
    }

    @Override
    public void dispose() {
        stage.dispose();
    }
}
