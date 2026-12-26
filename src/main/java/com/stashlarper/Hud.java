package com.stashlarper;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Util;

import java.util.*;

public class Hud {
    public static boolean hidden;
    private record Note(String text, long start) { }
    private static final List<Note> notes = new ArrayList<>();

    public static void notify(String text) {
        notes.add(new Note(text, Util.getMeasuringTimeMs()));
    }

    public static void render(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (hidden || mc.player == null || mc.options.hudHidden) return;
        var font = mc.textRenderer;
        int w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight();
        if (Config.c.coords) {
            var p = mc.player.getBlockPos();
            c.getMatrices().pushMatrix();
            c.getMatrices().scale(0.75f, 0.75f);
            c.drawTextWithShadow(font, "XYZ " + p.getX() + " " + p.getY() + " " + p.getZ(), 4, 4, 0xFFFFFFFF);
            c.getMatrices().popMatrix();
        }
        if (Config.c.moduleList) {
            int y = 3;
            for (Module m : Module.ALL) {
                if (m.get == null || !m.get.getAsBoolean()) continue;
                int x = w - font.getWidth(m.name) - 4;
                c.drawTextWithShadow(font, m.name, x, y, Ui.mix(Ui.accent(y / 150f), 0xFFFFFFFF, 0.4f));
                y += 10;
            }
        }
        long now = Util.getMeasuringTimeMs();
        notes.removeIf(n -> now - n.start > 3000);
        int y = h - 40;
        for (Note n : notes) {
            long age = now - n.start;
            float in = Math.min(1f, Math.min(age, 3000 - age) / 250f);
            int width = font.getWidth(n.text) + 12;
            int x = w - (int) (width * in) - 2;
            Ui.round(c, x, y, width, 18, 0xE0101012);
            Ui.gradient(c, x, y + 16, width, 2);
            c.drawTextWithShadow(font, n.text, x + 6, y + 5, 0xFFFFFFFF);
            y -= 22;
        }
    }
}
