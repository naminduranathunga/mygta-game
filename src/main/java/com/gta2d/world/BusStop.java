package com.gta2d.world;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;

/**
 * Public transport bus stop on the sidewalk.
 */
public class BusStop {
    private final String name;
    private final double x;
    private final double y;
    private final double roadStopX;
    private final double roadStopY;

    public BusStop(String name, double x, double y, double roadStopX, double roadStopY) {
        this.name = name;
        this.x = x;
        this.y = y;
        this.roadStopX = roadStopX;
        this.roadStopY = roadStopY;
    }

    public void render(Graphics2D g, double camX, double camY) {
        int sx = (int) (x - camX);
        int sy = (int) (y - camY);

        // Shelter roof
        g.setColor(new Color(0, 0, 0, 80));
        g.fillRoundRect(sx - 18, sy - 10, 40, 24, 6, 6);
        g.setColor(new Color(40, 125, 200));
        g.fillRoundRect(sx - 20, sy - 12, 40, 24, 6, 6);
        g.setColor(Color.WHITE);
        g.drawRoundRect(sx - 20, sy - 12, 40, 24, 6, 6);

        g.setFont(new Font("SansSerif", Font.BOLD, 10));
        g.drawString("BUS", sx - 11, sy + 4);
    }

    public String getName() { return name; }
    public double getX() { return x; }
    public double getY() { return y; }
    public double getRoadStopX() { return roadStopX; }
    public double getRoadStopY() { return roadStopY; }
}
