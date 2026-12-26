package com.stashlarper;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.util.Identifier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;

import java.util.HashSet;
import java.util.Set;

public class StashLarper implements ClientModInitializer {
    private final Set<Integer> held = new HashSet<>();

    @Override
    public void onInitializeClient() {
        Config.loadActive();
        Module.ALL.clear();
        HudElementRegistry.addLast(Identifier.of("stashlarper", "hud"), (context, counter) -> Hud.render(context));
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    /** True only on the tick a key goes down. */
    private boolean pressed(MinecraftClient mc, int key) {
        if (!InputUtil.isKeyPressed(mc.getWindow(), key)) { held.remove(key); return false; }
        return held.add(key);
    }

    private void tick(MinecraftClient mc) {
        FakeBase.tick(mc);
        if (mc.player == null) { Freecam.on = false; return; }
        Freecam.tick(mc);
        if (Module.ALL.isEmpty()) Module.refresh();
        boolean open = pressed(mc, Config.c.openKey), hide = pressed(mc, Config.c.hideKey);
        boolean right = pressed(mc, 262), leftKey = pressed(mc, 263), down = pressed(mc, 264),
                up = pressed(mc, 265), pageUp = pressed(mc, 266), pageDown = pressed(mc, 267);
        boolean cam = pressed(mc, Config.c.freecamKey);
        if (mc.currentScreen != null) return;
        if (!Config.c.setupDone) { mc.setScreen(new SetupScreen()); return; }
        if (open) mc.setScreen(new ClickGui());
        if (hide) Hud.hidden = !Hud.hidden;
        if (cam) Freecam.set(!Freecam.on);
        if (!Config.c.arrowMove) return;
        // Arrows are world directions: up = north, right = east.
        int dx = (right ? 1 : 0) - (leftKey ? 1 : 0), dz = (down ? 1 : 0) - (up ? 1 : 0);
        int dy = (pageUp ? 1 : 0) - (pageDown ? 1 : 0);
        if (dx != 0 || dy != 0 || dz != 0) FakeBase.move(dx, dy, dz, 0, false);
    }
}
