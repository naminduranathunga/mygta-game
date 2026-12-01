package com.gta2d.ai;

import com.gta2d.world.Building;
import com.gta2d.world.CityMap;

import java.util.List;
import java.util.Random;

/**
 * Open-ended Delivery Boy mission manager: start at any restaurant, pick up from a shop,
 * deliver to a customer's house/building, and stop anytime.
 */
public class DeliveryMissionManager {
    public enum Stage {
        INACTIVE,
        PICKUP_AT_SHOP,
        DELIVER_TO_CUSTOMER
    }

    public record UpdateResult(boolean pickedUp, int cashEarned, String message) {}

    private static final Random RNG = new Random();

    private Stage stage = Stage.INACTIVE;
    private Building pickupShop;
    private Building customerBuilding;
    private int completedCount = 0;
    private int totalEarned = 0;

    public String startShift(CityMap map) {
        stage = Stage.PICKUP_AT_SHOP;
        assignNextOrder(map);
        return "Delivery Shift Started! Pick up order at " + pickupShop.getName() + ".";
    }

    public String stopShift() {
        stage = Stage.INACTIVE;
        pickupShop = null;
        customerBuilding = null;
        return "Delivery Shift Stopped (" + completedCount + " deliveries, $" + totalEarned + " earned).";
    }

    private void assignNextOrder(CityMap map) {
        List<Building> shops = map.getShops();
        List<Building> homes = map.getNpcHomes();
        if (shops.isEmpty()) shops = map.getRestaurants();
        if (homes.isEmpty()) homes = map.getBuildings();

        pickupShop = shops.get(RNG.nextInt(shops.size()));
        customerBuilding = homes.get(RNG.nextInt(homes.size()));
        stage = Stage.PICKUP_AT_SHOP;
    }

    public UpdateResult update(double playerX, double playerY, CityMap map) {
        if (stage == Stage.INACTIVE) return null;

        if (stage == Stage.PICKUP_AT_SHOP && pickupShop != null) {
            if (isNearBuilding(playerX, playerY, pickupShop)) {
                stage = Stage.DELIVER_TO_CUSTOMER;
                return new UpdateResult(true, 0,
                        "Order picked up! Deliver to " + customerBuilding.getName() + ".");
            }
        } else if (stage == Stage.DELIVER_TO_CUSTOMER && customerBuilding != null) {
            if (isNearBuilding(playerX, playerY, customerBuilding)) {
                int payout = 150 + RNG.nextInt(151);
                completedCount++;
                totalEarned += payout;
                String deliveredTo = customerBuilding.getName();
                assignNextOrder(map);
                return new UpdateResult(false, payout,
                        "Delivered to " + deliveredTo + "! +$" + payout + " | Next pickup: " + pickupShop.getName());
            }
        }
        return null;
    }

    private boolean isNearBuilding(double px, double py, Building b) {
        if (b.containsWorldPoint(px, py, CityMap.TILE_SIZE)) return true;
        double doorX = (b.getDoorTileX() + 0.5) * CityMap.TILE_SIZE;
        double doorY = (b.getDoorTileY() + 0.5) * CityMap.TILE_SIZE;
        return Math.hypot(px - doorX, py - doorY) < 75.0;
    }

    public boolean isActive() { return stage != Stage.INACTIVE; }
    public Stage getStage() { return stage; }
    public Building getActiveTarget() {
        return stage == Stage.PICKUP_AT_SHOP ? pickupShop : (stage == Stage.DELIVER_TO_CUSTOMER ? customerBuilding : null);
    }

    public String getObjectiveText(double playerX, double playerY) {
        Building target = getActiveTarget();
        if (target == null) return "";
        double distM = Math.hypot(
                target.getCenterWorldX(CityMap.TILE_SIZE) - playerX,
                target.getCenterWorldY(CityMap.TILE_SIZE) - playerY) / 12.0;
        String action = stage == Stage.PICKUP_AT_SHOP ? "Pick up at " : "Deliver to ";
        return String.format("DELIVERY #%d: %s%s (%.0fm)  |  [X] Stop",
                completedCount + 1, action, target.getName(), distM);
    }

    public int getCompletedCount() { return completedCount; }
    public int getTotalEarned() { return totalEarned; }
}
