package com.stashlarper;

import net.minecraft.client.gui.DrawContext;

/** First launch: pick the menu key. */
public class SetupScreen extends GradientScreen {
    public SetupScreen() { super("Choose your menu key"); }

    @Override protected void init() {
        int x = width / 2 - 80, y = height / 2 - 26;
        button(x, y, 160, "Right Shift", () -> choose(344));
        button(x, y + 22, 160, "K", () -> choose(75));
        button(x, y + 44, 160, "Insert", () -> choose(260));
    }

    private void choose(int key) {
        Config.c.openKey = key;
        Config.c.setupDone = true;
        Config.save();
        close();
    }

    @Override public void renderBackground(DrawContext c, int mx, int my, float delta) {
        panel(c, 200, 110);
    }
}
