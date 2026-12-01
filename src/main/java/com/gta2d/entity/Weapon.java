package com.gta2d.entity;

/**
 * Player and NPC weapon definitions.
 */
public enum Weapon {
    FISTS("Fists", 30, 0.35, 0, 1, 0.0, 48, false),
    PISTOL("Pistol", 35, 0.28, 860, 1, 0.04, 540, true),
    SHOTGUN("Shotgun", 22, 0.72, 740, 6, 0.24, 340, true),
    SMG("SMG", 19, 0.09, 900, 1, 0.11, 560, true);

    public final String displayName;
    public final double damage;
    public final double cooldown;
    public final double projectileSpeed;
    public final int pellets;
    public final double spreadRadians;
    public final double range;
    public final boolean usesAmmo;

    Weapon(String displayName, double damage, double cooldown, double projectileSpeed,
           int pellets, double spreadRadians, double range, boolean usesAmmo) {
        this.displayName = displayName;
        this.damage = damage;
        this.cooldown = cooldown;
        this.projectileSpeed = projectileSpeed;
        this.pellets = pellets;
        this.spreadRadians = spreadRadians;
        this.range = range;
        this.usesAmmo = usesAmmo;
    }
}
