package com.gta2d.entity;

import com.gta2d.world.Building;
import com.gta2d.world.CityMap;
import com.gta2d.world.EnvironmentSystem;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.util.Random;

/**
 * Non-player character with personalities, dialogue, home ownership, and combat AI.
 */
public class NPC extends Entity {
    public enum Role {
        CIVILIAN(75, 95, new Color(185, 140, 100), Weapon.FISTS),
        CLERK(70, 85, new Color(210, 185, 70), Weapon.FISTS),
        GUARD(110, 140, new Color(75, 85, 105), Weapon.PISTOL),
        POLICE(115, 165, new Color(35, 75, 165), Weapon.PISTOL),
        SWAT(175, 175, new Color(35, 40, 48), Weapon.SMG),
        THUG(95, 150, new Color(155, 50, 65), Weapon.PISTOL);

        public final double maxHp;
        public final double speed;
        public final Color shirtColor;
        public final Weapon defaultWeapon;

        Role(double maxHp, double speed, Color shirtColor, Weapon defaultWeapon) {
            this.maxHp = maxHp;
            this.speed = speed;
            this.shirtColor = shirtColor;
            this.defaultWeapon = defaultWeapon;
        }
    }

    public enum Personality {
        FRIENDLY, TIMID, GRUMPY, GREEDY, HOSTILE
    }

    public enum State {
        IDLE, WANDER, FLEE, CHASE, ATTACK, DEAD
    }

    private static final Random RNG = new Random();
    private static final String[] NAMES = {"Alex", "Maya", "Leo", "Sam", "Elena", "Marco", "Nina", "Tariq", "Chloe", "Zane"};

    private final Role role;
    private final Weapon weapon;
    private final Personality personality;
    private final String name;
    private Building homeBuilding;

    private State state;
    private double stateTimer = 0;
    private double shootCooldown = 0;
    private double deadTimer = 0;
    private Vehicle drivingVehicle = null;
    private double targetX;
    private double targetY;

    private String speechText = null;
    private double speechTimer = 0;
    private boolean hostileTowardPlayer = false;
    private static boolean globalEveryoneHatesMe = false;
    private static boolean globalEveryoneLovesMe = false;

    public static void setGlobalAggression(boolean everyoneHatesMe, boolean everyoneLovesMe) {
        globalEveryoneHatesMe = everyoneHatesMe;
        globalEveryoneLovesMe = everyoneLovesMe;
    }
    private boolean targetedBy911 = false;
    private boolean restaurantManager = false;

    public NPC(Role role, double x, double y, Weapon weaponOverride) {
        this(role, x, y, weaponOverride, randomPersonality(role), NAMES[RNG.nextInt(NAMES.length)]);
    }

    public NPC(Role role, double x, double y, Weapon weaponOverride, Personality personality, String name) {
        super(x, y, 12, role.maxHp);
        this.role = role;
        this.weapon = weaponOverride != null ? weaponOverride : role.defaultWeapon;
        this.personality = personality;
        this.name = name;
        this.state = (role == Role.CLERK) ? State.IDLE : State.WANDER;
        this.angle = RNG.nextDouble() * Math.PI * 2;
        this.targetX = x;
        this.targetY = y;
        if (role == Role.THUG || personality == Personality.HOSTILE) {
            this.hostileTowardPlayer = true;
        }
    }

    private static Personality randomPersonality(Role role) {
        if (role == Role.THUG) return Personality.HOSTILE;
        if (role == Role.POLICE || role == Role.SWAT || role == Role.GUARD) return Personality.GRUMPY;
        Personality[] civ = {Personality.FRIENDLY, Personality.TIMID, Personality.GRUMPY, Personality.GREEDY};
        return civ[RNG.nextInt(civ.length)];
    }

    public String interact(int wantedStars, boolean isNight, EnvironmentSystem.Weather weather) {
        if (!alive) return "";
        if (wantedStars > 0 && !isHostileLaw()) {
            say("Stay back! I don't want trouble with the cops!");
            alertFlee(x + 10, y + 10);
            return speechText;
        }
        String line = switch (personality) {
            case FRIENDLY -> {
                if (homeBuilding != null) yield "Hi, I'm " + name + "! Welcome near " + homeBuilding.getName() + ".";
                if (weather == EnvironmentSystem.Weather.RAIN || weather == EnvironmentSystem.Weather.STORM)
                    yield "Roads are slick in this " + weather.displayName.toLowerCase() + "!";
                yield isNight ? "Careful out at night—bus stops are safer!" : "Hey! Need supplies? Check any 24/7 or Pawn Shop [B].";
            }
            case TIMID -> {
                yield isNight ? "It's too dark... please don't mug me!" : "Whoa, you startled me! Just passing through.";
            }
            case GRUMPY -> {
                yield role == Role.POLICE ? "Move along, citizen." : "Watch where you're walking, pal!";
            }
            case GREEDY -> {
                yield "Psst... the Bank downtown has a huge vault. Or try the Safehouse to lay low.";
            }
            case HOSTILE -> {
                hostileTowardPlayer = true;
                yield "Empty your pockets right now!!";
            }
        };
        say(line);
        return line;
    }

    public void say(String text) {
        this.speechText = text;
        this.speechTimer = 3.5;
    }

    public boolean isHostileLaw() {
        return role == Role.POLICE || role == Role.SWAT || role == Role.GUARD;
    }

    public void alertFlee(double threatX, double threatY) {
        if (!alive || isHostileLaw() || hostileTowardPlayer) return;
        state = State.FLEE;
        stateTimer = 4.5;
        double away = Math.atan2(y - threatY, x - threatX);
        targetX = x + Math.cos(away) * 320;
        targetY = y + Math.sin(away) * 320;
    }

    public void updateFoot(double dt, CityMap map, double playerX, double playerY,
                           boolean playerWanted, boolean playerHidden, boolean isNight) {
        if (speechTimer > 0) {
            speechTimer = Math.max(0, speechTimer - dt);
            if (speechTimer <= 0) speechText = null;
        }
        if (!alive) {
            state = State.DEAD;
            deadTimer += dt;
            return;
        }
        if (drivingVehicle != null) return;

        if (shootCooldown > 0) {
            shootCooldown = Math.max(0, shootCooldown - dt);
        }

        double distToPlayer = Math.hypot(playerX - x, playerY - y);

        boolean effectiveHostile = !globalEveryoneLovesMe && (hostileTowardPlayer || globalEveryoneHatesMe);
        boolean lawAttack = !globalEveryoneLovesMe && isHostileLaw() && playerWanted;
        if (!playerHidden && (lawAttack || (effectiveHostile && distToPlayer < 420))) {
            boolean hasLos = distToPlayer < 480 && map.hasLineOfSight(x, y, playerX, playerY);
            if (hasLos && distToPlayer < weapon.range * 0.85) {
                state = State.ATTACK;
                angle = Math.atan2(playerY - y, playerX - x);
                vx = 0;
                vy = 0;
            } else {
                state = State.CHASE;
                if (effectiveHostile) {
                    targetX = playerX;
                    targetY = playerY;
                }
            }
        } else if (state == State.CHASE || state == State.ATTACK) {
            state = (role == Role.CLERK) ? State.IDLE : State.WANDER;
        }

        switch (state) {
            case IDLE -> {
                vx = 0;
                vy = 0;
            }
            case WANDER -> {
                stateTimer -= dt;
                if (stateTimer <= 0 || Math.hypot(targetX - x, targetY - y) < 20) {
                    stateTimer = 2.0 + RNG.nextDouble() * 3.0;
                    if (isNight && homeBuilding != null) {
                        targetX = homeBuilding.getCenterWorldX(CityMap.TILE_SIZE);
                        targetY = homeBuilding.getCenterWorldY(CityMap.TILE_SIZE);
                    } else {
                        double a = RNG.nextDouble() * Math.PI * 2;
                        targetX = x + Math.cos(a) * 180;
                        targetY = y + Math.sin(a) * 180;
                    }
                }
                moveToward(targetX, targetY, role.speed * 0.55, dt, map);
            }
            case FLEE -> {
                stateTimer -= dt;
                if (stateTimer <= 0) {
                    state = State.WANDER;
                }
                moveToward(targetX, targetY, role.speed * 1.45, dt, map);
            }
            case CHASE -> {
                moveToward(targetX, targetY, role.speed, dt, map);
            }
            case ATTACK, DEAD -> {}
        }
    }

    private void moveToward(double tx, double ty, double speed, double dt, CityMap map) {
        double dx = tx - x;
        double dy = ty - y;
        double d = Math.hypot(dx, dy);
        if (d > 2.0) {
            angle = Math.atan2(dy, dx);
            vx = (dx / d) * speed;
            vy = (dy / d) * speed;
            double[] pos = {x + vx * dt, y + vy * dt};
            boolean hit = map.resolveCircleCollision(pos, radius, false);
            x = pos[0];
            y = pos[1];
            if (hit && state == State.WANDER) {
                stateTimer = 0;
            }
        }
    }

    public boolean tryFireAtPlayer(double playerX, double playerY) {
        if (!alive || drivingVehicle != null || state != State.ATTACK || shootCooldown > 0) {
            return false;
        }
        shootCooldown = weapon.cooldown * 1.45;
        angle = Math.atan2(playerY - y, playerX - x);
        return true;
    }

    public void render(Graphics2D g, double camX, double camY) {
        if (drivingVehicle != null) return;
        int sx = (int) (x - camX);
        int sy = (int) (y - camY);

        if (!alive) {
            g.setColor(new Color(120, 20, 20, 150));
            g.fillOval(sx - 12, sy - 9, 24, 18);
            g.setColor(role.shirtColor.darker());
            g.fillOval(sx - 8, sy - 6, 16, 12);
            return;
        }

        AffineTransform old = g.getTransform();
        g.translate(sx, sy);
        g.rotate(angle);

        g.setColor(new Color(0, 0, 0, 70));
        g.fillOval(-10, -10, 21, 21);

        g.setColor(role.shirtColor);
        g.fillRoundRect(-8, -10, 15, 20, 6, 6);
        g.setColor(Color.BLACK);
        g.drawRoundRect(-8, -10, 15, 20, 6, 6);

        if (weapon != Weapon.FISTS) {
            g.setColor(Color.DARK_GRAY);
            g.fillRect(5, 2, 11, 3);
        }

        g.setColor(role == Role.SWAT ? new Color(30, 35, 42) : new Color(230, 190, 155));
        g.fillOval(-6, -6, 12, 12);
        g.setColor(Color.BLACK);
        g.drawOval(-6, -6, 12, 12);

        g.setTransform(old);

        // Speech bubble above NPC
        if (speechText != null && alive) {
            g.setFont(new Font("SansSerif", Font.BOLD, 11));
            FontMetrics fm = g.getFontMetrics();
            int tw = fm.stringWidth(speechText);
            int bx = sx - tw / 2 - 6;
            int by = sy - 34;
            g.setColor(new Color(255, 255, 240, 230));
            g.fillRoundRect(bx, by, tw + 12, 18, 8, 8);
            g.setColor(Color.BLACK);
            g.drawRoundRect(bx, by, tw + 12, 18, 8, 8);
            g.drawString(speechText, bx + 6, by + 13);
        }
    }

    public Role getRole() { return role; }
    public Weapon getWeapon() { return weapon; }
    public Personality getPersonality() { return personality; }
    public String getName() { return name; }
    public Building getHomeBuilding() { return homeBuilding; }
    public void setHomeBuilding(Building homeBuilding) { this.homeBuilding = homeBuilding; }
    public boolean isHostileTowardPlayer() { return hostileTowardPlayer; }
    public boolean isTargetedBy911() { return targetedBy911; }
    public void setTargetedBy911(boolean targetedBy911) { this.targetedBy911 = targetedBy911; }
    public boolean isRestaurantManager() { return restaurantManager; }
    public void setRestaurantManager(boolean restaurantManager) { this.restaurantManager = restaurantManager; }
    public State getState() { return state; }
    public double getDeadTimer() { return deadTimer; }
    public Vehicle getDrivingVehicle() { return drivingVehicle; }
    public void setDrivingVehicle(Vehicle v) { this.drivingVehicle = v; }
    public void setTarget(double tx, double ty) { this.targetX = tx; this.targetY = ty; }
}
