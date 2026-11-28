package si.um.feri.momcilovic.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.scenes.scene2d.Group;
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
import si.um.feri.momcilovic.net.NetSession;
import si.um.feri.momcilovic.ui.BoardLayout;
import si.um.feri.momcilovic.ui.Hud;
import si.um.feri.momcilovic.ui.Palette;
import si.um.feri.momcilovic.ui.ScreenFrame;
import si.um.feri.momcilovic.ui.TargetBoard;

/**
 * The LAN battle. Each machine only knows its own fleet; shots and results travel over the connection.
 * A hit gives another shot, a miss passes the turn. TAB shows your own fleet.
 */
public class NetGameScreen extends ScreenAdapter {

    private static final int TOTAL_HITS = ShipType.totalCells();
    private static final float LOW_TIME_WARNING = 5f;
    private static final float SECTION_GAP = 24f;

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
    private float turnDuration;
    private float timer;
    private float leaveTimer = -1;

    private Label shipsLeftLabel;
    private Label bannerLabel, timerLabel, shotsLabel, accuracyLabel, scoreLabel, statusLabel, viewLabel;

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

        Preferences prefs = Gdx.app.getPreferences(GameSettings.PREFS_NAME);
        turnDuration = GameSettings.turnDurationSeconds(prefs.getString(GameSettings.MOVE_TIME_KEY, GameSettings.DEFAULT_MOVE_TIME));
        timer = turnDuration;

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
                        if (gameOver) return false;
                    }
                    break;
                case "RESULT":
                    if (p.length >= 4 && awaitingResult) {
                        handleResult(parse(p[1]), parse(p[2]), "HIT".equals(p[3]), p.length > 4 && "SUNK".equals(p[4]));
                        if (gameOver) return false;
                    }
                    break;
                case "PASS":
                    startMyTurn();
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
        incomingBoard.reveal(r, c, result.isHit());
        session.connection.send("RESULT " + r + " " + c + (result.isHit() ? " HIT" : " MISS") + (result == Fleet.ShotResult.SUNK ? " SUNK" : ""));
        if (result.isHit()) {
            oppHits++;
            setStatus(result == Fleet.ShotResult.SUNK ? "Your ship was sunk!" : "Your ship was hit!", Palette.DANGER);
            if (oppHits == TOTAL_HITS) {
                finish(false);
            }
        } else {
            setStatus("Opponent missed. Your turn!", Palette.GOOD);
            startMyTurn();
        }
    }

    private void handleResult(int r, int c, boolean hit, boolean sunk) {
        awaitingResult = false;
        if (r < 0 || c < 0) return;
        myShots++;
        attack[r][c] = hit ? 2 : 1;
        attackBoard.reveal(r, c, hit);
        if (hit) {
            myHits++;
            if (sunk) {
                shipsSunk++;
            }
            setStatus(sunk ? "You sank a ship! Shoot again." : "Hit! Shoot again.", Palette.ACCENT);
            timer = turnDuration;
            if (myHits == TOTAL_HITS) {
                finish(true);
            }
        } else {
            setStatus("Miss.", Palette.TEXT);
            myTurn = false;
            timer = turnDuration;
        }
    }

    private void startMyTurn() {
        myTurn = true;
        timer = turnDuration;
    }

    private void updateTimer(float delta) {
        timer -= delta;
        if (timer <= 0) {
            if (myTurn && !awaitingResult) {
                session.connection.send("PASS");
                myTurn = false;
                setStatus("Out of time - turn passed.", Palette.DANGER);
            }
            timer = turnDuration;
        }
    }

    private boolean canShoot(int r, int c) {
        return myTurn && !awaitingResult && !gameOver && attack[r][c] == 0;
    }

    private void fire(int r, int c) {
        if (!canShoot(r, c)) return;
        awaitingResult = true;
        session.connection.send("SHOT " + r + " " + c);
    }

    private void finish(boolean iWon) {
        gameOver = true;
        float[] accuracies = new float[2];
        float[] scores = new float[2];
        int opp = 1 - me;
        accuracies[me] = myShots == 0 ? 0 : myHits * 100f / myShots;
        accuracies[opp] = oppShots == 0 ? 0 : oppHits * 100f / oppShots;
        scores[me] = myHits * 100 + (iWon ? 1000 : 0);
        scores[opp] = oppHits * 100 + (iWon ? 0 : 1000);
        session.close();
        game.setScreen(new GameOverScreen(game, players, accuracies, scores, true, iWon ? me : opp));
    }

    // ---------------------------------------------------------------------- UI

    private void buildUi() {
        Image grid = new Image(atlas.findRegion(RegionNames.GRID));
        grid.setPosition(BoardLayout.GRID_X, BoardLayout.GRID_Y);
        frame.content.addActor(grid);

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
        frame.content.addActor(attackBoard);
        frame.content.addActor(ownGroup);

        Table banner = new Table();
        bannerLabel = Hud.banner(skin, banner);
        frame.content.addActor(banner);

        Table panel = Hud.panel(skin);
        Hud.line(panel, skin, players[me] + " vs " + players[1 - me]).setColor(Palette.MUTED);
        Hud.gap(panel, SECTION_GAP);
        timerLabel = Hud.stat(panel, skin, "Time");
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
        timerLabel.setText(Math.max(0, (int) Math.ceil(timer)) + "s");
        timerLabel.setColor(timer < LOW_TIME_WARNING ? Palette.DANGER : Palette.TEXT);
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
