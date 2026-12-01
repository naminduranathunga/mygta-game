package com.gta2d.world;

import com.gta2d.core.Camera;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 80x80 tile city with roads, sidewalks, park, enterable buildings, and collision/LOS queries.
 */
public class CityMap {
    public static final int TILE_SIZE = 64;
    public static final int MAP_TILES = 80;
    public static final int WORLD_WIDTH = MAP_TILES * TILE_SIZE;
    public static final int WORLD_HEIGHT = MAP_TILES * TILE_SIZE;

    private static final int[] ROAD_LINES = {6, 18, 30, 42, 54, 66};

    private final TileType[][] tiles = new TileType[MAP_TILES][MAP_TILES];
    private final List<Building> buildings = new ArrayList<>();
    private final List<Building> npcHomes = new ArrayList<>();
    private final List<Building> restaurants = new ArrayList<>();
    private final List<Building> shops = new ArrayList<>();
    private final List<TreeProp> trees = new ArrayList<>();
    private final List<HideSpot> hideSpots = new ArrayList<>();
    private final List<BusStop> busStops = new ArrayList<>();
    private final List<double[]> streetLights = new ArrayList<>();
    private final List<int[]> roadSpawnTiles = new ArrayList<>();
    private final List<int[]> sidewalkSpawnTiles = new ArrayList<>();
    private final List<int[]> parkingSpawnTiles = new ArrayList<>();

    private double playerSpawnX;
    private double playerSpawnY;
    private double hospitalSpawnX;
    private double hospitalSpawnY;

    public CityMap() {
        generateCity();
    }

    private void generateCity() {
        // Base grass
        for (int y = 0; y < MAP_TILES; y++) {
            for (int x = 0; x < MAP_TILES; x++) {
                tiles[y][x] = TileType.GRASS;
            }
        }

        // Border water on outer 2 tiles
        for (int y = 0; y < MAP_TILES; y++) {
            for (int x = 0; x < MAP_TILES; x++) {
                if (x < 2 || y < 2 || x >= MAP_TILES - 2 || y >= MAP_TILES - 2) {
                    tiles[y][x] = TileType.WATER;
                }
            }
        }

        // Lay out sidewalks around city blocks (between 2..77)
        for (int y = 5; y <= 75; y++) {
            for (int x = 5; x <= 75; x++) {
                tiles[y][x] = TileType.SIDEWALK;
            }
        }

        // Lay out horizontal & vertical 2-lane roads
        for (int r : ROAD_LINES) {
            for (int x = 4; x <= 75; x++) {
                tiles[r][x] = TileType.ROAD_H;
                tiles[r + 1][x] = TileType.ROAD_H;
            }
            for (int y = 4; y <= 75; y++) {
                tiles[y][r] = TileType.ROAD_V;
                tiles[y][r + 1] = TileType.ROAD_V;
            }
        }

        // Mark intersections
        for (int ry : ROAD_LINES) {
            for (int rx : ROAD_LINES) {
                tiles[ry][rx] = TileType.INTERSECTION;
                tiles[ry][rx + 1] = TileType.INTERSECTION;
                tiles[ry + 1][rx] = TileType.INTERSECTION;
                tiles[ry + 1][rx + 1] = TileType.INTERSECTION;
            }
        }

        // Populate blocks (each interior block is 10x10 starting at 8, 20, 32, 44, 56)
        int[] blockStarts = {8, 20, 32, 44, 56};
        Random rng = new Random(1997);

        for (int by = 0; by < blockStarts.length; by++) {
            for (int bx = 0; bx < blockStarts.length; bx++) {
                int sx = blockStarts[bx] + 1; // 1-tile sidewalk border
                int sy = blockStarts[by] + 1;
                int size = 8;

                if (bx == 2 && by == 2) {
                    // Central Park
                    buildPark(sx, sy, size);
                } else if (bx == 2 && by == 1) {
                    // First National Bank
                    addEnterableBuilding("BANK", Building.Kind.BANK, sx, sy, 7, 6, sx + 3, sy + 5,
                            new Color(195, 175, 120), new Color(130, 120, 95), new Color(215, 210, 195), 0.09);
                    Building bank = buildings.get(buildings.size() - 1);
                    bank.addLootSpot(new LootSpot("Teller 1", (sx + 1.5) * TILE_SIZE, (sy + 2.0) * TILE_SIZE, 350, 700, 1.5, 45, 25, new Color(40, 180, 90)));
                    bank.addLootSpot(new LootSpot("Teller 2", (sx + 5.5) * TILE_SIZE, (sy + 2.0) * TILE_SIZE, 350, 700, 1.5, 45, 25, new Color(40, 180, 90)));
                    bank.addLootSpot(new LootSpot("Bank Vault", (sx + 3.5) * TILE_SIZE, (sy + 1.3) * TILE_SIZE, 2500, 4500, 3.5, 90, 60, new Color(230, 190, 40)));
                    markParking(sx, sy + 6, 7, 2);
                } else if (bx == 1 && by == 0) {
                    // Diamond Palace Jewelry
                    addEnterableBuilding("JEWELRY", Building.Kind.JEWELRY, sx + 1, sy + 1, 6, 5, sx + 3, sy + 5,
                            new Color(140, 180, 210), new Color(90, 115, 140), new Color(220, 230, 240), 0.08);
                    Building jew = buildings.get(buildings.size() - 1);
                    jew.addLootSpot(new LootSpot("Diamond Case", (sx + 2.2) * TILE_SIZE, (sy + 2.5) * TILE_SIZE, 700, 1300, 2.0, 50, 30, new Color(100, 220, 255)));
                    jew.addLootSpot(new LootSpot("Gold Safe", (sx + 5.2) * TILE_SIZE, (sy + 2.2) * TILE_SIZE, 1200, 2200, 2.8, 70, 40, new Color(240, 200, 50)));
                    markParking(sx, sy + 6, 8, 2);
                } else if (bx == 1 && by == 2) {
                    // 24/7 Mini Mart
                    addEnterableBuilding("24/7 MART", Building.Kind.STORE, sx + 1, sy + 1, 6, 5, sx + 3, sy + 5,
                            new Color(210, 90, 70), new Color(150, 70, 55), new Color(235, 225, 205), 0.06);
                    Building mart = buildings.get(buildings.size() - 1);
                    shops.add(mart);
                    mart.addLootSpot(new LootSpot("Cash Register", (sx + 2.3) * TILE_SIZE, (sy + 2.2) * TILE_SIZE, 250, 550, 1.3, 35, 18, new Color(60, 200, 100)));
                    mart.addLootSpot(new LootSpot("Back Safe", (sx + 5.3) * TILE_SIZE, (sy + 2.2) * TILE_SIZE, 550, 1000, 2.2, 55, 25, new Color(220, 180, 40)));
                    markParking(sx, sy + 6, 8, 2);
                } else if (bx == 3 && by == 3) {
                    // Lucky Pawn Shop
                    addEnterableBuilding("PAWN SHOP", Building.Kind.STORE, sx + 1, sy + 1, 6, 5, sx + 3, sy + 5,
                            new Color(170, 120, 185), new Color(115, 80, 125), new Color(225, 215, 220), 0.06);
                    Building pawn = buildings.get(buildings.size() - 1);
                    shops.add(pawn);
                    pawn.addLootSpot(new LootSpot("Counter Register", (sx + 2.5) * TILE_SIZE, (sy + 2.2) * TILE_SIZE, 300, 650, 1.4, 40, 20, new Color(60, 200, 100)));
                    pawn.addLootSpot(new LootSpot("Weapon Case", (sx + 5.2) * TILE_SIZE, (sy + 2.2) * TILE_SIZE, 650, 1100, 2.0, 55, 28, new Color(240, 160, 40)));
                    markParking(sx, sy + 6, 8, 2);
                } else if (bx == 0 && by == 4) {
                    // Quick Stop
                    addEnterableBuilding("QUICK STOP", Building.Kind.STORE, sx + 1, sy + 1, 6, 5, sx + 3, sy + 5,
                            new Color(80, 175, 130), new Color(55, 120, 90), new Color(225, 235, 225), 0.06);
                    Building qs = buildings.get(buildings.size() - 1);
                    shops.add(qs);
                    qs.addLootSpot(new LootSpot("Register", (sx + 3.5) * TILE_SIZE, (sy + 2.3) * TILE_SIZE, 280, 600, 1.3, 35, 18, new Color(60, 200, 100)));
                    markParking(sx, sy + 6, 8, 2);
                } else if ((bx == 2 && by == 0) || (bx == 1 && by == 4) || (bx == 4 && by == 3)) {
                    // Enterable Restaurants (Delivery Boy job hubs!)
                    String rName = switch (bx * 10 + by) {
                        case 20 -> "PIZZA PALACE";
                        case 14 -> "BURGER BITES";
                        default -> "NOODLE HOUSE";
                    };
                    addEnterableBuilding(rName, Building.Kind.RESTAURANT, sx + 1, sy + 1, 6, 5, sx + 3, sy + 5,
                            new Color(225, 125, 55), new Color(165, 85, 35), new Color(240, 220, 195), 0.06);
                    Building rest = buildings.get(buildings.size() - 1);
                    restaurants.add(rest);
                    rest.addLootSpot(new LootSpot("Tip Jar", (sx + 5.2) * TILE_SIZE, (sy + 2.2) * TILE_SIZE, 150, 350, 1.2, 40, 12, new Color(60, 200, 100)));
                    markParking(sx, sy + 6, 8, 2);
                } else if (bx == 3 && by == 1) {
                    // Police Precinct
                    addEnterableBuilding("POLICE PD", Building.Kind.POLICE_STATION, sx + 1, sy, 6, 5, sx + 3, sy + 4,
                            new Color(55, 90, 155), new Color(40, 65, 115), new Color(200, 210, 225), 0.08);
                    markParking(sx, sy + 5, 8, 3);
                } else if (bx == 0 && by == 2) {
                    // City Hospital
                    addEnterableBuilding("HOSPITAL", Building.Kind.HOSPITAL, sx + 1, sy, 6, 5, sx + 3, sy + 4,
                            new Color(235, 235, 240), new Color(180, 185, 195), new Color(240, 248, 255), 0.08);
                    markParking(sx, sy + 5, 8, 3);
                    hospitalSpawnX = (sx + 3.5) * TILE_SIZE;
                    hospitalSpawnY = (sy + 5.5) * TILE_SIZE;
                } else if (bx == 0 && by == 0) {
                    // Safe House
                    addEnterableBuilding("SAFEHOUSE", Building.Kind.SAFEHOUSE, sx + 1, sy + 1, 5, 5, sx + 3, sy + 5,
                            new Color(165, 115, 75), new Color(115, 80, 50), new Color(210, 195, 170), 0.06);
                    markParking(sx, sy + 6, 8, 2);
                } else if ((bx == 0 && by == 1) || (bx == 1 && by == 3) || (bx == 4 && by == 0) || (bx == 4 && by == 2) || (bx == 2 && by == 4)) {
                    // NPC-owned residential houses with gardens & trees
                    String houseName = switch (bx * 10 + by) {
                        case 1 -> "MAYA'S HOUSE";
                        case 13 -> "LEO'S HOUSE";
                        case 40 -> "SAM'S COTTAGE";
                        case 42 -> "ELENA'S VILLA";
                        default -> "MARCO'S HOME";
                    };
                    buildGarden(sx, sy, size, size);
                    Color roof = new Color(150 + rng.nextInt(55), 85 + rng.nextInt(45), 65 + rng.nextInt(35));
                    addEnterableBuilding(houseName, Building.Kind.HOUSE, sx + 1, sy + 1, 5, 4, sx + 3, sy + 4,
                            roof, roof.darker(), new Color(225, 205, 175), 0.06);
                    npcHomes.add(buildings.get(buildings.size() - 1));
                    // Trees in garden
                    trees.add(new TreeProp((sx + 0.6) * TILE_SIZE, (sy + 6.5) * TILE_SIZE, 22, new Color(42, 115, 48)));
                    trees.add(new TreeProp((sx + 6.8) * TILE_SIZE, (sy + 6.2) * TILE_SIZE, 20, new Color(48, 125, 55)));
                    if (bx == 1 && by == 3) {
                        hideSpots.add(new HideSpot(HideSpot.Type.BUSH, (sx + 6.8) * TILE_SIZE, (sy + 2.0) * TILE_SIZE));
                    }
                } else {
                    // Decorative city block: skyscraper/apartments + parking + alley dumpster hide spot
                    int w1 = 4 + rng.nextInt(3);
                    int h1 = 4 + rng.nextInt(3);
                    Color roof = new Color(90 + rng.nextInt(90), 90 + rng.nextInt(90), 100 + rng.nextInt(90));
                    addDecorBuilding(sx, sy, w1, h1, roof, roof.darker(), 0.07 + rng.nextDouble() * 0.06);
                    markParking(sx + w1, sy, size - w1, size);
                    if (rng.nextBoolean()) {
                        hideSpots.add(new HideSpot(HideSpot.Type.DUMPSTER, (sx + w1 + 1.0) * TILE_SIZE, (sy + 1.0) * TILE_SIZE));
                    } else {
                        hideSpots.add(new HideSpot(HideSpot.Type.GARAGE, (sx + w1 + 1.2) * TILE_SIZE, (sy + 5.5) * TILE_SIZE));
                    }
                }
            }
        }

        // Extra park hiding spots & trees
        hideSpots.add(new HideSpot(HideSpot.Type.BUSH, 33.5 * TILE_SIZE, 33.5 * TILE_SIZE));
        hideSpots.add(new HideSpot(HideSpot.Type.BUSH, 40.5 * TILE_SIZE, 40.5 * TILE_SIZE));

        // Streetlights at major intersections
        for (int ry : ROAD_LINES) {
            for (int rx : ROAD_LINES) {
                streetLights.add(new double[]{(rx - 0.3) * TILE_SIZE, (ry - 0.3) * TILE_SIZE});
            }
        }

        // Public Transport Bus Stops (4-stop city avenue loop)
        busStops.add(new BusStop("Central Park Stop", 29.4 * TILE_SIZE, 29.4 * TILE_SIZE, 30.5 * TILE_SIZE, 30.5 * TILE_SIZE));
        busStops.add(new BusStop("Downtown Bank Stop", 44.6 * TILE_SIZE, 20.5 * TILE_SIZE, 43.5 * TILE_SIZE, 20.5 * TILE_SIZE));
        busStops.add(new BusStop("South Pawn Stop", 44.6 * TILE_SIZE, 53.5 * TILE_SIZE, 43.5 * TILE_SIZE, 53.5 * TILE_SIZE));
        busStops.add(new BusStop("Hospital West Stop", 17.4 * TILE_SIZE, 41.5 * TILE_SIZE, 18.5 * TILE_SIZE, 41.5 * TILE_SIZE));

        // Player starts near Central Park / 24/7 Mart
        playerSpawnX = 29.5 * TILE_SIZE;
        playerSpawnY = 35.5 * TILE_SIZE;
        if (hospitalSpawnX == 0) {
            hospitalSpawnX = playerSpawnX;
            hospitalSpawnY = playerSpawnY;
        }

        // Collect spawnable tiles
        for (int y = 4; y < MAP_TILES - 4; y++) {
            for (int x = 4; x < MAP_TILES - 4; x++) {
                TileType t = tiles[y][x];
                if (t == TileType.ROAD_H || t == TileType.ROAD_V) {
                    roadSpawnTiles.add(new int[]{x, y});
                } else if (t == TileType.SIDEWALK) {
                    sidewalkSpawnTiles.add(new int[]{x, y});
                } else if (t == TileType.PARKING) {
                    parkingSpawnTiles.add(new int[]{x, y});
                }
            }
        }
    }

    private void buildPark(int sx, int sy, int size) {
        for (int y = sy; y < sy + size; y++) {
            for (int x = sx; x < sx + size; x++) {
                tiles[y][x] = TileType.GRASS;
            }
        }
        // Central pond
        for (int y = sy + 2; y < sy + 6; y++) {
            for (int x = sx + 2; x < sx + 6; x++) {
                tiles[y][x] = TileType.WATER;
            }
        }
        // Park trees around pond
        trees.add(new TreeProp((sx + 0.8) * TILE_SIZE, (sy + 0.8) * TILE_SIZE, 24, new Color(38, 112, 44)));
        trees.add(new TreeProp((sx + 7.2) * TILE_SIZE, (sy + 0.8) * TILE_SIZE, 22, new Color(44, 122, 50)));
        trees.add(new TreeProp((sx + 0.8) * TILE_SIZE, (sy + 7.2) * TILE_SIZE, 23, new Color(36, 108, 42)));
        trees.add(new TreeProp((sx + 7.2) * TILE_SIZE, (sy + 7.2) * TILE_SIZE, 25, new Color(46, 126, 52)));
    }

    private void buildGarden(int sx, int sy, int w, int h) {
        for (int y = sy; y < sy + h; y++) {
            for (int x = sx; x < sx + w; x++) {
                if (inBounds(x, y)) {
                    tiles[y][x] = TileType.GARDEN;
                }
            }
        }
    }

    private void markParking(int sx, int sy, int w, int h) {
        for (int y = sy; y < sy + h; y++) {
            for (int x = sx; x < sx + w; x++) {
                if (inBounds(x, y) && tiles[y][x] == TileType.SIDEWALK) {
                    tiles[y][x] = TileType.PARKING;
                }
            }
        }
    }

    private void addEnterableBuilding(String name, Building.Kind kind,
                                      int tx, int ty, int tw, int th,
                                      int doorX, int doorY,
                                      Color roof, Color wall, Color floor, double heightFactor) {
        Building b = new Building(name, kind, tx, ty, tw, th, true, doorX, doorY, roof, wall, floor, heightFactor);
        buildings.add(b);
        for (int y = ty; y < ty + th; y++) {
            for (int x = tx; x < tx + tw; x++) {
                boolean isBorder = (x == tx || y == ty || x == tx + tw - 1 || y == ty + th - 1);
                if (x == doorX && y == doorY) {
                    tiles[y][x] = TileType.DOOR;
                } else if (isBorder) {
                    tiles[y][x] = TileType.BUILDING_WALL;
                } else {
                    tiles[y][x] = TileType.BUILDING_FLOOR;
                }
            }
        }
    }

    private void addDecorBuilding(int tx, int ty, int tw, int th, Color roof, Color wall, double heightFactor) {
        Building b = new Building("", Building.Kind.DECOR, tx, ty, tw, th, false, -1, -1, roof, wall, wall, heightFactor);
        buildings.add(b);
        for (int y = ty; y < ty + th; y++) {
            for (int x = tx; x < tx + tw; x++) {
                tiles[y][x] = TileType.BUILDING_WALL;
            }
        }
    }

    public boolean inBounds(int tx, int ty) {
        return tx >= 0 && ty >= 0 && tx < MAP_TILES && ty < MAP_TILES;
    }

    public TileType getTile(int tx, int ty) {
        if (!inBounds(tx, ty)) return TileType.WATER;
        return tiles[ty][tx];
    }

    public TileType getTileAtWorld(double wx, double wy) {
        return getTile((int) Math.floor(wx / TILE_SIZE), (int) Math.floor(wy / TILE_SIZE));
    }

    public boolean isSolid(int tx, int ty, boolean isVehicle) {
        TileType t = getTile(tx, ty);
        if (isVehicle) {
            return !t.isDrivable();
        }
        return !t.isWalkable();
    }

    /**
     * Resolves circle-vs-tile collision and returns true if a collision occurred.
     */
    public boolean resolveCircleCollision(double[] pos, double radius, boolean isVehicle) {
        boolean hit = false;
        int minTx = (int) Math.floor((pos[0] - radius) / TILE_SIZE) - 1;
        int maxTx = (int) Math.floor((pos[0] + radius) / TILE_SIZE) + 1;
        int minTy = (int) Math.floor((pos[1] - radius) / TILE_SIZE) - 1;
        int maxTy = (int) Math.floor((pos[1] + radius) / TILE_SIZE) + 1;

        for (int ty = minTy; ty <= maxTy; ty++) {
            for (int tx = minTx; tx <= maxTx; tx++) {
                if (!isSolid(tx, ty, isVehicle)) continue;
                double rx0 = tx * TILE_SIZE;
                double ry0 = ty * TILE_SIZE;
                double rx1 = rx0 + TILE_SIZE;
                double ry1 = ry0 + TILE_SIZE;

                double closestX = Math.max(rx0, Math.min(pos[0], rx1));
                double closestY = Math.max(ry0, Math.min(pos[1], ry1));
                double dx = pos[0] - closestX;
                double dy = pos[1] - closestY;
                double distSq = dx * dx + dy * dy;

                if (distSq < radius * radius) {
                    hit = true;
                    double dist = Math.sqrt(distSq);
                    if (dist > 0.0001) {
                        double push = radius - dist;
                        pos[0] += (dx / dist) * push;
                        pos[1] += (dy / dist) * push;
                    } else {
                        pos[1] -= radius;
                    }
                }
            }
        }
        pos[0] = Math.max(radius, Math.min(WORLD_WIDTH - radius, pos[0]));
        pos[1] = Math.max(radius, Math.min(WORLD_HEIGHT - radius, pos[1]));
        return hit;
    }

    public boolean hasLineOfSight(double x1, double y1, double x2, double y2) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double dist = Math.hypot(dx, dy);
        int steps = Math.max(1, (int) (dist / 16.0));
        for (int i = 1; i < steps; i++) {
            double t = (double) i / steps;
            TileType tile = getTileAtWorld(x1 + dx * t, y1 + dy * t);
            if (tile == TileType.BUILDING_WALL) {
                return false;
            }
        }
        return true;
    }

    public Building getBuildingAt(double wx, double wy) {
        for (Building b : buildings) {
            if (b.isEnterable() && b.containsWorldPoint(wx, wy, TILE_SIZE)) {
                return b;
            }
        }
        return null;
    }

    public void renderGround(Graphics2D g, Camera cam) {
        int startX = Math.max(0, (int) Math.floor(cam.getRenderX() / TILE_SIZE));
        int startY = Math.max(0, (int) Math.floor(cam.getRenderY() / TILE_SIZE));
        int endX = Math.min(MAP_TILES - 1, (int) Math.ceil((cam.getRenderX() + cam.getViewWidth()) / TILE_SIZE));
        int endY = Math.min(MAP_TILES - 1, (int) Math.ceil((cam.getRenderY() + cam.getViewHeight()) / TILE_SIZE));

        int camX = (int) cam.getRenderX();
        int camY = (int) cam.getRenderY();

        for (int ty = startY; ty <= endY; ty++) {
            for (int tx = startX; tx <= endX; tx++) {
                TileType t = tiles[ty][tx];
                int sx = tx * TILE_SIZE - camX;
                int sy = ty * TILE_SIZE - camY;

                switch (t) {
                    case ROAD_H, ROAD_V, INTERSECTION -> {
                        g.setColor(new Color(48, 50, 56));
                        g.fillRect(sx, sy, TILE_SIZE, TILE_SIZE);
                        g.setColor(new Color(220, 195, 70));
                        if (t == TileType.ROAD_H && (ty % 2 == 0)) {
                            g.fillRect(sx + 10, sy + TILE_SIZE - 2, 24, 3);
                            g.fillRect(sx + 44, sy + TILE_SIZE - 2, 16, 3);
                        } else if (t == TileType.ROAD_V && (tx % 2 == 0)) {
                            g.fillRect(sx + TILE_SIZE - 2, sy + 10, 3, 24);
                            g.fillRect(sx + TILE_SIZE - 2, sy + 44, 3, 16);
                        }
                    }
                    case SIDEWALK -> {
                        g.setColor(new Color(145, 145, 150));
                        g.fillRect(sx, sy, TILE_SIZE, TILE_SIZE);
                        g.setColor(new Color(128, 128, 134));
                        g.drawRect(sx, sy, TILE_SIZE, TILE_SIZE);
                    }
                    case PARKING -> {
                        g.setColor(new Color(72, 74, 80));
                        g.fillRect(sx, sy, TILE_SIZE, TILE_SIZE);
                        g.setColor(new Color(200, 200, 200, 90));
                        g.drawRect(sx + 4, sy + 4, TILE_SIZE - 8, TILE_SIZE - 8);
                    }
                    case GRASS -> {
                        g.setColor(new Color(62, 132, 68));
                        g.fillRect(sx, sy, TILE_SIZE, TILE_SIZE);
                    }
                    case GARDEN -> {
                        g.setColor(new Color(74, 148, 72));
                        g.fillRect(sx, sy, TILE_SIZE, TILE_SIZE);
                        g.setColor(new Color(235, 110, 145));
                        g.fillOval(sx + 10, sy + 12, 6, 6);
                        g.fillOval(sx + 44, sy + 42, 6, 6);
                        g.setColor(new Color(245, 210, 65));
                        g.fillOval(sx + 38, sy + 14, 6, 6);
                        g.fillOval(sx + 16, sy + 44, 6, 6);
                    }
                    case BUSH -> {
                        g.setColor(new Color(62, 132, 68));
                        g.fillRect(sx, sy, TILE_SIZE, TILE_SIZE);
                        g.setColor(new Color(34, 98, 42));
                        g.fillOval(sx + 8, sy + 8, TILE_SIZE - 16, TILE_SIZE - 16);
                    }
                    case WATER -> {
                        g.setColor(new Color(38, 108, 175));
                        g.fillRect(sx, sy, TILE_SIZE, TILE_SIZE);
                    }
                    case BUILDING_WALL -> {
                        g.setColor(new Color(55, 55, 62));
                        g.fillRect(sx, sy, TILE_SIZE, TILE_SIZE);
                    }
                    case BUILDING_FLOOR -> {
                        Building b = getBuildingAt((tx + 0.5) * TILE_SIZE, (ty + 0.5) * TILE_SIZE);
                        g.setColor(b != null ? b.getFloorColor() : new Color(210, 205, 195));
                        g.fillRect(sx, sy, TILE_SIZE, TILE_SIZE);
                        g.setColor(new Color(0, 0, 0, 22));
                        g.drawRect(sx, sy, TILE_SIZE, TILE_SIZE);
                    }
                    case DOOR -> {
                        g.setColor(new Color(185, 145, 90));
                        g.fillRect(sx, sy, TILE_SIZE, TILE_SIZE);
                        g.setColor(new Color(90, 230, 120, 120));
                        g.fillRect(sx + 10, sy + 10, TILE_SIZE - 20, TILE_SIZE - 20);
                    }
                }
            }
        }

        // Render building interiors (loot spots, alarms)
        for (Building b : buildings) {
            b.renderInteriorDetails(g, camX, camY, TILE_SIZE);
        }

        // Render bus stops & hiding spots
        for (BusStop bs : busStops) {
            if (cam.isVisible(bs.getX(), bs.getY(), 60)) {
                bs.render(g, camX, camY);
            }
        }
        for (HideSpot hs : hideSpots) {
            if (cam.isVisible(hs.getX(), hs.getY(), 60)) {
                hs.render(g, camX, camY);
            }
        }
    }

    public void renderTrees(Graphics2D g, Camera cam) {
        double camX = cam.getRenderX();
        double camY = cam.getRenderY();
        for (TreeProp t : trees) {
            if (cam.isVisible(t.getX(), t.getY(), t.getRadius() + 20)) {
                t.render(g, camX, camY);
            }
        }
    }

    public void renderRoofs(Graphics2D g, Camera cam) {
        for (Building b : buildings) {
            b.render25D(g, cam, TILE_SIZE);
        }
    }

    public List<Building> getBuildings() { return buildings; }
    public List<Building> getNpcHomes() { return npcHomes; }
    public List<Building> getRestaurants() { return restaurants; }
    public List<Building> getShops() { return shops; }
    public List<TreeProp> getTrees() { return trees; }
    public List<HideSpot> getHideSpots() { return hideSpots; }
    public List<BusStop> getBusStops() { return busStops; }
    public List<double[]> getStreetLights() { return streetLights; }
    public List<int[]> getRoadSpawnTiles() { return roadSpawnTiles; }
    public List<int[]> getSidewalkSpawnTiles() { return sidewalkSpawnTiles; }
    public List<int[]> getParkingSpawnTiles() { return parkingSpawnTiles; }
    public double getPlayerSpawnX() { return playerSpawnX; }
    public double getPlayerSpawnY() { return playerSpawnY; }
    public double getHospitalSpawnX() { return hospitalSpawnX; }
    public double getHospitalSpawnY() { return hospitalSpawnY; }
}
