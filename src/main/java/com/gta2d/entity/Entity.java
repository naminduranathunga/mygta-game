package com.gta2d.entity;

/**
 * Base class for all dynamic world actors.
 */
public abstract class Entity {
    protected double x;
    protected double y;
    protected double vx;
    protected double vy;
    protected double angle;
    protected double radius;
    protected double hp;
    protected double maxHp;
    protected boolean alive = true;

    protected Entity(double x, double y, double radius, double maxHp) {
        this.x = x;
        this.y = y;
        this.radius = radius;
        this.maxHp = maxHp;
        this.hp = maxHp;
    }

    public void damage(double amount) {
        if (!alive) return;
        hp -= amount;
        if (hp <= 0) {
            hp = 0;
            alive = false;
        }
    }

    public double getX() { return x; }
    public double getY() { return y; }
    public double getVx() { return vx; }
    public double getVy() { return vy; }
    public double getAngle() { return angle; }
    public double getRadius() { return radius; }
    public double getHp() { return hp; }
    public double getMaxHp() { return maxHp; }
    public boolean isAlive() { return alive; }

    public void setPosition(double x, double y) {
        this.x = x;
        this.y = y;
    }

    public void setAngle(double angle) {
        this.angle = angle;
    }
}
