package com.gta2d.entity;

import com.gta2d.world.CityMap;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.util.EnumMap;
import java.util.Map;

/**
 * The player character: handles on-foot movement, weapons, armor, cash, and vehicle occupancy.
 */
public class Player extends Entity {
    public static final double WALK_SPEED = 185.0;
    public static final double SPRINT_SPEED = 255.0;

    private double armor = 50.0;
    private final double maxArmor = 100.0;
    private int cash = 500;
    private int kills = 0;

    private Weapon currentWeapon = Weapon.PISTOL;
    private final Map<Weapon, Integer> ammo = new EnumMap<>(Weapon.class);
    private boolean unlimitedHealth = false;
    private boolean unlimitedAmmo = false;
    private double attackCooldown = 0.0;

    private Vehicle currentVehicle = null;
    private Vehicle ridingBus = null;
    private boolean hidden = false;

    public Player(double x, double y) {
        super(x, y, 13, 100.0);
        resetLoadout();
    }

    public void resetLoadout() {
        hp = maxHp;
        alive = true;
        armor = 50.0;
        currentWeapon = Weapon.PISTOL;
        ammo.put(Weapon.PISTOL, 60);
        ammo.put(Weapon.SHOTGUN, 16);
        ammo.put(Weapon.SMG, 90);
    }

    public void respawn(double spawnX, double spawnY) {
        this.x = spawnX;
        this.y = spawnY;
        this.vx = 0;
        this.vy = 0;
        this.currentVehicle = null;
        this.ridingBus = null;
        this.hidden = false;
        this.cash = Math.max(0, this.cash - Math.min(500, this.cash / 5));
        resetLoadout();
    }

    public void updateOnFoot(double dt, double moveX, double moveY, boolean sprinting,
                             double aimWorldX, double aimWorldY, CityMap map) {
        if (attackCooldown > 0) {
            attackCooldown = Math.max(0, attackCooldown - dt);
        }
        if (currentVehicle != null) {
            this.x = currentVehicle.getX();
            this.y = currentVehicle.getY();
            this.angle = currentVehicle.getAngle();
            return;
        }
        if (ridingBus != null) {
            this.x = ridingBus.getX();
            this.y = ridingBus.getY();
            this.angle = ridingBus.getAngle();
            return;
        }
        if (hidden) {
            vx = 0;
            vy = 0;
            return;
        }

        double len = Math.hypot(moveX, moveY);
        double speed = sprinting ? SPRINT_SPEED : WALK_SPEED;
        if (len > 0.001) {
            vx = (moveX / len) * speed;
            vy = (moveY / len) * speed;
        } else {
            vx = 0;
            vy = 0;
        }

        double[] pos = {x + vx * dt, y + vy * dt};
        map.resolveCircleCollision(pos, radius, false);
        x = pos[0];
        y = pos[1];

        angle = Math.atan2(aimWorldY - y, aimWorldX - x);
    }

    @Override
    public void damage(double amount) {
        if (!alive || amount <= 0 || unlimitedHealth) return;
        double remaining = amount;
        if (armor > 0) {
            double absorbed = Math.min(armor, amount * 0.65);
            armor -= absorbed;
            remaining -= absorbed;
        }
        super.damage(remaining);
    }

    public void heal(double amount) {
        hp = Math.min(maxHp, hp + amount);
    }

    public void addArmor(double amount) {
        armor = Math.min(maxArmor, armor + amount);
    }

    public void addCash(int amount) {
        cash += amount;
    }

    public void addAmmo(Weapon w, int amount) {
        if (!w.usesAmmo) return;
        ammo.put(w, ammo.getOrDefault(w, 0) + amount);
    }

    public int getAmmo(Weapon w) {
        if (!w.usesAmmo) return -1;
        return ammo.getOrDefault(w, 0);
    }

    public boolean canFire() {
        if (currentVehicle != null || attackCooldown > 0) return false;
        if (!currentWeapon.usesAmmo || unlimitedAmmo) return true;
        return getAmmo(currentWeapon) > 0;
    }

    public void consumeShot() {
        attackCooldown = currentWeapon.cooldown;
        if (currentWeapon.usesAmmo && !unlimitedAmmo) {
            ammo.put(currentWeapon, Math.max(0, getAmmo(currentWeapon) - 1));
        }
    }

    public void setUnlimitedHealth(boolean unlimitedHealth) { this.unlimitedHealth = unlimitedHealth; }
    public boolean isUnlimitedHealth() { return unlimitedHealth; }
    public void setUnlimitedAmmo(boolean unlimitedAmmo) { this.unlimitedAmmo = unlimitedAmmo; }
    public boolean isUnlimitedAmmo() { return unlimitedAmmo; }

    public void switchWeapon(Weapon w) {
        this.currentWeapon = w;
    }

    public void render(Graphics2D g, double camX, double camY) {
        if (currentVehicle != null || ridingBus != null || !alive) return;

        AffineTransform old = g.getTransform();
        g.translate(x - camX, y - camY);
        g.rotate(angle);

        // Shadow
        g.setColor(new Color(0, 0, 0, 80));
        g.fillOval(-11, -11, 24, 24);

        // Shoulders / jacket
        g.setColor(new Color(40, 125, 220));
        g.fillRoundRect(-9, -12, 16, 24, 8, 8);
        g.setColor(Color.BLACK);
        g.drawRoundRect(-9, -12, 16, 24, 8, 8);

        // Weapon barrel if armed
        if (currentWeapon != Weapon.FISTS) {
            g.setColor(new Color(45, 45, 50));
            int barrelLen = currentWeapon == Weapon.PISTOL ? 12 : 17;
            g.fillRect(6, 2, barrelLen, 4);
        }

        // Head
        g.setColor(new Color(235, 195, 155));
        g.fillOval(-7, -7, 14, 14);
        g.setColor(Color.BLACK);
        g.drawOval(-7, -7, 14, 14);

        g.setTransform(old);
    }

    public double getArmor() { return armor; }
    public double getMaxArmor() { return maxArmor; }
    public int getCash() { return cash; }
    public int getKills() { return kills; }
    public void incrementKills() { kills++; }
    public Weapon getCurrentWeapon() { return currentWeapon; }
    public Vehicle getCurrentVehicle() { return currentVehicle; }
    public void setCurrentVehicle(Vehicle v) { this.currentVehicle = v; }
    public Vehicle getRidingBus() { return ridingBus; }
    public void setRidingBus(Vehicle b) { this.ridingBus = b; }
    public boolean isHidden() { return hidden; }
    public void setHidden(boolean hidden) { this.hidden = hidden; }
    public boolean spendCash(int amount) {
        if (cash < amount) return false;
        cash -= amount;
        return true;
    }
}
