package com.gta2d.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;

/**
 * Renders Main Menu, Pause, and Wasted overlays.
 */
public class MenuOverlay {
    public void renderMainMenu(Graphics2D g, int w, int h) {
        g.setColor(new Color(12, 14, 22, 215));
        g.fillRect(0, 0, w, h);

        drawCentered(g, w, h / 2 - 130, "JAVA CITY 1997", 48, new Color(255, 205, 45));
        drawCentered(g, w, h / 2 - 90, "Top-Down Crime Sandbox", 18, new Color(180, 200, 225));

        String[] controls = {
                "WASD / Arrows : Move or Drive   |   Mouse + Click : Aim & Shoot",
                "E : Talk / Rob / Board Bus / Start Delivery Job at Restaurants",
                "X : Stop Delivery Job Anytime   |   B : Open Shop (inside stores)",
                "H : Hide in Dumpsters, Bushes, or Alley Garages",
                "F : Enter / Hijack / Exit Vehicle   |   Space : Handbrake Drift",
                "9 : Call 911 Police (when attacked by NPCs)   |   1-4 : Weapons"
        };
        int y = h / 2 - 30;
        for (String line : controls) {
            drawCentered(g, w, y, line, 15, Color.LIGHT_GRAY);
            y += 26;
        }

        drawCentered(g, w, h / 2 + 155, "Press [ENTER] or [SPACE] to Start", 22, new Color(90, 235, 120));
    }

    public void renderPause(Graphics2D g, int w, int h) {
        g.setColor(new Color(10, 12, 18, 175));
        g.fillRect(0, 0, w, h);

        drawCentered(g, w, h / 2 - 40, "PAUSED", 42, Color.WHITE);
        drawCentered(g, w, h / 2 + 15, "Press [ESC] or [SPACE] to Resume", 18, new Color(255, 215, 70));
        drawCentered(g, w, h / 2 + 48, "Press [R] to Restart City", 16, Color.LIGHT_GRAY);
    }

    public void renderWasted(Graphics2D g, int w, int h, int cash, int kills) {
        g.setColor(new Color(90, 10, 10, 165));
        g.fillRect(0, 0, w, h);

        drawCentered(g, w, h / 2 - 50, "WASTED", 64, new Color(255, 65, 65));
        drawCentered(g, w, h / 2 + 5, "Cash: $" + cash + "   |   Eliminations: " + kills, 18, Color.WHITE);
        drawCentered(g, w, h / 2 + 48, "Press [SPACE] or [ENTER] to Respawn at Hospital", 18, new Color(255, 220, 80));
        drawCentered(g, w, h / 2 + 80, "Press [R] for Full Restart", 15, Color.LIGHT_GRAY);
    }

    private void drawCentered(Graphics2D g, int w, int y, String text, int fontSize, Color color) {
        g.setFont(new Font("SansSerif", Font.BOLD, fontSize));
        FontMetrics fm = g.getFontMetrics();
        int x = (w - fm.stringWidth(text)) / 2;
        g.setColor(Color.BLACK);
        g.drawString(text, x + 2, y + 2);
        g.setColor(color);
        g.drawString(text, x, y);
    }
}
