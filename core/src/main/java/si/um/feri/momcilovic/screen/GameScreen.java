package si.um.feri.momcilovic.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FillViewport;
import com.badlogic.gdx.utils.viewport.Viewport;

import si.um.feri.momcilovic.MomcilovicBattleshipGame;
import si.um.feri.momcilovic.assets.AssetDescriptors;
import si.um.feri.momcilovic.assets.RegionNames;
import si.um.feri.momcilovic.config.GameConfig;
import si.um.feri.momcilovic.config.GameSettings;
import si.um.feri.momcilovic.model.Fleet;

/** Hot-seat battle: both players share one PC and take turns firing at each other's fleet. */
public class GameScreen extends ScreenAdapter {

    /** Seconds the shot result stays on screen before the turn passes. */
    private static final float RESULT_DELAY = 2f;
    private static final float LOW_TIME_WARNING = 5f;
    private static final int WIN_BONUS = 1000;

    private final MomcilovicBattleshipGame game;
    private final AssetManager assetManager;

    private Viewport viewport;
    private Stage stage;

    private Skin skin;
    private TextureAtlas gameplayAtlas;
    private TextureRegionDrawable hitDrawable;
    private TextureRegionDrawable missDrawable;

    private final String[] players;
    /** fleets[i] belongs to player i; player i shoots at fleets[1 - i]. */
    private final Fleet[] fleets;
    private int current = 0;
    private final int[] shots = new int[2];
    private final int[] hits = new int[2];
    private final float[] scores = new float[2];
    private long turnStartTime;
    /** One shot per turn: the board is locked from the shot until the turn passes. */
    private boolean shotFired = false;
    private int winner = -1;

    private Label playerNameLabel;
    private Label timerLabel;
    private Label shotsLabel;
    private Label accuracyLabel;
    private Label scoreLabel;
    private float timer;
    private float turnDuration;

    public GameScreen(MomcilovicBattleshipGame game, String[] playersNames, Fleet player1Fleet, Fleet player2Fleet) {
        this.game = game;
        assetManager = game.getAssetManager();
        players = playersNames;
        fleets = new Fleet[]{player1Fleet, player2Fleet};
    }

    @Override
    public void show() {
        viewport = new FillViewport(GameConfig.HUD_WIDTH, GameConfig.HUD_HEIGHT);
        stage = new Stage(viewport, game.getBatch());

        skin = assetManager.get(AssetDescriptors.UI_SKIN);
        gameplayAtlas = assetManager.get(AssetDescriptors.GAMEPLAY);
        hitDrawable = new TextureRegionDrawable(gameplayAtlas.findRegion(RegionNames.GRID_HIT));
        missDrawable = new TextureRegionDrawable(gameplayAtlas.findRegion(RegionNames.GRID_MISS));

        Preferences prefs = Gdx.app.getPreferences(GameSettings.PREFS_NAME);
        turnDuration = GameSettings.turnDurationSeconds(prefs.getString(GameSettings.MOVE_TIME_KEY, GameSettings.DEFAULT_MOVE_TIME));
        timer = turnDuration;
        turnStartTime = System.currentTimeMillis();

        createUi();
        Gdx.input.setInputProcessor(stage);
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void hide() {
        dispose();
    }

    @Override
    public void dispose() {
        stage.dispose();
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(0f, 0f, 0f, 0f);

        if (winner >= 0) {
            scores[winner] += WIN_BONUS;
            game.setScreen(new GameOverScreen(game, players, new float[]{accuracy(0), accuracy(1)}, scores));
            return;
        }

        updateTimer(delta);
        updateUi();
        stage.act(delta);
        stage.draw();
    }

    private Fleet targetFleet() {
        return fleets[1 - current];
    }

    private float accuracy(int player) {
        return shots[player] == 0 ? 0 : hits[player] * 100f / shots[player];
    }

    private void updateTimer(float delta) {
        timer -= delta;
        if (timer <= 0) {
            switchTurn();
        }
    }

    private void switchTurn() {
        current = 1 - current;
        timer = turnDuration;
        turnStartTime = System.currentTimeMillis();
        shotFired = false;
        stage.clear();
        createUi();
    }

    private void fire(int row, int col, Image cell) {
        if (shotFired || winner >= 0) {
            return;
        }
        Fleet.ShotResult result = targetFleet().receiveShot(row, col);
        if (!result.isValid()) {
            return; // cell already opened: not a shot
        }
        shotFired = true;
        shots[current]++;
        cell.setDrawable(result.isHit() ? hitDrawable : missDrawable);
        cell.getColor().a = 1;
        if (result.isHit()) {
            hits[current]++;
            updateScore();
            if (targetFleet().isDefeated()) {
                winner = current;
                return;
            }
        }
        timer = RESULT_DELAY;
    }

    private void updateUi() {
        playerNameLabel.setText(players[current]);
        timerLabel.setText("Time: " + Math.max(0, (int) Math.ceil(timer)) + "s");
        timerLabel.setColor(timer < LOW_TIME_WARNING ? Color.RED : Color.WHITE);
        shotsLabel.setText("Shots: \n" + shots[current]);
        accuracyLabel.setText("Accuracy: \n" + Math.round(accuracy(current)) + "%");
        scoreLabel.setText("Score: \n" + Math.round(scores[current]));
    }

    private void createUi() {
        Image backgroundImage = new Image(gameplayAtlas.findRegion(RegionNames.BACKGROUND));
        backgroundImage.setFillParent(true);
        stage.addActor(backgroundImage);

        Image gridImage = new Image(gameplayAtlas.findRegion(RegionNames.GRID));
        gridImage.setPosition(4 * GameConfig.CELL_SIZE, 2 * GameConfig.CELL_SIZE);
        stage.addActor(gridImage);

        Fleet target = targetFleet();
        for (int i = 0; i < Fleet.BOARD_SIZE; i++) {
            for (int j = 0; j < Fleet.BOARD_SIZE; j++) {
                boolean opened = target.isShot(i, j);
                final Image cell = new Image(target.shipAt(i, j) != null ? hitDrawable : missDrawable);
                cell.setPosition((5 + j) * GameConfig.CELL_SIZE, (11 - i) * GameConfig.CELL_SIZE);
                cell.getColor().a = opened ? 1 : 0; // invisible cells still receive clicks
                final int row = i;
                final int col = j;
                cell.addListener(new ClickListener() {
                    @Override
                    public void clicked(InputEvent event, float x, float y) {
                        fire(row, col, cell);
                    }
                });
                stage.addActor(cell);
            }
        }

        playerNameLabel = new Label(players[current], skin, "title");
        playerNameLabel.setPosition(10 * GameConfig.CELL_SIZE, GameConfig.HUD_HEIGHT - GameConfig.CELL_SIZE - 10);
        stage.addActor(playerNameLabel);

        timerLabel = new Label("", skin);
        timerLabel.setPosition(GameConfig.CELL_SIZE, 11 * GameConfig.CELL_SIZE);
        stage.addActor(timerLabel);

        shotsLabel = new Label("", skin);
        shotsLabel.setPosition(GameConfig.CELL_SIZE, 9 * GameConfig.CELL_SIZE);
        stage.addActor(shotsLabel);

        accuracyLabel = new Label("", skin);
        accuracyLabel.setPosition(GameConfig.CELL_SIZE, 7 * GameConfig.CELL_SIZE);
        stage.addActor(accuracyLabel);

        scoreLabel = new Label("", skin);
        scoreLabel.setPosition(GameConfig.CELL_SIZE, 5 * GameConfig.CELL_SIZE);
        stage.addActor(scoreLabel);

        updateUi();
    }

    private void updateScore() {
        long timeTaken = System.currentTimeMillis() - turnStartTime;
        float score = (turnDuration * 1000 - timeTaken) * (accuracy(current) / 1000.0f);
        scores[current] += Math.max(0, Math.round(score));
    }
}
