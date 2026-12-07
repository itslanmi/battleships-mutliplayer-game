package si.um.feri.momcilovic.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.ScreenUtils;

import si.um.feri.momcilovic.MomcilovicBattleshipGame;
import si.um.feri.momcilovic.assets.AssetDescriptors;
import si.um.feri.momcilovic.assets.RegionNames;
import si.um.feri.momcilovic.model.Fleet;
import si.um.feri.momcilovic.model.ShipType;
import si.um.feri.momcilovic.net.NetSession;
import si.um.feri.momcilovic.ui.BoardLayout;
import si.um.feri.momcilovic.ui.Hud;
import si.um.feri.momcilovic.ui.Palette;
import si.um.feri.momcilovic.ui.ScreenFrame;

/** Each player places the five ships with the keyboard (arrows move, R rotates, ENTER places). */
public class GameSetupScreen extends ScreenAdapter {

    private static final float SECTION_GAP = 24f;

    private final MomcilovicBattleshipGame game;
    private final AssetManager assetManager;

    private ScreenFrame frame;
    private Skin skin;
    private TextureAtlas gameplayAtlas;

    private final String[] players;
    private final NetSession session; // null = hot-seat game on one PC
    /** fleets[i] belongs to player i. In a LAN game only the local fleet (index 0) is used. */
    private final Fleet[] fleets = new Fleet[2];
    private int currentPlayer = 0;
    private int currentShip = 0;
    private boolean waitingForOpponent = false;
    private boolean opponentReady = false;

    /** Position of the ship being placed: its first (top / left) cell. */
    private int cursorRow = 0;
    private int cursorCol = 0;
    private boolean horizontal = true;

    private final ShipType[] ships = ShipType.values();
    private Image[] shipImages;

    private Label bannerLabel;
    private Label[] fleetLabels;
    private Label orientationLabel;
    private Label messageLabel;

    public GameSetupScreen(MomcilovicBattleshipGame game, String[] playersNames) {
        this.game = game;
        assetManager = game.getAssetManager();
        players = playersNames;
        session = null;
        fleets[0] = new Fleet();
        fleets[1] = new Fleet();
    }

    /** LAN game: only the local player places ships. */
    public GameSetupScreen(MomcilovicBattleshipGame game, NetSession session) {
        this.game = game;
        assetManager = game.getAssetManager();
        players = new String[]{session.localName, session.remoteName};
        this.session = session;
        fleets[0] = session.fleet;
    }

    @Override
    public void show() {
        skin = assetManager.get(AssetDescriptors.UI_SKIN);
        gameplayAtlas = assetManager.get(AssetDescriptors.GAMEPLAY);
        frame = new ScreenFrame(game.getBatch(), gameplayAtlas.findRegion(RegionNames.BACKGROUND));

        createUi();
        startPlayer();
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

        if (session != null && !pollNetwork()) {
            return;
        }
        if (!waitingForOpponent) {
            handleInput();
        }
        frame.stage.act(delta);
        frame.stage.draw();
    }

    // ---------------------------------------------------------------- placing

    private void startPlayer() {
        currentShip = 0;
        for (Image image : shipImages) {
            image.setVisible(false); // hides the previous player's fleet in a hot-seat game
        }
        bannerLabel.setText(players[currentPlayer] + ": place your fleet");
        if (session == null && currentPlayer == 1) {
            messageLabel.setText(players[0] + ", look away while " + players[1] + " places the fleet.");
        } else {
            messageLabel.setText("");
        }
        startShip();
    }

    private void startShip() {
        horizontal = true;
        cursorRow = 0;
        cursorCol = 0;
        shipImages[currentShip].setVisible(true);
        updateShipImage();
        updatePanel();
    }

    private void handleInput() {
        int size = ships[currentShip].size;
        if (Gdx.input.isKeyJustPressed(Input.Keys.UP)) {
            moveCursor(-1, 0);
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.DOWN)) {
            moveCursor(1, 0);
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.LEFT)) {
            moveCursor(0, -1);
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.RIGHT)) {
            moveCursor(0, 1);
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.R)) {
            horizontal = !horizontal;
            clampCursor(size);
            updateShipImage();
            updatePanel();
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {
            placeCurrentShip();
        }
    }

    private void moveCursor(int dRow, int dCol) {
        cursorRow += dRow;
        cursorCol += dCol;
        clampCursor(ships[currentShip].size);
        updateShipImage();
    }

    /** Keeps the whole ship on the board. */
    private void clampCursor(int size) {
        int maxRow = Fleet.BOARD_SIZE - (horizontal ? 1 : size);
        int maxCol = Fleet.BOARD_SIZE - (horizontal ? size : 1);
        cursorRow = Math.max(0, Math.min(cursorRow, maxRow));
        cursorCol = Math.max(0, Math.min(cursorCol, maxCol));
    }

    private void updateShipImage() {
        Image image = shipImages[currentShip];
        image.setPosition(BoardLayout.shipX(cursorCol), BoardLayout.shipY(cursorRow, horizontal));
        image.setRotation(BoardLayout.shipRotation(horizontal));
        // red while the ship sits on top of another one, so the player sees it before pressing ENTER
        boolean fits = fleets[currentPlayer].canPlace(cursorRow, cursorCol, horizontal, ships[currentShip].size);
        image.setColor(fits ? Color.WHITE : Palette.INVALID_SHIP);
    }

    private void placeCurrentShip() {
        ShipType type = ships[currentShip];
        Fleet fleet = fleets[currentPlayer];
        if (!fleet.canPlace(cursorRow, cursorCol, horizontal, type.size)) {
            messageLabel.setText("Ships can't overlap - move it first.");
            return;
        }
        messageLabel.setText("");
        fleet.place(type.region, cursorRow, cursorCol, horizontal, type.size);
        shipImages[currentShip].setColor(Color.WHITE);
        currentShip++;
        if (currentShip < ships.length) {
            startShip();
            return;
        }
        if (session != null) {
            finishNetPlacement();
        } else if (currentPlayer == 0) {
            currentPlayer = 1;
            startPlayer();
        } else {
            game.setScreen(new GameScreen(game, players, fleets[0], fleets[1]));
        }
    }

    // ---------------------------------------------------------------- LAN

    private void finishNetPlacement() {
        waitingForOpponent = true;
        updatePanel();
        messageLabel.setText("Fleet ready. Waiting for " + players[1] + "...");
        session.connection.send("READY");
        if (opponentReady) {
            startNetGame();
        }
    }

    private void startNetGame() {
        game.setScreen(new NetGameScreen(game, session));
    }

    /** @return false if the screen was changed and the frame should end. */
    private boolean pollNetwork() {
        String line;
        while ((line = session.connection.poll()) != null) {
            if ("READY".equals(line)) {
                opponentReady = true;
                if (waitingForOpponent) {
                    startNetGame();
                    return false; // keep remaining messages for the game screen
                }
            } else if ("LEAVE".equals(line)) {
                session.close();
                game.setScreen(new MenuScreen(game));
                return false;
            }
        }
        return true;
    }

    // ---------------------------------------------------------------- UI

    private void updatePanel() {
        for (int i = 0; i < ships.length; i++) {
            boolean placed = i < currentShip || waitingForOpponent;
            boolean active = i == currentShip && !waitingForOpponent;
            fleetLabels[i].setText((placed ? "+ " : active ? "> " : "  ") + ships[i].displayName + " (" + ships[i].size + ")");
            fleetLabels[i].setColor(active ? Palette.ACCENT : placed ? Palette.GOOD : Palette.MUTED);
        }
        orientationLabel.setText("Facing: " + (horizontal ? "Horizontal" : "Vertical"));
    }

    private void createUi() {
        Image gridImage = new Image(gameplayAtlas.findRegion(RegionNames.GRID));
        gridImage.setPosition(BoardLayout.GRID_X, BoardLayout.GRID_Y);
        frame.content.addActor(gridImage);

        shipImages = new Image[ships.length];
        for (int i = 0; i < ships.length; i++) {
            shipImages[i] = new Image(new TextureRegionDrawable(gameplayAtlas.findRegion(ships[i].region)));
            shipImages[i].setVisible(false);
            frame.content.addActor(shipImages[i]);
        }

        Table banner = new Table();
        bannerLabel = Hud.banner(skin, banner);
        frame.content.addActor(banner);

        Table panel = Hud.panel(skin);
        Hud.line(panel, skin, "Fleet");
        fleetLabels = new Label[ships.length];
        for (int i = 0; i < ships.length; i++) {
            fleetLabels[i] = Hud.line(panel, skin, "");
        }
        Hud.gap(panel, SECTION_GAP);
        orientationLabel = Hud.line(panel, skin, "");
        Hud.gap(panel, SECTION_GAP);
        Hud.line(panel, skin, "Arrows: move").setColor(Palette.MUTED);
        Hud.line(panel, skin, "R: rotate").setColor(Palette.MUTED);
        Hud.line(panel, skin, "ENTER: place").setColor(Palette.MUTED);
        frame.content.addActor(panel);

        messageLabel = Hud.status(skin);
        messageLabel.setColor(Palette.ACCENT);
        frame.content.addActor(messageLabel);
    }
}
