package com.gta2d.world;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.Random;

/**
 * An interactable robbery target inside a building (cash register, display case, or vault).
 */
public class LootSpot {
    private static final Random RNG = new Random();

    private final String label;
    private final double worldX;
    private final double worldY;
    private final int minCash;
    private final int maxCash;
    private final double robDuration;
    private final double restockDuration;
    private final int heatGain;
    private final Color color;

    private double progress = 0.0;
    private double cooldown = 0.0;

    public LootSpot(String label, double worldX, double worldY,
                    int minCash, int maxCash, double robDuration,
                    double restockDuration, int heatGain, Color color) {
        this.label = label;
        this.worldX = worldX;
        this.worldY = worldY;
        this.minCash = minCash;
        this.maxCash = maxCash;
        this.robDuration = robDuration;
        this.restockDuration = restockDuration;
        this.heatGain = heatGain;
        this.color = color;
    }

    public void update(double dt) {
        if (cooldown > 0) {
            cooldown = Math.max(0, cooldown - dt);
        }
    }

    /**
     * Advances robbery progress. Returns cash payout (> 0) when completed.
     */
    public int advanceRob(double dt) {
        if (!isAvailable()) return 0;
        progress += dt / robDuration;
        if (progress >= 1.0) {
            progress = 0.0;
            cooldown = restockDuration;
            return minCash + RNG.nextInt(Math.max(1, maxCash - minCash + 1));
        }
        return 0;
    }

    public void resetProgress() {
        progress = 0.0;
    }

    public boolean isAvailable() { return cooldown <= 0.0; }
    public double getProgress() { return progress; }
    public double getCooldown() { return cooldown; }
    public String getLabel() { return label; }
    public double getWorldX() { return worldX; }
    public double getWorldY() { return worldY; }
    public int getHeatGain() { return heatGain; }

    public void render(Graphics2D g, double camX, double camY) {
        int sx = (int) (worldX - camX);
        int sy = (int) (worldY - camY);

        if (isAvailable()) {
            g.setColor(color);
            g.fillRect(sx - 10, sy - 10, 20, 20);
            g.setColor(Color.YELLOW);
            g.drawRect(sx - 10, sy - 10, 20, 20);
            g.drawString("$", sx - 3, sy + 4);
        } else {
            g.setColor(new Color(80, 80, 85));
            g.fillRect(sx - 10, sy - 10, 20, 20);
            g.setColor(Color.DARK_GRAY);
            g.drawRect(sx - 10, sy - 10, 20, 20);
        }
    }
}
