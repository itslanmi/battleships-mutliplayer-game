package si.um.feri.momcilovic.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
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
import si.um.feri.momcilovic.net.NetSession;
import si.um.feri.momcilovic.ui.BattleEffects;
import si.um.feri.momcilovic.ui.BoardLayout;
import si.um.feri.momcilovic.ui.Hud;
import si.um.feri.momcilovic.ui.Palette;
import si.um.feri.momcilovic.ui.ScreenFrame;
import si.um.feri.momcilovic.ui.TargetBoard;
import si.um.feri.momcilovic.ui.TurnTimerBar;

/**
 * The LAN battle. Each machine only knows its own fleet; shots and results travel over the connection.
 * A hit gives another shot, a miss passes the turn. TAB shows your own fleet.
 */
public class NetGameScreen extends ScreenAdapter {

    private static final int TOTAL_HITS = ShipType.totalCells();
    private static final float SECTION_GAP = 24f;
    private static final float GAME_OVER_PAUSE = 2f;
    private static final float HIT_SHAKE = 6f;
    private static final float INCOMING_SHAKE = 4f;
    private static final float SHAKE_TIME = 0.35f;
    private static final float EXPLOSION_SCALE = 1f;
    private static final float SINK_EXPLOSION_SCALE = 1.5f;
    private static final float MILLIS_PER_SECOND = 1000f;

    private final MomcilovicBattleshipGame game;
    private final AssetManager assetManager;
    private final NetSession session;
    private final String[] players;
    private final int me;

    private ScreenFrame frame;
    private Skin skin;
    private TextureAtlas atlas;

    private final int[][] attack = new int[10][10];   // 0 unknown, 1 miss, 2 hit
    private TargetBoard attackBoard;
    private TargetBoard incomingBoard;
    private Group ownGroup;
    private int shipsSunk;
    private TextureRegionDrawable hitDrawable;
    private TextureRegionDrawable missDrawable;

    private boolean myTurn;
    private boolean awaitingResult = false;
    private boolean gameOver = false;
    private int myShots, myHits, oppShots, oppHits;
    /** Runs for whoever's turn it is; on the opponent's turn it mirrors their clock (display only). */
    private TurnClock clock;
    private float leaveTimer = -1;

    private BattleEffects effects;
    private Group boardLayer;
    private Group attackFx;
    private Group ownFx;
    /** The shot in flight: its cell, the whistle sound and when it was fired. */
    private int pendingRow = -1;
    private int pendingCol = -1;
    private long launchId;
    private long launchMillis;
    /** True from firing until the impact animation starts; no new shot meanwhile. */
    private boolean resolving = false;
    private GameOverScreen gameOverScreen;
    private float gameOverDelay;

    private Label shipsLeftLabel;
    private TurnTimerBar timerBar;
    private Label bannerLabel, shotsLabel, accuracyLabel, scoreLabel, statusLabel, viewLabel;

    public NetGameScreen(MomcilovicBattleshipGame game, NetSession session) {
        this.game = game;
        this.assetManager = game.getAssetManager();
        this.session = session;
        this.players = session.playerNames();
        this.me = session.localIndex();
        this.myTurn = session.isHost; // host shoots first
    }

    @Override
    public void show() {
        skin = assetManager.get(AssetDescriptors.UI_SKIN);
        atlas = assetManager.get(AssetDescriptors.GAMEPLAY);
        frame = new ScreenFrame(game.getBatch(), atlas.findRegion(RegionNames.BACKGROUND));
        effects = game.getEffects();

        Preferences prefs = Gdx.app.getPreferences(GameSettings.PREFS_NAME);
        clock = new TurnClock(GameSettings.turnDurationSeconds(
            prefs.getString(GameSettings.MOVE_TIME_KEY, GameSettings.DEFAULT_MOVE_TIME)));
        clock.startTurn();

        hitDrawable = new TextureRegionDrawable(atlas.findRegion(RegionNames.GRID_HIT));
        missDrawable = new TextureRegionDrawable(atlas.findRegion(RegionNames.GRID_MISS));
        buildUi();
        Gdx.input.setInputProcessor(frame.stage);
    }

    @Override
    public void resize(int width, int height) {
        frame.resize(width, height);
    }

    @Override
    public void hide() {
        frame.dispose();
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(0f, 0f, 0f, 0f);

        if (gameOverScreen != null) {
            gameOverDelay -= delta;
            if (gameOverDelay <= 0) {
                game.setScreen(gameOverScreen);
                return;
            }
        }
        if (!gameOver) {
            if (!pollNetwork()) return;
            updateTimer(delta);
        }
        if (leaveTimer >= 0) {
            leaveTimer -= delta;
            if (leaveTimer < 0) {
                session.close();
                game.setScreen(new MenuScreen(game));
                return;
            }
        }

        boolean showOwn = Gdx.input.isKeyPressed(Input.Keys.TAB);
        attackBoard.setVisible(!showOwn);
        attackFx.setVisible(!showOwn);
        if (showOwn) {
            attackBoard.hideAim();
        }
        ownGroup.setVisible(showOwn);
        viewLabel.setText(showOwn ? "Showing: your fleet" : "Showing: enemy waters\nHold TAB to see your fleet");
        updateLabels();

        frame.stage.act(delta);
        frame.stage.draw();
    }

    // -------------------------------------------------------------- game logic

    private boolean pollNetwork() {
        String line;
        while ((line = session.connection.poll()) != null) {
            String[] p = line.split(" ");
            switch (p[0]) {
                case "SHOT":
                    if (p.length == 3 && myTurn == false) {
                        handleIncomingShot(parse(p[1]), parse(p[2]));
                        if (gameOver) return true;
                    }
                    break;
                case "RESULT":
                    if (p.length >= 4 && awaitingResult) {
                        handleResult(parse(p[1]), parse(p[2]), "HIT".equals(p[3]), p.length > 4 && "SUNK".equals(p[4]));
                        if (gameOver) return true;
                    }
                    break;
                case "PASS":
                    if (!myTurn) {
                        setStatus(players[1 - me] + " ran out of time. Your turn!", Palette.GOOD);
                        startMyTurn();
                    }
                    break;
                case "LEAVE":
                    setStatus("Opponent left the game.", Palette.DANGER);
                    gameOver = true;
                    leaveTimer = 3f;
                    return true;
                default:
                    break;
            }
        }
        return true;
    }

    private static int parse(String s) {
        try {
            int v = Integer.parseInt(s);
            return v < 0 || v > 9 ? -1 : v;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private void handleIncomingShot(int r, int c) {
        Fleet.ShotResult result = session.fleet.receiveShot(r, c);
        if (!result.isValid()) return; // off the board or repeated shot: ignore
        oppShots++;
        showIncoming(r, c, result);
        session.connection.send("RESULT " + r + " " + c + (result.isHit() ? " HIT" : " MISS") + (result == Fleet.ShotResult.SUNK ? " SUNK" : ""));
        if (result.isHit()) {
            oppHits++;
            setStatus(result == Fleet.ShotResult.SUNK ? "Your ship was sunk!" : "Your ship was hit!", Palette.DANGER);
            if (oppHits == TOTAL_HITS) {
                finish(false);
            } else {
                clock.startTurn(); // their hit refills their clock, same as on their screen
            }
        } else {
            setStatus("Opponent missed. Your turn!", Palette.GOOD);
            startMyTurn();
        }
    }

    private void handleResult(int r, int c, boolean hit, boolean sunk) {
        awaitingResult = false;
        if (r != pendingRow || c != pendingCol) {
            // the reply must be for the cell we fired at; anything else is ignored
            resolving = false;
            effects.cancelLaunch(launchId);
            clock.resume();
            return;
        }
        myShots++;
        attack[r][c] = hit ? 2 : 1;
        showImpact(r, c, hit, sunk);
        if (hit) {
            myHits++;
            if (sunk) {
                shipsSunk++;
            }
            setStatus(sunk ? "You sank a ship! Fire again!" : "Hit! Fire again!", Palette.ACCENT);
            if (myHits == TOTAL_HITS) {
                finish(true);
            } else {
                clock.hit();
            }
        } else {
            setStatus("Miss. " + players[1 - me] + "'s turn.", Palette.TEXT);
            myTurn = false;
            clock.miss();
            clock.startTurn();
        }
    }

    private void startMyTurn() {
        myTurn = true;
        clock.startTurn();
    }

    private void updateTimer(float delta) {
        if (!clock.tick(delta)) {
            return;
        }
        if (myTurn) {
            session.connection.send("PASS");
            myTurn = false;
            attackBoard.hideAim();
            setStatus("Time's up - turn passed to " + players[1 - me] + ".", Palette.DANGER);
            clock.startTurn();
        } else {
            // their game sends PASS when their clock runs out; ours just waits at 0
            setStatus("Waiting for " + players[1 - me] + "...", Palette.MUTED);
        }
    }

    private boolean canShoot(int r, int c) {
        return myTurn && clock.canFire() && !awaitingResult && !resolving && !gameOver && attack[r][c] == 0;
    }

    private void fire(int r, int c) {
        if (!canShoot(r, c) || !clock.fire()) return;
        awaitingResult = true;
        resolving = true;
        pendingRow = r;
        pendingCol = c;
        launchId = effects.launch();
        launchMillis = System.currentTimeMillis();
        setStatus("Firing at " + (char) ('A' + r) + (c + 1) + "...", Palette.MUTED);
        session.connection.send("SHOT " + r + " " + c);
    }

    // ----------------------------------------------------------------- effects

    /**
     * Plays our shot landing. The game state is already updated; only the visuals wait until the
     * shell's flight time has passed, so a fast network doesn't skip the animation.
     */
    private void showImpact(final int r, final int c, final boolean hit, final boolean sunk) {
        float flown = (System.currentTimeMillis() - launchMillis) / MILLIS_PER_SECOND;
        float wait = Math.max(0f, BattleEffects.FLIGHT_TIME - flown);
        attackFx.addAction(Actions.delay(wait, Actions.run(new Runnable() {
            @Override
            public void run() {
                resolving = false;
                effects.impact(launchId, hit);
                attackBoard.revealAnimated(r, c, hit);
                float x = TargetBoard.centerX(c);
                float y = TargetBoard.centerY(r);
                if (hit) {
                    effects.explosion(attackFx, x, y, sunk ? SINK_EXPLOSION_SCALE : EXPLOSION_SCALE);
                    BattleEffects.shake(boardLayer, HIT_SHAKE * (sunk ? 2 : 1), SHAKE_TIME);
                } else {
                    effects.splash(attackFx, x, y);
                }
            }
        })));
    }

    /** The opponent's shot landing on our fleet (visible while TAB is held; sound and shake always). */
    private void showIncoming(int r, int c, Fleet.ShotResult result) {
        effects.impactSound(result.isHit());
        incomingBoard.revealAnimated(r, c, result.isHit());
        float x = TargetBoard.centerX(c);
        float y = TargetBoard.centerY(r);
        if (result.isHit()) {
            effects.explosion(ownFx, x, y, result == Fleet.ShotResult.SUNK ? SINK_EXPLOSION_SCALE : EXPLOSION_SCALE);
            BattleEffects.shake(boardLayer, INCOMING_SHAKE, SHAKE_TIME);
        } else {
            effects.splash(ownFx, x, y);
        }
    }

    private void finish(boolean iWon) {
        gameOver = true;
        clock.gameOver();
        float[] accuracies = new float[2];
        float[] scores = new float[2];
        int opp = 1 - me;
        accuracies[me] = myShots == 0 ? 0 : myHits * 100f / myShots;
        accuracies[opp] = oppShots == 0 ? 0 : oppHits * 100f / oppShots;
        scores[me] = myHits * 100 + (iWon ? 1000 : 0);
        scores[opp] = oppHits * 100 + (iWon ? 0 : 1000);
        session.close();
        // let the last explosion play before leaving the board
        gameOverScreen = new GameOverScreen(game, players, accuracies, scores, true, iWon ? me : opp);
        gameOverDelay = GAME_OVER_PAUSE;
    }

    // ---------------------------------------------------------------------- UI

    private void buildUi() {
        boardLayer = new Group();
        frame.content.addActor(boardLayer);
        Image grid = new Image(atlas.findRegion(RegionNames.GRID));
        grid.setPosition(BoardLayout.GRID_X, BoardLayout.GRID_Y);
        boardLayer.addActor(grid);

        attackBoard = new TargetBoard(skin, hitDrawable, missDrawable, new TargetBoard.Listener() {
            @Override
            public boolean canShoot(int row, int col) {
                return NetGameScreen.this.canShoot(row, col);
            }

            @Override
            public void shoot(int row, int col) {
                fire(row, col);
            }
        });
        incomingBoard = new TargetBoard(skin, hitDrawable, missDrawable, null);
        ownGroup = new Group();
        ownGroup.setVisible(false);

        for (Fleet.Ship pl : session.fleet.getShips()) {
            Image boat = new Image(new TextureRegionDrawable(atlas.findRegion(pl.region)));
            boat.setPosition(BoardLayout.shipX(pl.col), BoardLayout.shipY(pl.row, pl.horizontal));
            boat.setRotation(BoardLayout.shipRotation(pl.horizontal));
            ownGroup.addActor(boat);
        }

        ownGroup.addActor(incomingBoard);
        ownFx = new Group();
        ownFx.setTouchable(Touchable.disabled);
        ownGroup.addActor(ownFx);

        attackFx = new Group();
        attackFx.setTouchable(Touchable.disabled);
        boardLayer.addActor(attackBoard);
        boardLayer.addActor(attackFx);
        boardLayer.addActor(ownGroup);

        Table banner = new Table();
        bannerLabel = Hud.banner(skin, banner);
        frame.content.addActor(banner);

        Table panel = Hud.panel(skin);
        Hud.line(panel, skin, players[me] + " vs " + players[1 - me]).setColor(Palette.MUTED);
        Hud.gap(panel, SECTION_GAP);
        timerBar = Hud.timer(panel, skin, "Time");
        Hud.gap(panel, SECTION_GAP);
        shotsLabel = Hud.stat(panel, skin, "Shots");
        scoreLabel = Hud.stat(panel, skin, "Hits");
        accuracyLabel = Hud.stat(panel, skin, "Accuracy");
        Hud.gap(panel, SECTION_GAP);
        shipsLeftLabel = Hud.stat(panel, skin, "Ships left");
        Hud.gap(panel, SECTION_GAP);
        viewLabel = Hud.line(panel, skin, "");
        viewLabel.setColor(Palette.MUTED);
        frame.content.addActor(panel);

        statusLabel = Hud.status(skin);
        statusLabel.setText(myTurn ? "You shoot first!" : players[1 - me] + " shoots first.");
        frame.content.addActor(statusLabel);
    }

    private void updateLabels() {
        bannerLabel.setText(gameOver ? "Game over" : myTurn ? "Your turn" : players[1 - me] + "'s turn");
        timerBar.setCaption(myTurn ? "Your time" : players[1 - me] + "'s time");
        timerBar.update(clock);
        shotsLabel.setText(String.valueOf(myShots));
        accuracyLabel.setText((myShots == 0 ? 0 : Math.round(myHits * 100f / myShots)) + "%");
        scoreLabel.setText(myHits + " / " + TOTAL_HITS);
        shipsLeftLabel.setText((ShipType.values().length - shipsSunk) + " / " + ShipType.values().length);
    }

    private void setStatus(String text, Color color) {
        statusLabel.setText(text);
        statusLabel.setColor(color);
    }
}
