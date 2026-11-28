package si.um.feri.momcilovic.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.ScreenUtils;

import si.um.feri.momcilovic.MomcilovicBattleshipGame;
import si.um.feri.momcilovic.assets.AssetDescriptors;
import si.um.feri.momcilovic.assets.RegionNames;
import si.um.feri.momcilovic.config.GameSettings;
import si.um.feri.momcilovic.model.Fleet;
import si.um.feri.momcilovic.model.ShipType;
import si.um.feri.momcilovic.ui.BattleEffects;
import si.um.feri.momcilovic.ui.BoardLayout;
import si.um.feri.momcilovic.ui.Hud;
import si.um.feri.momcilovic.ui.Palette;
import si.um.feri.momcilovic.ui.ScreenFrame;
import si.um.feri.momcilovic.ui.TargetBoard;

/** Hot-seat battle: both players share one PC and take turns firing at each other's fleet. */
public class GameScreen extends ScreenAdapter {

    /** Seconds the shot result stays on screen before the turn passes. */
    private static final float RESULT_DELAY = 2f;
    private static final float LOW_TIME_WARNING = 5f;
    private static final int WIN_BONUS = 1000;
    private static final float SECTION_GAP = 24f;
    /** Pause after the final explosion before the game-over screen. */
    private static final float GAME_OVER_PAUSE = 1.5f;
    private static final float HIT_SHAKE = 6f;
    private static final float SINK_SHAKE = 12f;
    private static final float SHAKE_TIME = 0.35f;
    private static final float EXPLOSION_SCALE = 1f;
    private static final float SINK_EXPLOSION_SCALE = 1.3f;

    private final MomcilovicBattleshipGame game;
    private final AssetManager assetManager;

    private ScreenFrame frame;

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
    private float gameOverDelay;

    private BattleEffects effects;
    /** Grid + cells + effects; this is what shakes on a hit. */
    private Group boardLayer;
    private Group fxLayer;

    private Label bannerLabel;
    private Label timerLabel;
    private Label shotsLabel;
    private Label hitsLabel;
    private Label accuracyLabel;
    private Label scoreLabel;
    private Label shipsLeftLabel;
    private TargetBoard board;
    private Label statusLabel;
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
        skin = assetManager.get(AssetDescriptors.UI_SKIN);
        gameplayAtlas = assetManager.get(AssetDescriptors.GAMEPLAY);
        hitDrawable = new TextureRegionDrawable(gameplayAtlas.findRegion(RegionNames.GRID_HIT));
        missDrawable = new TextureRegionDrawable(gameplayAtlas.findRegion(RegionNames.GRID_MISS));
        frame = new ScreenFrame(game.getBatch(), gameplayAtlas.findRegion(RegionNames.BACKGROUND));
        effects = game.getEffects();

        Preferences prefs = Gdx.app.getPreferences(GameSettings.PREFS_NAME);
        turnDuration = GameSettings.turnDurationSeconds(prefs.getString(GameSettings.MOVE_TIME_KEY, GameSettings.DEFAULT_MOVE_TIME));
        timer = turnDuration;
        turnStartTime = System.currentTimeMillis();

        createUi();
        statusLabel.setText(players[current] + ", pick a target.");
        Gdx.input.setInputProcessor(frame.stage);
    }

    @Override
    public void resize(int width, int height) {
        frame.resize(width, height);
    }

    @Override
    public void hide() {
        dispose();
    }

    @Override
    public void dispose() {
        frame.dispose();
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(0f, 0f, 0f, 0f);

        if (winner >= 0) {
            gameOverDelay -= delta;
            if (gameOverDelay <= 0) {
                scores[winner] += WIN_BONUS;
                game.setScreen(new GameOverScreen(game, players, new float[]{accuracy(0), accuracy(1)}, scores));
                return;
            }
        } else {
            updateTimer(delta);
        }
        updateUi();
        frame.stage.act(delta);
        frame.stage.draw();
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
        frame.content.clearChildren();
        createUi();
        statusLabel.setText(players[current] + ", pick a target.");
        statusLabel.setColor(Palette.TEXT);
    }

    private boolean canShoot(int row, int col) {
        return !shotFired && winner < 0 && !targetFleet().isShot(row, col);
    }

    /** Launches a shell at the cell; the result is resolved when it lands ({@link #impact}). */
    private void fire(final int row, final int col) {
        if (!canShoot(row, col)) {
            return;
        }
        shotFired = true;
        timer = BattleEffects.FLIGHT_TIME + RESULT_DELAY;
        statusLabel.setText("Firing at " + cellName(row, col) + "...");
        statusLabel.setColor(Palette.MUTED);
        final long launchId = effects.launch();
        fxLayer.addAction(Actions.delay(BattleEffects.FLIGHT_TIME, Actions.run(new Runnable() {
            @Override
            public void run() {
                impact(row, col, launchId);
            }
        })));
    }

    private void impact(int row, int col, long launchId) {
        Fleet.ShotResult result = targetFleet().receiveShot(row, col);
        if (!result.isValid()) {
            return; // cannot happen: canShoot() checked the cell
        }
        shots[current]++;
        effects.impact(launchId, result.isHit());
        board.revealAnimated(row, col, result.isHit());
        statusLabel.setText(describe(result, row, col));
        statusLabel.setColor(result.isHit() ? Palette.DANGER : Palette.TEXT);
        float x = TargetBoard.centerX(col);
        float y = TargetBoard.centerY(row);
        if (!result.isHit()) {
            effects.splash(fxLayer, x, y);
            return;
        }
        hits[current]++;
        updateScore();
        effects.explosion(fxLayer, x, y, EXPLOSION_SCALE);
        float aftermath = 0f;
        if (result == Fleet.ShotResult.SUNK) {
            aftermath = sinkShip(targetFleet().shipAt(row, col));
            timer = Math.max(timer, aftermath + RESULT_DELAY);
        } else {
            BattleEffects.shake(boardLayer, HIT_SHAKE, SHAKE_TIME);
        }
        if (targetFleet().isDefeated()) {
            winner = current;
            gameOverDelay = aftermath + GAME_OVER_PAUSE;
        }
    }

    /** Chain of explosions along the ship, a big shake, and the wreck shown on the board. @return seconds it takes */
    private float sinkShip(Fleet.Ship ship) {
        for (int k = 0; k < ship.size; k++) {
            final float x = TargetBoard.centerX(ship.cellCol(k));
            final float y = TargetBoard.centerY(ship.cellRow(k));
            fxLayer.addAction(Actions.delay(k * BattleEffects.SINK_STEP, Actions.run(new Runnable() {
                @Override
                public void run() {
                    effects.explosion(fxLayer, x, y, SINK_EXPLOSION_SCALE);
                }
            })));
        }
        BattleEffects.shake(boardLayer, SINK_SHAKE, SHAKE_TIME + ship.size * BattleEffects.SINK_STEP);
        board.addWreck(shipImage(ship), true);
        return ship.size * BattleEffects.SINK_STEP;
    }

    private Image shipImage(Fleet.Ship ship) {
        Image image = new Image(gameplayAtlas.findRegion(ship.region));
        image.setPosition(BoardLayout.shipX(ship.col), BoardLayout.shipY(ship.row, ship.horizontal));
        image.setRotation(BoardLayout.shipRotation(ship.horizontal));
        return image;
    }

    private static String cellName(int row, int col) {
        return "" + (char) ('A' + row) + (col + 1);
    }

    private String describe(Fleet.ShotResult result, int row, int col) {
        String cell = cellName(row, col);
        if (result == Fleet.ShotResult.SUNK) {
            ShipType type = ShipType.fromRegion(targetFleet().shipAt(row, col).region);
            return cell + ": you sank the " + (type != null ? type.displayName : "ship") + "!";
        }
        return cell + (result.isHit() ? ": hit!" : ": miss.");
    }

    private void updateUi() {
        timerLabel.setText(Math.max(0, (int) Math.ceil(timer)) + "s");
        timerLabel.setColor(timer < LOW_TIME_WARNING ? Palette.DANGER : Palette.TEXT);
        shotsLabel.setText(String.valueOf(shots[current]));
        hitsLabel.setText(hits[current] + " / " + ShipType.totalCells());
        accuracyLabel.setText(Math.round(accuracy(current)) + "%");
        scoreLabel.setText(String.valueOf(Math.round(scores[current])));
        shipsLeftLabel.setText(targetFleet().getRemainingShips() + " / " + ShipType.values().length);
    }

    private void createUi() {
        boardLayer = new Group();
        frame.content.addActor(boardLayer);
        Image gridImage = new Image(gameplayAtlas.findRegion(RegionNames.GRID));
        gridImage.setPosition(BoardLayout.GRID_X, BoardLayout.GRID_Y);
        boardLayer.addActor(gridImage);

        board = new TargetBoard(skin, hitDrawable, missDrawable, new TargetBoard.Listener() {
            @Override
            public boolean canShoot(int row, int col) {
                return GameScreen.this.canShoot(row, col);
            }

            @Override
            public void shoot(int row, int col) {
                fire(row, col);
            }
        });
        Fleet target = targetFleet();
        for (int i = 0; i < Fleet.BOARD_SIZE; i++) {
            for (int j = 0; j < Fleet.BOARD_SIZE; j++) {
                if (target.isShot(i, j)) {
                    board.reveal(i, j, target.shipAt(i, j) != null);
                }
            }
        }
        for (Fleet.Ship ship : target.getShips()) {
            if (ship.isSunk()) {
                board.addWreck(shipImage(ship), false);
            }
        }
        boardLayer.addActor(board);
        fxLayer = new Group();
        fxLayer.setTouchable(Touchable.disabled);
        boardLayer.addActor(fxLayer);

        Table banner = new Table();
        bannerLabel = Hud.banner(skin, banner);
        bannerLabel.setText(players[current] + "'s turn");
        frame.content.addActor(banner);

        Table panel = Hud.panel(skin);
        timerLabel = Hud.stat(panel, skin, "Time");
        Hud.gap(panel, SECTION_GAP);
        shotsLabel = Hud.stat(panel, skin, "Shots");
        hitsLabel = Hud.stat(panel, skin, "Hits");
        accuracyLabel = Hud.stat(panel, skin, "Accuracy");
        scoreLabel = Hud.stat(panel, skin, "Score");
        Hud.gap(panel, SECTION_GAP);
        shipsLeftLabel = Hud.stat(panel, skin, "Ships left");
        Hud.line(panel, skin, "Opponent: " + players[1 - current]).setColor(Palette.MUTED);
        frame.content.addActor(panel);

        statusLabel = Hud.status(skin);
        frame.content.addActor(statusLabel);

        updateUi();
    }

    private void updateScore() {
        long timeTaken = System.currentTimeMillis() - turnStartTime;
        float score = (turnDuration * 1000 - timeTaken) * (accuracy(current) / 1000.0f);
        scores[current] += Math.max(0, Math.round(score));
    }
}
