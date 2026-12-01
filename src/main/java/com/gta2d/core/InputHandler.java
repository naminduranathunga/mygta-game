package com.gta2d.core;

import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.MouseMotionListener;

/**
 * Tracks keyboard and mouse state for both continuous movement and single-press actions.
 */
public class InputHandler implements KeyListener, MouseListener, MouseMotionListener {
    private static final int MAX_KEYS = 512;
    private final boolean[] keysDown = new boolean[MAX_KEYS];
    private final boolean[] keysJustPressed = new boolean[MAX_KEYS];

    private int mouseX;
    private int mouseY;
    private boolean mouseDown;
    private boolean mouseJustPressed;
    private final StringBuilder typedChars = new StringBuilder();

    public boolean isDown(int keyCode) {
        return keyCode >= 0 && keyCode < MAX_KEYS && keysDown[keyCode];
    }

    public boolean consumePress(int keyCode) {
        if (keyCode >= 0 && keyCode < MAX_KEYS && keysJustPressed[keyCode]) {
            keysJustPressed[keyCode] = false;
            return true;
        }
        return false;
    }

    public boolean isMouseDown() {
        return mouseDown;
    }

    public boolean consumeMousePress() {
        if (mouseJustPressed) {
            mouseJustPressed = false;
            return true;
        }
        return false;
    }

    public int getMouseX() { return mouseX; }
    public int getMouseY() { return mouseY; }

    public void clearJustPressed() {
        for (int i = 0; i < MAX_KEYS; i++) {
            keysJustPressed[i] = false;
        }
        mouseJustPressed = false;
    }

    @Override
    public void keyPressed(KeyEvent e) {
        int code = e.getKeyCode();
        if (code >= 0 && code < MAX_KEYS) {
            if (!keysDown[code]) {
                keysJustPressed[code] = true;
            }
            keysDown[code] = true;
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        int code = e.getKeyCode();
        if (code >= 0 && code < MAX_KEYS) {
            keysDown[code] = false;
        }
    }

    public synchronized String drainTypedChars() {
        if (typedChars.length() == 0) {
            return "";
        }
        String result = typedChars.toString();
        typedChars.setLength(0);
        return result;
    }

    @Override
    public synchronized void keyTyped(KeyEvent e) {
        char c = e.getKeyChar();
        if (c != KeyEvent.CHAR_UNDEFINED) {
            typedChars.append(c);
        }
    }

    @Override
    public void mousePressed(MouseEvent e) {
        if (e.getButton() == MouseEvent.BUTTON1) {
            if (!mouseDown) {
                mouseJustPressed = true;
            }
            mouseDown = true;
        }
        mouseX = e.getX();
        mouseY = e.getY();
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        if (e.getButton() == MouseEvent.BUTTON1) {
            mouseDown = false;
        }
        mouseX = e.getX();
        mouseY = e.getY();
    }

    @Override
    public void mouseMoved(MouseEvent e) {
        mouseX = e.getX();
        mouseY = e.getY();
    }

    @Override
    public void mouseDragged(MouseEvent e) {
        mouseX = e.getX();
        mouseY = e.getY();
    }

    @Override
    public void mouseClicked(MouseEvent e) {}
    @Override
    public void mouseEntered(MouseEvent e) {}
    @Override
    public void mouseExited(MouseEvent e) {}
}
