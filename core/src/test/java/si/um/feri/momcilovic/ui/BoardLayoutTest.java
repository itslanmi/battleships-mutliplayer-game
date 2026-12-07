package si.um.feri.momcilovic.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import si.um.feri.momcilovic.model.Fleet;

class BoardLayoutTest {

    private static final float HALF = BoardLayout.CELL / 2f;

    @Test
    void cellCenterMapsBackToSameCell() {
        for (int r = 0; r < Fleet.BOARD_SIZE; r++) {
            for (int c = 0; c < Fleet.BOARD_SIZE; c++) {
                assertEquals(r, BoardLayout.rowAt(BoardLayout.cellY(r) + HALF));
                assertEquals(c, BoardLayout.colAt(BoardLayout.cellX(c) + HALF));
            }
        }
    }

    @Test
    void rowZeroIsTheTopRow() {
        assertTrue(BoardLayout.cellY(0) > BoardLayout.cellY(Fleet.BOARD_SIZE - 1));
        assertEquals(BoardLayout.CELLS_Y, BoardLayout.cellY(Fleet.BOARD_SIZE - 1));
    }

    @Test
    void edgesOfTheBoard() {
        assertEquals(0, BoardLayout.colAt(BoardLayout.CELLS_X));
        assertEquals(-1, BoardLayout.colAt(BoardLayout.CELLS_X - 0.01f));
        assertEquals(-1, BoardLayout.colAt(BoardLayout.CELLS_X + BoardLayout.BOARD_PIXELS));
        assertEquals(Fleet.BOARD_SIZE - 1, BoardLayout.rowAt(BoardLayout.CELLS_Y));
        assertEquals(-1, BoardLayout.rowAt(BoardLayout.CELLS_Y - 0.01f));
        assertEquals(-1, BoardLayout.rowAt(BoardLayout.CELLS_Y + BoardLayout.BOARD_PIXELS));
    }

    @Test
    void verticalShipHangsFromTopOfItsFirstCell() {
        assertEquals(BoardLayout.cellY(3), BoardLayout.shipY(3, true));
        assertEquals(BoardLayout.cellY(3) + BoardLayout.CELL, BoardLayout.shipY(3, false));
        assertEquals(0f, BoardLayout.shipRotation(true));
        assertEquals(-90f, BoardLayout.shipRotation(false));
    }

    @Test
    void areasDoNotOverlapAndFitOnScreen() {
        float boardRight = BoardLayout.CELLS_X + BoardLayout.BOARD_PIXELS;
        assertTrue(BoardLayout.PANEL_X > boardRight, "panel starts right of the board");
        assertTrue(BoardLayout.PANEL_X + BoardLayout.PANEL_WIDTH <= BoardLayout.WIDTH, "panel fits horizontally");
        assertTrue(BoardLayout.PANEL_WIDTH >= 300f, "panel is wide enough for one-line stats");
        float gridTop = BoardLayout.GRID_Y + BoardLayout.BOARD_PIXELS + BoardLayout.CELL;
        assertTrue(BoardLayout.BANNER_Y >= gridTop, "banner is above the grid labels");
        assertTrue(BoardLayout.BANNER_Y + BoardLayout.BANNER_HEIGHT <= BoardLayout.HEIGHT, "banner fits");
        assertTrue(BoardLayout.STATUS_Y + BoardLayout.STATUS_HEIGHT <= BoardLayout.GRID_Y, "status is below the grid");
        assertTrue(BoardLayout.STATUS_Y >= 0, "status fits");
        assertTrue(BoardLayout.GRID_X >= 0, "grid fits");
    }
}
