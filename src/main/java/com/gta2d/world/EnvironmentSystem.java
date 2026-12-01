package com.gta2d.world;

import com.gta2d.core.Camera;
import com.gta2d.entity.Vehicle;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.util.List;
import java.util.Random;

/**
 * Manages the 24-hour day/night cycle, dynamic weather (Clear, Rain, Storm, Fog),
 * streetlights, and vehicle headlights.
 */
public class EnvironmentSystem {
    public enum Weather {
        CLEAR("Clear"),
        RAIN("Rain"),
        STORM("Storm"),
        FOG("Fog");

        public final String displayName;

        Weather(String displayName) {
            this.displayName = displayName;
        }
    }

    private static final int RAIN_COUNT = 130;
    private final Random rng = new Random();
    private final double[] rainX = new double[RAIN_COUNT];
    private final double[] rainY = new double[RAIN_COUNT];

    private double timeOfDay = 10.0; // 0.0 .. 24.0
    private Weather weather = Weather.CLEAR;
    private double weatherTimer = 50.0;
    private double lightningAlpha = 0.0;

    public EnvironmentSystem() {
        for (int i = 0; i < RAIN_COUNT; i++) {
            rainX[i] = rng.nextDouble() * 1400;
            rainY[i] = rng.nextDouble() * 800;
        }
    }

    public void update(double dt, int viewW, int viewH) {
        // Advance 24h cycle: 1 game minute = 1 real second (1/60 hour per second)
        timeOfDay = (timeOfDay + dt / 60.0) % 24.0;

        weatherTimer -= dt;
        if (weatherTimer <= 0) {
            weatherTimer = 45.0 + rng.nextDouble() * 35.0;
            Weather[] all = Weather.values();
            weather = all[rng.nextInt(all.length)];
        }

        if (weather == Weather.RAIN || weather == Weather.STORM) {
            double speedY = weather == Weather.STORM ? 760 : 560;
            double speedX = weather == Weather.STORM ? -210 : -110;
            for (int i = 0; i < RAIN_COUNT; i++) {
                rainX[i] += speedX * dt;
                rainY[i] += speedY * dt;
                if (rainY[i] > viewH) {
                    rainY[i] = -10;
                    rainX[i] = rng.nextDouble() * (viewW + 200);
                }
                if (rainX[i] < -20) {
                    rainX[i] += viewW + 100;
                }
            }
        }

        if (weather == Weather.STORM) {
            if (lightningAlpha > 0) {
                lightningAlpha = Math.max(0, lightningAlpha - dt * 2.5);
            } else if (rng.nextDouble() < dt * 0.12) {
                lightningAlpha = 0.65;
            }
        } else {
            lightningAlpha = 0;
        }
    }

    public double getDarknessAlpha() {
        // Midday (9..17) = 0.0; Night (21..4) = 0.58; smooth transitions
        if (timeOfDay >= 9.0 && timeOfDay <= 17.0) return 0.0;
        if (timeOfDay >= 21.0 || timeOfDay <= 4.0) return 0.58;
        if (timeOfDay > 17.0 && timeOfDay < 21.0) {
            return 0.58 * ((timeOfDay - 17.0) / 4.0);
        }
        // 4..9 dawn
        return 0.58 * (1.0 - (timeOfDay - 4.0) / 5.0);
    }

    public double getRoadGripMultiplier() {
        return (weather == Weather.RAIN || weather == Weather.STORM) ? 0.72 : 1.0;
    }

    public boolean isNight() {
        return getDarknessAlpha() > 0.25;
    }

    public String getFormattedTime() {
        int h = (int) timeOfDay;
        int m = (int) ((timeOfDay - h) * 60);
        return String.format("%02d:%02d", h, m);
    }

    public void renderAtmosphere(Graphics2D g, int w, int h, Camera cam, CityMap map, List<Vehicle> vehicles) {
        double dark = getDarknessAlpha();

        // Ambient day/night tint
        if (dark > 0.01) {
            int alpha = (int) (dark * 255);
            Color tint = (timeOfDay >= 17.0 && timeOfDay <= 19.5) || (timeOfDay >= 5.0 && timeOfDay <= 7.5)
                    ? new Color(35, 22, 48, alpha)
                    : new Color(8, 12, 28, alpha);
            g.setColor(tint);
            g.fillRect(0, 0, w, h);

            // Warm streetlight pools
            double camX = cam.getRenderX();
            double camY = cam.getRenderY();
            for (double[] sl : map.getStreetLights()) {
                if (cam.isVisible(sl[0], sl[1], 100)) {
                    int sx = (int) (sl[0] - camX);
                    int sy = (int) (sl[1] - camY);
                    g.setColor(new Color(255, 220, 120, (int) (dark * 95)));
                    g.fillOval(sx - 68, sy - 68, 136, 136);
                }
            }

            // Vehicle headlight beams
            for (Vehicle v : vehicles) {
                if (v.isExploded() || v.getDriver() == null) continue;
                if (!cam.isVisible(v.getX(), v.getY(), 220)) continue;
                drawHeadlights(g, v, camX, camY, dark);
            }
        }

        // Fog overlay
        if (weather == Weather.FOG) {
            g.setColor(new Color(195, 205, 215, 68));
            g.fillRect(0, 0, w, h);
        }

        // Rain / Storm streaks
        if (weather == Weather.RAIN || weather == Weather.STORM) {
            g.setColor(new Color(180, 210, 255, 115));
            int dx = weather == Weather.STORM ? -6 : -3;
            int dy = weather == Weather.STORM ? 18 : 13;
            for (int i = 0; i < RAIN_COUNT; i++) {
                int rx = (int) rainX[i];
                int ry = (int) rainY[i];
                g.drawLine(rx, ry, rx + dx, ry + dy);
            }
        }

        // Lightning flash
        if (lightningAlpha > 0.01) {
            g.setColor(new Color(235, 245, 255, (int) (lightningAlpha * 180)));
            g.fillRect(0, 0, w, h);
        }
    }

    private void drawHeadlights(Graphics2D g, Vehicle v, double camX, double camY, double dark) {
        double frontX = v.getX() + Math.cos(v.getAngle()) * (v.getType().length * 0.5) - camX;
        double frontY = v.getY() + Math.sin(v.getAngle()) * (v.getType().length * 0.5) - camY;
        double a1 = v.getAngle() - 0.30;
        double a2 = v.getAngle() + 0.30;
        double reach = 195.0;

        Polygon cone = new Polygon();
        cone.addPoint((int) frontX, (int) frontY);
        cone.addPoint((int) (frontX + Math.cos(a1) * reach), (int) (frontY + Math.sin(a1) * reach));
        cone.addPoint((int) (frontX + Math.cos(a2) * reach), (int) (frontY + Math.sin(a2) * reach));

        g.setColor(new Color(255, 248, 195, (int) (dark * 90)));
        g.fillPolygon(cone);
    }

    public Weather getWeather() { return weather; }
    public void setWeather(Weather w) { this.weather = w; }
    public double getTimeOfDay() { return timeOfDay; }
    public void setTimeOfDay(double hour) { this.timeOfDay = ((hour % 24.0) + 24.0) % 24.0; }
}
