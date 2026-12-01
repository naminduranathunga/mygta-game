package com.gta2d.world;

/**
 * Tile types for the top-down city grid.
 */
public enum TileType {
    ROAD_H(true, true, false),
    ROAD_V(true, true, false),
    INTERSECTION(true, true, false),
    SIDEWALK(true, true, false),
    PARKING(true, true, false),
    GRASS(true, true, false),
    GARDEN(true, true, false),
    BUSH(true, false, false),
    WATER(false, false, true),
    BUILDING_WALL(false, false, true),
    BUILDING_FLOOR(true, false, false),
    DOOR(true, false, false);

    private final boolean walkable;
    private final boolean drivable;
    private final boolean solid;

    TileType(boolean walkable, boolean drivable, boolean solid) {
        this.walkable = walkable;
        this.drivable = drivable;
        this.solid = solid;
    }

    public boolean isWalkable() { return walkable; }
    public boolean isDrivable() { return drivable; }
    public boolean isSolid() { return solid; }

    public boolean isRoad() {
        return this == ROAD_H || this == ROAD_V || this == INTERSECTION;
    }
}
