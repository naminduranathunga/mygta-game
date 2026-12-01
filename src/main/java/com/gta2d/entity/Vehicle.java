package com.gta2d.entity;

import com.gta2d.world.CityMap;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;

/**
 * Top-down arcade vehicle with drift physics, damage, sirens, and explosion state.
 */
public class Vehicle extends Entity {
    public enum CarType {
        SEDAN("Sedan", 380, 440, 3.0, 5.5, 160, 46, 24, new Color(185, 60, 60)),
        SPORTS("Sports Car", 510, 560, 3.4, 4.2, 130, 46, 23, new Color(235, 185, 35)),
        TAXI("Taxi", 390, 450, 3.1, 5.5, 165, 46, 24, new Color(240, 200, 40)),
        TRUCK("Armored Van", 300, 320, 2.2, 6.2, 280, 58, 28, new Color(85, 115, 95)),
        POLICE("Police Cruiser", 460, 520, 3.3, 5.2, 190, 48, 24, new Color(35, 50, 85)),
        BUS("City Bus", 275, 240, 1.9, 6.0, 360, 74, 30, new Color(45, 130, 205));

        public final String displayName;
        public final double maxSpeed;
        public final double accel;
        public final double turnRate;
        public final double lateralGrip;
        public final double maxHp;
        public final int length;
        public final int width;
        public final Color color;

        CarType(String displayName, double maxSpeed, double accel, double turnRate,
                double lateralGrip, double maxHp, int length, int width, Color color) {
            this.displayName = displayName;
            this.maxSpeed = maxSpeed;
            this.accel = accel;
            this.turnRate = turnRate;
            this.lateralGrip = lateralGrip;
            this.maxHp = maxHp;
            this.length = length;
            this.width = width;
            this.color = color;
        }
    }

    private final CarType type;
    private final Color customColor;
    private Entity driver;
    private boolean sirensOn = false;
    private double sirenPhase = 0;
    private boolean braking = false;
    private boolean exploded = false;
    private boolean explosionHandled = false;
    private double lastImpactSpeed = 0;

    public Vehicle(CarType type, double x, double y, double angle) {
        this(type, x, y, angle, type.color);
    }

    public Vehicle(CarType type, double x, double y, double angle, Color customColor) {
        super(x, y, Math.max(type.length, type.width) * 0.42, type.maxHp);
        this.type = type;
        this.angle = angle;
        this.customColor = customColor;
    }

    public double updatePhysics(double dt, double throttle, double steer, boolean handbrake, CityMap map) {
        return updatePhysics(dt, throttle, steer, handbrake, map, 1.0);
    }

    /**
     * Updates vehicle physics with weather grip multiplier. Returns wall impact speed on hard collision.
     */
    public double updatePhysics(double dt, double throttle, double steer, boolean handbrake,
                                CityMap map, double gripMultiplier) {
        lastImpactSpeed = 0;
        if (exploded) {
            vx *= Math.exp(-5.0 * dt);
            vy *= Math.exp(-5.0 * dt);
            return 0;
        }

        braking = throttle < -0.1 || handbrake;
        if (sirensOn) {
            sirenPhase += dt * 10.0;
        }

        double cos = Math.cos(angle);
        double sin = Math.sin(angle);

        double forwardSpeed = vx * cos + vy * sin;
        double lateralSpeed = -vx * sin + vy * cos;

        // Acceleration / reverse
        if (Math.abs(throttle) > 0.01) {
            forwardSpeed += throttle * type.accel * dt;
        } else {
            forwardSpeed *= Math.exp(-1.6 * dt);
        }

        if (handbrake) {
            forwardSpeed *= Math.exp(-2.8 * dt);
        }

        // Clamp forward/reverse speed
        forwardSpeed = Math.max(-type.maxSpeed * 0.45, Math.min(type.maxSpeed, forwardSpeed));

        // Steering scales with speed and flips in reverse
        double speedFactor = Math.min(1.0, Math.abs(forwardSpeed) / 130.0);
        double dirSign = forwardSpeed >= -5 ? 1.0 : -1.0;
        double steerMult = handbrake ? 1.35 : 1.0;
        angle += steer * type.turnRate * speedFactor * dirSign * steerMult * dt;

        // Lateral friction (less grip when handbraking or in rain -> drift)
        double grip = (handbrake ? type.lateralGrip * 0.35 : type.lateralGrip) * gripMultiplier;
        lateralSpeed *= Math.exp(-grip * dt);

        // Reconstruct velocity
        double nCos = Math.cos(angle);
        double nSin = Math.sin(angle);
        vx = nCos * forwardSpeed - nSin * lateralSpeed;
        vy = nSin * forwardSpeed + nCos * lateralSpeed;

        double prevSpeed = Math.hypot(vx, vy);
        double[] pos = {x + vx * dt, y + vy * dt};
        boolean hitWall = map.resolveCircleCollision(pos, radius, true);
        x = pos[0];
        y = pos[1];

        if (hitWall) {
            lastImpactSpeed = prevSpeed;
            vx *= -0.32;
            vy *= -0.32;
            if (prevSpeed > 130) {
                damage((prevSpeed - 110) * 0.14);
            }
        }

        if (driver != null) {
            driver.setPosition(x, y);
            driver.setAngle(angle);
        }

        if (!alive && !exploded) {
            exploded = true;
            sirensOn = false;
        }
        return lastImpactSpeed;
    }

    public double getSpeed() {
        return Math.hypot(vx, vy);
    }

    public boolean consumeExplosionEvent() {
        if (exploded && !explosionHandled) {
            explosionHandled = true;
            return true;
        }
        return false;
    }

    public void render(Graphics2D g, double camX, double camY) {
        AffineTransform old = g.getTransform();
        g.translate(x - camX, y - camY);
        g.rotate(angle);

        int l = type.length;
        int w = type.width;

        // Drop shadow
        g.setColor(new Color(0, 0, 0, 85));
        g.fillRoundRect(-l / 2 + 4, -w / 2 + 4, l, w, 8, 8);

        // Body
        Color body = exploded ? new Color(42, 42, 45) : customColor;
        g.setColor(body);
        g.fillRoundRect(-l / 2, -w / 2, l, w, 8, 8);

        // Police white doors
        if (type == CarType.POLICE && !exploded) {
            g.setColor(Color.WHITE);
            g.fillRect(-l / 6, -w / 2 + 1, l / 3, w - 2);
        } else if (type == CarType.TAXI && !exploded) {
            g.setColor(Color.BLACK);
            g.fillRect(-5, -4, 10, 8);
        }

        // Windshield & rear window
        g.setColor(exploded ? new Color(25, 25, 28) : new Color(40, 60, 85));
        g.fillRoundRect(l / 8, -w / 2 + 3, l / 5, w - 6, 4, 4);
        g.fillRoundRect(-l / 3, -w / 2 + 4, l / 7, w - 8, 3, 3);

        // Outline
        g.setColor(Color.BLACK);
        g.drawRoundRect(-l / 2, -w / 2, l, w, 8, 8);

        if (!exploded) {
            // Headlights
            g.setColor(new Color(255, 250, 180));
            g.fillRect(l / 2 - 3, -w / 2 + 3, 3, 5);
            g.fillRect(l / 2 - 3, w / 2 - 8, 3, 5);

            // Brake lights
            if (braking || driver != null) {
                g.setColor(braking ? Color.RED : new Color(150, 20, 20));
                g.fillRect(-l / 2, -w / 2 + 3, 3, 5);
                g.fillRect(-l / 2, w / 2 - 8, 3, 5);
            }

            // Police siren lightbar
            if (type == CarType.POLICE) {
                boolean redPhase = ((int) sirenPhase % 2 == 0);
                g.setColor(sirensOn && redPhase ? Color.RED : new Color(120, 20, 20));
                g.fillRect(-3, -w / 2 + 3, 6, w / 2 - 3);
                g.setColor(sirensOn && !redPhase ? new Color(60, 140, 255) : new Color(20, 45, 110));
                g.fillRect(-3, 0, 6, w / 2 - 3);

                if (sirensOn) {
                    g.setColor(redPhase ? new Color(255, 40, 40, 55) : new Color(40, 120, 255, 55));
                    g.fillOval(-28, -28, 56, 56);
                }
            }
        }

        g.setTransform(old);
    }

    public CarType getType() { return type; }
    public Entity getDriver() { return driver; }
    public void setDriver(Entity driver) { this.driver = driver; }
    public boolean isSirensOn() { return sirensOn; }
    public void setSirensOn(boolean sirensOn) { this.sirensOn = sirensOn; }
    public boolean isExploded() { return exploded; }
}
