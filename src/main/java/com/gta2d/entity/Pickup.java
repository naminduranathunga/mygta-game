package com.gta2d.entity;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;

/**
 * Collectible world drops (cash, medkits, armor, ammo).
 */
public class Pickup {
    public enum Type {
        CASH, MEDKIT, ARMOR, AMMO_PISTOL, AMMO_SHOTGUN, AMMO_SMG
    }

    private final Type type;
    private final double x;
    private final double y;
    private final int amount;
    private double age = 0;
    private boolean collected = false;

    public Pickup(Type type, double x, double y, int amount) {
        this.type = type;
        this.x = x;
        this.y = y;
        this.amount = amount;
    }

    public void update(double dt) {
        age += dt;
    }

    public void render(Graphics2D g, double camX, double camY) {
        if (collected) return;
        double bob = Math.sin(age * 4.5) * 3.0;
        int sx = (int) (x - camX);
        int sy = (int) (y - camY + bob);

        Color bg;
        String sym;
        switch (type) {
            case CASH -> { bg = new Color(40, 180, 75); sym = "$"; }
            case MEDKIT -> { bg = new Color(220, 50, 50); sym = "+"; }
            case ARMOR -> { bg = new Color(55, 135, 225); sym = "A"; }
            case AMMO_PISTOL, AMMO_SHOTGUN, AMMO_SMG -> { bg = new Color(220, 165, 40); sym = "•"; }
            default -> { bg = Color.GRAY; sym = "?"; }
        }

        g.setColor(bg);
        g.fillRoundRect(sx - 10, sy - 10, 20, 20, 6, 6);
        g.setColor(Color.WHITE);
        g.drawRoundRect(sx - 10, sy - 10, 20, 20, 6, 6);
        g.setFont(new Font("SansSerif", Font.BOLD, 13));
        g.drawString(sym, sx - 4, sy + 5);
    }

    public Type getType() { return type; }
    public double getX() { return x; }
    public double getY() { return y; }
    public int getAmount() { return amount; }
    public boolean isCollected() { return collected; }
    public void collect() { collected = true; }
}
