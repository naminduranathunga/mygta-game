package com.gta2d.core;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;
import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

/**
 * Procedural PCM sound effect synthesizer so no external audio assets are required.
 */
public class SoundManager {
    public enum Sfx {
        PISTOL, SHOTGUN, SMG, PUNCH, CASH, ALARM, CRASH, EXPLOSION, PICKUP
    }

    private static final float SAMPLE_RATE = 22050f;
    private static final AudioFormat FORMAT = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);

    private final Map<Sfx, byte[]> buffers = new EnumMap<>(Sfx.class);
    private boolean muted = false;
    private long lastPlayTimeMs = 0;

    public SoundManager() {
        generateAll();
    }

    private void generateAll() {
        buffers.put(Sfx.PISTOL, generateNoiseBurst(0.11, 0.45, 900, 180));
        buffers.put(Sfx.SHOTGUN, generateNoiseBurst(0.24, 0.65, 500, 90));
        buffers.put(Sfx.SMG, generateNoiseBurst(0.07, 0.35, 1100, 260));
        buffers.put(Sfx.PUNCH, generateNoiseBurst(0.08, 0.35, 220, 70));
        buffers.put(Sfx.CRASH, generateNoiseBurst(0.22, 0.55, 280, 60));
        buffers.put(Sfx.EXPLOSION, generateNoiseBurst(0.55, 0.80, 180, 40));
        buffers.put(Sfx.CASH, generateChime(880, 1320, 0.18, 0.4));
        buffers.put(Sfx.PICKUP, generateChime(523, 784, 0.14, 0.35));
        buffers.put(Sfx.ALARM, generateChime(740, 520, 0.30, 0.35));
    }

    private byte[] generateNoiseBurst(double seconds, double volume, double startFreq, double endFreq) {
        int samples = (int) (SAMPLE_RATE * seconds);
        byte[] data = new byte[samples * 2];
        Random rng = new Random(42);
        double phase = 0;
        for (int i = 0; i < samples; i++) {
            double t = (double) i / samples;
            double env = Math.pow(1.0 - t, 1.8);
            double freq = startFreq + (endFreq - startFreq) * t;
            phase += 2.0 * Math.PI * freq / SAMPLE_RATE;
            double tone = Math.sin(phase) * 0.4 + (rng.nextDouble() * 2.0 - 1.0) * 0.6;
            short val = (short) Math.max(-32767, Math.min(32767, tone * env * volume * 32767));
            data[i * 2] = (byte) (val & 0xFF);
            data[i * 2 + 1] = (byte) ((val >> 8) & 0xFF);
        }
        return data;
    }

    private byte[] generateChime(double f1, double f2, double seconds, double volume) {
        int samples = (int) (SAMPLE_RATE * seconds);
        byte[] data = new byte[samples * 2];
        double phase = 0;
        for (int i = 0; i < samples; i++) {
            double t = (double) i / samples;
            double freq = t < 0.45 ? f1 : f2;
            phase += 2.0 * Math.PI * freq / SAMPLE_RATE;
            double env = 1.0 - t;
            short val = (short) Math.max(-32767, Math.min(32767, Math.sin(phase) * env * volume * 32767));
            data[i * 2] = (byte) (val & 0xFF);
            data[i * 2 + 1] = (byte) ((val >> 8) & 0xFF);
        }
        return data;
    }

    public void play(Sfx sfx) {
        if (muted) return;
        long now = System.currentTimeMillis();
        if (now - lastPlayTimeMs < 20 && sfx == Sfx.SMG) {
            return;
        }
        lastPlayTimeMs = now;
        byte[] data = buffers.get(sfx);
        if (data == null) return;
        try {
            Clip clip = AudioSystem.getClip();
            clip.open(FORMAT, data, 0, data.length);
            clip.addLineListener(ev -> {
                if (ev.getType() == LineEvent.Type.STOP) {
                    clip.close();
                }
            });
            clip.start();
        } catch (Exception ignored) {
            // Audio device may be unavailable in headless environments
        }
    }

    public boolean isMuted() { return muted; }
    public void toggleMute() { muted = !muted; }
}
