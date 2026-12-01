package com.gta2d.core;

import java.util.Random;

/**
 * Smooth top-down 2D camera with velocity look-ahead and screen shake.
 */
public class Camera {
    private double x;
    private double y;
    private int viewWidth;
    private int viewHeight;
    private double shakeIntensity;
    private double shakeOffsetX;
    private double shakeOffsetY;
    private final Random rng = new Random();

    public Camera(int viewWidth, int viewHeight) {
        this.viewWidth = viewWidth;
        this.viewHeight = viewHeight;
    }

    public void setViewportSize(int width, int height) {
        this.viewWidth = Math.max(1, width);
        this.viewHeight = Math.max(1, height);
    }

    public void centerOn(double worldX, double worldY, double worldW, double worldH) {
        this.x = worldX - viewWidth / 2.0;
        this.y = worldY - viewHeight / 2.0;
        clamp(worldW, worldH);
    }

    public void follow(double targetX, double targetY, double velX, double velY,
                       double dt, double worldW, double worldH) {
        double lookAheadX = velX * 0.18;
        double lookAheadY = velY * 0.18;
        double desiredX = targetX + lookAheadX - viewWidth / 2.0;
        double desiredY = targetY + lookAheadY - viewHeight / 2.0;

        double smooth = 1.0 - Math.exp(-8.0 * dt);
        x += (desiredX - x) * smooth;
        y += (desiredY - y) * smooth;
        clamp(worldW, worldH);

        if (shakeIntensity > 0.1) {
            shakeOffsetX = (rng.nextDouble() * 2.0 - 1.0) * shakeIntensity;
            shakeOffsetY = (rng.nextDouble() * 2.0 - 1.0) * shakeIntensity;
            shakeIntensity *= Math.exp(-10.0 * dt);
        } else {
            shakeIntensity = 0;
            shakeOffsetX = 0;
            shakeOffsetY = 0;
        }
    }

    private void clamp(double worldW, double worldH) {
        if (worldW <= viewWidth) {
            x = (worldW - viewWidth) / 2.0;
        } else {
            x = Math.max(0, Math.min(worldW - viewWidth, x));
        }
        if (worldH <= viewHeight) {
            y = (worldH - viewHeight) / 2.0;
        } else {
            y = Math.max(0, Math.min(worldH - viewHeight, y));
        }
    }

    public void addShake(double amount) {
        this.shakeIntensity = Math.min(24.0, this.shakeIntensity + amount);
    }

    public double getX() { return x; }
    public double getY() { return y; }
    public double getRenderX() { return x + shakeOffsetX; }
    public double getRenderY() { return y + shakeOffsetY; }
    public int getViewWidth() { return viewWidth; }
    public int getViewHeight() { return viewHeight; }

    public double getCenterX() { return x + viewWidth / 2.0; }
    public double getCenterY() { return y + viewHeight / 2.0; }

    public double screenToWorldX(int screenX) { return screenX + x; }
    public double screenToWorldY(int screenY) { return screenY + y; }

    public boolean isVisible(double wx, double wy, double margin) {
        return wx >= x - margin && wx <= x + viewWidth + margin
            && wy >= y - margin && wy <= y + viewHeight + margin;
    }
}
