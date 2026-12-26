package com.stashlarper;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Util;

import java.awt.Color;

/** Drawing helpers. */
public class Ui {
    public static int color1() { return 0xFF000000 | Color.HSBtoRGB(Config.c.hue1, Config.c.sat1, Config.c.bri1); }
    public static int color2() { return 0xFF000000 | Color.HSBtoRGB(Config.c.hue2, Config.c.sat2, Config.c.bri2); }

    public static int mix(int a, int b, float t) {
        int out = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            int x = a >>> shift & 255, y = b >>> shift & 255;
            out |= (int) (x + (y - x) * t) << shift;
        }
        return out;
    }

    /** Accent colour at a point across the screen; slides when animation is on. */
    public static int accent(float at) {
        if (Config.c.animatedGradient) at += (Util.getMeasuringTimeMs() % 4000) / 4000f;
        at %= 1f;
        return mix(color1(), color2(), at < 0.5f ? at * 2 : 2 - at * 2);
    }

    public static void round(DrawContext c, int x, int y, int w, int h, int color) {
        c.fill(x + 3, y, x + w - 3, y + h, color);
        int[] inset = {3, 1, 1};
        for (int i = 0; i < 3; i++) {
            c.fill(x + i, y + inset[i], x + i + 1, y + h - inset[i], color);
            c.fill(x + w - 1 - i, y + inset[i], x + w - i, y + h - inset[i], color);
        }
    }

    public static void gradient(DrawContext c, int x, int y, int w, int h) {
        for (int i = 0; i < w; i++) {
            int cut = i == 0 || i == w - 1 ? 2 : i == 1 || i == w - 2 ? 1 : 0;
            c.fill(x + i, y + cut, x + i + 1, y + h - cut, accent(i / 300f));
        }
    }
}
