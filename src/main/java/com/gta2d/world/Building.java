package com.gta2d.world;

import com.gta2d.core.Camera;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Represents a city building with a GTA-1 style 2.5D roof and optional enterable interior.
 */
public class Building {
    public enum Kind {
        BANK, STORE, JEWELRY, RESTAURANT, POLICE_STATION, HOSPITAL, SAFEHOUSE, HOUSE, HIDEOUT, DECOR
    }

    private final String name;
    private final Kind kind;
    private final int tileX;
    private final int tileY;
    private final int tileW;
    private final int tileH;
    private final boolean enterable;
    private final int doorTileX;
    private final int doorTileY;
    private final Color roofColor;
    private final Color wallColor;
    private final Color floorColor;
    private final double heightFactor;

    private final List<LootSpot> lootSpots = new ArrayList<>();
    private double roofAlpha = 1.0;
    private double alarmTimer = 0.0;

    public Building(String name, Kind kind, int tileX, int tileY, int tileW, int tileH,
                    boolean enterable, int doorTileX, int doorTileY,
                    Color roofColor, Color wallColor, Color floorColor, double heightFactor) {
        this.name = name;
        this.kind = kind;
        this.tileX = tileX;
        this.tileY = tileY;
        this.tileW = tileW;
        this.tileH = tileH;
        this.enterable = enterable;
        this.doorTileX = doorTileX;
        this.doorTileY = doorTileY;
        this.roofColor = roofColor;
        this.wallColor = wallColor;
        this.floorColor = floorColor;
        this.heightFactor = heightFactor;
    }

    public void addLootSpot(LootSpot spot) {
        lootSpots.add(spot);
    }

    public boolean containsWorldPoint(double wx, double wy, int tileSize) {
        double x0 = tileX * tileSize;
        double y0 = tileY * tileSize;
        double x1 = (tileX + tileW) * tileSize;
        double y1 = (tileY + tileH) * tileSize;
        return wx >= x0 && wx <= x1 && wy >= y0 && wy <= y1;
    }

    public void update(double dt, double playerX, double playerY, int tileSize) {
        boolean playerInside = enterable && containsWorldPoint(playerX, playerY, tileSize);
        double targetAlpha = playerInside ? 0.10 : 1.0;
        roofAlpha += (targetAlpha - roofAlpha) * Math.min(1.0, dt * 10.0);

        if (alarmTimer > 0) {
            alarmTimer = Math.max(0, alarmTimer - dt);
        }
        for (LootSpot spot : lootSpots) {
            spot.update(dt);
        }
    }

    public void triggerAlarm(double duration) {
        this.alarmTimer = Math.max(this.alarmTimer, duration);
    }

    public void renderInteriorDetails(Graphics2D g, double camX, double camY, int tileSize) {
        if (!enterable) return;
        for (LootSpot spot : lootSpots) {
            spot.render(g, camX, camY);
        }
        if (alarmTimer > 0 && ((int) (alarmTimer * 6) % 2 == 0)) {
            int x = tileX * tileSize - (int) camX;
            int y = tileY * tileSize - (int) camY;
            g.setColor(new Color(255, 30, 30, 45));
            g.fillRect(x, y, tileW * tileSize, tileH * tileSize);
        }
    }

    /**
     * Renders GTA 1-style 2.5D extruded building walls and roof.
     */
    public void render25D(Graphics2D g, Camera cam, int tileSize) {
        if (roofAlpha < 0.03) return;

        double bx = tileX * tileSize;
        double by = tileY * tileSize;
        double bw = tileW * tileSize;
        double bh = tileH * tileSize;

        if (bx + bw < cam.getX() - 180 || bx > cam.getX() + cam.getViewWidth() + 180
         || by + bh < cam.getY() - 180 || by > cam.getY() + cam.getViewHeight() + 180) {
            return;
        }

        double cx = bx + bw / 2.0;
        double cy = by + bh / 2.0;
        double dx = (cx - cam.getCenterX()) * heightFactor;
        double dy = (cy - cam.getCenterY()) * heightFactor;

        int sx = (int) (bx - cam.getRenderX());
        int sy = (int) (by - cam.getRenderY());
        int sw = (int) bw;
        int sh = (int) bh;

        int rx = (int) (sx + dx);
        int ry = (int) (sy + dy);

        Composite oldComp = g.getComposite();
        if (roofAlpha < 0.99) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) roofAlpha));
        }

        // Draw visible extruded side walls
        Color darkerWall = wallColor.darker();
        if (dx > 0) {
            // Left wall visible
            g.setColor(darkerWall);
            g.fillPolygon(new int[]{sx, rx, rx, sx}, new int[]{sy, ry, ry + sh, sy + sh}, 4);
        } else if (dx < 0) {
            // Right wall visible
            g.setColor(darkerWall);
            g.fillPolygon(new int[]{sx + sw, rx + sw, rx + sw, sx + sw}, new int[]{sy, ry, ry + sh, sy + sh}, 4);
        }
        if (dy > 0) {
            // Top wall visible
            g.setColor(wallColor);
            g.fillPolygon(new int[]{sx, sx + sw, rx + sw, rx}, new int[]{sy, sy, ry, ry}, 4);
        } else if (dy < 0) {
            // Bottom wall visible
            g.setColor(wallColor);
            g.fillPolygon(new int[]{sx, sx + sw, rx + sw, rx}, new int[]{sy + sh, sy + sh, ry + sh, ry + sh}, 4);
        }

        // Roof surface
        g.setColor(roofColor);
        g.fillRect(rx, ry, sw, sh);
        g.setColor(roofColor.brighter());
        g.setStroke(new BasicStroke(2f));
        g.drawRect(rx + 4, ry + 4, sw - 8, sh - 8);
        g.setStroke(new BasicStroke(1f));
        g.setColor(Color.BLACK);
        g.drawRect(rx, ry, sw, sh);

        // Building sign on roof
        if (kind != Kind.DECOR) {
            g.setFont(new Font("SansSerif", Font.BOLD, 14));
            FontMetrics fm = g.getFontMetrics();
            int tw = fm.stringWidth(name);
            int tx = rx + (sw - tw) / 2;
            int ty = ry + sh / 2 + 5;
            g.setColor(new Color(0, 0, 0, 150));
            g.fillRoundRect(tx - 6, ty - 14, tw + 12, 20, 6, 6);
            g.setColor(kind == Kind.BANK || kind == Kind.JEWELRY || kind == Kind.STORE || kind == Kind.RESTAURANT ? Color.YELLOW : Color.WHITE);
            g.drawString(name, tx, ty);
        }

        g.setComposite(oldComp);
    }

    public String getName() { return name; }
    public Kind getKind() { return kind; }
    public int getTileX() { return tileX; }
    public int getTileY() { return tileY; }
    public int getTileW() { return tileW; }
    public int getTileH() { return tileH; }
    public boolean isEnterable() { return enterable; }
    public int getDoorTileX() { return doorTileX; }
    public int getDoorTileY() { return doorTileY; }
    public Color getFloorColor() { return floorColor; }
    public List<LootSpot> getLootSpots() { return lootSpots; }
    public boolean isAlarmActive() { return alarmTimer > 0; }

    public double getCenterWorldX(int tileSize) { return (tileX + tileW / 2.0) * tileSize; }
    public double getCenterWorldY(int tileSize) { return (tileY + tileH / 2.0) * tileSize; }
    public boolean hasAvailableLoot() {
        for (LootSpot s : lootSpots) {
            if (s.isAvailable()) return true;
        }
        return false;
    }

    public boolean isShop() {
        return kind == Kind.STORE || kind == Kind.JEWELRY || kind == Kind.HOSPITAL;
    }
}
