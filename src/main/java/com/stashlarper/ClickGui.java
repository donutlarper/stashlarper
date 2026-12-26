package com.stashlarper;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

import java.awt.Color;
import java.util.*;

/** The sidebar menu. */
public class ClickGui extends Screen {
    private static final int W = 340, H = 220, SIDE = 82;
    private static String category = "Bases";
    private String search = "";
    private int scroll;
    private long opened;
    private final Map<String, Float> anim = new HashMap<>();

    public ClickGui() { super(Text.literal("Stash Larper")); }

    @Override protected void init() {
        Module.refresh();
        opened = Util.getMeasuringTimeMs();
    }

    @Override public boolean shouldPause() { return false; }

    @Override public void renderBackground(DrawContext c, int mx, int my, float delta) {
        if (Config.c.blur) applyBlur(c);
        c.fill(0, 0, width, height, 0x80000000);
    }

    private int left() { return (width - W) / 2; }
    private int top() { return (height - H) / 2; }

    private List<Module> shown() {
        List<Module> out = new ArrayList<>();
        for (Module m : Module.ALL) {
            boolean match = !search.isEmpty() ? m.name.toLowerCase().contains(search.toLowerCase())
                    : category.equals("Favorites") ? Config.c.favorites.contains(m.id) : m.category.equals(category);
            if (match) out.add(m);
        }
        return out;
    }

    @Override public void render(DrawContext c, int mx, int my, float delta) {
        float t = Math.min(1f, (Util.getMeasuringTimeMs() - opened) * Config.c.animSpeed / 180f);
        int x = left(), y = top() + (int) ((1 - t) * (1 - t) * 30);
        Ui.round(c, x, y, W, H, 0xFF0E0E10);
        Ui.gradient(c, x + 6, y + 6, SIDE - 12, 18);
        c.drawCenteredTextWithShadow(textRenderer, "Stash Larper", x + SIDE / 2, y + 11, 0xFFFFFFFF);
        for (int i = 0; i < Module.CATEGORIES.length; i++) {
            String name = Module.CATEGORIES[i];
            int cy = y + 34 + i * 18;
            if (name.equals(category)) {
                Ui.round(c, x + 4, cy, SIDE - 8, 16, 0xFF26262B);
                Ui.gradient(c, x + 4, cy + 2, 3, 12);
            }
            c.drawTextWithShadow(textRenderer, name, x + 12, cy + 4, name.equals(category) ? 0xFFFFFFFF : 0xFF999999);
        }
        Ui.round(c, x + SIDE, y + 6, W - SIDE - 6, 16, 0xFF1A1A1E);
        c.drawTextWithShadow(textRenderer, search.isEmpty() ? "Type to search..." : search + "_",
                x + SIDE + 6, y + 10, search.isEmpty() ? 0xFF777777 : 0xFFFFFFFF);

        boolean colors = category.equals("Settings") && search.isEmpty();
        int listBottom = y + H - (colors ? 66 : 16);
        c.enableScissor(x + SIDE, y + 26, x + W - 6, listBottom);
        List<Module> list = shown();
        String tip = "";
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            int cx = x + SIDE + i % 2 * 127, cy = y + 26 + i / 2 * 30 - scroll;
            boolean on = m.get != null && m.get.getAsBoolean();
            float a = anim.getOrDefault(m.id, on ? 1f : 0f);
            a += ((on ? 1 : 0) - a) * Math.min(1f, delta * 0.4f * Config.c.animSpeed);
            anim.put(m.id, a);
            boolean hover = mx >= cx && mx < cx + 124 && my >= cy && my < cy + 27;
            Ui.round(c, cx, cy, 124, 27, Ui.mix(hover ? 0xFF222227 : 0xFF19191D, Ui.accent(i / 9f), a * 0.3f));
            c.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(m.name, 86), cx + 6, cy + 5, 0xFFFFFFFF);
            String sub = m.value.get().isEmpty() ? m.info : m.value.get();
            c.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(sub, 86), cx + 6, cy + 16, 0xFF888888);
            c.drawTextWithShadow(textRenderer, "*", cx + 95, cy + 11, Config.c.favorites.contains(m.id) ? 0xFFFFD040 : 0xFF555555);
            if (m.get != null) {
                Ui.round(c, cx + 103, cy + 9, 18, 10, Ui.mix(0xFF3A3A40, Ui.accent(0.5f), a));
                Ui.round(c, cx + 104 + (int) (a * 8), cy + 10, 8, 8, 0xFFFFFFFF);
            } else {
                c.drawTextWithShadow(textRenderer, ">", cx + 112, cy + 10, 0xFFAAAAAA);
            }
            if (hover) tip = m.info;
        }
        c.disableScissor();
        if (colors) {
            picker(c, x + SIDE, y + H - 63, "Color 1", Config.c.hue1, Config.c.sat1, Config.c.bri1);
            picker(c, x + SIDE + 127, y + H - 63, "Color 2", Config.c.hue2, Config.c.sat2, Config.c.bri2);
        }
        String foot = Module.waitingKey != null ? "Press a key (Esc cancels)" : tip.isEmpty() ? "Click * to favorite" : tip;
        c.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(foot, W - 16), x + 8, y + H - 11, 0xFF777777);
    }

    /** Three sliders: hue, saturation, brightness. */
    private void picker(DrawContext c, int x, int y, String label, float h, float s, float b) {
        c.drawTextWithShadow(textRenderer, label, x, y, 0xFFFFFFFF);
        float[] v = {h, s, b};
        for (int row = 0; row < 3; row++) {
            for (int i = 0; i < 120; i++) {
                float f = i / 119f;
                int col = Color.HSBtoRGB(row == 0 ? f : h, row == 1 ? f : row == 0 ? 1 : s, row == 2 ? f : row == 0 ? 1 : b);
                c.fill(x + i, y + 11 + row * 12, x + i + 1, y + 19 + row * 12, col);
            }
            int knob = x + (int) (v[row] * 119);
            c.fill(knob - 1, y + 9 + row * 12, knob + 2, y + 21 + row * 12, 0xFFFF4040);
        }
    }

    private boolean slide(double mx, double my) {
        if (!category.equals("Settings") || !search.isEmpty()) return false;
        for (int n = 0; n < 2; n++) {
            int x = left() + SIDE + n * 127, y = top() + H - 63 + 11;
            if (mx < x || mx >= x + 120 || my < y || my >= y + 36) continue;
            int row = (int) (my - y) / 12;
            float f = (float) ((mx - x) / 119);
            f = Math.max(0, Math.min(1, f));
            if (n == 0) { if (row == 0) Config.c.hue1 = f; else if (row == 1) Config.c.sat1 = f; else Config.c.bri1 = f; }
            else { if (row == 0) Config.c.hue2 = f; else if (row == 1) Config.c.sat2 = f; else Config.c.bri2 = f; }
            return true;
        }
        return false;
    }

    @Override public boolean mouseDragged(Click click, double dx, double dy) {
        return slide(click.x(), click.y());
    }

    private void click() {
        if (Config.c.clickSounds)
            ClickableWidget.playClickSound(client.getSoundManager());
    }

    @Override public boolean mouseClicked(Click press, boolean doubled) {
        double mx = press.x(), my = press.y();
        int button = press.button();
        if (slide(mx, my)) return true;
        int x = left(), y = top();
        for (int i = 0; i < Module.CATEGORIES.length; i++) {
            int cy = y + 34 + i * 18;
            if (mx >= x && mx < x + SIDE - 4 && my >= cy && my < cy + 16) {
                category = Module.CATEGORIES[i]; search = ""; scroll = 0; click();
                return true;
            }
        }
        boolean colors = category.equals("Settings") && search.isEmpty();
        if (my < y + 26 || my >= y + H - (colors ? 66 : 16)) return false;
        List<Module> list = shown();
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            int cx = x + SIDE + i % 2 * 127, cy = y + 26 + i / 2 * 30 - scroll;
            if (mx < cx || mx >= cx + 124 || my < cy || my >= cy + 27) continue;
            if (mx >= cx + 92 && mx < cx + 102) {
                if (!Config.c.favorites.remove(m.id)) Config.c.favorites.add(m.id);
            } else if (m.get != null) {
                m.set.accept(!m.get.getAsBoolean());
            } else if (button == 1 && m.name.equals("Slots per chest")) {
                Config.c.fillSlots = Math.floorMod(Config.c.fillSlots - 1, 28);
            } else {
                m.run.run();
            }
            click();
            Config.save();
            return true;
        }
        return false;
    }

    @Override public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        int max = Math.max(0, (shown().size() + 1) / 2 * 30 - 150);
        scroll = (int) Math.max(0, Math.min(max, scroll - vertical * 20));
        return true;
    }

    @Override public boolean charTyped(CharInput input) {
        if (Module.waitingKey == null) { search += input.asString(); scroll = 0; }
        return true;
    }

    @Override public boolean keyPressed(KeyInput input) {
        int key = input.key();
        if (Module.waitingKey != null) {
            if (key != 256) {
                if (Module.waitingKey.equals("open")) Config.c.openKey = key;
                else if (Module.waitingKey.equals("hide")) Config.c.hideKey = key;
                else Config.c.freecamKey = key;
                Config.save();
            }
            Module.waitingKey = null;
            return true;
        }
        if (key == 259 && !search.isEmpty()) { search = search.substring(0, search.length() - 1); return true; }
        return super.keyPressed(input);
    }

    @Override public void close() {
        Module.waitingKey = null;
        Config.save();
        super.close();
    }
}
