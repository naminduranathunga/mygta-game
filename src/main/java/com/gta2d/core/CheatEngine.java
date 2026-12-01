package com.gta2d.core;

/**
 * Runtime-only cheat code engine. Cheats are stored in memory only and reset when the application restarts.
 */
public class CheatEngine {
    public enum CheatType {
        UNLIMITED_HEALTH("noonekillsme", "CHEAT ACTIVATED: Unlimited Health"),
        UNLIMITED_AMMO("ammostock", "CHEAT ACTIVATED: Unlimited Ammo"),
        POLICE_GO_AWAY("policegoaway", "CHEAT ACTIVATED: Wanted Level Cleared"),
        EVERYONE_HATES_ME("everyonehatesme", "CHEAT ACTIVATED: Everyone Hates Me"),
        EVERYONE_LOVES_ME("everonelovesme", "CHEAT ACTIVATED: Everyone Loves Me");

        public final String code;
        public final String toastMessage;

        CheatType(String code, String toastMessage) {
            this.code = code;
            this.toastMessage = toastMessage;
        }
    }

    private static final int MAX_BUFFER = 32;
    private final StringBuilder buffer = new StringBuilder();

    private boolean unlimitedHealth = false;
    private boolean unlimitedAmmo = false;
    private boolean everyoneHatesMe = false;
    private boolean everyoneLovesMe = false;

    /**
     * Processes a single typed character and returns the activated CheatType if a code matched, or null.
     */
    public CheatType processChar(char c) {
        if (!Character.isLetter(c)) {
            return null;
        }
        buffer.append(Character.toLowerCase(c));
        if (buffer.length() > MAX_BUFFER) {
            buffer.delete(0, buffer.length() - MAX_BUFFER);
        }

        String current = buffer.toString();
        for (CheatType cheat : CheatType.values()) {
            if (current.endsWith(cheat.code)) {
                buffer.setLength(0);
                activate(cheat);
                return cheat;
            }
        }
        return null;
    }

    private void activate(CheatType cheat) {
        switch (cheat) {
            case UNLIMITED_HEALTH -> unlimitedHealth = true;
            case UNLIMITED_AMMO -> unlimitedAmmo = true;
            case POLICE_GO_AWAY -> { /* Handled as an instant action by caller */ }
            case EVERYONE_HATES_ME -> {
                everyoneHatesMe = true;
                everyoneLovesMe = false;
            }
            case EVERYONE_LOVES_ME -> {
                everyoneLovesMe = true;
                everyoneHatesMe = false;
            }
        }
    }

    public boolean isUnlimitedHealth() { return unlimitedHealth; }
    public boolean isUnlimitedAmmo() { return unlimitedAmmo; }
    public boolean isEveryoneHatesMe() { return everyoneHatesMe; }
    public boolean isEveryoneLovesMe() { return everyoneLovesMe; }
}
