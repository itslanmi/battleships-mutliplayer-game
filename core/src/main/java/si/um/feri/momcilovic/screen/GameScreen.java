package si.um.feri.momcilovic.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.Color;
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
import si.um.feri.momcilovic.model.TurnClock;
import si.um.feri.momcilovic.ui.BattleEffects;
import si.um.feri.momcilovic.ui.BoardLayout;
import si.um.feri.momcilovic.ui.HandoverOverlay;
import si.um.feri.momcilovic.ui.Hud;
import si.um.feri.momcilovic.ui.Palette;
import si.um.feri.momcilovic.ui.ScreenFrame;
import si.um.feri.momcilovic.ui.TargetBoard;
import si.um.feri.momcilovic.ui.TurnTimerBar;

/**
 * Hot-seat battle: both players share one PC. A hit lets you fire again with a fresh clock; a miss
 * or running out of time passes the turn. Between turns a "pass the computer" card covers the board
 * and the clock waits until the next player is ready.
 */
public class GameScreen extends ScreenAdapter {

    /** How long a miss / timeout stays on screen before the hand-over card. */
    private static final float TURN_END_PAUSE = 1.4f;
    /** Short beat after a hit's explosion before the clock runs again. */
    private static final float HIT_PAUSE = 0.4f;
    private static final int WIN_BONUS = 1000;
    private static final float MILLIS_PER_SECOND = 1000f;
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
    private TurnClock clock;
    private int winner = -1;
    private boolean firstTurn = true;
    private float gameOverDelay;

    private BattleEffects effects;
    /** Grid + cells + effects; this is what shakes on a hit. */
    private Group boardLayer;
    private Group fxLayer;

    private Label bannerLabel;
    private TurnTimerBar timerBar;
    private Label shotsLabel;
    private Label hitsLabel;
    private Label accuracyLabel;
    private Label scoreLabel;
    private Label shipsLeftLabel;
    private TargetBoard board;
    private Label statusLabel;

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
        clock = new TurnClock(GameSettings.turnDurationSeconds(
            prefs.getString(GameSettings.MOVE_TIME_KEY, GameSettings.DEFAULT_MOVE_TIME)));

        createUi();
        Gdx.input.setInputProcessor(frame.stage);
        showHandover(players[current] + " fires first",
            "Pass the computer to " + players[current] + ". " + players[1 - current] + ", no peeking!");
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
        } else if (clock.tick(delta)) {
            board.hideAim();
            setStatus("Time's up, " + players[current] + "!", Palette.DANGER);
            later(TURN_END_PAUSE, this::endTurn);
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

    /** Runs code after a delay on the stage root, so it survives board rebuilds. */
    private void later(float seconds, Runnable task) {
        frame.stage.addAction(Actions.delay(seconds, Actions.run(task)));
    }

    // ------------------------------------------------------------ turn flow

    private void endTurn() {
        if (winner >= 0) {
            return;
        }
        int next = 1 - current;
        showHandover(players[next] + "'s turn",
            "Pass the computer to " + players[next] + ". The clock starts when you are ready.");
    }

    private void showHandover(String title, String message) {
        new HandoverOverlay(skin, title, message, this::startNextTurn).showOn(frame.stage);
    }

    /** Called when the player in front of the screen pressed "I'm ready". */
    private void startNextTurn() {
        if (!firstTurn) {
            current = 1 - current;
        }
        firstTurn = false;
        frame.content.clearChildren();
        createUi();
        clock.startTurn();
        setStatus(players[current] + ", pick a target.", Palette.TEXT);
    }

    private boolean canShoot(int row, int col) {
        return clock.canFire() && winner < 0 && !targetFleet().isShot(row, col);
    }

    /** Launches a shell at the cell; the result is resolved when it lands ({@link #impact}). */
    private void fire(final int row, final int col) {
        if (!canShoot(row, col) || !clock.fire()) {
            return;
        }
        final float aimSeconds = clock.getElapsed();
        setStatus("Firing at " + cellName(row, col) + "...", Palette.MUTED);
        final long launchId = effects.launch();
        fxLayer.addAction(Actions.delay(BattleEffects.FLIGHT_TIME, Actions.run(new Runnable() {
            @Override
            public void run() {
                impact(row, col, launchId, aimSeconds);
            }
        })));
    }

    private void impact(int row, int col, long launchId, float aimSeconds) {
        Fleet.ShotResult result = targetFleet().receiveShot(row, col);
        if (!result.isValid()) {
            return; // cannot happen: canShoot() checked the cell
        }
        shots[current]++;
        effects.impact(launchId, result.isHit());
        board.revealAnimated(row, col, result.isHit());
        float x = TargetBoard.centerX(col);
        float y = TargetBoard.centerY(row);

        if (!result.isHit()) {
            effects.splash(fxLayer, x, y);
            clock.miss();
            setStatus(cellName(row, col) + ": miss.", Palette.TEXT);
            later(TURN_END_PAUSE, this::endTurn);
            return;
        }

        hits[current]++;
        updateScore(aimSeconds);
        effects.explosion(fxLayer, x, y, EXPLOSION_SCALE);
        float aftermath = 0f;
        if (result == Fleet.ShotResult.SUNK) {
            aftermath = sinkShip(targetFleet().shipAt(row, col));
        } else {
            BattleEffects.shake(boardLayer, HIT_SHAKE, SHAKE_TIME);
        }
        if (targetFleet().isDefeated()) {
            clock.gameOver();
            winner = current;
            gameOverDelay = aftermath + GAME_OVER_PAUSE;
            setStatus(players[current] + " sank the whole fleet!", Palette.ACCENT);
            return;
        }
        setStatus(describeHit(result, row, col) + " Fire again!", Palette.ACCENT);
        // the clock stays paused during the explosions, then refills for the bonus shot
        later(aftermath + HIT_PAUSE, new Runnable() {
            @Override
            public void run() {
                clock.hit();
            }
        });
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

    private String describeHit(Fleet.ShotResult result, int row, int col) {
        String cell = cellName(row, col);
        if (result == Fleet.ShotResult.SUNK) {
            ShipType type = ShipType.fromRegion(targetFleet().shipAt(row, col).region);
            return cell + ": you sank the " + (type != null ? type.displayName : "ship") + "!";
        }
        return cell + ": hit!";
    }

    // ------------------------------------------------------------------ UI

    private void setStatus(String text, Color color) {
        statusLabel.setText(text);
        statusLabel.setColor(color);
    }

    private void updateUi() {
        timerBar.update(clock);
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
        timerBar = Hud.timer(panel, skin, "Time");
        Hud.gap(panel, SECTION_GAP);
        shotsLabel = Hud.stat(panel, skin, "Shots");
        hitsLabel = Hud.stat(panel, skin, "Hits");
        accuracyLabel = Hud.stat(panel, skin, "Accuracy");
        scoreLabel = Hud.stat(panel, skin, "Score");
        Hud.gap(panel, SECTION_GAP);
        shipsLeftLabel = Hud.stat(panel, skin, "Ships left");
        Hud.line(panel, skin, "Opponent: " + players[1 - current]).setColor(Palette.MUTED);
        Hud.gap(panel, SECTION_GAP);
        Hud.line(panel, skin, "Hit = fire again. Miss or time out = turn passes.").setColor(Palette.MUTED);
        frame.content.addActor(panel);

        statusLabel = Hud.status(skin);
        frame.content.addActor(statusLabel);

        updateUi();
    }

    /** Faster, more accurate shots score more; same formula as before, per shot. */
    private void updateScore(float aimSeconds) {
        float timeTakenMillis = aimSeconds * MILLIS_PER_SECOND;
        float score = (clock.getDuration() * MILLIS_PER_SECOND - timeTakenMillis) * (accuracy(current) / 1000.0f);
        scores[current] += Math.max(0, Math.round(score));
    }
}
