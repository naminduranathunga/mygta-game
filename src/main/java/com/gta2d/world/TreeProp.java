package com.gta2d.world;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Realistic top-down tree with drop shadow and layered leafy canopy.
 */
public class TreeProp {
    private final double x;
    private final double y;
    private final int radius;
    private final Color outerColor;
    private final Color innerColor;

    public TreeProp(double x, double y, int radius, Color outerColor) {
        this.x = x;
        this.y = y;
        this.radius = radius;
        this.outerColor = outerColor;
        this.innerColor = outerColor.brighter();
    }

    public void render(Graphics2D g, double camX, double camY) {
        int sx = (int) (x - camX);
        int sy = (int) (y - camY);
        int r = radius;

        // Shadow
        g.setColor(new Color(0, 0, 0, 65));
        g.fillOval(sx - r + 6, sy - r + 6, r * 2, r * 2);

        // Outer canopy
        g.setColor(outerColor);
        g.fillOval(sx - r, sy - r, r * 2, r * 2);

        // Inner highlight canopy
        int ir = (int) (r * 0.65);
        g.setColor(innerColor);
        g.fillOval(sx - ir - 2, sy - ir - 2, ir * 2, ir * 2);
    }

    public double getX() { return x; }
    public double getY() { return y; }
    public int getRadius() { return radius; }
}
