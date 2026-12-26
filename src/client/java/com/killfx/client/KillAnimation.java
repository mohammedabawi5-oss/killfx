package com.killfx.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;

import java.util.Random;

public final class KillAnimation {
    private static final long HIT = 700;    // ms until the rocket hits the bomb
    private static final long END = 2400;   // total length in ms

    private static long start = -1;
    private static boolean exploded;

    static void start() {
        start = Util.getMillis();
        exploded = false;
        play(SoundEvents.FIREWORK_ROCKET_LAUNCH);
    }

    private static void play(net.minecraft.sounds.SoundEvent sound) {
        var player = Minecraft.getInstance().player;
        if (player != null) player.playSound(sound, 1.0f, 1.0f);
    }

    static void render(GuiGraphics g, DeltaTracker delta) {
        if (start < 0) return;
        long t = Util.getMillis() - start;
        if (t > END) {
            start = -1;
            return;
        }

        int w = g.guiWidth(), h = g.guiHeight();
        float bx = w / 2f, by = h * 0.28f; // above the crosshair

        if (t < HIT) {
            float p = t / (float) HIT;
            drawBomb(g, bx, by, t);

            // Rocket flies from the bottom-left corner into the bomb
            float sx = w * 0.1f, sy = h + 20f;
            float ease = p * p;
            float x = sx + (bx - sx) * ease;
            float y = sy + (by - sy) * ease;
            float angle = (float) Math.atan2(bx - sx, sy - by); // 0 = pointing up
            drawRocket(g, x, y, angle, t);
        } else {
            if (!exploded) {
                exploded = true;
                play(SoundEvents.GENERIC_EXPLODE.value());
            }
            drawExplosion(g, bx, by, (t - HIT) / (float) (END - HIT));
        }
    }

    private static void drawBomb(GuiGraphics g, float x, float y, long t) {
        var pose = g.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        float pulse = 1f + 0.12f * (float) Math.sin(t / 40.0);
        pose.scale(pulse, pulse);
        disc(g, 14, 0xFF15151C);
        g.fill(-8, -8, -3, -3, 0xFF6A6A80);   // shine
        g.fill(-4, -19, 4, -13, 0xFF44444F);  // cap
        g.fill(0, -25, 2, -19, 0xFFC8A060);   // fuse
        int spark = (t / 60) % 2 == 0 ? 0xFFFFF27A : 0xFFFF6A00;
        g.fill(-2, -29, 4, -23, spark);
        pose.popMatrix();
    }

    private static void drawRocket(GuiGraphics g, float x, float y, float angle, long t) {
        var pose = g.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.rotate(angle);
        g.fill(-2, -18, 2, -14, 0xFFE83B3B);  // nose
        g.fill(-4, -14, 4, -10, 0xFFE83B3B);
        g.fill(-5, -10, 5, 10, 0xFFEDEDF2);   // body
        g.fill(-2, -5, 2, -1, 0xFF3BA7E8);    // window
        g.fill(-10, 4, -5, 13, 0xFFE83B3B);   // fins
        g.fill(5, 4, 10, 13, 0xFFE83B3B);
        int flame = 12 + (int) ((t / 30) % 3) * 5;
        g.fill(-4, 10, 4, 10 + flame, 0xFFFF7A00);
        g.fill(-2, 10, 2, 10 + flame / 2, 0xFFFFF27A);
        pose.popMatrix();
    }

    private static void drawExplosion(GuiGraphics g, float x, float y, float p) {
        float out = 1f - (1f - p) * (1f - p); // fast start, slow finish
        float fade = 1f - p;

        // Screen flash
        if (p < 0.2f) {
            g.fill(0, 0, g.guiWidth(), g.guiHeight(),
                    color((1f - p / 0.2f) * 0.45f, 0xFFF4C0));
        }

        var pose = g.pose();
        pose.pushMatrix();
        pose.translate(x, y);

        // Fireball
        if (p < 0.45f) {
            float f = 1f - p / 0.45f;
            disc(g, (int) (12 + 45 * out), color(f * 0.8f, 0xFF5A00));
            disc(g, (int) (8 + 28 * out), color(f, 0xFFD23F));
        }

        // Shockwave ring
        float ring = 20 + 130 * out;
        for (int i = 0; i < 64; i++) {
            double a = Math.PI * 2 * i / 64;
            square(g, (float) Math.cos(a) * ring, (float) Math.sin(a) * ring,
                    2, color(fade, 0xFFFFFF));
        }

        // Firework sparks (same seed every frame so each spark keeps its path)
        int[] colors = {0xFF3B6B, 0xFFD23F, 0x3BE8B0, 0x3BA7E8, 0xC66BFF};
        Random r = new Random(start);
        for (int i = 0; i < 90; i++) {
            double a = r.nextDouble() * Math.PI * 2;
            float speed = 40 + r.nextFloat() * 110;
            int c = colors[r.nextInt(colors.length)];
            for (int trail = 0; trail < 4; trail++) {
                float q = Math.max(0, out - trail * 0.035f);
                float px = (float) Math.cos(a) * speed * q;
                float py = (float) Math.sin(a) * speed * q + 60 * p * p; // gravity
                square(g, px, py, trail == 0 ? 3 : 2, color(fade / (trail + 1), c));
            }
        }

        // Big text that pops in
        float scale = p < 0.15f ? 5f - 2f * (p / 0.15f) : 3f;
        pose.scale(scale, scale);
        float alpha = p < 0.7f ? 1f : Math.max(0.05f, (1f - p) / 0.3f);
        g.drawCenteredString(Minecraft.getInstance().font,
                Component.literal("KILL!"), 0, -4, color(alpha, 0xFFE14D));
        pose.popMatrix();
    }

    private static int color(float alpha, int rgb) {
        int a = (int) (Math.max(0f, Math.min(1f, alpha)) * 255);
        return (a << 24) | rgb;
    }

    private static void square(GuiGraphics g, float x, float y, int size, int argb) {
        int ix = Math.round(x), iy = Math.round(y);
        g.fill(ix, iy, ix + size, iy + size, argb);
    }

    private static void disc(GuiGraphics g, int radius, int argb) {
        for (int y = -radius; y <= radius; y++) {
            int half = (int) Math.sqrt(radius * radius - y * y);
            g.fill(-half, y, half + 1, y + 1, argb);
        }
    }
}
