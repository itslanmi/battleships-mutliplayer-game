package si.um.feri.momcilovic.ui;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;

/**
 * Full-screen "pass the computer" card between hot-seat turns. It covers the board and blocks
 * clicks; the next turn (and its clock) starts only when the next player presses the button,
 * ENTER or SPACE.
 */
public class HandoverOverlay extends Table {

    private static final float MESSAGE_WIDTH = 560f;
    private static final float CARD_PAD = 36f;
    private static final float GAP = 24f;
    private static final float FADE_TIME = 0.2f;

    private final Runnable onReady;
    private boolean dismissed;

    public HandoverOverlay(Skin skin, String title, String message, Runnable onReady) {
        this.onReady = onReady;
        setFillParent(true);
        setTouchable(Touchable.enabled); // swallow clicks so the board underneath can't be shot
        setBackground(Palette.fill(skin, Palette.SCRIM));

        Label titleLabel = new Label(title, Palette.bannerStyle(skin));
        titleLabel.setAlignment(Align.center);
        Label messageLabel = new Label(message, skin);
        messageLabel.setWrap(true);
        messageLabel.setAlignment(Align.center);
        TextButton readyButton = new TextButton("I'm ready", skin, "round");
        readyButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                dismiss();
            }
        });
        Label hint = new Label("or press ENTER", skin);
        hint.setColor(Palette.MUTED);

        Table card = new Table();
        card.setBackground(Palette.fill(skin, Palette.PANEL));
        card.pad(CARD_PAD);
        card.add(titleLabel).padBottom(GAP).row();
        card.add(messageLabel).width(MESSAGE_WIDTH).padBottom(GAP).row();
        card.add(readyButton).row();
        card.add(hint).padTop(GAP / 2f);
        add(card);

        addListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int keycode) {
                if (keycode == Input.Keys.ENTER || keycode == Input.Keys.SPACE) {
                    dismiss();
                    return true;
                }
                return false;
            }
        });
    }

    /** Adds the overlay on top of everything and gives it the keyboard. */
    public void showOn(Stage stage) {
        getColor().a = 0;
        addAction(Actions.fadeIn(FADE_TIME));
        stage.addActor(this);
        stage.setKeyboardFocus(this);
    }

    private void dismiss() {
        if (dismissed) {
            return;
        }
        dismissed = true;
        setTouchable(Touchable.disabled);
        addAction(Actions.sequence(Actions.fadeOut(FADE_TIME), Actions.removeActor()));
        onReady.run();
    }
}
