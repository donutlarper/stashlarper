package com.stashlarper;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Freecam (your body stays put) and fullbright. */
public class Freecam {
    public static boolean on;
    public static Vec3d pos;
    public static float yaw, pitch;
    private static long last;
    private static boolean gaveVision;

    public static void set(boolean value) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        on = value;
        if (on) {
            pos = mc.player.getEyePos();
            yaw = mc.player.getYaw();
            pitch = mc.player.getPitch();
            last = Util.getMeasuringTimeMs();
            mc.interactionManager.cancelBlockBreaking();
        }
    }

    public static void look(double dx, double dy) {
        yaw += (float) dx * 0.15f;
        pitch = MathHelper.clamp(pitch + (float) dy * 0.15f, -90, 90);
    }

    /** Called every frame so flying is smooth. */
    public static void fly() {
        var keys = MinecraftClient.getInstance().options;
        long now = Util.getMeasuringTimeMs();
        double step = Math.min(100, now - last) / 1000.0 * 12 * Config.c.freecamSpeed;
        last = now;
        if (MinecraftClient.getInstance().currentScreen != null) return;
        if (keys.sprintKey.isPressed()) step *= 2.5;
        double f = (keys.forwardKey.isPressed() ? 1 : 0) - (keys.backKey.isPressed() ? 1 : 0);
        double s = (keys.leftKey.isPressed() ? 1 : 0) - (keys.rightKey.isPressed() ? 1 : 0);
        double u = (keys.jumpKey.isPressed() ? 1 : 0) - (keys.sneakKey.isPressed() ? 1 : 0);
        double a = Math.toRadians(yaw);
        pos = pos.add((-Math.sin(a) * f + Math.cos(a) * s) * step, u * step, (Math.cos(a) * f + Math.sin(a) * s) * step);
    }

    public static void tick(MinecraftClient mc) {
        if (on && (mc.player.hurtTime > 0 || mc.player.isDead())) {
            on = false;
            Hud.notify("Freecam off: you took damage");
        }
        var current = mc.player.getStatusEffect(StatusEffects.NIGHT_VISION);
        if (Config.c.fullbright && current == null) {
            mc.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, -1, 0, false, false, false));
            gaveVision = true;
        } else if (!Config.c.fullbright && gaveVision) {
            if (current != null && current.isInfinite()) mc.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
            gaveVision = false;
        }
    }
}
