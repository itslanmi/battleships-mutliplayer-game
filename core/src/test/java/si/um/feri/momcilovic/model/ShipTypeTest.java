package si.um.feri.momcilovic.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import si.um.feri.momcilovic.assets.RegionNames;

class ShipTypeTest {

    @Test
    void standardFleetIsSeventeenCells() {
        assertEquals(17, ShipType.totalCells());
        assertEquals(5, ShipType.values().length);
    }

    @Test
    void looksUpByRegion() {
        assertEquals(ShipType.CRUISER, ShipType.fromRegion(RegionNames.GRID_CRUISER));
        assertEquals(ShipType.PATROL, ShipType.fromRegion(RegionNames.GRID_PATROL));
    }

    @Test
    void unknownRegionIsNull() {
        assertNull(ShipType.fromRegion("grid_hit"));
        assertNull(ShipType.fromRegion(""));
    }
}
