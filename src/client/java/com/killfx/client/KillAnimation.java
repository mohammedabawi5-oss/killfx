package com.killfx.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;

import java.util.Random;

public final class KillAnimation {
    private static final long LENGTH = 3000;
    private static final int STYLES = 8;
    private static final String[] WORDS = {"ELIMINATED", "OBLITERATED", "DESTROYED", "ANNIHILATED", "WASTED", "GG EZ"};
    private static final int[] RAINBOW = {0xFF3B6B, 0xFFD23F, 0x3BE8B0, 0x3BA7E8, 0xC66BFF};
    private static final int[] FIRE = {0xFFF27A, 0xFFA500, 0xFF5A00, 0xE83B3B};
    private static final String[] SKULL = {
            "..#######..", ".#########.", "###########", "#...###...#", "#...###...#",
            "#####.#####", ".#########.", "..#.#.#.#..", "..#.#.#.#.."};

    private static long start = -1;
    private static int style = -1;
    private static String word = "";
    private static boolean boomed;
    private static long lastKill;
    private static int streak;

    static void start() {
        Random r = new Random();
        start = Util.getMillis();
        // kills less than 15 seconds apart build a streak
        streak = start - lastKill < 15000 ? streak + 1 : 1;
        lastKill = start;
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

        screenFx(g, w, h, t, q, p >= hit);

        // screen-shake for the animation after impact
        if (p >= hit && q < 0.3f) {
            float power = 9 * (1 - q / 0.3f);
            cx += (float) Math.sin(t / 17.0) * power;
            cy += (float) Math.cos(t / 23.0) * power;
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

        if (p >= hit) {
            // second and third shockwaves
            if (q < 0.6f) ring(g, 260 * q, 90, 0.45f, color(1 - q / 0.6f, 0x66E0FF));
            if (q > 0.08f && q < 0.7f) ring(g, 200 * (q - 0.08f), 70, 0.45f, color(1 - q / 0.7f, 0xFF3B6B));
            title(g, t, q);
        }
        pose.popMatrix();
    }

    /** Colored glowing edges and speed lines. */
    private static void screenFx(GuiGraphics g, int w, int h, long t, float q, boolean impact) {
        if (!impact) return;
        float fade = Math.max(0, 1 - q * 1.4f);
        int edge = RAINBOW[(int) (t / 150 % 5)];
        for (int i = 0; i < 12; i++) {
            int c = color(fade * (1 - i / 12f) * 0.5f, edge);
            int d = i * 3;
            g.fill(d, d, w - d, d + 3, c);
            g.fill(d, h - d - 3, w - d, h - d, c);
            g.fill(d, d + 3, d + 3, h - d - 3, c);
            g.fill(w - d - 3, d + 3, w - d, h - d - 3, c);
        }
        if (q < 0.25f) {
            var pose = g.pose();
            Random r = new Random(t / 50);
            for (int i = 0; i < 28; i++) {
                pose.pushMatrix();
                pose.translate(w / 2f, h / 2f);
                pose.rotate(r.nextFloat() * 6.283f);
                int from = Math.max(w, h) / 4 + r.nextInt(60);
                g.fill(from, 0, w, 1 + r.nextInt(2), color((1 - q * 4) * 0.6f, 0xFFFFFF));
                pose.popMatrix();
            }
        }
    }

    /** Bouncing, waving rainbow letters with an outline, plus the kill streak. */
    private static void title(GuiGraphics g, long t, float q) {
        var font = Minecraft.getInstance().font;
        var pose = g.pose();
        float fade = Math.max(0.05f, Math.min(1, (1 - q) * 3));

        pose.pushMatrix();
        pose.translate(0, 58);
        pose.scale(3, 3);
        int total = 0;
        for (char ch : word.toCharArray()) total += font.width(bold(String.valueOf(ch))) + 1;

        int x = -total / 2;
        for (int i = 0; i < word.length(); i++) {
            Component letter = bold(String.valueOf(word.charAt(i)));
            int width = font.width(letter);
            float in = Math.max(0, Math.min(1, (q - i * 0.012f) / 0.08f)); // one by one
            if (in > 0) {
                float pop = 1 + (1 - in) * 2;
                float wave = (float) Math.sin(t / 90.0 + i * 0.7) * 2;
                pose.pushMatrix();
                pose.translate(x + width / 2f, wave);
                pose.scale(pop, pop);
                int lx = -width / 2;
                for (int ox = -1; ox <= 1; ox++) {
                    for (int oy = -1; oy <= 1; oy++) {
                        if (ox != 0 || oy != 0) {
                            g.drawString(font, letter, lx + ox, -4 + oy, color(fade, 0x12001F), false);
                        }
                    }
                }
                g.drawString(font, letter, lx, -4,
                        color(fade, RAINBOW[(int) ((t / 100 + i) % 5)]), false);
                pose.popMatrix();
            }
            x += width + 1;
        }
        pose.popMatrix();

        String sub = switch (streak) {
            case 1 -> "+1 KILL";
            case 2 -> "DOUBLE KILL";
            case 3 -> "TRIPLE KILL";
            case 4 -> "QUADRA KILL";
            default -> "UNSTOPPABLE x" + streak;
        };
        pose.pushMatrix();
        pose.translate(0, 82);
        float beat = 1.6f + 0.15f * (float) Math.sin(t / 70.0);
        pose.scale(beat, beat);
        g.drawCenteredString(font, bold(sub), 0, -4, color(fade, 0xFFD23F));
        pose.popMatrix();
    }

    private static Component bold(String text) {
        return Component.literal(text).withStyle(ChatFormatting.BOLD);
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
