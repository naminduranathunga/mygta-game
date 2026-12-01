package com.gta2d.ai;

import com.gta2d.entity.NPC;
import com.gta2d.entity.Vehicle;
import com.gta2d.entity.Weapon;
import com.gta2d.world.BusStop;
import com.gta2d.world.CityMap;

import java.awt.Color;
import java.util.List;

/**
 * Autonomous public transit bus that loops between city BusStops.
 */
public class BusTransitManager {
    private Vehicle bus;
    private NPC driver;
    private int currentStopIndex = 0;
    private double stopWaitTimer = 2.0;

    public void init(CityMap map, List<Vehicle> vehicles, List<NPC> npcs) {
        List<BusStop> stops = map.getBusStops();
        if (stops.isEmpty()) return;

        BusStop first = stops.get(0);
        bus = new Vehicle(Vehicle.CarType.BUS, first.getRoadStopX(), first.getRoadStopY(), 0, new Color(45, 130, 205));
        driver = new NPC(NPC.Role.CLERK, first.getRoadStopX(), first.getRoadStopY(), Weapon.FISTS,
                NPC.Personality.FRIENDLY, "Bus Driver");
        driver.setDrivingVehicle(bus);
        bus.setDriver(driver);

        vehicles.add(bus);
        npcs.add(driver);
    }

    public void update(double dt, CityMap map, double gripMultiplier) {
        if (bus == null || bus.isExploded() || driver == null || !driver.isAlive()) return;
        if (bus.getDriver() != driver) return; // Hijacked by player

        List<BusStop> stops = map.getBusStops();
        if (stops.isEmpty()) return;

        BusStop targetStop = stops.get(currentStopIndex);
        double dist = Math.hypot(targetStop.getRoadStopX() - bus.getX(), targetStop.getRoadStopY() - bus.getY());

        if (dist < 42.0) {
            bus.updatePhysics(dt, 0, 0, true, map, gripMultiplier);
            stopWaitTimer -= dt;
            if (stopWaitTimer <= 0) {
                currentStopIndex = (currentStopIndex + 1) % stops.size();
                stopWaitTimer = 3.5;
            }
        } else {
            double[] wp = Pathfinder.findNextStep(map, bus.getX(), bus.getY(),
                    targetStop.getRoadStopX(), targetStop.getRoadStopY(), true);
            double desiredAngle = Math.atan2(wp[1] - bus.getY(), wp[0] - bus.getX());
            double diff = normalizeAngle(desiredAngle - bus.getAngle());
            double steer = Math.max(-1.0, Math.min(1.0, diff * 2.0));
            double throttle = Math.abs(diff) > 1.2 ? 0.35 : 0.72;
            bus.updatePhysics(dt, throttle, steer, false, map, gripMultiplier);
        }
        driver.setPosition(bus.getX(), bus.getY());
    }

    private static double normalizeAngle(double a) {
        while (a > Math.PI) a -= Math.PI * 2;
        while (a < -Math.PI) a += Math.PI * 2;
        return a;
    }

    public Vehicle getBus() { return bus; }
    public boolean isBusDrivenByAI() { return bus != null && bus.getDriver() == driver && !bus.isExploded(); }
    public String getNextStopName(CityMap map) {
        List<BusStop> stops = map.getBusStops();
        if (stops.isEmpty()) return "";
        return stops.get(currentStopIndex).getName();
    }
}
