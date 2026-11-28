package si.um.feri.momcilovic.ui;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;

import si.um.feri.momcilovic.model.Fleet;

/**
 * The 10x10 cells over the grid image. Each opened cell gets a colored backdrop (red for a hit, dark
 * water for a miss) under the marker, so markers stay visible on the bright water. When the board
 * has a {@link Listener}, the cell under the mouse is highlighted while it can be shot.
 */
public class TargetBoard extends Group {

    public interface Listener {
        /** @return true if this cell may be shot right now (your turn, not opened yet). */
        boolean canShoot(int row, int col);

        void shoot(int row, int col);
    }

    private final Drawable hitMarker;
    private final Drawable missMarker;
    private final Drawable hitBackdrop;
    private final Drawable missBackdrop;
    private final Image[][] backdrops = new Image[Fleet.BOARD_SIZE][Fleet.BOARD_SIZE];
    private final Image[][] markers = new Image[Fleet.BOARD_SIZE][Fleet.BOARD_SIZE];
    private final Image aim;

    /** @param listener null for a display-only board (e.g. your own fleet in a LAN game) */
    public TargetBoard(Skin skin, Drawable hitMarker, Drawable missMarker, final Listener listener) {
        this.hitMarker = hitMarker;
        this.missMarker = missMarker;
        hitBackdrop = Palette.fill(skin, Palette.HIT_CELL);
        missBackdrop = Palette.fill(skin, Palette.MISS_CELL);

        aim = new Image(Palette.fill(skin, Palette.AIM));
        aim.setSize(BoardLayout.CELL, BoardLayout.CELL);
        aim.setTouchable(Touchable.disabled);
        aim.setVisible(false);

        for (int r = 0; r < Fleet.BOARD_SIZE; r++) {
            for (int c = 0; c < Fleet.BOARD_SIZE; c++) {
                Image backdrop = new Image(missBackdrop);
                backdrop.setBounds(BoardLayout.cellX(c), BoardLayout.cellY(r), BoardLayout.CELL, BoardLayout.CELL);
                backdrop.setTouchable(Touchable.disabled);
                backdrop.setVisible(false);
                backdrops[r][c] = backdrop;
                addActor(backdrop);
            }
        }
        addActor(aim);
        for (int r = 0; r < Fleet.BOARD_SIZE; r++) {
            for (int c = 0; c < Fleet.BOARD_SIZE; c++) {
                Image marker = new Image(missMarker);
                marker.setBounds(BoardLayout.cellX(c), BoardLayout.cellY(r), BoardLayout.CELL, BoardLayout.CELL);
                marker.getColor().a = 0; // invisible markers still receive clicks
                markers[r][c] = marker;
                if (listener == null) {
                    marker.setTouchable(Touchable.disabled);
                } else {
                    addCellListener(marker, r, c, listener);
                }
                addActor(marker);
            }
        }
    }

    private void addCellListener(final Image marker, final int row, final int col, final Listener listener) {
        marker.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (listener.canShoot(row, col)) {
                    hideAim();
                    listener.shoot(row, col);
                }
            }

            @Override
            public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                if (pointer == -1 && listener.canShoot(row, col)) { // -1: mouse hover, not a touch
                    aim.setPosition(marker.getX(), marker.getY());
                    aim.setVisible(true);
                }
            }

            @Override
            public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) {
                if (pointer == -1) {
                    hideAim();
                }
            }
        });
    }

    /** Shows the result of a shot on a cell. */
    public void reveal(int row, int col, boolean hit) {
        Image backdrop = backdrops[row][col];
        backdrop.setDrawable(hit ? hitBackdrop : missBackdrop);
        backdrop.setVisible(true);
        Image marker = markers[row][col];
        marker.setDrawable(hit ? hitMarker : missMarker);
        marker.getColor().a = 1;
    }

    public void hideAim() {
        aim.setVisible(false);
    }
}
