package com.gta2d;

import com.gta2d.core.GamePanel;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

/**
 * Entry point for Java City 1997 (GTA 1-style 2D top-down game).
 */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Java City 1997 - Top-Down Crime Sandbox");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

            GamePanel panel = new GamePanel();
            frame.setContentPane(panel);
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
            panel.requestFocusInWindow();
            panel.startLoop();
        });
    }
}
