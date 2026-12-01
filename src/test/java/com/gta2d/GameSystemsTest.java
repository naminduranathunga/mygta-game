package com.gta2d;

import com.gta2d.ai.DeliveryMissionManager;
import com.gta2d.ai.Pathfinder;
import com.gta2d.ai.PoliceDirector;
import com.gta2d.entity.NPC;
import com.gta2d.entity.Player;
import com.gta2d.entity.Vehicle;
import com.gta2d.entity.Weapon;
import com.gta2d.ui.ShopOverlay;
import com.gta2d.world.Building;
import com.gta2d.world.CityMap;
import com.gta2d.world.EnvironmentSystem;
import com.gta2d.world.LootSpot;
import com.gta2d.world.TileType;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GameSystemsTest {

    @Test
    void cityMapHasEnterableBuildingsAndWalkableSpawns() {
        CityMap map = new CityMap();
        assertFalse(map.getBuildings().isEmpty());

        long enterableCount = map.getBuildings().stream().filter(Building::isEnterable).count();
        assertTrue(enterableCount >= 6, "Expected at least 6 enterable buildings");

        for (Building b : map.getBuildings()) {
            if (b.isEnterable()) {
                assertEquals(TileType.DOOR, map.getTile(b.getDoorTileX(), b.getDoorTileY()),
                        "Door tile should be DOOR for " + b.getName());
            }
        }

        assertTrue(map.getTileAtWorld(map.getPlayerSpawnX(), map.getPlayerSpawnY()).isWalkable());
        assertTrue(map.getTileAtWorld(map.getHospitalSpawnX(), map.getHospitalSpawnY()).isWalkable());
    }

    @Test
    void pathfinderFindsRoadAndFootPaths() {
        CityMap map = new CityMap();
        double startX = 6.5 * CityMap.TILE_SIZE;
        double startY = 6.5 * CityMap.TILE_SIZE;
        double goalX = 30.5 * CityMap.TILE_SIZE;
        double goalY = 30.5 * CityMap.TILE_SIZE;

        double[] nextRoad = Pathfinder.findNextStep(map, startX, startY, goalX, goalY, true);
        assertNotNull(nextRoad);
        assertEquals(2, nextRoad.length);
        assertTrue(Math.hypot(nextRoad[0] - startX, nextRoad[1] - startY) > 1.0);
    }

    @Test
    void vehiclePhysicsAcceleratesAndExplodesAtZeroHp() {
        CityMap map = new CityMap();
        Vehicle car = new Vehicle(Vehicle.CarType.SPORTS, 6.5 * CityMap.TILE_SIZE, 6.5 * CityMap.TILE_SIZE, 0);

        for (int i = 0; i < 30; i++) {
            car.updatePhysics(1.0 / 60.0, 1.0, 0.0, false, map);
        }
        assertTrue(car.getSpeed() > 50.0, "Car should accelerate forward");

        car.damage(1000.0);
        car.updatePhysics(1.0 / 60.0, 0.0, 0.0, false, map);
        assertTrue(car.isExploded());
        assertTrue(car.consumeExplosionEvent());
        assertFalse(car.consumeExplosionEvent());
    }

    @Test
    void policeDirectorEscalatesAndClearsStars() {
        PoliceDirector pd = new PoliceDirector();
        assertEquals(0, pd.getWantedStars());

        pd.addHeat(15);
        assertEquals(1, pd.getWantedStars());

        pd.addHeat(110);
        assertEquals(5, pd.getWantedStars());

        pd.clearWanted();
        assertEquals(0, pd.getWantedStars());
    }

    @Test
    void lootSpotPaysOutAndEntersCooldown() {
        LootSpot spot = new LootSpot("Test Safe", 100, 100, 500, 1000, 1.0, 30.0, 20, Color.YELLOW);
        assertTrue(spot.isAvailable());
        assertEquals(0, spot.advanceRob(0.5));

        int payout = spot.advanceRob(0.6);
        assertTrue(payout >= 500 && payout <= 1000);
        assertFalse(spot.isAvailable());
    }

    @Test
    void cityHasNpcHomesTreesHideSpotsAndBusStops() {
        CityMap map = new CityMap();
        assertFalse(map.getNpcHomes().isEmpty(), "Should have NPC-owned homes");
        assertFalse(map.getTrees().isEmpty(), "Should have trees");
        assertFalse(map.getHideSpots().isEmpty(), "Should have hiding spots");
        assertTrue(map.getBusStops().size() >= 4, "Should have bus stops");
    }

    @Test
    void environmentDayNightAndWeatherWork() {
        EnvironmentSystem env = new EnvironmentSystem();
        env.setTimeOfDay(12.0);
        assertEquals(0.0, env.getDarknessAlpha(), 0.01);
        assertFalse(env.isNight());

        env.setTimeOfDay(23.0);
        assertTrue(env.getDarknessAlpha() > 0.5);
        assertTrue(env.isNight());

        env.setWeather(EnvironmentSystem.Weather.RAIN);
        assertTrue(env.getRoadGripMultiplier() < 1.0);
    }

    @Test
    void npcPersonalitiesShopAnd911ServiceWork() {
        CityMap map = new CityMap();
        Player player = new Player(map.getPlayerSpawnX(), map.getPlayerSpawnY());
        PoliceDirector pd = new PoliceDirector();
        ShopOverlay shop = new ShopOverlay();

        NPC friendly = new NPC(NPC.Role.CIVILIAN, player.getX() + 20, player.getY(),
                Weapon.FISTS, NPC.Personality.FRIENDLY, "Maya");
        String reply = friendly.interact(0, false, EnvironmentSystem.Weather.CLEAR);
        assertFalse(reply.isEmpty());

        NPC thug = new NPC(NPC.Role.THUG, player.getX() + 80, player.getY(), Weapon.PISTOL);
        assertTrue(thug.isHostileTowardPlayer());

        List<NPC> npcs = new ArrayList<>();
        npcs.add(thug);
        List<Vehicle> vehicles = new ArrayList<>();
        String dispatch = pd.call911(map, player, npcs, vehicles);
        assertTrue(dispatch.contains("dispatched"), "911 should dispatch officer for hostile NPC");
        assertEquals(2, npcs.size());

        int beforeCash = player.getCash();
        String shopMsg = shop.buyItem(2, player, pd);
        assertTrue(shopMsg.contains("Armor"));
        assertEquals(beforeCash - 150, player.getCash());
    }

    @Test
    void clockRunsAtOneGameMinutePerRealSecondAndDeliveryMissionsWork() {
        EnvironmentSystem env = new EnvironmentSystem();
        env.setTimeOfDay(10.0);
        env.update(60.0, 1280, 720);
        assertEquals(11.0, env.getTimeOfDay(), 0.001, "60 real seconds should advance 1 game hour (1 min = 1s)");

        CityMap map = new CityMap();
        assertTrue(map.getRestaurants().size() >= 3, "Should have at least 3 enterable restaurants");

        DeliveryMissionManager dm = new DeliveryMissionManager();
        assertFalse(dm.isActive());
        dm.startShift(map);
        assertTrue(dm.isActive());
        assertEquals(DeliveryMissionManager.Stage.PICKUP_AT_SHOP, dm.getStage());

        Building shop = dm.getActiveTarget();
        DeliveryMissionManager.UpdateResult pickup = dm.update(
                shop.getCenterWorldX(CityMap.TILE_SIZE),
                shop.getCenterWorldY(CityMap.TILE_SIZE), map);
        assertNotNull(pickup);
        assertTrue(pickup.pickedUp());
        assertEquals(DeliveryMissionManager.Stage.DELIVER_TO_CUSTOMER, dm.getStage());

        Building customer = dm.getActiveTarget();
        DeliveryMissionManager.UpdateResult delivered = dm.update(
                customer.getCenterWorldX(CityMap.TILE_SIZE),
                customer.getCenterWorldY(CityMap.TILE_SIZE), map);
        assertNotNull(delivered);
        assertTrue(delivered.cashEarned() >= 150);
        assertEquals(1, dm.getCompletedCount());

        dm.stopShift();
        assertFalse(dm.isActive());
    }

    @Test
    void cheatEngineActivatesCheatsAndEnforcesRuntimeEffects() {
        com.gta2d.core.CheatEngine engine = new com.gta2d.core.CheatEngine();
        assertFalse(engine.isUnlimitedHealth());
        assertFalse(engine.isUnlimitedAmmo());
        assertFalse(engine.isEveryoneHatesMe());
        assertFalse(engine.isEveryoneLovesMe());

        assertEquals(com.gta2d.core.CheatEngine.CheatType.UNLIMITED_HEALTH, typeCode(engine, "noonekillsme"));
        assertTrue(engine.isUnlimitedHealth());

        assertEquals(com.gta2d.core.CheatEngine.CheatType.UNLIMITED_AMMO, typeCode(engine, "ammostock"));
        assertTrue(engine.isUnlimitedAmmo());

        assertEquals(com.gta2d.core.CheatEngine.CheatType.POLICE_GO_AWAY, typeCode(engine, "policegoaway"));

        assertEquals(com.gta2d.core.CheatEngine.CheatType.EVERYONE_HATES_ME, typeCode(engine, "everyonehatesme"));
        assertTrue(engine.isEveryoneHatesMe());
        assertFalse(engine.isEveryoneLovesMe());

        assertEquals(com.gta2d.core.CheatEngine.CheatType.EVERYONE_LOVES_ME, typeCode(engine, "everonelovesme"));
        assertTrue(engine.isEveryoneLovesMe());
        assertFalse(engine.isEveryoneHatesMe());

        Player player = new Player(100, 100);
        player.setUnlimitedHealth(true);
        double hpBefore = player.getHp();
        player.damage(50);
        assertEquals(hpBefore, player.getHp(), 0.001, "Unlimited health should prevent damage");

        player.setUnlimitedAmmo(true);
        player.switchWeapon(Weapon.PISTOL);
        int ammoBefore = player.getAmmo(Weapon.PISTOL);
        assertTrue(player.canFire());
        player.consumeShot();
        assertEquals(ammoBefore, player.getAmmo(Weapon.PISTOL), "Unlimited ammo should not decrement");
    }

    private com.gta2d.core.CheatEngine.CheatType typeCode(com.gta2d.core.CheatEngine engine, String code) {
        com.gta2d.core.CheatEngine.CheatType matched = null;
        for (char c : code.toCharArray()) {
            matched = engine.processChar(c);
        }
        return matched;
    }
}
