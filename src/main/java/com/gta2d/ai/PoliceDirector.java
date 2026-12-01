package com.gta2d.ai;

import com.gta2d.core.Camera;
import com.gta2d.entity.NPC;
import com.gta2d.entity.Player;
import com.gta2d.entity.Vehicle;
import com.gta2d.entity.Weapon;
import com.gta2d.world.Building;
import com.gta2d.world.CityMap;

import java.util.List;
import java.util.Random;

/**
 * Manages Wanted Level (0-5 stars), heat decay, and escalating police spawns & pursuit AI.
 */
public class PoliceDirector {
    private static final Random RNG = new Random();

    private double heat = 0.0;
    private int wantedStars = 0;
    private double spawnTimer = 0.0;
    private double timeSinceSpotted = 0.0;
    private double pathRefreshTimer = 0.0;
    private double call911Cooldown = 0.0;

    public void addHeat(double amount) {
        heat = Math.min(150.0, heat + amount);
        timeSinceSpotted = 0.0;
        recalculateStars();
    }

    public void clearWanted() {
        heat = 0.0;
        wantedStars = 0;
        timeSinceSpotted = 0.0;
    }

    private void recalculateStars() {
        if (heat >= 115) wantedStars = 5;
        else if (heat >= 85) wantedStars = 4;
        else if (heat >= 55) wantedStars = 3;
        else if (heat >= 30) wantedStars = 2;
        else if (heat >= 10) wantedStars = 1;
        else wantedStars = 0;
    }

    public void update(double dt, CityMap map, Player player,
                       List<NPC> npcs, List<Vehicle> vehicles, Camera cam) {
        if (call911Cooldown > 0) {
            call911Cooldown = Math.max(0, call911Cooldown - dt);
        }
        if (wantedStars == 0 && heat <= 0) return;

        boolean spotted = false;
        int activeOfficers = 0;
        int activeCruisers = 0;

        pathRefreshTimer -= dt;
        boolean refreshPaths = pathRefreshTimer <= 0;
        if (refreshPaths) {
            pathRefreshTimer = 0.45;
        }

        for (NPC npc : npcs) {
            if (!npc.isAlive()) continue;
            if (npc.getRole() == NPC.Role.POLICE || npc.getRole() == NPC.Role.SWAT) {
                activeOfficers++;
                double d = Math.hypot(npc.getX() - player.getX(), npc.getY() - player.getY());
                double spotRange = player.isHidden() ? 55.0 : 460.0;
                if (d < spotRange && map.hasLineOfSight(npc.getX(), npc.getY(), player.getX(), player.getY())) {
                    spotted = true;
                    player.setHidden(false);
                }
                if (npc.getDrivingVehicle() == null && refreshPaths && !player.isHidden()) {
                    double[] next = Pathfinder.findNextStep(map, npc.getX(), npc.getY(), player.getX(), player.getY(), false);
                    npc.setTarget(next[0], next[1]);
                }
            }
        }

        // Update police cruisers driven by officers
        for (Vehicle v : vehicles) {
            if (!v.isAlive() || v.isExploded()) continue;
            if (v.getType() == Vehicle.CarType.POLICE && v.getDriver() instanceof NPC cop && cop.isAlive()) {
                activeCruisers++;
                v.setSirensOn(true);
                double dist = Math.hypot(player.getX() - v.getX(), player.getY() - v.getY());

                if (dist < 220 || v.getHp() < 55) {
                    // Exit cruiser and pursue on foot
                    double exitX = v.getX() + Math.cos(v.getAngle() + Math.PI / 2) * 28;
                    double exitY = v.getY() + Math.sin(v.getAngle() + Math.PI / 2) * 28;
                    double[] pos = {exitX, exitY};
                    map.resolveCircleCollision(pos, cop.getRadius(), false);
                    cop.setPosition(pos[0], pos[1]);
                    cop.setDrivingVehicle(null);
                    v.setDriver(null);
                } else {
                    double[] wp = Pathfinder.findNextStep(map, v.getX(), v.getY(), player.getX(), player.getY(), true);
                    double desiredAngle = Math.atan2(wp[1] - v.getY(), wp[0] - v.getX());
                    double diff = normalizeAngle(desiredAngle - v.getAngle());
                    double steer = Math.max(-1.0, Math.min(1.0, diff * 2.2));
                    double throttle = Math.abs(diff) > 1.3 ? 0.35 : 0.92;
                    v.updatePhysics(dt, throttle, steer, false, map);
                    cop.setPosition(v.getX(), v.getY());
                }
            }
        }

        // Heat decay if out of sight (faster inside Safehouse)
        Building inside = map.getBuildingAt(player.getX(), player.getY());
        boolean inSafehouse = inside != null && inside.getKind() == Building.Kind.SAFEHOUSE;

        if (spotted && !inSafehouse) {
            timeSinceSpotted = 0;
        } else {
            timeSinceSpotted += dt;
            if (timeSinceSpotted > 3.5 || inSafehouse || player.isHidden()) {
                double decayRate = (inSafehouse || player.isHidden()) ? 11.0 : 3.0;
                heat = Math.max(0, heat - decayRate * dt);
                recalculateStars();
            }
        }

        // Spawn reinforcements
        if (wantedStars > 0) {
            spawnTimer -= dt;
            int targetOfficers = switch (wantedStars) {
                case 1 -> 2;
                case 2 -> 4;
                case 3 -> 6;
                case 4 -> 8;
                default -> 10;
            };
            int targetCruisers = Math.min(wantedStars, 4);

            if (spawnTimer <= 0 && (activeOfficers < targetOfficers || activeCruisers < targetCruisers)) {
                spawnTimer = Math.max(1.2, 3.8 - wantedStars * 0.5);
                spawnPoliceUnit(map, player, npcs, vehicles, cam, activeCruisers < targetCruisers);
            }
        }
    }

    private void spawnPoliceUnit(CityMap map, Player player, List<NPC> npcs,
                                 List<Vehicle> vehicles, Camera cam, boolean withCruiser) {
        List<int[]> roads = map.getRoadSpawnTiles();
        if (roads.isEmpty()) return;

        for (int attempt = 0; attempt < 25; attempt++) {
            int[] tile = roads.get(RNG.nextInt(roads.size()));
            double wx = (tile[0] + 0.5) * CityMap.TILE_SIZE;
            double wy = (tile[1] + 0.5) * CityMap.TILE_SIZE;
            double dist = Math.hypot(wx - player.getX(), wy - player.getY());

            if (!cam.isVisible(wx, wy, 120) && dist > 480 && dist < 1350) {
                boolean isSwat = wantedStars >= 4;
                NPC.Role role = isSwat ? NPC.Role.SWAT : NPC.Role.POLICE;
                Weapon w = isSwat ? Weapon.SMG : (wantedStars >= 3 && RNG.nextBoolean() ? Weapon.SHOTGUN : Weapon.PISTOL);
                NPC cop = new NPC(role, wx, wy, w);

                if (withCruiser && vehicles.size() < 42) {
                    Vehicle cruiser = new Vehicle(Vehicle.CarType.POLICE, wx, wy,
                            Math.atan2(player.getY() - wy, player.getX() - wx));
                    cruiser.setDriver(cop);
                    cruiser.setSirensOn(true);
                    cop.setDrivingVehicle(cruiser);
                    vehicles.add(cruiser);
                }
                npcs.add(cop);
                return;
            }
        }
    }

    private static double normalizeAngle(double a) {
        while (a > Math.PI) a -= Math.PI * 2;
        while (a < -Math.PI) a += Math.PI * 2;
        return a;
    }

    /**
     * Player calls 911 for police assistance when attacked by a hostile NPC.
     */
    public String call911(CityMap map, Player player, List<NPC> npcs, List<Vehicle> vehicles) {
        if (call911Cooldown > 0) {
            return "911: Dispatch already en route. Please hold.";
        }
        if (wantedStars > 0) {
            return "911: You have an active warrant! Dispatch refused.";
        }
        NPC nearestHostile = null;
        double bestDist = 750.0;
        for (NPC npc : npcs) {
            if (npc.isAlive() && npc.isHostileTowardPlayer()) {
                double d = Math.hypot(npc.getX() - player.getX(), npc.getY() - player.getY());
                if (d < bestDist) {
                    bestDist = d;
                    nearestHostile = npc;
                }
            }
        }
        if (nearestHostile == null) {
            call911Cooldown = 6.0;
            return "911: No hostile threat detected nearby.";
        }

        call911Cooldown = 12.0;
        // Spawn an allied 911 police officer near the scene to neutralize the attacker
        double spawnX = nearestHostile.getX() + 180;
        double spawnY = nearestHostile.getY() + 120;
        double[] pos = {spawnX, spawnY};
        map.resolveCircleCollision(pos, 14, false);

        NPC responder = new NPC(NPC.Role.POLICE, pos[0], pos[1], Weapon.PISTOL, NPC.Personality.FRIENDLY, "Officer 911");
        responder.setTargetedBy911(true);
        responder.say("911 Police! Freeze!");
        npcs.add(responder);
        return "911: Patrol unit dispatched to neutralize attacker!";
    }

    public int getWantedStars() { return wantedStars; }
    public double getHeat() { return heat; }
    public boolean isSpotted() { return timeSinceSpotted < 1.5 && wantedStars > 0; }
}
