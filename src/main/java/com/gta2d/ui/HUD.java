package com.gta2d.ui;

import com.gta2d.ai.DeliveryMissionManager;
import com.gta2d.ai.PoliceDirector;
import com.gta2d.entity.NPC;
import com.gta2d.entity.Player;
import com.gta2d.entity.Vehicle;
import com.gta2d.entity.Weapon;
import com.gta2d.world.Building;
import com.gta2d.world.EnvironmentSystem;
import com.gta2d.world.HideSpot;
import com.gta2d.world.LootSpot;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.text.NumberFormat;
import java.util.Locale;

/**
 * Renders player stats, wanted stars, weapon/vehicle info, and robbery prompts.
 */
public class HUD {
    private static final NumberFormat CURRENCY = NumberFormat.getIntegerInstance(Locale.US);

    public void render(Graphics2D g, int w, int h, Player player, PoliceDirector police,
                       Building currentBuilding, LootSpot activeLoot, Vehicle nearbyVehicle,
                       NPC nearbyNpc, HideSpot nearbyHideSpot, boolean nearBusToBoard,
                       EnvironmentSystem env, DeliveryMissionManager delivery,
                       String toastMessage, double timeSec, boolean muted) {
        // Top-right panel
        int panelW = 240;
        int panelX = w - panelW - 18;
        int panelY = 16;

        g.setColor(new Color(15, 18, 25, 185));
        g.fillRoundRect(panelX, panelY, panelW, 118, 12, 12);
        g.setColor(new Color(255, 255, 255, 50));
        g.drawRoundRect(panelX, panelY, panelW, 118, 12, 12);

        // Cash
        g.setFont(new Font("Monospaced", Font.BOLD, 24));
        g.setColor(new Color(90, 230, 115));
        String cashStr = "$" + CURRENCY.format(player.getCash());
        g.drawString(cashStr, panelX + 14, panelY + 30);

        // Wanted Stars
        int stars = police.getWantedStars();
        g.setFont(new Font("SansSerif", Font.BOLD, 20));
        boolean flash = police.isSpotted() && ((int) (timeSec * 5) % 2 == 0);
        for (int i = 0; i < 5; i++) {
            if (i < stars) {
                g.setColor(flash ? new Color(255, 70, 70) : new Color(255, 215, 45));
            } else {
                g.setColor(new Color(70, 75, 85));
            }
            g.drawString("★", panelX + 14 + i * 24, panelY + 56);
        }

        // Health Bar
        drawBar(g, panelX + 14, panelY + 68, panelW - 28, 14,
                player.getHp() / player.getMaxHp(), new Color(215, 55, 55), "HP " + (int) Math.ceil(player.getHp()));

        // Armor Bar
        drawBar(g, panelX + 14, panelY + 90, panelW - 28, 14,
                player.getArmor() / player.getMaxArmor(), new Color(60, 145, 235), "ARMOR " + (int) Math.ceil(player.getArmor()));

        // Bottom-right Weapon or Vehicle panel
        int brW = 230;
        int brH = 74;
        int brX = w - brW - 18;
        int brY = h - brH - 18;
        g.setColor(new Color(15, 18, 25, 185));
        g.fillRoundRect(brX, brY, brW, brH, 12, 12);
        g.setColor(new Color(255, 255, 255, 50));
        g.drawRoundRect(brX, brY, brW, brH, 12, 12);

        Vehicle car = player.getCurrentVehicle();
        if (car != null) {
            g.setFont(new Font("SansSerif", Font.BOLD, 15));
            g.setColor(Color.WHITE);
            g.drawString(car.getType().displayName, brX + 14, brY + 24);
            int kmh = (int) (car.getSpeed() * 0.28);
            g.setColor(new Color(255, 215, 70));
            g.drawString(kmh + " km/h", brX + 145, brY + 24);
            drawBar(g, brX + 14, brY + 38, brW - 28, 14,
                    car.getHp() / car.getMaxHp(), new Color(230, 150, 40), "CAR HP");
        } else {
            Weapon wp = player.getCurrentWeapon();
            g.setFont(new Font("SansSerif", Font.BOLD, 16));
            g.setColor(Color.WHITE);
            g.drawString(wp.displayName, brX + 14, brY + 26);

            g.setFont(new Font("Monospaced", Font.BOLD, 15));
            g.setColor(new Color(255, 215, 70));
            String ammoStr = !wp.usesAmmo ? "MELEE" : (player.isUnlimitedAmmo() ? "AMMO: INF" : "AMMO: " + player.getAmmo(wp));
            g.drawString(ammoStr, brX + 14, brY + 50);

            g.setFont(new Font("SansSerif", Font.PLAIN, 11));
            g.setColor(Color.LIGHT_GRAY);
            g.drawString("[1]Fist [2]Pistol [3]Shotgun [4]SMG", brX + 14, brY + 66);
        }

        // Top-center location banner
        if (currentBuilding != null) {
            String loc = "INSIDE: " + currentBuilding.getName();
            if (currentBuilding.getKind() == Building.Kind.SAFEHOUSE) {
                loc += "  (Healing & Clearing Heat)";
            } else if (currentBuilding.getKind() == Building.Kind.HOSPITAL) {
                loc += "  (Healing | [B] Shop)";
            } else if (currentBuilding.isShop()) {
                loc += "  ([B] Open Shop)";
            }
            drawCenteredBanner(g, w, 24, loc, new Color(255, 230, 100));
        }

        // Time & Weather badge below minimap
        g.setColor(new Color(15, 18, 25, 185));
        g.fillRoundRect(16, 186, 160, 28, 8, 8);
        g.setFont(new Font("Monospaced", Font.BOLD, 13));
        g.setColor(new Color(220, 230, 245));
        g.drawString(env.getFormattedTime() + "  " + env.getWeather().displayName, 26, 205);

        // Active Delivery Mission objective banner
        if (delivery != null && delivery.isActive()) {
            drawCenteredBanner(g, w, 82, delivery.getObjectiveText(player.getX(), player.getY()), new Color(255, 195, 70));
        }

        // Toast notification (911, shop, bus, delivery, etc.)
        if (toastMessage != null && !toastMessage.isEmpty()) {
            drawCenteredBanner(g, w, 54, toastMessage, new Color(110, 235, 255));
        }

        // Context interaction prompt & robbery progress
        if (player.isHidden()) {
            drawCenteredBanner(g, w, h - 88, "HIDDEN - Police losing your trail!   [H] Exit Hiding", new Color(110, 245, 150));
        } else if (player.getRidingBus() != null) {
            drawCenteredBanner(g, w, h - 88, "RIDING CITY BUS   [E] or [F] Get Off", new Color(120, 200, 255));
        } else if (activeLoot != null && activeLoot.isAvailable()) {
            drawCenteredBanner(g, w, h - 88, "[Hold E] Rob " + activeLoot.getLabel(), Color.YELLOW);
            if (activeLoot.getProgress() > 0.01) {
                int barW = 240;
                int barX = (w - barW) / 2;
                int barY = h - 68;
                drawBar(g, barX, barY, barW, 18, activeLoot.getProgress(), new Color(50, 215, 95), "ROBBING...");
            }
        } else if (nearbyHideSpot != null && car == null) {
            drawCenteredBanner(g, w, h - 88, "[H] Hide in " + nearbyHideSpot.getType().label, new Color(140, 235, 160));
        } else if (nearBusToBoard && car == null) {
            drawCenteredBanner(g, w, h - 88, "[E] Board City Bus ($10)   |   [F] Hijack", new Color(120, 205, 255));
        } else if (nearbyNpc != null && car == null) {
            if (nearbyNpc.isRestaurantManager()) {
                String action = (delivery != null && delivery.isActive()) ? "Stop Delivery Shift" : "Start Delivery Boy Job";
                drawCenteredBanner(g, w, h - 88, "[E] " + action + " (" + nearbyNpc.getName() + ")", new Color(255, 205, 80));
            } else {
                drawCenteredBanner(g, w, h - 88, "[E] Talk to " + nearbyNpc.getName(), Color.WHITE);
            }
        } else if (car == null && nearbyVehicle != null) {
            String verb = nearbyVehicle.getDriver() != null ? "Hijack " : "Enter ";
            drawCenteredBanner(g, w, h - 88, "[F] " + verb + nearbyVehicle.getType().displayName, Color.WHITE);
        } else if (car != null) {
            g.setFont(new Font("SansSerif", Font.PLAIN, 12));
            g.setColor(new Color(220, 220, 220, 180));
            g.drawString("[F] Exit Vehicle   [Space] Handbrake Drift", 18, h - 18);
        }

        // Mute & 911 hint
        g.setFont(new Font("SansSerif", Font.PLAIN, 11));
        g.setColor(new Color(200, 200, 200, 160));
        g.drawString("[9] Call 911   [M] Sound: " + (muted ? "OFF" : "ON") + "   [Esc] Pause", 18, h - 36);
    }

    private void drawBar(Graphics2D g, int x, int y, int w, int h, double ratio, Color fill, String text) {
        double clamped = Math.max(0.0, Math.min(1.0, ratio));
        g.setColor(new Color(35, 38, 45));
        g.fillRoundRect(x, y, w, h, 6, 6);
        g.setColor(fill);
        g.fillRoundRect(x, y, (int) (w * clamped), h, 6, 6);
        g.setColor(new Color(255, 255, 255, 70));
        g.drawRoundRect(x, y, w, h, 6, 6);

        g.setFont(new Font("SansSerif", Font.BOLD, 10));
        g.setColor(Color.WHITE);
        g.drawString(text, x + 6, y + h - 3);
    }

    private void drawCenteredBanner(Graphics2D g, int screenW, int y, String text, Color color) {
        g.setFont(new Font("SansSerif", Font.BOLD, 14));
        FontMetrics fm = g.getFontMetrics();
        int tw = fm.stringWidth(text);
        int bx = (screenW - tw) / 2 - 14;
        g.setColor(new Color(15, 18, 25, 200));
        g.fillRoundRect(bx, y - 16, tw + 28, 24, 10, 10);
        g.setColor(color);
        g.drawString(text, (screenW - tw) / 2, y);
    }
}
