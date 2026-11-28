package si.um.feri.momcilovic.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.badlogic.gdx.utils.viewport.Viewport;

import si.um.feri.momcilovic.MomcilovicBattleshipGame;
import si.um.feri.momcilovic.assets.AssetDescriptors;
import si.um.feri.momcilovic.assets.RegionNames;
import si.um.feri.momcilovic.config.GameConfig;
import si.um.feri.momcilovic.model.PlayerNames;

public class PreGameScreen extends ScreenAdapter {

    private final MomcilovicBattleshipGame game;
    private final AssetManager assetManager;

    private Viewport viewport;
    private Stage stage;

    private Skin skin;
    private TextureAtlas gameplayAtlas;

    private TextField player1Name;
    private TextField player2Name;
    private Label errorLabel;

    public PreGameScreen(MomcilovicBattleshipGame game) {
        this.game = game;
        assetManager = game.getAssetManager();
    }

    @Override
    public void show() {
        viewport = new ExtendViewport(GameConfig.HUD_WIDTH, GameConfig.HUD_HEIGHT);
        stage = new Stage(viewport, game.getBatch());

        skin = assetManager.get(AssetDescriptors.UI_SKIN);
        gameplayAtlas = assetManager.get(AssetDescriptors.GAMEPLAY);

        stage.addActor(createUi());
        Gdx.input.setInputProcessor(stage);
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(0f, 0f, 0f, 0f);

        stage.act(delta);
        stage.draw();
    }

    @Override
    public void hide() {
        dispose();
    }

    @Override
    public void dispose() {
        stage.dispose();
    }

    private Actor createUi() {
        Table table = new Table();
        table.defaults().pad(20);

        TextureRegion backgroundRegion = gameplayAtlas.findRegion(RegionNames.BACKGROUND);
        table.setBackground(new TextureRegionDrawable(backgroundRegion));

        Label titleLabel = new Label("Pre-Game Setup", skin, "title");
        table.add(titleLabel).colspan(2).center().padBottom(20).row();

        Label player1NameLabel = new Label("Player 1 Name:", skin);
        player1Name = new TextField("", skin);
        player1Name.setMaxLength(PlayerNames.MAX_LENGTH);
        player1Name.setMessageText("Player 1");
        Label player2NameLabel = new Label("Player 2 Name:", skin);
        player2Name = new TextField("", skin);
        player2Name.setMaxLength(PlayerNames.MAX_LENGTH);
        player2Name.setMessageText("Player 2");
        errorLabel = new Label("", skin, "error");
        table.add(player1NameLabel).left().padBottom(15).row();
        table.add(player1Name).fillX().padBottom(15).row();
        table.add(player2NameLabel).left().padBottom(15).row();
        table.add(player2Name).fillX().padBottom(15).row();
        table.add(errorLabel).pad(0).row();

        Table buttonTable = new Table();
        TextButton backButton = new TextButton("Back", skin, "round");
        backButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                game.setScreen(new MenuScreen(game));
            }
        });
        buttonTable.add(backButton).padRight(10);

        TextButton startButton = new TextButton("Start Game", skin, "round");
        startButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                String first = PlayerNames.sanitize(player1Name.getText(), "Player 1");
                String second = PlayerNames.sanitize(player2Name.getText(), "Player 2");
                if (first.equalsIgnoreCase(second)) {
                    errorLabel.setText("Players need different names.");
                    return;
                }
                game.setScreen(new GameSetupScreen(game, new String[]{first, second}));
            }
        });
        buttonTable.add(startButton).padLeft(10);

        table.add(buttonTable).colspan(2).center().padTop(20);

        table.center();
        table.setFillParent(true);
        table.pack();

        return table;
    }
}
