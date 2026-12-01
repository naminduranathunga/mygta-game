package com.gta2d.entity;

import com.gta2d.world.CityMap;
import com.gta2d.world.TileType;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Bullet or pellet fired by player or NPCs.
 */
public class Projectile {
    private double x;
    private double y;
    private double prevX;
    private double prevY;
    private final double vx;
    private final double vy;
    private final double damage;
    private double rangeLeft;
    private final boolean fromPlayer;
    private boolean alive = true;

    public Projectile(double x, double y, double angle, double speed, double damage, double range, boolean fromPlayer) {
        this.x = x;
        this.y = y;
        this.prevX = x;
        this.prevY = y;
        this.vx = Math.cos(angle) * speed;
        this.vy = Math.sin(angle) * speed;
        this.damage = damage;
        this.rangeLeft = range;
        this.fromPlayer = fromPlayer;
    }

    public void update(double dt, CityMap map) {
        if (!alive) return;
        prevX = x;
        prevY = y;

        double stepDist = Math.hypot(vx * dt, vy * dt);
        int substeps = Math.max(1, (int) Math.ceil(stepDist / 12.0));
        double subDt = dt / substeps;

        for (int i = 0; i < substeps; i++) {
            x += vx * subDt;
            y += vy * subDt;
            rangeLeft -= Math.hypot(vx * subDt, vy * subDt);
            TileType tile = map.getTileAtWorld(x, y);
            if (tile == TileType.BUILDING_WALL || rangeLeft <= 0) {
                alive = false;
                return;
            }
        }
    }

    public void render(Graphics2D g, double camX, double camY) {
        if (!alive) return;
        g.setColor(fromPlayer ? new Color(255, 240, 120) : new Color(255, 130, 80));
        g.setStroke(new BasicStroke(2.2f));
        g.drawLine((int) (prevX - camX), (int) (prevY - camY), (int) (x - camX), (int) (y - camY));
        g.setStroke(new BasicStroke(1f));
    }

    public double getX() { return x; }
    public double getY() { return y; }
    public double getDamage() { return damage; }
    public boolean isFromPlayer() { return fromPlayer; }
    public boolean isAlive() { return alive; }
    public void kill() { alive = false; }
}
