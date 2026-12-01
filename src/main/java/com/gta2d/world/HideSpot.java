package com.gta2d.world;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;

/**
 * A hiding spot (dumpster, thick hedge/bush, or alley garage) where the player can evade police.
 */
public class HideSpot {
    public enum Type {
        DUMPSTER("Dumpster", new Color(45, 95, 65)),
        BUSH("Thick Hedge", new Color(32, 95, 42)),
        GARAGE("Alley Garage", new Color(85, 85, 95));

        public final String label;
        public final Color color;

        Type(String label, Color color) {
            this.label = label;
            this.color = color;
        }
    }

    private final Type type;
    private final double x;
    private final double y;
    private final double radius = 26.0;

    public HideSpot(Type type, double x, double y) {
        this.type = type;
        this.x = x;
        this.y = y;
    }

    public void render(Graphics2D g, double camX, double camY) {
        int sx = (int) (x - camX);
        int sy = (int) (y - camY);

        switch (type) {
            case DUMPSTER -> {
                g.setColor(new Color(0, 0, 0, 80));
                g.fillRect(sx - 18, sy - 10, 40, 24);
                g.setColor(type.color);
                g.fillRect(sx - 20, sy - 12, 40, 24);
                g.setColor(Color.BLACK);
                g.drawRect(sx - 20, sy - 12, 40, 24);
                g.drawLine(sx - 20, sy, sx + 20, sy);
            }
            case BUSH -> {
                g.setColor(new Color(0, 0, 0, 60));
                g.fillOval(sx - 20, sy - 16, 44, 36);
                g.setColor(type.color);
                g.fillOval(sx - 22, sy - 18, 44, 36);
                g.setColor(new Color(48, 130, 58));
                g.fillOval(sx - 14, sy - 12, 28, 24);
            }
            case GARAGE -> {
                g.setColor(new Color(0, 0, 0, 85));
                g.fillRect(sx - 22, sy - 16, 48, 36);
                g.setColor(type.color);
                g.fillRect(sx - 24, sy - 18, 48, 36);
                g.setColor(Color.DARK_GRAY);
                g.drawRect(sx - 24, sy - 18, 48, 36);
                g.setFont(new Font("SansSerif", Font.BOLD, 9));
                g.setColor(Color.LIGHT_GRAY);
                g.drawString("HIDE", sx - 11, sy + 4);
            }
        }
    }

    public Type getType() { return type; }
    public double getX() { return x; }
    public double getY() { return y; }
    public double getRadius() { return radius; }
}
