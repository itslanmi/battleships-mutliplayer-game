package si.um.feri.momcilovic.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FleetTest {

    private Fleet fleet;

    @BeforeEach
    void setUp() {
        fleet = new Fleet();
    }

    @Test
    void placesHorizontalShipOnEveryCell() {
        Fleet.Ship ship = fleet.place("cruiser", 2, 3, true, 4);

        for (int k = 0; k < 4; k++) {
            assertSame(ship, fleet.shipAt(2, 3 + k));
        }
        assertNull(fleet.shipAt(2, 7));
        assertNull(fleet.shipAt(3, 3));
    }

    @Test
    void placesVerticalShipOnEveryCell() {
        Fleet.Ship ship = fleet.place("destroyer", 4, 0, false, 3);

        assertSame(ship, fleet.shipAt(4, 0));
        assertSame(ship, fleet.shipAt(6, 0));
        assertNull(fleet.shipAt(7, 0));
    }

    @Test
    void shipsMayTouchTheBoardEdges() {
        assertTrue(fleet.canPlace(0, 5, true, 5));   // ends in the last column
        assertTrue(fleet.canPlace(5, 9, false, 5));  // ends in the last row
        assertTrue(fleet.canPlace(9, 9, true, 1));
    }

    @Test
    void rejectsShipsThatLeaveTheBoard() {
        assertFalse(fleet.canPlace(0, 6, true, 5));
        assertFalse(fleet.canPlace(6, 0, false, 5));
        assertFalse(fleet.canPlace(-1, 0, true, 2));
        assertFalse(fleet.canPlace(0, -1, true, 2));
        assertFalse(fleet.canPlace(10, 0, true, 1));
        assertFalse(fleet.canPlace(Integer.MAX_VALUE, Integer.MAX_VALUE, true, 2));
    }

    @Test
    void rejectsNonPositiveSizes() {
        assertFalse(fleet.canPlace(0, 0, true, 0));
        assertFalse(fleet.canPlace(0, 0, true, -3));
    }

    @Test
    void rejectsOverlappingShips() {
        fleet.place("battleship", 0, 0, true, 5);

        assertFalse(fleet.canPlace(0, 4, true, 2));
        assertFalse(fleet.canPlace(0, 2, false, 3)); // crosses it vertically
        assertTrue(fleet.canPlace(1, 0, true, 5));
    }

    @Test
    void placeThrowsInsteadOfCorruptingTheBoard() {
        fleet.place("battleship", 0, 0, true, 5);

        assertThrows(IllegalArgumentException.class, () -> fleet.place("patrol", 0, 1, false, 2));
        assertEquals(1, fleet.getShips().size());
        assertNull(fleet.shipAt(1, 1));
    }

    @Test
    void shotsReportMissHitAndSunk() {
        fleet.place("patrol", 5, 5, true, 2);

        assertEquals(Fleet.ShotResult.MISS, fleet.receiveShot(0, 0));
        assertEquals(Fleet.ShotResult.HIT, fleet.receiveShot(5, 5));
        assertEquals(Fleet.ShotResult.SUNK, fleet.receiveShot(5, 6));
        assertTrue(fleet.shipAt(5, 5).isSunk());
    }

    @Test
    void repeatedShotsDoNotCountTwice() {
        fleet.place("patrol", 5, 5, true, 2);
        fleet.receiveShot(5, 5);

        assertEquals(Fleet.ShotResult.ALREADY_SHOT, fleet.receiveShot(5, 5));
        assertFalse(fleet.shipAt(5, 5).isSunk());
        assertEquals(Fleet.ShotResult.ALREADY_SHOT, fleet.receiveShot(5, 5));
        assertEquals(1, fleet.getRemainingShips());
    }

    @Test
    void repeatedMissIsAlsoRejected() {
        assertEquals(Fleet.ShotResult.MISS, fleet.receiveShot(3, 3));
        assertEquals(Fleet.ShotResult.ALREADY_SHOT, fleet.receiveShot(3, 3));
    }

    @Test
    void shotsOutsideTheBoardAreRejected() {
        assertEquals(Fleet.ShotResult.OUT_OF_BOUNDS, fleet.receiveShot(-1, 0));
        assertEquals(Fleet.ShotResult.OUT_OF_BOUNDS, fleet.receiveShot(0, 10));
        assertEquals(Fleet.ShotResult.OUT_OF_BOUNDS, fleet.receiveShot(Integer.MIN_VALUE, 0));
        assertFalse(fleet.isShot(-1, 0));
    }

    @Test
    void resultFlags() {
        assertTrue(Fleet.ShotResult.HIT.isHit());
        assertTrue(Fleet.ShotResult.SUNK.isHit());
        assertFalse(Fleet.ShotResult.MISS.isHit());
        assertTrue(Fleet.ShotResult.MISS.isValid());
        assertFalse(Fleet.ShotResult.ALREADY_SHOT.isValid());
        assertFalse(Fleet.ShotResult.OUT_OF_BOUNDS.isValid());
    }

    @Test
    void fleetIsDefeatedOnlyWhenEveryShipSank() {
        fleet.place("patrol", 0, 0, true, 2);
        fleet.place("destroyer", 2, 0, true, 3);
        fleet.receiveShot(0, 0);
        fleet.receiveShot(0, 1);

        assertEquals(1, fleet.getRemainingShips());
        assertFalse(fleet.isDefeated());

        fleet.receiveShot(2, 0);
        fleet.receiveShot(2, 1);
        fleet.receiveShot(2, 2);

        assertEquals(0, fleet.getRemainingShips());
        assertTrue(fleet.isDefeated());
    }

    @Test
    void emptyFleetIsNotDefeated() {
        assertFalse(fleet.isDefeated());
    }

    @Test
    void standardFleetNeedsSeventeenHits() {
        int[] sizes = {5, 4, 3, 3, 2};
        for (int i = 0; i < sizes.length; i++) {
            fleet.place("ship" + i, i * 2, 0, true, sizes[i]);
        }
        int hits = 0;
        for (int r = 0; r < Fleet.BOARD_SIZE; r++) {
            for (int c = 0; c < Fleet.BOARD_SIZE; c++) {
                if (fleet.receiveShot(r, c).isHit()) {
                    hits++;
                }
            }
        }
        assertEquals(17, hits);
        assertTrue(fleet.isDefeated());
    }

    @Test
    void shipListCannotBeModifiedFromOutside() {
        fleet.place("patrol", 0, 0, true, 2);
        assertThrows(UnsupportedOperationException.class, () -> fleet.getShips().clear());
    }
}
