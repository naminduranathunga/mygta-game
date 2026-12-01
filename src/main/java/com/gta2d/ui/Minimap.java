package com.gta2d.ui;

import com.gta2d.ai.DeliveryMissionManager;
import com.gta2d.entity.NPC;
import com.gta2d.entity.Player;
import com.gta2d.world.Building;
import com.gta2d.world.CityMap;
import com.gta2d.world.TileType;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Top-left radar minimap showing city streets, robbable buildings ($), player, and police.
 */
public class Minimap {
    private static final int SIZE = 160;
    private static final int SCALE = 2; // 80 tiles * 2 = 160px

    private final BufferedImage mapImage;

    public Minimap(CityMap map) {
        this.mapImage = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = mapImage.createGraphics();
        for (int y = 0; y < CityMap.MAP_TILES; y++) {
            for (int x = 0; x < CityMap.MAP_TILES; x++) {
                TileType t = map.getTile(x, y);
                Color c = switch (t) {
                    case ROAD_H, ROAD_V, INTERSECTION -> new Color(55, 58, 65);
                    case SIDEWALK, PARKING -> new Color(115, 115, 120);
                    case GRASS, GARDEN -> new Color(55, 115, 60);
                    case BUSH -> new Color(36, 85, 42);
                    case WATER -> new Color(40, 105, 170);
                    case BUILDING_WALL -> new Color(155, 145, 130);
                    case BUILDING_FLOOR, DOOR -> new Color(195, 180, 140);
                };
                g.setColor(c);
                g.fillRect(x * SCALE, y * SCALE, SCALE, SCALE);
            }
        }
        g.dispose();
    }

    public void render(Graphics2D g, CityMap map, Player player, List<NPC> npcs,
                       DeliveryMissionManager delivery, double timeSec) {
        int mx = 16;
        int my = 16;

        g.setColor(new Color(10, 12, 18, 220));
        g.fillRoundRect(mx - 4, my - 4, SIZE + 8, SIZE + 8, 10, 10);
        g.drawImage(mapImage, mx, my, null);

        // Robbable buildings ($)
        g.setFont(new Font("SansSerif", Font.BOLD, 10));
        for (Building b : map.getBuildings()) {
            if (b.hasAvailableLoot()) {
                int bx = mx + (int) (b.getCenterWorldX(CityMap.TILE_SIZE) / CityMap.TILE_SIZE * SCALE);
                int by = my + (int) (b.getCenterWorldY(CityMap.TILE_SIZE) / CityMap.TILE_SIZE * SCALE);
                g.setColor(Color.BLACK);
                g.drawString("$", bx - 2, by + 4);
                g.setColor(Color.YELLOW);
                g.drawString("$", bx - 3, by + 3);
            }
        }

        // Restaurants (R)
        g.setFont(new Font("SansSerif", Font.BOLD, 9));
        for (Building r : map.getRestaurants()) {
            int rx = mx + (int) (r.getCenterWorldX(CityMap.TILE_SIZE) / CityMap.TILE_SIZE * SCALE);
            int ry = my + (int) (r.getCenterWorldY(CityMap.TILE_SIZE) / CityMap.TILE_SIZE * SCALE);
            g.setColor(new Color(255, 165, 60));
            g.drawString("R", rx - 3, ry + 3);
        }

        // Active Delivery Mission target (pulsing cyan/orange ring)
        if (delivery != null && delivery.isActive() && delivery.getActiveTarget() != null) {
            Building target = delivery.getActiveTarget();
            int tx = mx + (int) (target.getCenterWorldX(CityMap.TILE_SIZE) / CityMap.TILE_SIZE * SCALE);
            int ty = my + (int) (target.getCenterWorldY(CityMap.TILE_SIZE) / CityMap.TILE_SIZE * SCALE);
            boolean pulse = ((int) (timeSec * 4) % 2 == 0);
            g.setColor(pulse ? Color.CYAN : new Color(255, 180, 40));
            g.drawOval(tx - 6, ty - 6, 12, 12);
            g.fillOval(tx - 3, ty - 3, 6, 6);
        }

        // Police blips
        boolean redPhase = ((int) (timeSec * 6) % 2 == 0);
        for (NPC npc : npcs) {
            if (!npc.isAlive()) continue;
            if (npc.getRole() == NPC.Role.POLICE || npc.getRole() == NPC.Role.SWAT) {
                int nx = mx + (int) (npc.getX() / CityMap.TILE_SIZE * SCALE);
                int ny = my + (int) (npc.getY() / CityMap.TILE_SIZE * SCALE);
                g.setColor(redPhase ? Color.RED : new Color(60, 140, 255));
                g.fillOval(nx - 2, ny - 2, 5, 5);
            }
        }

        // Player blip
        int px = mx + (int) (player.getX() / CityMap.TILE_SIZE * SCALE);
        int py = my + (int) (player.getY() / CityMap.TILE_SIZE * SCALE);
        g.setColor(Color.WHITE);
        g.fillOval(px - 4, py - 4, 8, 8);
        g.setColor(new Color(40, 220, 95));
        g.fillOval(px - 3, py - 3, 6, 6);

        g.setColor(new Color(255, 255, 255, 90));
        g.drawRoundRect(mx - 4, my - 4, SIZE + 8, SIZE + 8, 10, 10);
    }
}
