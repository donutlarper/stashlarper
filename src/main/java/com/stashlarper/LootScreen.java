package com.stashlarper;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Click;
import net.minecraft.item.ItemStack;

import java.util.List;

/** A pretend chest. Click an item to take a fake copy. */
public class LootScreen extends GradientScreen {
    private final List<List<ItemStack>> halves;

    public LootScreen(List<List<ItemStack>> halves) {
        super("Fake Storage");
        this.halves = halves;
    }

    private int left() { return width / 2 - 81; }
    private int top() { return height / 2 - halves.size() * 27; }

    @Override public void renderBackground(DrawContext c, int mx, int my, float delta) {
        panel(c, 180, halves.size() * 54 + 40);
    }

    @Override public void render(DrawContext c, int mx, int my, float delta) {
        super.render(c, mx, my, delta);
        ItemStack hover = ItemStack.EMPTY;
        for (int i = 0; i < halves.size() * 27; i++) {
            int x = left() + i % 9 * 18, y = top() + i / 9 * 18;
            ItemStack s = halves.get(i / 27).get(i % 27);
            boolean over = mx >= x && mx < x + 18 && my >= y && my < y + 18;
            c.fill(x + 1, y + 1, x + 17, y + 17, over ? 0xFFDDDDDD : 0xFF777777);
            c.drawItem(s, x + 1, y + 1);
            c.drawStackOverlay(textRenderer, s, x + 1, y + 1);
            if (over) hover = s;
        }
        if (!hover.isEmpty()) c.drawItemTooltip(textRenderer, hover, mx, my);
    }

    @Override public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        int col = (int) Math.floor((mx - left()) / 18), row = (int) Math.floor((my - top()) / 18);
        if (col >= 0 && col < 9 && row >= 0 && row < halves.size() * 3) {
            int i = row * 9 + col;
            ItemStack s = halves.get(i / 27).get(i % 27);
            if (!s.isEmpty() && client.player.getInventory().getEmptySlot() >= 0) {
                FakeBase.give(s);
                halves.get(i / 27).set(i % 27, ItemStack.EMPTY);
            }
            return true;
        }
        return super.mouseClicked(click, doubled);
    }
}
