package com.killfx.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;

import java.util.Random;

public final class KillAnimation {
    private static final long LENGTH = 2600;
    private static final int STYLES = 8;
    private static final String[] WORDS = {"KILL!", "BOOM!", "DESTROYED!", "GG!", "EZ!", "WASTED!"};
    private static final int[] RAINBOW = {0xFF3B6B, 0xFFD23F, 0x3BE8B0, 0x3BA7E8, 0xC66BFF};
    private static final int[] FIRE = {0xFFF27A, 0xFFA500, 0xFF5A00, 0xE83B3B};
    private static final String[] SKULL = {
            "..#######..", ".#########.", "###########", "#...###...#", "#...###...#",
            "#####.#####", ".#########.", "..#.#.#.#..", "..#.#.#.#.."};

    private static long start = -1;
    private static int style = -1;
    private static String word = "";
    private static boolean boomed;

    static void start() {
        Random r = new Random();
        start = Util.getMillis();
        // never the same animation twice in a row
        style = style < 0 ? r.nextInt(STYLES) : (style + 1 + r.nextInt(STYLES - 1)) % STYLES;
        word = WORDS[r.nextInt(WORDS.length)];
        boomed = false;
        play(SoundEvents.FIREWORK_ROCKET_LAUNCH);
    }

    private static void play(SoundEvent sound) {
        var player = Minecraft.getInstance().player;
        if (player != null) player.playSound(sound, 1.0f, 1.0f);
    }

    static void render(GuiGraphics g, DeltaTracker delta) {
        if (start < 0) return;
        long t = Util.getMillis() - start;
        if (t > LENGTH) {
            start = -1;
            return;
        }
        float p = t / (float) LENGTH;
        int w = g.guiWidth(), h = g.guiHeight();
        float cx = w / 2f, cy = h * 0.3f;
        float hit = 0.28f;
        float q = Math.max(0, (p - hit) / (1 - hit)); // progress after impact
        Random r = new Random(start);

        if (p >= hit && !boomed) {
            boomed = true;
            play(style == 3 ? SoundEvents.LIGHTNING_BOLT_THUNDER
                    : style == 4 || style == 7 ? SoundEvents.FIREWORK_ROCKET_LARGE_BLAST
                    : style == 6 ? SoundEvents.ENDER_DRAGON_GROWL
                    : SoundEvents.GENERIC_EXPLODE.value());
        }

        var pose = g.pose();
        pose.pushMatrix();
        pose.translate(cx, cy);

        switch (style) {
            case 0 -> { // rocket hits bomb
                if (p < hit) {
                    float e = p / hit;
                    disc(g, 0, 0, 14, 0xFF15151C);
                    square(g, -3, -22, 6, 0xFFFF9A00);
                    float y = (h - cy) * (1 - e * e);
                    box(g, -5, y, 10, 22, 0xFFEDEDF2);
                    box(g, -3, y - 7, 6, 7, 0xFFE83B3B);
                    box(g, -4, y + 22, 8, 12 + r.nextInt(8), 0xFFFF7A00);
                } else {
                    boom(g, r, q, FIRE);
                }
            }
            case 1 -> { // meteor
                if (p < hit) {
                    float e = 1 - p / hit;
                    for (int i = 8; i >= 0; i--) {
                        disc(g, e * w * 0.5f + i * 9, -e * cy * 2 - i * 6, 16 - i,
                                color(1 - i / 10f, FIRE[i % 4]));
                    }
                } else {
                    boom(g, r, q, FIRE);
                }
            }
            case 2 -> { // nuke mushroom cloud
                if (p < hit) {
                    disc(g, 0, -cy + (cy + 30) * (p / hit), 9, 0xFF333333);
                } else {
                    float up = Math.min(1, q * 2);
                    float a = Math.min(1, (1 - q) * 2);
                    box(g, -11, 40 - 70 * up, 22, 70 * up, color(a, 0xD9661F));
                    for (int i = -2; i <= 2; i++) {
                        disc(g, i * 18 * up, 30 - 70 * up + Math.abs(i) * 5,
                                (int) (26 * up) - Math.abs(i) * 3, color(a, FIRE[Math.abs(i) + 1]));
                    }
                    disc(g, 0, 15 - 70 * up, (int) (20 * up), color(a, 0xFFF27A));
                    ring(g, 20 + 150 * q, 40, 0.3f, color(1 - q, 0xFFFFFF));
                }
            }
            case 3 -> { // lightning
                if (p >= hit && q < 0.5f) {
                    Random bolt = new Random(start + t / 70);
                    float x = 0;
                    for (float y = 0; y > -cy; y -= 6) {
                        x += bolt.nextInt(15) - 7;
                        box(g, x - 4, y - 6, 8, 7, color(0.4f, 0x66CCFF));
                        box(g, x - 1, y - 6, 3, 7, 0xFFFFFFFF);
                    }
                    burst(g, r, q, 50, 90, new int[]{0xFFFFFF, 0x66CCFF, 0xFFF27A});
                }
            }
            case 4 -> { // fireworks show
                for (int i = 0; i < 6; i++) {
                    float x = r.nextInt(240) - 120, y = r.nextInt(90) - 35;
                    float local = (p - i * 0.1f) / 0.4f;
                    if (local > 0 && local < 1) {
                        pose.pushMatrix();
                        pose.translate(x, y);
                        burst(g, r, local, 40, 55, new int[]{RAINBOW[i % 5], 0xFFFFFF});
                        pose.popMatrix();
                    } else {
                        for (int skip = 0; skip < 120; skip++) r.nextFloat();
                    }
                }
            }
            case 5 -> { // black hole
                if (p < 0.6f) {
                    float e = p / 0.6f;
                    disc(g, 0, 0, (int) (8 + 22 * e), 0xFF08000F);
                    ring(g, 34 + 6 * (float) Math.sin(t / 60.0), 48, 1f, 0xFFC66BFF);
                    for (int i = 0; i < 70; i++) {
                        double a = r.nextDouble() * 6.28 + e * 7;
                        float d = (40 + r.nextInt(120)) * (1 - e);
                        square(g, (float) Math.cos(a) * d, (float) Math.sin(a) * d, 3,
                                color(1, RAINBOW[i % 5]));
                    }
                } else {
                    boom(g, r, (p - 0.6f) / 0.4f, new int[]{0xC66BFF, 0xFFFFFF, 0x3BA7E8});
                }
            }
            case 6 -> { // giant skull
                int s = (int) (3 + 4 * Math.min(1, p / hit));
                int shake = p < 0.5f ? r.nextInt(3) + (int) (t / 40 % 3) : 0;
                float a = Math.min(1, (1 - p) * 3);
                for (int row = 0; row < SKULL.length; row++) {
                    for (int col = 0; col < SKULL[row].length(); col++) {
                        if (SKULL[row].charAt(col) == '#') {
                            box(g, (col - 5.5f) * s + shake, (row - 4.5f) * s, s, s,
                                    color(a, 0xEDEDF2));
                        }
                    }
                }
                if (p >= hit) burst(g, r, q, 60, 140, new int[]{0xE83B3B, 0x8B0000});
            }
            default -> { // confetti rain
                for (int i = 0; i < 160; i++) {
                    float x = r.nextFloat() * w - cx;
                    float y = -cy - r.nextInt(150) + p * (h + 150)
                            + (float) Math.sin(t / 150.0 + i) * 6;
                    box(g, x, y, 3, 5, color(Math.min(1, (1 - p) * 4), RAINBOW[i % 5]));
                }
            }
        }

        // random word
        if (p >= hit) {
            float scale = q < 0.1f ? 5 - 20 * q : 3;
            pose.translate(0, 52);
            pose.scale(scale, scale);
            g.drawCenteredString(Minecraft.getInstance().font, Component.literal(word), 0, -4,
                    color(Math.max(0.05f, Math.min(1, (1 - q) * 3)), RAINBOW[r.nextInt(5)]));
        }
        pose.popMatrix();
    }

    private static void boom(GuiGraphics g, Random r, float q, int[] colors) {
        if (q < 0.4f) {
            float f = 1 - q / 0.4f;
            disc(g, 0, 0, (int) (15 + 100 * q), color(f * 0.8f, colors[colors.length - 1]));
            disc(g, 0, 0, (int) (10 + 60 * q), color(f, colors[0]));
        }
        ring(g, 20 + 140 * q, 64, 1f, color(1 - q, 0xFFFFFF));
        burst(g, r, q, 90, 140, colors);
    }

    private static void burst(GuiGraphics g, Random r, float p, int count, int speed, int[] colors) {
        float out = 1 - (1 - p) * (1 - p);
        for (int i = 0; i < count; i++) {
            double a = r.nextDouble() * Math.PI * 2;
            float d = (speed * 0.25f + r.nextFloat() * speed) * out;
            square(g, (float) Math.cos(a) * d, (float) Math.sin(a) * d + 60 * p * p, 3,
                    color(1 - p, colors[i % colors.length]));
        }
    }

    private static void ring(GuiGraphics g, float radius, int dots, float flat, int argb) {
        for (int i = 0; i < dots; i++) {
            double a = Math.PI * 2 * i / dots;
            square(g, (float) Math.cos(a) * radius, (float) Math.sin(a) * radius * flat, 3, argb);
        }
    }

    private static void disc(GuiGraphics g, float x, float y, int radius, int argb) {
        for (int dy = -radius; dy <= radius; dy++) {
            int half = (int) Math.sqrt(radius * radius - dy * dy);
            box(g, x - half, y + dy, half * 2 + 1, 1, argb);
        }
    }

    private static void square(GuiGraphics g, float x, float y, int size, int argb) {
        box(g, x, y, size, size, argb);
    }

    private static void box(GuiGraphics g, float x, float y, float w, float h, int argb) {
        int ix = Math.round(x), iy = Math.round(y);
        g.fill(ix, iy, ix + Math.round(w), iy + Math.round(h), argb);
    }

    private static int color(float alpha, int rgb) {
        return ((int) (Math.max(0, Math.min(1, alpha)) * 255) << 24) | rgb;
    }
}
