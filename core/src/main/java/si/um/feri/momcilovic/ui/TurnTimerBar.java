package si.um.feri.momcilovic.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;

import si.um.feri.momcilovic.model.TurnClock;

/**
 * Move clock for the side panel: "TIME  12s" above a bar that drains from full to empty and goes
 * from green through gold to red. In the last seconds the bar and number pulse. While the clock
 * is paused (shot in the air, waiting for the next player) the bar is dimmed.
 */
public class TurnTimerBar extends Table {

    private static final float BAR_HEIGHT = 16f;
    private static final float BAR_GAP = 6f;
    private static final float PULSES_PER_SECOND = 2.5f;
    private static final float PAUSED_ALPHA = 0.45f;
    private static final float MIN_PULSE_ALPHA = 0.35f;

    private final Label secondsLabel;
    private final Label captionLabel;
    private final Image fill;
    private final float barWidth;
    private final Color barColor = new Color();
    private float time;

    public TurnTimerBar(Skin skin, String caption, float width) {
        barWidth = width;
        captionLabel = new Label(caption, skin);
        captionLabel.setColor(Palette.MUTED);
        secondsLabel = new Label("", skin);
        secondsLabel.setAlignment(Align.right);

        // a plain group, not a table: the fill width is set by hand every frame
        Group bar = new Group();
        bar.setSize(width, BAR_HEIGHT);
        Image track = new Image(Palette.fill(skin, Palette.TRACK));
        track.setSize(width, BAR_HEIGHT);
        fill = new Image(skin.newDrawable("white"));
        fill.setSize(width, BAR_HEIGHT);
        bar.addActor(track);
        bar.addActor(fill);

        add(captionLabel).left().expandX();
        add(secondsLabel).right();
        row();
        add(bar).colspan(2).size(width, BAR_HEIGHT).padTop(BAR_GAP);
    }

    public void setCaption(String caption) {
        captionLabel.setText(caption);
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        time += delta;
    }

    /** Shows the clock's current state; call once per frame. */
    public void update(TurnClock clock) {
        float fraction = MathUtils.clamp(clock.getFraction(), 0f, 1f);
        secondsLabel.setText(clock.getDisplaySeconds() + "s");
        colorFor(fraction, barColor);

        float alpha = 1f;
        if (clock.getPhase() != TurnClock.Phase.AIMING) {
            alpha = PAUSED_ALPHA;
        } else if (clock.isWarning()) {
            float wave = (MathUtils.sin(time * MathUtils.PI2 * PULSES_PER_SECOND) + 1f) / 2f;
            alpha = MathUtils.lerp(MIN_PULSE_ALPHA, 1f, wave);
        }
        fill.setColor(barColor.r, barColor.g, barColor.b, alpha);
        secondsLabel.setColor(clock.isWarning() ? Palette.DANGER : Palette.TEXT);
        secondsLabel.getColor().a = clock.isWarning() ? alpha : 1f;

        fill.setWidth(barWidth * fraction); // drains from the right
    }

    /** Green when full, gold at half time, red when almost empty. */
    static Color colorFor(float fraction, Color out) {
        float f = MathUtils.clamp(fraction, 0f, 1f);
        if (f >= 0.5f) {
            return out.set(Palette.ACCENT).lerp(Palette.GOOD, (f - 0.5f) * 2f);
        }
        return out.set(Palette.DANGER).lerp(Palette.ACCENT, f * 2f);
    }
}
