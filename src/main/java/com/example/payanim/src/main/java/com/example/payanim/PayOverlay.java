package com.example.payanim;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import java.util.*;

public class PayOverlay {
    private record Cue(long at, SoundEvent sound, float pitch) {}

    private static AmountParser.Payment cur;
    private static int tier, nextCue;
    private static long startMs;
    private static List<Cue> cues = List.of();
    private static final Random RNG = new Random();

    private static final int[][] PAL = {
        {0xFFFFFF, 0xAAAAAA}, {0x55FF55, 0xFFFFFF}, {0x55FFFF, 0x5577FF},
        {0xFFAA00, 0xFFFF55}, {0xFF55FF, 0xAA00FF}, {0xFFD700, 0xFFFFFF}};
    private static final long[] DUR = {2500, 3200, 4200, 5200, 6500, 9000};
    private static final String[] LABEL = {"PAYMENT", "NICE PAYMENT", "BIG PAYMENT",
        "HUGE PAYMENT", "INSANE PAYMENT", "LEGENDARY PAYMENT"};

    public static void start(AmountParser.Payment p) {
        cur = p;
        tier = AmountParser.tier(p.amount());
        startMs = System.currentTimeMillis();
        nextCue = 0;
        cues = switch (tier) {
            case 0 -> List.of(new Cue(0, SoundEvents.EXPERIENCE_ORB_PICKUP, 1.2f));
            case 1 -> List.of(new Cue(0, SoundEvents.PLAYER_LEVELUP, 1.3f));
            case 2 -> List.of(new Cue(0, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f),
                              new Cue(300, SoundEvents.AMETHYST_BLOCK_CHIME, 1.5f));
            case 3 -> List.of(new Cue(0, SoundEvents.FIREWORK_ROCKET_BLAST, 1f),
                              new Cue(250, SoundEvents.TOTEM_USE, 1.2f),
                              new Cue(600, SoundEvents.FIREWORK_ROCKET_TWINKLE, 1f));
            case 4 -> List.of(new Cue(0, SoundEvents.LIGHTNING_BOLT_THUNDER, 1f),
                              new Cue(200, SoundEvents.BEACON_ACTIVATE, 1f),
                              new Cue(800, SoundEvents.TOTEM_USE, 1f));
            default -> List.of(new Cue(0, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.8f),
                               new Cue(0, SoundEvents.ENDER_DRAGON_GROWL, 1f),
                               new Cue(700, SoundEvents.BEACON_ACTIVATE, 0.8f),
                               new Cue(1500, SoundEvents.TOTEM_USE, 1f),
                               new Cue(2500, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f));
        };
    }

    private static float ease(float x) {
        x = Math.max(0f, Math.min(1f, x));
        return 1f - (1f - x) * (1f - x) * (1f - x);
    }

    private static void px(GuiGraphics g, float x, float y, int size, float alpha, int rgb) {
        int a = (int) Math.max(0, Math.min(255, alpha));
        if (a < 5) return;
        g.fill((int) x, (int) y, (int) x + size, (int) y + size, (a << 24) | (rgb & 0xFFFFFF));
    }

    private static int rainbow(float t) {
        return java.awt.Color.HSBtoRGB(t - (float) Math.floor(t), 0.8f, 1f) & 0xFFFFFF;
    }

    private static String compact(double v) {
        if (v >= 1e12) return String.format(Locale.ROOT, "%.2fT", v / 1e12);
        if (v >= 1e9) return String.format(Locale.ROOT, "%.2fB", v / 1e9);
        if (v >= 1e6) return String.format(Locale.ROOT, "%.2fM", v / 1e6);
        if (v >= 1e3) return String.format(Locale.ROOT, "%.1fK", v / 1e3);
        return String.valueOf((long) v);
    }

    public static void render(GuiGraphics g, DeltaTracker dt) {
        if (cur == null) return;
        long t = System.currentTimeMillis() - startMs;
        long dur = DUR[tier];
        if (t > dur) { cur = null; return; }
        var mc = Minecraft.getInstance();
        while (nextCue < cues.size() && cues.get(nextCue).at() <= t) {
            Cue c = cues.get(nextCue++);
            mc.getSoundManager().play(SimpleSoundInstance.forUI(c.sound(), c.pitch()));
        }
        int w = g.guiWidth(), h = g.guiHeight();
        float a = 255f * Math.max(0f, Math.min(1f, Math.min(t / 250f, (dur - t) / 800f)));
        if (a < 5) return;
        float cx = w / 2f, cy = h / 3f;
        int c1 = tier == 5 ? rainbow(t / 1500f) : PAL[tier][0];
        int c2 = PAL[tier][1];

        // Bildschirm-Wackeln am Anfang, ab Stufe 3
        float shake = tier >= 3 ? Math.max(0f, 1f - t / 900f) * (tier - 2) * 3f : 0f;
        g.pose().pushMatrix();
        g.pose().translate((float) Math.sin(t * 0.09) * shake, (float) Math.cos(t * 0.11) * shake);

        flash(g, t, w, h, c1);
        if (tier >= 3) glowEdges(g, w, h, a, c1);
        if (tier >= 2) rays(g, t, cx, cy, a, c1);
        if (tier >= 1) rings(g, t, cx, cy, a, c1, c2);
        sparks(g, t, cx, cy, a, c1, c2);
        if (tier >= 2) confetti(g, t, w, h, a, c1, c2);
        if (tier >= 4) bars(g, t, w, h, a);
        text(g, mc, t, cx, cy, a, c1, c2);

        g.pose().popMatrix();
    }

    private static void flash(GuiGraphics g, long t, int w, int h, int rgb) {
        if (tier < 2) return;
        float f = t < 500 ? 1f - t / 500f : 0f;
        if (tier >= 4 && t > 900 && t < 1300) f = Math.max(f, 0.7f * (1f - (t - 900) / 400f));
        if (f > 0f) g.fill(-20, -20, w + 20, h + 20, ((int) (f * (60 + tier * 18)) << 24) | (rgb & 0xFFFFFF));
    }

    private static void glowEdges(GuiGraphics g, int w, int h, float a, int rgb) {
        for (int i = 0; i < 10; i++) {
            int c = ((int) (a * 0.30f * (1f - i / 10f)) << 24) | (rgb & 0xFFFFFF);
            int o = i * 5;
            g.fill(0, o, w, o + 5, c);
            g.fill(0, h - o - 5, w, h - o, c);
            g.fill(o, 0, o + 5, h, c);
            g.fill(w - o - 5, 0, w - o, h, c);
        }
    }

    // Drehende Lichtstrahlen
    private static void rays(GuiGraphics g, long t, float cx, float cy, float a, int rgb) {
        int n = 6 + tier * 3;
        float len = (90 + tier * 45) * ease(t / 700f);
        float base = t * 0.0007f * (tier >= 4 ? 2f : 1f);
        for (int k = 0; k < n; k++) {
            double ang = base + k * 6.2832 / n;
            float cs = (float) Math.cos(ang), sn = (float) Math.sin(ang);
            for (float d = 12; d < len; d += 4)
                px(g, cx + cs * d, cy + sn * d, 2, a * 0.6f * (1f - d / len), k % 2 == 0 ? rgb : 0xFFFFFF);
        }
    }

    // Schockwellen
    private static void rings(GuiGraphics g, long t, float cx, float cy, float a, int c1, int c2) {
        int n = 1 + tier / 2;
        for (int j = 0; j < n; j++) {
            float rt = (t - j * 280L) / 1300f;
            if (rt < 0 || rt > 1) continue;
            float r = ease(rt) * (110 + tier * 55);
            int pts = (int) (r * 1.2f) + 24;
            for (int p = 0; p < pts; p++) {
                double ang = p * 6.2832 / pts;
                px(g, cx + (float) Math.cos(ang) * r, cy + (float) Math.sin(ang) * r * 0.55f,
                   2, a * (1f - rt), p % 3 == 0 ? c2 : c1);
            }
        }
    }

    // Funken mit Schweif
    private static void sparks(GuiGraphics g, long t, float cx, float cy, float a, int c1, int c2) {
        float prog = t / 1800f;
        if (prog > 1f) return;
        int n = 10 + tier * 12;
        for (int i = 0; i < n; i++) {
            RNG.setSeed(i * 7919L + 13);
            double ang = RNG.nextDouble() * 6.2832;
            float spd = 60 + RNG.nextFloat() * (80 + tier * 40);
            for (int k = 0; k < 4; k++) {
                float pt = Math.max(0f, prog - k * 0.025f);
                float r = spd * ease(pt) * 1.6f;
                px(g, cx + (float) Math.cos(ang) * r, cy + (float) Math.sin(ang) * r + pt * pt * 90f,
                   k == 0 ? 3 : 2, a * (1f - prog) * (1f - k * 0.25f),
                   k == 0 ? 0xFFFFFF : (i % 2 == 0 ? c1 : c2));
            }
        }
    }

    // Konfetti und Goldregen
    private static void confetti(GuiGraphics g, long t, int w, int h, float a, int c1, int c2) {
        int n = 18 * tier;
        for (int i = 0; i < n; i++) {
            RNG.setSeed(i * 104729L + 7);
            float x0 = RNG.nextFloat() * w;
            float spd = 0.05f + RNG.nextFloat() * 0.10f;
            float tt = t - RNG.nextFloat() * 1200f;
            if (tt < 0) continue;
            float y = -10 + tt * spd;
            if (y > h) continue;
            float x = x0 + (float) Math.sin(tt / 280f + i) * 14f;
            int col = switch (i % 4) {
                case 0 -> c1; case 1 -> c2; case 2 -> 0xFFD700;
                default -> tier == 5 ? rainbow(i / 20f + t / 2000f) : 0xFFFFFF;
            };
            px(g, x, y, 2 + (i % 3), a, col);
            if (tier >= 3 && ((int) (tt / 120) + i) % 2 == 0) px(g, x + 1, y + 1, 1, a, 0xFFFFFF);
        }
    }

    // Kino-Balken fuer die obersten Stufen
    private static void bars(GuiGraphics g, long t, int w, int h, float a) {
        int bh = (int) (h * 0.09f * ease(t / 450f) * (a / 255f));
        int black = ((int) (a * 0.9f) << 24);
        int gold = ((int) a << 24) | 0xFFD700;
        g.fill(0, 0, w, bh, black);
        g.fill(0, h - bh, w, h, black);
        g.fill(0, bh, w, bh + 1, gold);
        g.fill(0, h - bh - 1, w, h - bh, gold);
    }

    private static void text(GuiGraphics g, Minecraft mc, long t, float cx, float cy, float a, int c1, int c2) {
        var f = mc.font;
        float roll = ease(t / (500f + tier * 300f));
        String amt = "+" + (roll >= 1f ? cur.raw() : "$" + compact(cur.amount() * roll));
        float base = 2.4f + tier * 0.9f;
        float s = t < 320
            ? base * (0.25f + 0.75f * (t / 320f) + 0.4f * (float) Math.sin(Math.PI * t / 320f))
            : base * (1f + (tier >= 2 ? 0.05f * (float) Math.sin(t / 110.0) : 0f));
        float jx = 0, jy = 0;
        if (tier >= 4 && t < 1000) { jx = (float) Math.sin(t * 0.7) * 2f; jy = (float) Math.cos(t * 0.9) * 2f; }
        int ia = (int) a << 24;

        // Titel ueber dem Betrag
        float ls = 1.2f + tier * 0.15f;
        StringBuilder sb = new StringBuilder();
        for (char ch : LABEL[tier].toCharArray()) sb.append(ch).append(' ');
        String label = sb.toString().trim();
        g.pose().pushMatrix();
        g.pose().translate(cx, cy - 10 - 9 * ls);
        g.pose().scale(ls, ls);
        g.drawString(f, label, -f.width(label) / 2, 0, ia | c2, true);
        g.pose().popMatrix();

        // Betrag
        g.pose().pushMatrix();
        g.pose().translate(cx + jx, cy + jy);
        g.pose().scale(s, s);
        int tw = f.width(amt);
        if (tier >= 3) {
            for (int[] o : new int[][] {{-1, 0}, {1, 0}, {0, -1}, {0, 1}})
                g.drawString(f, amt, -tw / 2 + o[0], o[1], ((int) (a * 0.35f) << 24) | c2, false);
        }
        if (tier >= 4) {
            int x = -tw / 2;
            for (int i = 0; i < amt.length(); i++) {
                String ch = String.valueOf(amt.charAt(i));
                int col = tier == 5 ? rainbow(t / 1200f + i * 0.06f) : (i % 2 == 0 ? c1 : c2);
                g.drawString(f, ch, x, (int) (Math.sin(t / 150.0 + i) * 1.2), ia | col, true);
                x += f.width(ch);
            }
        } else {
            g.drawString(f, amt, -tw / 2, 0, ia | c1, true);
        }
        g.pose().popMatrix();

        // Name
        String who = cur.player() + " paid you";
        g.pose().pushMatrix();
        g.pose().translate(cx, cy + 9 * s + 8);
        g.pose().scale(1.4f, 1.4f);
        g.drawString(f, who, -f.width(who) / 2, 0, ia | 0xFFFFFF, true);
        g.pose().popMatrix();
    }
}
