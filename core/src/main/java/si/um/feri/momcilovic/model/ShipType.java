package si.um.feri.momcilovic.model;

import si.um.feri.momcilovic.assets.RegionNames;

/** The standard fleet every player places: 5 ships, 17 cells. */
public enum ShipType {
    BATTLESHIP(RegionNames.GRID_BATTLESHIP, "Battleship", 5),
    CRUISER(RegionNames.GRID_CRUISER, "Cruiser", 4),
    DESTROYER(RegionNames.GRID_DESTROYER, "Destroyer", 3),
    SUBMARINE(RegionNames.GRID_SUBMARINE, "Submarine", 3),
    PATROL(RegionNames.GRID_PATROL, "Patrol Boat", 2);

    /** Atlas region of the top-down ship sprite drawn on the board. */
    public final String region;
    public final String displayName;
    public final int size;

    ShipType(String region, String displayName, int size) {
        this.region = region;
        this.displayName = displayName;
        this.size = size;
    }

    public static int totalCells() {
        int total = 0;
        for (ShipType type : values()) {
            total += type.size;
        }
        return total;
    }

    /** @return the type with this atlas region, or null if none. */
    public static ShipType fromRegion(String region) {
        for (ShipType type : values()) {
            if (type.region.equals(region)) {
                return type;
            }
        }
        return null;
    }
}
