package si.um.feri.momcilovic.ui;

import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;

/** The three fixed text areas of the board screens: the banner, the side panel and the status line. */
public final class Hud {

    private static final float PANEL_PAD = 16f;
    private static final float ROW_SPACING = 10f;
    private static final float STAT_GAP = 16f;

    private Hud() {
    }

    /** Title centered above the board. Long names end in "..." instead of running off the edge. */
    public static Label banner(Skin skin, Table into) {
        Label label = new Label("", skin, "title");
        label.setAlignment(Align.center);
        label.setEllipsis(true);
        into.setBounds(BoardLayout.CELLS_X, BoardLayout.BANNER_Y, BoardLayout.BOARD_PIXELS, BoardLayout.BANNER_HEIGHT);
        into.add(label).maxWidth(BoardLayout.BOARD_PIXELS);
        return label;
    }

    /** Wrapping, centered message line under the board. */
    public static Label status(Skin skin) {
        Label label = new Label("", skin);
        label.setWrap(true);
        label.setAlignment(Align.center);
        label.setBounds(BoardLayout.CELLS_X, BoardLayout.STATUS_Y, BoardLayout.BOARD_PIXELS, BoardLayout.STATUS_HEIGHT);
        return label;
    }

    /** Empty side panel to the right of the board; fill it with {@link #stat} and {@link #line}. */
    public static Table panel() {
        Table panel = new Table();
        panel.setBounds(BoardLayout.PANEL_X, BoardLayout.PANEL_Y, BoardLayout.PANEL_WIDTH, BoardLayout.PANEL_HEIGHT);
        panel.top().left().pad(PANEL_PAD);
        panel.defaults().padBottom(ROW_SPACING);
        return panel;
    }

    /** "TITLE ....... value" on one line. @return the value label, to update later. */
    public static Label stat(Table panel, Skin skin, String title) {
        Label titleLabel = new Label(title, skin);
        Label value = new Label("", skin);
        value.setAlignment(Align.right);
        panel.add(titleLabel).left().expandX().padRight(STAT_GAP);
        panel.add(value).right();
        panel.row();
        return value;
    }

    /** A full-width wrapping line of text. */
    public static Label line(Table panel, Skin skin, String text) {
        Label label = new Label(text, skin);
        label.setWrap(true);
        panel.add(label).colspan(2).fillX().left();
        panel.row();
        return label;
    }

    /** Vertical gap between panel sections. */
    public static void gap(Table panel, float height) {
        panel.add().colspan(2).height(height);
        panel.row();
    }
}
