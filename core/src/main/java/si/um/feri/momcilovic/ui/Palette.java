package si.um.feri.momcilovic.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.BaseDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;

/**
 * Colors and backgrounds that keep text readable on the bright water background.
 * Text goes on dark translucent "night navy" panels. Hits are red, misses are dark water, and the
 * active item is gold.
 */
public final class Palette {

    public static final Color PANEL = new Color(0.03f, 0.08f, 0.17f, 0.78f);
    public static final Color TEXT = new Color(Color.WHITE);
    public static final Color MUTED = new Color(0.68f, 0.79f, 0.92f, 1f);
    public static final Color ACCENT = new Color(1f, 0.82f, 0.25f, 1f);
    public static final Color DANGER = new Color(1f, 0.36f, 0.32f, 1f);
    public static final Color GOOD = new Color(0.47f, 0.92f, 0.52f, 1f);

    /** Cell backdrops behind the hit / miss markers. */
    public static final Color HIT_CELL = new Color(0.62f, 0.06f, 0.04f, 0.78f);
    public static final Color MISS_CELL = new Color(0.02f, 0.11f, 0.27f, 0.72f);
    /** Highlight on the cell under the mouse. */
    public static final Color AIM = new Color(1f, 0.82f, 0.25f, 0.4f);
    /** Empty part of the timer bar. */
    public static final Color TRACK = new Color(0f, 0f, 0f, 0.45f);
    /** Full-screen dimmer behind the "pass the computer" card. */
    public static final Color SCRIM = new Color(0.01f, 0.04f, 0.1f, 0.9f);
    /** Tint for a ship that can't be placed where it is. */
    public static final Color INVALID_SHIP = new Color(1f, 0.3f, 0.3f, 1f);

    private static final String WHITE_REGION = "white";
    private static final float PANEL_PAD_X = 18f;
    private static final float PANEL_PAD_Y = 8f;
    private static final float CARD_PAD = 28f;

    private Palette() {
    }

    /** Solid tinted rectangle from the skin's white pixel. */
    public static Drawable fill(Skin skin, Color color) {
        return skin.newDrawable(WHITE_REGION, color);
    }

    /** Dark panel background with some inner padding, for labels and tables. */
    public static Drawable panel(Skin skin) {
        Drawable drawable = fill(skin, PANEL);
        if (drawable instanceof BaseDrawable) {
            BaseDrawable base = (BaseDrawable) drawable;
            base.setLeftWidth(PANEL_PAD_X);
            base.setRightWidth(PANEL_PAD_X);
            base.setTopHeight(PANEL_PAD_Y);
            base.setBottomHeight(PANEL_PAD_Y);
        }
        return drawable;
    }

    /** Big gold title on a dark plate. */
    public static Label.LabelStyle bannerStyle(Skin skin) {
        Label.LabelStyle style = new Label.LabelStyle(skin.get("title", Label.LabelStyle.class));
        style.fontColor = new Color(ACCENT);
        style.background = panel(skin);
        return style;
    }

    /** Normal text on a dark plate (status lines). */
    public static Label.LabelStyle plateStyle(Skin skin) {
        Label.LabelStyle style = new Label.LabelStyle(skin.get(Label.LabelStyle.class));
        style.background = panel(skin);
        return style;
    }

    /**
     * Puts a menu-style table on a dark card centered on the water background.
     * @return the full-screen root to add to the stage
     */
    public static Table onCard(Skin skin, Table content, TextureRegion water) {
        content.setBackground(fill(skin, PANEL));
        content.pad(CARD_PAD);
        Table root = new Table();
        root.setBackground(new TextureRegionDrawable(water));
        root.setFillParent(true);
        root.add(content);
        return root;
    }
}
