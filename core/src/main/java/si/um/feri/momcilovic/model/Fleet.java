package si.um.feri.momcilovic.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * One player's fleet on a 10x10 board: where the ships are and which cells were already shot.
 * Pure game logic (no libGDX), shared by the hot-seat and the LAN game.
 */
public class Fleet {

    public static final int BOARD_SIZE = 10;

    private static final int EMPTY = -1;

    public enum ShotResult {
        MISS, HIT, SUNK, ALREADY_SHOT, OUT_OF_BOUNDS;

        /** True when the shot landed on a ship (HIT or SUNK). */
        public boolean isHit() {
            return this == HIT || this == SUNK;
        }

        /** True when the shot counted (it was a new cell on the board). */
        public boolean isValid() {
            return this == MISS || this == HIT || this == SUNK;
        }
    }

    public static final class Ship {
        public final String region;
        public final int row;
        public final int col;
        public final boolean horizontal;
        public final int size;
        private int hitsTaken;

        Ship(String region, int row, int col, boolean horizontal, int size) {
            this.region = region;
            this.row = row;
            this.col = col;
            this.horizontal = horizontal;
            this.size = size;
        }

        public int cellRow(int k) {
            return horizontal ? row : row + k;
        }

        public int cellCol(int k) {
            return horizontal ? col + k : col;
        }

        public boolean isSunk() {
            return hitsTaken >= size;
        }
    }

    private final int[][] shipIndex = new int[BOARD_SIZE][BOARD_SIZE];
    private final boolean[][] shot = new boolean[BOARD_SIZE][BOARD_SIZE];
    private final List<Ship> ships = new ArrayList<>();

    public Fleet() {
        for (int[] row : shipIndex) {
            Arrays.fill(row, EMPTY);
        }
    }

    public static boolean inBounds(int row, int col) {
        return row >= 0 && row < BOARD_SIZE && col >= 0 && col < BOARD_SIZE;
    }

    /** @return true if a ship of this size fits on the board without touching cells of another ship. */
    public boolean canPlace(int row, int col, boolean horizontal, int size) {
        if (size <= 0) {
            return false;
        }
        int lastRow = horizontal ? row : row + size - 1;
        int lastCol = horizontal ? col + size - 1 : col;
        if (!inBounds(row, col) || !inBounds(lastRow, lastCol)) {
            return false;
        }
        for (int k = 0; k < size; k++) {
            int r = horizontal ? row : row + k;
            int c = horizontal ? col + k : col;
            if (shipIndex[r][c] != EMPTY) {
                return false;
            }
        }
        return true;
    }

    /**
     * Places a ship.
     * @throws IllegalArgumentException if the ship does not fit (see {@link #canPlace}).
     */
    public Ship place(String region, int row, int col, boolean horizontal, int size) {
        if (!canPlace(row, col, horizontal, size)) {
            throw new IllegalArgumentException("Ship does not fit at " + row + "," + col);
        }
        Ship ship = new Ship(region, row, col, horizontal, size);
        int index = ships.size();
        ships.add(ship);
        for (int k = 0; k < size; k++) {
            shipIndex[ship.cellRow(k)][ship.cellCol(k)] = index;
        }
        return ship;
    }

    /** Applies a shot from the opponent. Repeated and out-of-board shots change nothing. */
    public ShotResult receiveShot(int row, int col) {
        if (!inBounds(row, col)) {
            return ShotResult.OUT_OF_BOUNDS;
        }
        if (shot[row][col]) {
            return ShotResult.ALREADY_SHOT;
        }
        shot[row][col] = true;
        int index = shipIndex[row][col];
        if (index == EMPTY) {
            return ShotResult.MISS;
        }
        Ship ship = ships.get(index);
        ship.hitsTaken++;
        return ship.isSunk() ? ShotResult.SUNK : ShotResult.HIT;
    }

    /** @return the ship covering the cell, or null for open water / outside the board. */
    public Ship shipAt(int row, int col) {
        if (!inBounds(row, col) || shipIndex[row][col] == EMPTY) {
            return null;
        }
        return ships.get(shipIndex[row][col]);
    }

    public boolean isShot(int row, int col) {
        return inBounds(row, col) && shot[row][col];
    }

    public List<Ship> getShips() {
        return Collections.unmodifiableList(ships);
    }

    public int getRemainingShips() {
        int remaining = 0;
        for (Ship ship : ships) {
            if (!ship.isSunk()) {
                remaining++;
            }
        }
        return remaining;
    }

    /** True once every placed ship was sunk. An empty fleet is not considered defeated. */
    public boolean isDefeated() {
        return !ships.isEmpty() && getRemainingShips() == 0;
    }
}
