package si.um.feri.momcilovic.ui;

import si.um.feri.momcilovic.config.GameConfig;
import si.um.feri.momcilovic.model.Fleet;

/**
 * Where everything sits on the 1280x960 game screens: the board on the left, the info panel on
 * the right, a banner on top and a status line underneath. All screens use these numbers so
 * nothing overlaps.
 */
public final class BoardLayout {

    public static final float CELL = GameConfig.CELL_SIZE;
    public static final float WIDTH = GameConfig.HUD_WIDTH;
    public static final float HEIGHT = GameConfig.HUD_HEIGHT;

    /** Bottom-left corner of the grid image (it includes one row/column of A-J / 1-10 labels). */
    public static final float GRID_X = 80f;
    public static final float GRID_Y = 128f;

    /** Bottom-left corner of cell (row 9, col 0). */
    public static final float CELLS_X = GRID_X + CELL;
    public static final float CELLS_Y = GRID_Y;
    public static final float BOARD_PIXELS = Fleet.BOARD_SIZE * CELL;

    private static final float GAP = 32f;
    public static final float PANEL_X = CELLS_X + BOARD_PIXELS + GAP;
    public static final float PANEL_WIDTH = WIDTH - PANEL_X - GRID_X;
    public static final float PANEL_Y = GRID_Y;
    public static final float PANEL_HEIGHT = BOARD_PIXELS + CELL;

    public static final float BANNER_Y = GRID_Y + PANEL_HEIGHT + 16f;
    public static final float BANNER_HEIGHT = HEIGHT - BANNER_Y - 16f;

    public static final float STATUS_Y = 24f;
    public static final float STATUS_HEIGHT = GRID_Y - STATUS_Y - 16f;

    private BoardLayout() {
    }

    /** Left edge of a column. */
    public static float cellX(int col) {
        return CELLS_X + col * CELL;
    }

    /** Bottom edge of a row (row 0 is the top row, A). */
    public static float cellY(int row) {
        return CELLS_Y + (Fleet.BOARD_SIZE - 1 - row) * CELL;
    }

    /** @return the column under an x coordinate, or -1 outside the board. */
    public static int colAt(float x) {
        if (x < CELLS_X || x >= CELLS_X + BOARD_PIXELS) {
            return -1;
        }
        return (int) ((x - CELLS_X) / CELL);
    }

    /** @return the row under a y coordinate, or -1 outside the board. */
    public static int rowAt(float y) {
        if (y < CELLS_Y || y >= CELLS_Y + BOARD_PIXELS) {
            return -1;
        }
        return Fleet.BOARD_SIZE - 1 - (int) ((y - CELLS_Y) / CELL);
    }

    /**
     * Position for a ship image whose first cell is (row, col). Ship images are drawn horizontally;
     * vertical ships are rotated -90 degrees around their bottom-left corner, so they hang down from
     * the top edge of their first cell.
     */
    public static float shipX(int col) {
        return cellX(col);
    }

    public static float shipY(int row, boolean horizontal) {
        return horizontal ? cellY(row) : cellY(row) + CELL;
    }

    public static float shipRotation(boolean horizontal) {
        return horizontal ? 0f : -90f;
    }
}
