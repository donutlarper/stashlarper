package com.stashlarper;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.Click;
import net.minecraft.text.Text;

/** Shared black-and-white look. */
public abstract class GradientScreen extends Screen {
    protected GradientScreen(String title) { super(Text.literal(title)); }

    protected void panel(DrawContext c, int w, int h) {
        int x = (width - w) / 2, y = (height - h) / 2;
        c.fillGradient(0, 0, width, height, 0xB0000000, 0xB0606060);
        c.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFFFFFFFF);
        c.fillGradient(x, y, x + w, y + h, 0xFF000000, 0xFF555555);
        c.drawCenteredTextWithShadow(textRenderer, title, width / 2, y + 8, 0xFFFFFFFF);
    }

    @Override public boolean shouldPause() { return false; }

    protected void button(int x, int y, int w, String label, Runnable action) {
        addDrawableChild(new Btn(x, y, w, Text.literal(label), action));
    }

    private static class Btn extends ClickableWidget {
        private final Runnable action;
        Btn(int x, int y, int w, Text label, Runnable action) {
            super(x, y, w, 18, label);
            this.action = action;
        }
        @Override public void onClick(Click click, boolean doubled) { action.run(); }
        @Override protected void renderWidget(DrawContext c, int mx, int my, float delta) {
            boolean hot = isSelected();
            c.fillGradient(getX(), getY(), getX() + width, getY() + height,
                    hot ? 0xFFFFFFFF : 0xFF666666, hot ? 0xFFAAAAAA : 0xFF111111);
            var font = MinecraftClient.getInstance().textRenderer;
            c.drawText(font, getMessage(), getX() + (width - font.getWidth(getMessage())) / 2,
                    getY() + 5, hot ? 0xFF000000 : 0xFFFFFFFF, false);
        }
        @Override protected void appendClickableNarrations(NarrationMessageBuilder b) {
            appendDefaultNarrations(b);
        }
    }
}
