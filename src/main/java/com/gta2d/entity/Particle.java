package com.gta2d.entity;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.Graphics2D;

/**
 * Lightweight visual particle or floating text popup.
 */
public class Particle {
    private double x;
    private double y;
    private double vx;
    private double vy;
    private double life;
    private final double maxLife;
    private final double size;
    private final Color color;
    private final String text;

    public Particle(double x, double y, double vx, double vy, double life, double size, Color color) {
        this.x = x;
        this.y = y;
        this.vx = vx;
        this.vy = vy;
        this.life = life;
        this.maxLife = life;
        this.size = size;
        this.color = color;
        this.text = null;
    }

    public Particle(double x, double y, String text, Color color) {
        this.x = x;
        this.y = y;
        this.vx = 0;
        this.vy = -36;
        this.life = 1.25;
        this.maxLife = 1.25;
        this.size = 14;
        this.color = color;
        this.text = text;
    }

    public void update(double dt) {
        x += vx * dt;
        y += vy * dt;
        if (text == null) {
            vx *= Math.exp(-4.0 * dt);
            vy *= Math.exp(-4.0 * dt);
        }
        life -= dt;
    }

    public boolean isAlive() { return life > 0; }

    public void render(Graphics2D g, double camX, double camY) {
        if (!isAlive()) return;
        float alpha = (float) Math.max(0.0, Math.min(1.0, life / maxLife));
        Composite old = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        int sx = (int) (x - camX);
        int sy = (int) (y - camY);

        if (text != null) {
            g.setFont(new Font("SansSerif", Font.BOLD, (int) size));
            g.setColor(Color.BLACK);
            g.drawString(text, sx + 1, sy + 1);
            g.setColor(color);
            g.drawString(text, sx, sy);
        } else {
            g.setColor(color);
            int r = (int) Math.max(2, size);
            g.fillOval(sx - r / 2, sy - r / 2, r, r);
        }
        g.setComposite(old);
    }
}
