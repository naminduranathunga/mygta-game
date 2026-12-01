package com.gta2d.core;

import com.gta2d.ai.BusTransitManager;
import com.gta2d.ai.DeliveryMissionManager;
import com.gta2d.ai.PoliceDirector;
import com.gta2d.entity.NPC;
import com.gta2d.entity.Particle;
import com.gta2d.entity.Pickup;
import com.gta2d.entity.Player;
import com.gta2d.entity.Projectile;
import com.gta2d.entity.Vehicle;
import com.gta2d.entity.Weapon;
import com.gta2d.ui.HUD;
import com.gta2d.ui.MenuOverlay;
import com.gta2d.ui.Minimap;
import com.gta2d.ui.ShopOverlay;
import com.gta2d.world.Building;
import com.gta2d.world.CityMap;
import com.gta2d.world.EnvironmentSystem;
import com.gta2d.world.HideSpot;
import com.gta2d.world.LootSpot;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Main 60 FPS game loop, world simulation, and layered 2D/2.5D renderer.
 */
public class GamePanel extends JPanel implements Runnable {
    public enum GameState {
        MENU, PLAYING, PAUSED, WASTED
    }

    public static final int DEFAULT_WIDTH = 1280;
    public static final int DEFAULT_HEIGHT = 720;

    private final InputHandler input = new InputHandler();
    private final SoundManager sound = new SoundManager();
    private final Camera camera = new Camera(DEFAULT_WIDTH, DEFAULT_HEIGHT);
    private final HUD hud = new HUD();
    private final MenuOverlay menuOverlay = new MenuOverlay();
    private final ShopOverlay shopOverlay = new ShopOverlay();
    private final Random rng = new Random();

    private CityMap map;
    private Minimap minimap;
    private Player player;
    private PoliceDirector policeDirector;
    private EnvironmentSystem environment;
    private BusTransitManager busManager;
    private DeliveryMissionManager deliveryManager;

    private final List<Vehicle> vehicles = new ArrayList<>();
    private final List<NPC> npcs = new ArrayList<>();
    private final List<Projectile> projectiles = new ArrayList<>();
    private final List<Particle> particles = new ArrayList<>();
    private final List<Pickup> pickups = new ArrayList<>();

    private GameState state = GameState.MENU;
    private boolean shopOpen = false;
    private CheatEngine cheatEngine = new CheatEngine();
    private String toastMessage = "";
    private double toastTimer = 0.0;
    private double elapsedSec = 0;
    private Thread loopThread;
    private volatile boolean running = false;

    public GamePanel() {
        setPreferredSize(new Dimension(DEFAULT_WIDTH, DEFAULT_HEIGHT));
        setBackground(Color.BLACK);
        setFocusable(true);
        addKeyListener(input);
        addMouseListener(input);
        addMouseMotionListener(input);
        initWorld();
    }

    public void initWorld() {
        map = new CityMap();
        minimap = new Minimap(map);
        player = new Player(map.getPlayerSpawnX(), map.getPlayerSpawnY());
        policeDirector = new PoliceDirector();
        environment = new EnvironmentSystem();
        busManager = new BusTransitManager();
        deliveryManager = new DeliveryMissionManager();
        shopOpen = false;
        cheatEngine = new CheatEngine();
        NPC.setGlobalAggression(false, false);
        toastMessage = "";
        toastTimer = 0.0;

        vehicles.clear();
        npcs.clear();
        projectiles.clear();
        particles.clear();
        pickups.clear();

        spawnInitialEntities();
        busManager.init(map, vehicles, npcs);
        camera.centerOn(player.getX(), player.getY(), CityMap.WORLD_WIDTH, CityMap.WORLD_HEIGHT);
    }

    private void showToast(String msg) {
        this.toastMessage = msg;
        this.toastTimer = 4.0;
    }

    private void spawnInitialEntities() {
        // Parked cars in parking lots
        List<int[]> parking = map.getParkingSpawnTiles();
        Color[] palette = {
                new Color(190, 55, 55), new Color(55, 130, 200),
                new Color(225, 180, 40), new Color(75, 165, 95),
                new Color(165, 90, 185), new Color(215, 215, 220)
        };
        Vehicle.CarType[] cTypes = {
                Vehicle.CarType.SEDAN, Vehicle.CarType.SPORTS,
                Vehicle.CarType.TAXI, Vehicle.CarType.TRUCK
        };

        for (int i = 0; i < 20 && !parking.isEmpty(); i++) {
            int[] t = parking.get(rng.nextInt(parking.size()));
            double wx = (t[0] + 0.5) * CityMap.TILE_SIZE;
            double wy = (t[1] + 0.5) * CityMap.TILE_SIZE;
            if (isSpaceClearOfVehicles(wx, wy, 56)) {
                Vehicle.CarType ct = cTypes[rng.nextInt(cTypes.length)];
                Color col = (ct == Vehicle.CarType.TAXI) ? ct.color : palette[rng.nextInt(palette.length)];
                vehicles.add(new Vehicle(ct, wx, wy, (rng.nextInt(4)) * Math.PI / 2.0, col));
            }
        }

        // Spawn a couple of starter cars near player spawn
        vehicles.add(new Vehicle(Vehicle.CarType.SPORTS, player.getX() + 110, player.getY() - 20, 0, new Color(235, 175, 30)));
        vehicles.add(new Vehicle(Vehicle.CarType.SEDAN, player.getX() - 120, player.getY() + 40, Math.PI / 2, new Color(180, 60, 60)));

        // Spawn Clerks & Guards inside enterable buildings
        for (Building b : map.getBuildings()) {
            if (!b.isEnterable()) continue;
            if (b.getKind() == Building.Kind.BANK || b.getKind() == Building.Kind.JEWELRY || b.getKind() == Building.Kind.STORE) {
                double cx = b.getCenterWorldX(CityMap.TILE_SIZE);
                double cy = b.getCenterWorldY(CityMap.TILE_SIZE);
                npcs.add(new NPC(NPC.Role.CLERK, cx - 35, cy, Weapon.FISTS));
                if (b.getKind() == Building.Kind.BANK || b.getKind() == Building.Kind.JEWELRY) {
                    npcs.add(new NPC(NPC.Role.GUARD, cx + 45, cy + 25, Weapon.PISTOL));
                }
            } else if (b.getKind() == Building.Kind.RESTAURANT) {
                double cx = b.getCenterWorldX(CityMap.TILE_SIZE);
                double cy = b.getCenterWorldY(CityMap.TILE_SIZE);
                NPC manager = new NPC(NPC.Role.CLERK, cx - 25, cy, Weapon.FISTS, NPC.Personality.FRIENDLY, "Chef " + b.getName().split(" ")[0]);
                manager.setRestaurantManager(true);
                npcs.add(manager);
            } else if (b.getKind() == Building.Kind.POLICE_STATION) {
                double cx = b.getCenterWorldX(CityMap.TILE_SIZE);
                double cy = b.getCenterWorldY(CityMap.TILE_SIZE);
                npcs.add(new NPC(NPC.Role.POLICE, cx, cy, Weapon.PISTOL));
                vehicles.add(new Vehicle(Vehicle.CarType.POLICE, cx - 40, (b.getTileY() + b.getTileH() + 1.5) * CityMap.TILE_SIZE, 0));
            }
        }

        // Spawn wandering civilians on sidewalks
        List<int[]> sidewalks = map.getSidewalkSpawnTiles();
        for (int i = 0; i < 30 && !sidewalks.isEmpty(); i++) {
            int[] t = sidewalks.get(rng.nextInt(sidewalks.size()));
            double wx = (t[0] + 0.5) * CityMap.TILE_SIZE;
            double wy = (t[1] + 0.5) * CityMap.TILE_SIZE;
            npcs.add(new NPC(NPC.Role.CIVILIAN, wx, wy, Weapon.FISTS));
        }

        // Spawn homeowners at NPC-owned houses
        for (Building home : map.getNpcHomes()) {
            String owner = home.getName().split("'")[0];
            String prettyName = owner.substring(0, 1).toUpperCase() + owner.substring(1).toLowerCase();
            double hx = home.getCenterWorldX(CityMap.TILE_SIZE);
            double hy = (home.getTileY() + home.getTileH() + 0.6) * CityMap.TILE_SIZE;
            NPC resident = new NPC(NPC.Role.CIVILIAN, hx, hy, Weapon.FISTS, NPC.Personality.FRIENDLY, prettyName);
            resident.setHomeBuilding(home);
            npcs.add(resident);
        }

        // Spawn a few hostile street thugs (players can fight them or call 911)
        for (int i = 0; i < 5 && !sidewalks.isEmpty(); i++) {
            int[] t = sidewalks.get(rng.nextInt(sidewalks.size()));
            double wx = (t[0] + 0.5) * CityMap.TILE_SIZE;
            double wy = (t[1] + 0.5) * CityMap.TILE_SIZE;
            if (Math.hypot(wx - player.getX(), wy - player.getY()) > 360) {
                npcs.add(new NPC(NPC.Role.THUG, wx, wy, Weapon.PISTOL));
            }
        }
    }

    private boolean isSpaceClearOfVehicles(double x, double y, double minDist) {
        for (Vehicle v : vehicles) {
            if (Math.hypot(v.getX() - x, v.getY() - y) < minDist) return false;
        }
        return true;
    }

    public void startLoop() {
        if (running) return;
        running = true;
        loopThread = new Thread(this, "GTA2D-GameLoop");
        loopThread.start();
    }

    @Override
    public void run() {
        final double fixedDt = 1.0 / 60.0;
        long prevTime = System.nanoTime();
        double accumulator = 0.0;

        while (running) {
            long now = System.nanoTime();
            double frameTime = Math.min(0.1, (now - prevTime) / 1_000_000_000.0);
            prevTime = now;
            accumulator += frameTime;

            while (accumulator >= fixedDt) {
                update(fixedDt);
                accumulator -= fixedDt;
            }

            repaint();
            try {
                Thread.sleep(2);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    private void update(double dt) {
        camera.setViewportSize(getWidth(), getHeight());
        elapsedSec += dt;

        if (input.consumePress(KeyEvent.VK_M)) {
            sound.toggleMute();
        }

        switch (state) {
            case MENU -> {
                if (input.consumePress(KeyEvent.VK_ENTER) || input.consumePress(KeyEvent.VK_SPACE)) {
                    state = GameState.PLAYING;
                }
            }
            case PAUSED -> {
                if (input.consumePress(KeyEvent.VK_ESCAPE) || input.consumePress(KeyEvent.VK_SPACE)) {
                    state = GameState.PLAYING;
                } else if (input.consumePress(KeyEvent.VK_R)) {
                    initWorld();
                    state = GameState.PLAYING;
                }
            }
            case WASTED -> {
                if (input.consumePress(KeyEvent.VK_SPACE) || input.consumePress(KeyEvent.VK_ENTER)) {
                    player.respawn(map.getHospitalSpawnX(), map.getHospitalSpawnY());
                    policeDirector.clearWanted();
                    state = GameState.PLAYING;
                } else if (input.consumePress(KeyEvent.VK_R)) {
                    initWorld();
                    state = GameState.PLAYING;
                }
            }
            case PLAYING -> {
                if (shopOpen) {
                    handleShopInput();
                    input.clearJustPressed();
                    return;
                }
                if (input.consumePress(KeyEvent.VK_ESCAPE)) {
                    state = GameState.PAUSED;
                    input.clearJustPressed();
                    return;
                }
                updateGameplay(dt);
            }
        }
        input.clearJustPressed();
    }

    private void handleShopInput() {
        if (input.consumePress(KeyEvent.VK_B) || input.consumePress(KeyEvent.VK_ESCAPE)) {
            shopOpen = false;
            return;
        }
        int slot = 0;
        if (input.consumePress(KeyEvent.VK_1)) slot = 1;
        else if (input.consumePress(KeyEvent.VK_2)) slot = 2;
        else if (input.consumePress(KeyEvent.VK_3)) slot = 3;
        else if (input.consumePress(KeyEvent.VK_4)) slot = 4;
        else if (input.consumePress(KeyEvent.VK_5)) slot = 5;
        else if (input.consumePress(KeyEvent.VK_6)) slot = 6;

        if (slot > 0) {
            String msg = shopOverlay.buyItem(slot, player, policeDirector);
            sound.play(SoundManager.Sfx.PICKUP);
            showToast(msg);
        }
    }

    private void updateGameplay(double dt) {
        environment.update(dt, getWidth(), getHeight());
        if (toastTimer > 0) {
            toastTimer = Math.max(0, toastTimer - dt);
            if (toastTimer <= 0) toastMessage = "";
        }

        String typed = input.drainTypedChars();
        for (int i = 0; i < typed.length(); i++) {
            CheatEngine.CheatType cheat = cheatEngine.processChar(typed.charAt(i));
            if (cheat != null) {
                player.setUnlimitedHealth(cheatEngine.isUnlimitedHealth());
                player.setUnlimitedAmmo(cheatEngine.isUnlimitedAmmo());
                NPC.setGlobalAggression(cheatEngine.isEveryoneHatesMe(), cheatEngine.isEveryoneLovesMe());
                if (cheat == CheatEngine.CheatType.POLICE_GO_AWAY) {
                    policeDirector.clearWanted();
                }
                showToast(cheat.toastMessage);
            }
        }

        // 911 Police Dispatch
        if (input.consumePress(KeyEvent.VK_9)) {
            showToast(policeDirector.call911(map, player, npcs, vehicles));
        }

        // Stop Delivery Boy Shift anytime
        if (input.consumePress(KeyEvent.VK_X) && deliveryManager.isActive()) {
            showToast(deliveryManager.stopShift());
        }

        // Open shop if inside a shop building
        Building currentBuilding = map.getBuildingAt(player.getX(), player.getY());
        if (input.consumePress(KeyEvent.VK_B) && currentBuilding != null && currentBuilding.isShop()
                && player.getCurrentVehicle() == null && player.getRidingBus() == null) {
            shopOpen = true;
            return;
        }

        // Hide / Unhide in Dumpsters, Bushes, Alley Garages
        if (input.consumePress(KeyEvent.VK_H) && player.getCurrentVehicle() == null && player.getRidingBus() == null) {
            if (player.isHidden()) {
                player.setHidden(false);
                showToast("Left hiding spot.");
            } else {
                HideSpot hs = findNearestHideSpot(48);
                if (hs != null) {
                    player.setHidden(true);
                    player.setPosition(hs.getX(), hs.getY());
                    showToast("Hidden in " + hs.getType().label + "!");
                }
            }
        }

        // Weapon switching
        if (input.consumePress(KeyEvent.VK_1)) player.switchWeapon(Weapon.FISTS);
        if (input.consumePress(KeyEvent.VK_2)) player.switchWeapon(Weapon.PISTOL);
        if (input.consumePress(KeyEvent.VK_3)) player.switchWeapon(Weapon.SHOTGUN);
        if (input.consumePress(KeyEvent.VK_4)) player.switchWeapon(Weapon.SMG);

        // Enter / Exit Vehicle or Disembark Bus
        if (input.consumePress(KeyEvent.VK_F)) {
            if (player.getRidingBus() != null) {
                disembarkBus();
            } else if (!player.isHidden()) {
                handleVehicleToggle();
            }
        }

        // Single-press E: Board/Exit Bus or Talk to NPC (when not robbing)
        LootSpot nearLoot = findNearestLootSpot(currentBuilding);
        if (input.consumePress(KeyEvent.VK_E) && (nearLoot == null || !nearLoot.isAvailable())) {
            if (player.getRidingBus() != null) {
                disembarkBus();
            } else if (isNearBusToBoard() && player.getCurrentVehicle() == null && !player.isHidden()) {
                if (player.spendCash(10)) {
                    player.setRidingBus(busManager.getBus());
                    sound.play(SoundManager.Sfx.PICKUP);
                    showToast("Boarded City Bus ($10). Next: " + busManager.getNextStopName(map));
                } else {
                    showToast("Need $10 to ride the City Bus!");
                }
            } else if (player.getCurrentVehicle() == null && !player.isHidden()) {
                NPC npc = findNearestNpc(52);
                if (npc != null) {
                    if (npc.isRestaurantManager()) {
                        if (!deliveryManager.isActive()) {
                            String msg = deliveryManager.startShift(map);
                            npc.say("Here's your first order! Watch the minimap!");
                            sound.play(SoundManager.Sfx.PICKUP);
                            showToast(msg);
                        } else {
                            String msg = deliveryManager.stopShift();
                            npc.say("Good hustle today! Shift ended.");
                            showToast(msg);
                        }
                    } else {
                        String reply = npc.interact(policeDirector.getWantedStars(), environment.isNight(), environment.getWeather());
                        if (!reply.isEmpty()) {
                            showToast(npc.getName() + ": " + reply);
                        }
                    }
                }
            }
        }

        // Player movement or driving
        if (player.getCurrentVehicle() != null) {
            Vehicle car = player.getCurrentVehicle();
            double throttle = 0;
            if (input.isDown(KeyEvent.VK_W) || input.isDown(KeyEvent.VK_UP)) throttle += 1;
            if (input.isDown(KeyEvent.VK_S) || input.isDown(KeyEvent.VK_DOWN)) throttle -= 0.7;
            double steer = 0;
            if (input.isDown(KeyEvent.VK_A) || input.isDown(KeyEvent.VK_LEFT)) steer -= 1;
            if (input.isDown(KeyEvent.VK_D) || input.isDown(KeyEvent.VK_RIGHT)) steer += 1;
            boolean handbrake = input.isDown(KeyEvent.VK_SPACE);

            double impact = car.updatePhysics(dt, throttle, steer, handbrake, map, environment.getRoadGripMultiplier());
            if (impact > 150) {
                sound.play(SoundManager.Sfx.CRASH);
                camera.addShake(Math.min(10, impact * 0.025));
                spawnBurst(car.getX(), car.getY(), Color.ORANGE, 6);
            }
            if (car.isExploded()) {
                player.setCurrentVehicle(null);
                car.setDriver(null);
            }
            player.setPosition(car.getX(), car.getY());
        } else {
            double mx = 0, my = 0;
            if (input.isDown(KeyEvent.VK_W) || input.isDown(KeyEvent.VK_UP)) my -= 1;
            if (input.isDown(KeyEvent.VK_S) || input.isDown(KeyEvent.VK_DOWN)) my += 1;
            if (input.isDown(KeyEvent.VK_A) || input.isDown(KeyEvent.VK_LEFT)) mx -= 1;
            if (input.isDown(KeyEvent.VK_D) || input.isDown(KeyEvent.VK_RIGHT)) mx += 1;
            boolean sprinting = input.isDown(KeyEvent.VK_SHIFT);
            double aimX = camera.screenToWorldX(input.getMouseX());
            double aimY = camera.screenToWorldY(input.getMouseY());

            player.updateOnFoot(dt, mx, my, sprinting, aimX, aimY, map);

            // Firing / Melee (unhides if player shoots)
            if (input.isMouseDown() && player.canFire() && player.getRidingBus() == null) {
                player.setHidden(false);
                firePlayerWeapon();
            }
        }

        // Buildings & Robbery
        for (Building b : map.getBuildings()) {
            b.update(dt, player.getX(), player.getY(), CityMap.TILE_SIZE);
        }

        if (currentBuilding != null) {
            if (currentBuilding.getKind() == Building.Kind.SAFEHOUSE || currentBuilding.getKind() == Building.Kind.HOSPITAL) {
                player.heal(14 * dt);
            }
            LootSpot spot = findNearestLootSpot(currentBuilding);
            if (spot != null && spot.isAvailable() && player.getCurrentVehicle() == null) {
                if (input.isDown(KeyEvent.VK_E)) {
                    int payout = spot.advanceRob(dt);
                    if (payout > 0) {
                        player.addCash(payout);
                        policeDirector.addHeat(spot.getHeatGain());
                        currentBuilding.triggerAlarm(12.0);
                        sound.play(SoundManager.Sfx.CASH);
                        sound.play(SoundManager.Sfx.ALARM);
                        particles.add(new Particle(spot.getWorldX(), spot.getWorldY() - 12, "+$" + payout, new Color(80, 240, 110)));
                        alertNearbyCivilians(spot.getWorldX(), spot.getWorldY(), 450);
                    }
                } else {
                    spot.resetProgress();
                }
            }
        }

        // Update idle/unoccupied vehicles & vehicle collisions
        for (int i = 0; i < vehicles.size(); i++) {
            Vehicle v = vehicles.get(i);
            if (v.getDriver() == null) {
                v.updatePhysics(dt, 0, 0, false, map);
            }
            if (v.consumeExplosionEvent()) {
                triggerExplosion(v.getX(), v.getY());
            }
            if (v.getHp() < v.getMaxHp() * 0.4 && !v.isExploded() && rng.nextDouble() < dt * 8) {
                particles.add(new Particle(v.getX(), v.getY(), (rng.nextDouble() - 0.5) * 20, -25, 0.7, 9, new Color(70, 70, 75)));
            }

            // Vehicle vs Vehicle collisions
            for (int j = i + 1; j < vehicles.size(); j++) {
                Vehicle o = vehicles.get(j);
                double dx = o.getX() - v.getX();
                double dy = o.getY() - v.getY();
                double minDist = v.getRadius() + o.getRadius();
                double dist = Math.hypot(dx, dy);
                if (dist > 0.001 && dist < minDist) {
                    double overlap = (minDist - dist) * 0.5;
                    double nx = dx / dist;
                    double ny = dy / dist;
                    v.setPosition(v.getX() - nx * overlap, v.getY() - ny * overlap);
                    o.setPosition(o.getX() + nx * overlap, o.getY() + ny * overlap);
                    double relSpeed = Math.hypot(v.getVx() - o.getVx(), v.getVy() - o.getVy());
                    if (relSpeed > 130) {
                        v.damage(relSpeed * 0.04);
                        o.damage(relSpeed * 0.04);
                        sound.play(SoundManager.Sfx.CRASH);
                    }
                }
            }
        }

        // Delivery Boy Open Mission progress
        DeliveryMissionManager.UpdateResult delivRes = deliveryManager.update(player.getX(), player.getY(), map);
        if (delivRes != null) {
            if (delivRes.cashEarned() > 0) {
                player.addCash(delivRes.cashEarned());
                sound.play(SoundManager.Sfx.CASH);
                particles.add(new Particle(player.getX(), player.getY() - 18, "+$" + delivRes.cashEarned(), new Color(80, 240, 110)));
            } else if (delivRes.pickedUp()) {
                sound.play(SoundManager.Sfx.PICKUP);
            }
            showToast(delivRes.message());
        }

        // Bus Public Transit & Police AI
        busManager.update(dt, map, environment.getRoadGripMultiplier());
        if (player.getRidingBus() != null && player.getRidingBus().isExploded()) {
            player.setRidingBus(null);
        }
        policeDirector.update(dt, map, player, npcs, vehicles, camera);

        // Update NPCs & vehicle ramming
        boolean wanted = policeDirector.getWantedStars() > 0;
        Iterator<NPC> npcIt = npcs.iterator();
        while (npcIt.hasNext()) {
            NPC npc = npcIt.next();
            if (npc.isTargetedBy911() && npc.isAlive()) {
                update911Officer(dt, npc);
            } else {
                npc.updateFoot(dt, map, player.getX(), player.getY(), wanted, player.isHidden(), environment.isNight());
            }

            if (!npc.isAlive()) {
                if (npc.getDeadTimer() > 18.0) {
                    npcIt.remove();
                }
                continue;
            }

            // NPC shooting at player
            if (npc.getDrivingVehicle() == null && npc.tryFireAtPlayer(player.getX(), player.getY())) {
                fireNpcWeapon(npc);
            }

            // Player vehicle ramming NPC
            Vehicle pCar = player.getCurrentVehicle();
            if (pCar != null && npc.getDrivingVehicle() == null && pCar.getSpeed() > 95) {
                double d = Math.hypot(npc.getX() - pCar.getX(), npc.getY() - pCar.getY());
                if (d < pCar.getRadius() + npc.getRadius()) {
                    npc.damage(pCar.getSpeed() * 0.75);
                    spawnBurst(npc.getX(), npc.getY(), Color.RED, 8);
                    sound.play(SoundManager.Sfx.CRASH);
                    if (!npc.isAlive()) {
                        onNpcKilled(npc);
                    } else {
                        policeDirector.addHeat(10);
                    }
                }
            }
        }

        // Projectiles
        Iterator<Projectile> projIt = projectiles.iterator();
        while (projIt.hasNext()) {
            Projectile p = projIt.next();
            p.update(dt, map);
            if (!p.isAlive()) {
                projIt.remove();
                continue;
            }

            if (p.isFromPlayer()) {
                boolean hit = false;
                for (NPC npc : npcs) {
                    if (!npc.isAlive() || npc.getDrivingVehicle() != null) continue;
                    if (Math.hypot(p.getX() - npc.getX(), p.getY() - npc.getY()) <= npc.getRadius() + 3) {
                        npc.damage(p.getDamage());
                        spawnBurst(p.getX(), p.getY(), Color.RED, 5);
                        p.kill();
                        hit = true;
                        if (!npc.isAlive()) {
                            onNpcKilled(npc);
                        } else if (npc.getRole() == NPC.Role.CIVILIAN || npc.getRole() == NPC.Role.CLERK) {
                            npc.alertFlee(player.getX(), player.getY());
                            policeDirector.addHeat(6);
                        } else {
                            policeDirector.addHeat(8);
                        }
                        break;
                    }
                }
                if (!hit) {
                    for (Vehicle v : vehicles) {
                        if (v == player.getCurrentVehicle() || v.isExploded()) continue;
                        if (Math.hypot(p.getX() - v.getX(), p.getY() - v.getY()) <= v.getRadius()) {
                            v.damage(p.getDamage() * 0.75);
                            spawnBurst(p.getX(), p.getY(), Color.YELLOW, 4);
                            p.kill();
                            break;
                        }
                    }
                }
            } else {
                // Enemy projectile vs player
                if (player.getCurrentVehicle() != null) {
                    Vehicle car = player.getCurrentVehicle();
                    if (Math.hypot(p.getX() - car.getX(), p.getY() - car.getY()) <= car.getRadius()) {
                        car.damage(p.getDamage() * 0.45);
                        player.damage(p.getDamage() * 0.20);
                        spawnBurst(p.getX(), p.getY(), Color.ORANGE, 3);
                        p.kill();
                    }
                } else if (Math.hypot(p.getX() - player.getX(), p.getY() - player.getY()) <= player.getRadius() + 2) {
                    player.damage(p.getDamage());
                    spawnBurst(p.getX(), p.getY(), Color.RED, 5);
                    p.kill();
                }
            }

            if (!p.isAlive()) {
                projIt.remove();
            }
        }

        // Pickups
        Iterator<Pickup> pickIt = pickups.iterator();
        while (pickIt.hasNext()) {
            Pickup pk = pickIt.next();
            pk.update(dt);
            if (Math.hypot(pk.getX() - player.getX(), pk.getY() - player.getY()) < 28) {
                applyPickup(pk);
                pk.collect();
                pickIt.remove();
            }
        }

        // Particles
        Iterator<Particle> partIt = particles.iterator();
        while (partIt.hasNext()) {
            Particle pt = partIt.next();
            pt.update(dt);
            if (!pt.isAlive()) {
                partIt.remove();
            }
        }

        // Camera follow
        double camVx = player.getCurrentVehicle() != null ? player.getCurrentVehicle().getVx() : player.getVx();
        double camVy = player.getCurrentVehicle() != null ? player.getCurrentVehicle().getVy() : player.getVy();
        camera.follow(player.getX(), player.getY(), camVx, camVy, dt, CityMap.WORLD_WIDTH, CityMap.WORLD_HEIGHT);

        if (!player.isAlive()) {
            state = GameState.WASTED;
        }
    }

    private void handleVehicleToggle() {
        if (player.getCurrentVehicle() != null) {
            Vehicle car = player.getCurrentVehicle();
            double exitX = car.getX() + Math.cos(car.getAngle() + Math.PI / 2) * 32;
            double exitY = car.getY() + Math.sin(car.getAngle() + Math.PI / 2) * 32;
            double[] pos = {exitX, exitY};
            map.resolveCircleCollision(pos, player.getRadius(), false);
            player.setPosition(pos[0], pos[1]);
            player.setCurrentVehicle(null);
            car.setDriver(null);
            car.setSirensOn(false);
        } else {
            Vehicle nearest = findNearestVehicle(60);
            if (nearest != null && !nearest.isExploded()) {
                if (nearest.getDriver() instanceof NPC driver) {
                    driver.setDrivingVehicle(null);
                    driver.setPosition(nearest.getX() + 30, nearest.getY());
                    driver.alertFlee(player.getX(), player.getY());
                    policeDirector.addHeat(nearest.getType() == Vehicle.CarType.POLICE ? 25 : 12);
                } else if (nearest.getType() == Vehicle.CarType.POLICE) {
                    policeDirector.addHeat(15);
                }
                nearest.setDriver(player);
                player.setCurrentVehicle(nearest);
            }
        }
    }

    private void firePlayerWeapon() {
        Weapon w = player.getCurrentWeapon();
        player.consumeShot();

        if (w == Weapon.FISTS) {
            sound.play(SoundManager.Sfx.PUNCH);
            for (NPC npc : npcs) {
                if (!npc.isAlive() || npc.getDrivingVehicle() != null) continue;
                double d = Math.hypot(npc.getX() - player.getX(), npc.getY() - player.getY());
                if (d <= w.range) {
                    npc.damage(w.damage);
                    spawnBurst(npc.getX(), npc.getY(), Color.RED, 4);
                    if (!npc.isAlive()) {
                        onNpcKilled(npc);
                    } else {
                        npc.alertFlee(player.getX(), player.getY());
                        policeDirector.addHeat(5);
                    }
                    break;
                }
            }
            return;
        }

        switch (w) {
            case PISTOL -> sound.play(SoundManager.Sfx.PISTOL);
            case SHOTGUN -> sound.play(SoundManager.Sfx.SHOTGUN);
            case SMG -> sound.play(SoundManager.Sfx.SMG);
            default -> {}
        }
        camera.addShake(w == Weapon.SHOTGUN ? 4.5 : 1.8);

        double muzzleX = player.getX() + Math.cos(player.getAngle()) * 18;
        double muzzleY = player.getY() + Math.sin(player.getAngle()) * 18;
        spawnBurst(muzzleX, muzzleY, Color.YELLOW, 3);

        for (int i = 0; i < w.pellets; i++) {
            double spread = (rng.nextDouble() - 0.5) * w.spreadRadians;
            projectiles.add(new Projectile(muzzleX, muzzleY, player.getAngle() + spread,
                    w.projectileSpeed, w.damage, w.range, true));
        }
        alertNearbyCivilians(player.getX(), player.getY(), 380);
        policeDirector.addHeat(2.5);
    }

    private void fireNpcWeapon(NPC npc) {
        Weapon w = npc.getWeapon();
        double mx = npc.getX() + Math.cos(npc.getAngle()) * 16;
        double my = npc.getY() + Math.sin(npc.getAngle()) * 16;
        for (int i = 0; i < w.pellets; i++) {
            double spread = (rng.nextDouble() - 0.5) * (w.spreadRadians + 0.08);
            projectiles.add(new Projectile(mx, my, npc.getAngle() + spread,
                    w.projectileSpeed * 0.78, w.damage * 0.45, w.range, false));
        }
    }

    private void onNpcKilled(NPC npc) {
        player.incrementKills();
        if (npc.getRole() == NPC.Role.POLICE || npc.getRole() == NPC.Role.SWAT) {
            policeDirector.addHeat(22);
            pickups.add(new Pickup(Pickup.Type.AMMO_SMG, npc.getX(), npc.getY(), 25));
        } else if (npc.getRole() == NPC.Role.GUARD) {
            policeDirector.addHeat(18);
            pickups.add(new Pickup(Pickup.Type.AMMO_PISTOL, npc.getX(), npc.getY(), 15));
        } else {
            policeDirector.addHeat(14);
            pickups.add(new Pickup(Pickup.Type.CASH, npc.getX(), npc.getY(), 35 + rng.nextInt(75)));
            if (rng.nextDouble() < 0.2) {
                pickups.add(new Pickup(Pickup.Type.MEDKIT, npc.getX() + 10, npc.getY(), 25));
            }
        }
    }

    private void applyPickup(Pickup pk) {
        sound.play(SoundManager.Sfx.PICKUP);
        switch (pk.getType()) {
            case CASH -> {
                player.addCash(pk.getAmount());
                particles.add(new Particle(pk.getX(), pk.getY(), "+$" + pk.getAmount(), new Color(90, 235, 115)));
            }
            case MEDKIT -> {
                player.heal(pk.getAmount());
                particles.add(new Particle(pk.getX(), pk.getY(), "+" + pk.getAmount() + " HP", new Color(255, 100, 100)));
            }
            case ARMOR -> {
                player.addArmor(pk.getAmount());
                particles.add(new Particle(pk.getX(), pk.getY(), "+" + pk.getAmount() + " ARMOR", new Color(100, 175, 255)));
            }
            case AMMO_PISTOL -> player.addAmmo(Weapon.PISTOL, pk.getAmount());
            case AMMO_SHOTGUN -> player.addAmmo(Weapon.SHOTGUN, pk.getAmount());
            case AMMO_SMG -> player.addAmmo(Weapon.SMG, pk.getAmount());
        }
    }

    private void triggerExplosion(double ex, double ey) {
        sound.play(SoundManager.Sfx.EXPLOSION);
        camera.addShake(16.0);
        policeDirector.addHeat(25);
        spawnBurst(ex, ey, Color.ORANGE, 24);
        spawnBurst(ex, ey, Color.RED, 16);

        double blastRadius = 155.0;
        if (Math.hypot(player.getX() - ex, player.getY() - ey) < blastRadius) {
            player.damage(55);
        }
        for (NPC npc : npcs) {
            if (npc.isAlive() && Math.hypot(npc.getX() - ex, npc.getY() - ey) < blastRadius) {
                npc.damage(140);
                if (!npc.isAlive()) onNpcKilled(npc);
            }
        }
    }

    private void alertNearbyCivilians(double x, double y, double radius) {
        for (NPC npc : npcs) {
            if (npc.isAlive() && Math.hypot(npc.getX() - x, npc.getY() - y) < radius) {
                npc.alertFlee(x, y);
            }
        }
    }

    private void spawnBurst(double x, double y, Color c, int count) {
        for (int i = 0; i < count; i++) {
            double a = rng.nextDouble() * Math.PI * 2;
            double spd = 40 + rng.nextDouble() * 140;
            particles.add(new Particle(x, y, Math.cos(a) * spd, Math.sin(a) * spd,
                    0.25 + rng.nextDouble() * 0.35, 4 + rng.nextDouble() * 5, c));
        }
    }

    private void disembarkBus() {
        Vehicle bus = player.getRidingBus();
        if (bus == null) return;
        double exitX = bus.getX() + Math.cos(bus.getAngle() + Math.PI / 2) * 34;
        double exitY = bus.getY() + Math.sin(bus.getAngle() + Math.PI / 2) * 34;
        double[] pos = {exitX, exitY};
        map.resolveCircleCollision(pos, player.getRadius(), false);
        player.setPosition(pos[0], pos[1]);
        player.setRidingBus(null);
        showToast("Exited City Bus.");
    }

    private void update911Officer(double dt, NPC officer) {
        NPC target = null;
        double bestD = 750.0;
        for (NPC other : npcs) {
            if (other.isAlive() && other.isHostileTowardPlayer()) {
                double d = Math.hypot(other.getX() - officer.getX(), other.getY() - officer.getY());
                if (d < bestD) {
                    bestD = d;
                    target = other;
                }
            }
        }
        if (target == null) {
            officer.updateFoot(dt, map, player.getX(), player.getY(), false, false, environment.isNight());
            return;
        }
        double dx = target.getX() - officer.getX();
        double dy = target.getY() - officer.getY();
        officer.setAngle(Math.atan2(dy, dx));
        if (bestD > 160) {
            double spd = officer.getRole().speed * dt;
            double[] pos = {officer.getX() + (dx / bestD) * spd, officer.getY() + (dy / bestD) * spd};
            map.resolveCircleCollision(pos, officer.getRadius(), false);
            officer.setPosition(pos[0], pos[1]);
        } else if (rng.nextDouble() < dt * 2.5 && map.hasLineOfSight(officer.getX(), officer.getY(), target.getX(), target.getY())) {
            target.damage(26);
            spawnBurst(target.getX(), target.getY(), Color.RED, 4);
            sound.play(SoundManager.Sfx.PISTOL);
            if (!target.isAlive()) {
                showToast("911 Officer neutralized the attacker!");
            }
        }
    }

    private HideSpot findNearestHideSpot(double maxDist) {
        HideSpot best = null;
        double bestD = maxDist;
        for (HideSpot hs : map.getHideSpots()) {
            double d = Math.hypot(hs.getX() - player.getX(), hs.getY() - player.getY());
            if (d < bestD) {
                bestD = d;
                best = hs;
            }
        }
        return best;
    }

    private NPC findNearestNpc(double maxDist) {
        NPC best = null;
        double bestD = maxDist;
        for (NPC npc : npcs) {
            if (!npc.isAlive() || npc.getDrivingVehicle() != null) continue;
            double d = Math.hypot(npc.getX() - player.getX(), npc.getY() - player.getY());
            if (d < bestD) {
                bestD = d;
                best = npc;
            }
        }
        return best;
    }

    private boolean isNearBusToBoard() {
        if (!busManager.isBusDrivenByAI()) return false;
        Vehicle bus = busManager.getBus();
        return Math.hypot(bus.getX() - player.getX(), bus.getY() - player.getY()) < 85.0;
    }

    private Vehicle findNearestVehicle(double maxDist) {
        Vehicle best = null;
        double bestDist = maxDist;
        for (Vehicle v : vehicles) {
            if (v.isExploded()) continue;
            double d = Math.hypot(v.getX() - player.getX(), v.getY() - player.getY());
            if (d < bestDist) {
                bestDist = d;
                best = v;
            }
        }
        return best;
    }

    private LootSpot findNearestLootSpot(Building b) {
        if (b == null) return null;
        LootSpot best = null;
        double bestD = 52.0;
        for (LootSpot s : b.getLootSpots()) {
            double d = Math.hypot(s.getWorldX() - player.getX(), s.getWorldY() - player.getY());
            if (d < bestD) {
                bestD = d;
                best = s;
            }
        }
        return best;
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        double camX = camera.getRenderX();
        double camY = camera.getRenderY();

        map.renderGround(g, camera);

        for (Pickup pk : pickups) {
            if (camera.isVisible(pk.getX(), pk.getY(), 30)) {
                pk.render(g, camX, camY);
            }
        }

        for (NPC npc : npcs) {
            if (camera.isVisible(npc.getX(), npc.getY(), 40)) {
                npc.render(g, camX, camY);
            }
        }

        for (Vehicle v : vehicles) {
            if (camera.isVisible(v.getX(), v.getY(), 80)) {
                v.render(g, camX, camY);
            }
        }

        player.render(g, camX, camY);

        for (Projectile p : projectiles) {
            p.render(g, camX, camY);
        }

        map.renderTrees(g, camera);
        map.renderRoofs(g, camera);

        for (Particle pt : particles) {
            pt.render(g, camX, camY);
        }

        environment.renderAtmosphere(g, getWidth(), getHeight(), camera, map, vehicles);

        // Crosshair when on foot
        if (state == GameState.PLAYING && !shopOpen && player.getCurrentVehicle() == null && player.getRidingBus() == null) {
            int mx = input.getMouseX();
            int my = input.getMouseY();
            g.setColor(new Color(255, 255, 255, 200));
            g.drawOval(mx - 8, my - 8, 16, 16);
            g.drawLine(mx - 12, my, mx - 4, my);
            g.drawLine(mx + 4, my, mx + 12, my);
            g.drawLine(mx, my - 12, mx, my - 4);
            g.drawLine(mx, my + 4, mx, my + 12);
        }

        Building currentBuilding = map.getBuildingAt(player.getX(), player.getY());
        LootSpot activeLoot = findNearestLootSpot(currentBuilding);
        Vehicle nearbyVehicle = (player.getCurrentVehicle() == null && player.getRidingBus() == null) ? findNearestVehicle(60) : null;
        NPC nearbyNpc = (player.getCurrentVehicle() == null && player.getRidingBus() == null) ? findNearestNpc(52) : null;
        HideSpot nearbyHide = (player.getCurrentVehicle() == null && player.getRidingBus() == null) ? findNearestHideSpot(48) : null;
        boolean nearBus = isNearBusToBoard();

        hud.render(g, getWidth(), getHeight(), player, policeDirector,
                currentBuilding, activeLoot, nearbyVehicle, nearbyNpc, nearbyHide, nearBus,
                environment, deliveryManager, toastMessage, elapsedSec, sound.isMuted());
        minimap.render(g, map, player, npcs, deliveryManager, elapsedSec);

        if (shopOpen && currentBuilding != null) {
            shopOverlay.render(g, getWidth(), getHeight(), currentBuilding.getName(), player);
        } else if (state == GameState.MENU) {
            menuOverlay.renderMainMenu(g, getWidth(), getHeight());
        } else if (state == GameState.PAUSED) {
            menuOverlay.renderPause(g, getWidth(), getHeight());
        } else if (state == GameState.WASTED) {
            menuOverlay.renderWasted(g, getWidth(), getHeight(), player.getCash(), player.getKills());
        }
    }

    public CityMap getMap() { return map; }
    public Player getPlayer() { return player; }
    public PoliceDirector getPoliceDirector() { return policeDirector; }
}
