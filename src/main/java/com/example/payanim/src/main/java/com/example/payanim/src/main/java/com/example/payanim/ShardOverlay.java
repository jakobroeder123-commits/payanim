package com.example.payanim;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import java.util.regex.*;

public class ShardOverlay {
    private static int count;
    private static long startMs;
    private static final Pattern P = Pattern.compile(
        "you earned (one|a|\\d+) shards?", Pattern.CASE_INSENSITIVE);

    public static int parse(String msg) {
        Matcher m = P.matcher(msg);
        if (!m.find()) return 0;
        String n = m.group(1);
        return (n.equalsIgnoreCase("one") || n.equalsIgnoreCase("a")) ? 1 : Integer.parseInt(n);
    }

    public static void start(int n) {
        count = n;
        startMs = System.currentTimeMillis();
        var sm = Minecraft.getInstance().getSoundManager();
        sm.play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 1.6f));
        sm.play(SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.7f));
    }

    private static float ease(float x) {
        x = Math.max(0f, Math.min(1f, x));
        return 1f - (1f - x) * (1f - x) * (1f - x);
    }

    public static void render(GuiGraphics g, DeltaTracker dt) {
        if (count <= 0) return;
        long t = System.currentTimeMillis() - startMs;
        long dur = 3600;
        if (t > dur) { count = 0; return; }
        var f = Minecraft.getInstance().font;

        float slide = Math.min(ease(t / 400f), ease((dur - t) / 400f));
        int a = (int) (255 * Math.min(1f, slide * 1.5f));
        if (a < 5) return;
        int cw = 160, ch = 36, y = 40;
        int x = (int) (g.guiWidth() - 10 - cw * slide);
        int cyan = 0x55FFFF;

        // Karte mit Rahmen
        g.fill(x, y, x + cw, y + ch, ((int) (a * 0.75f) << 24) | 0x101828);
        int bc = (a << 24) | cyan;
        g.fill(x, y, x + cw, y + 1, bc);
        g.fill(x, y + ch - 1, x + cw, y + ch, bc);
        g.fill(x, y, x + 1, y + ch, bc);
        g.fill(x + cw - 1, y, x + cw, y + ch, bc);

        // Glanzstreifen, der ueber die Karte wandert
        int sx = x + (int) (((t % 1200) / 1200f) * (cw + 20)) - 10;
        if (sx > x && sx + 6 < x + cw)
            g.fill(sx, y + 1, sx + 6, y + ch - 1, ((int) (a * 0.18f) << 24) | 0xFFFFFF);

        // Kristall, schwebt leicht
        int gx = x + 20, gy = y + ch / 2 + (int) (Math.sin(t / 200.0) * 2);
        for (int i = -10; i <= 10; i++) {
            int wd = Math.round(8f * (1f - Math.abs(i) / 11f)) + 1;
            g.fill(gx - wd, gy + i, gx, gy + i + 1, (a << 24) | 0x2299BB);
            g.fill(gx, gy + i, gx + wd, gy + i + 1, (a << 24) | 0x99FFFF);
        }
        g.fill(gx - 3, gy - 5, gx - 1, gy - 2, (a << 24) | 0xFFFFFF);

        // Funkeln um den Kristall
        for (int i = 0; i < 6; i++) {
            float ph = ((t / 500f) + i * 0.37f) % 1f;
            double ang = i * 1.05 + t / 600.0;
            float r = 10 + ph * 14;
            int al = (int) (a * (1f - ph));
            if (al > 5) {
                int px = gx + (int) (Math.cos(ang) * r), py = gy + (int) (Math.sin(ang) * r);
                g.fill(px, py, px + 2, py + 2, (al << 24) | 0xFFFFFF);
            }
        }

        g.drawString(f, "+" + count + (count == 1 ? " Shard" : " Shards"), x + 40, y + 8, (a << 24) | cyan, true);
        g.drawString(f, "Visit the shard shop", x + 40, y + 21, ((int) (a * 0.8f) << 24) | 0xFFFFFF, true);
    }
}
