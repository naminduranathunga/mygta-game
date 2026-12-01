package com.gta2d.ui;

import com.gta2d.ai.PoliceDirector;
import com.gta2d.entity.Player;
import com.gta2d.entity.Weapon;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;

/**
 * In-store shop overlay allowing the player to buy health, armor, ammo, or police bribes.
 */
public class ShopOverlay {
    public String buyItem(int slot, Player player, PoliceDirector police) {
        return switch (slot) {
            case 1 -> {
                if (!player.spendCash(80)) yield "Not enough cash ($80 needed)!";
                player.heal(50);
                yield "Bought Medkit (+50 HP)";
            }
            case 2 -> {
                if (!player.spendCash(150)) yield "Not enough cash ($150 needed)!";
                player.addArmor(50);
                yield "Bought Kevlar Armor (+50)";
            }
            case 3 -> {
                if (!player.spendCash(60)) yield "Not enough cash ($60 needed)!";
                player.addAmmo(Weapon.PISTOL, 30);
                yield "Bought Pistol Ammo (+30)";
            }
            case 4 -> {
                if (!player.spendCash(200)) yield "Not enough cash ($200 needed)!";
                player.addAmmo(Weapon.SHOTGUN, 12);
                yield "Bought Shotgun Shells (+12)";
            }
            case 5 -> {
                if (!player.spendCash(280)) yield "Not enough cash ($280 needed)!";
                player.addAmmo(Weapon.SMG, 60);
                yield "Bought SMG Ammo (+60)";
            }
            case 6 -> {
                if (!player.spendCash(350)) yield "Not enough cash ($350 needed)!";
                police.clearWanted();
                yield "Used Disguise & Bribe (Wanted Cleared!)";
            }
            default -> "";
        };
    }

    public void render(Graphics2D g, int w, int h, String shopName, Player player) {
        int bw = 440;
        int bh = 320;
        int bx = (w - bw) / 2;
        int by = (h - bh) / 2;

        g.setColor(new Color(14, 18, 28, 235));
        g.fillRoundRect(bx, by, bw, bh, 14, 14);
        g.setColor(new Color(255, 210, 65));
        g.drawRoundRect(bx, by, bw, bh, 14, 14);

        g.setFont(new Font("SansSerif", Font.BOLD, 22));
        g.drawString(shopName + " - SHOP", bx + 24, by + 38);

        g.setFont(new Font("Monospaced", Font.BOLD, 16));
        g.setColor(new Color(90, 235, 115));
        g.drawString("Your Cash: $" + player.getCash(), bx + 24, by + 66);

        String[] items = {
                "[1] Medkit (+50 HP) .............. $80",
                "[2] Kevlar Armor (+50) .......... $150",
                "[3] Pistol Ammo (+30) ............ $60",
                "[4] Shotgun Shells (+12) ........ $200",
                "[5] SMG Ammo (+60) .............. $280",
                "[6] Disguise / Clear Wanted ..... $350"
        };

        g.setFont(new Font("Monospaced", Font.PLAIN, 15));
        g.setColor(Color.WHITE);
        int y = by + 104;
        for (String item : items) {
            g.drawString(item, bx + 24, y);
            y += 30;
        }

        g.setFont(new Font("SansSerif", Font.BOLD, 13));
        g.setColor(new Color(180, 200, 220));
        g.drawString("Press [1-6] to Buy   |   [B] or [ESC] to Close", bx + 24, by + bh - 22);
    }
}
