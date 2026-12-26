package com.stashlarper;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.input.KeyInput;
import net.minecraft.util.Util;

import java.nio.file.*;
import java.util.*;
import java.util.function.*;

/** One card in the menu: a switch (get/set) or a button (run). */
public class Module {
    public final String category, name, info;
    public BooleanSupplier get;
    public Consumer<Boolean> set;
    public Runnable run;
    public Supplier<String> value = () -> "";
    public String id;

    private Module(String category, String name, String info) {
        this.category = category; this.name = name; this.info = info; this.id = category + "/" + name;
    }

    public static final List<Module> ALL = new ArrayList<>();
    public static final String[] CATEGORIES = {"Favorites", "Bases", "Placement", "Loot", "Visuals", "Settings"};
    /** "open" or "hide" while waiting for a key press. */
    public static String waitingKey;

    private static void toggle(String cat, String name, String info, BooleanSupplier g, Consumer<Boolean> s) {
        Module m = new Module(cat, name, info); m.get = g; m.set = s; ALL.add(m);
    }

    private static Module button(String cat, String name, String info, Runnable run) {
        Module m = new Module(cat, name, info); m.run = run; ALL.add(m); return m;
    }

    private static String key(int k) { return InputUtil.fromKeyCode(new KeyInput(k, 0, 0)).getLocalizedText().getString(); }

    public static Path folder() {
        return MinecraftClient.getInstance().runDirectory.toPath().resolve("schematics");
    }

    /** Rebuilt each time the menu opens, so new schematic files show up. */
    public static void refresh() {
        ALL.clear();
        Config c = Config.c;
        try {
            Files.createDirectories(folder());
            try (var walk = Files.walk(folder())) {
                walk.filter(p -> p.toString().endsWith(".litematic")).sorted().forEach(f -> {
                    String n = f.getFileName().toString().replace(".litematic", "");
                    button("Bases", n, "Click to add this base where you stand", () -> {
                        FakeBase.add(f);
                        Hud.notify("Added " + n);
                    });
                });
            }
        } catch (Exception e) { Hud.notify("Could not read schematics"); }
        button("Bases", "Open folder", "Put .litematic files here", () -> Util.getOperatingSystem().open(folder().toFile()));
        button("Bases", "Remove all bases", "Also clears fake items", FakeBase::removeAll);
        toggle("Bases", "Remember bases", "Bring them back after restarting", () -> c.remember, v -> c.remember = v);

        toggle("Placement", "Arrow key move", "Arrows move, PgUp/PgDn height", () -> c.arrowMove, v -> c.arrowMove = v);
        button("Placement", "Rotate", "Turn the newest base", () -> FakeBase.move(0, 0, 0, 1, false));
        button("Placement", "Mirror", "Flip the newest base", () -> FakeBase.move(0, 0, 0, 0, true));
        button("Placement", "Appear effect", "How bases appear", () -> c.appear = (c.appear + 1) % 3)
                .value = () -> new String[]{"Instant", "Layers", "Random"}[c.appear];

        toggle("Loot", "Chest loot", "Fill chests that have no saved data", () -> c.chestLoot, v -> c.chestLoot = v);
        button("Loot", "Slots per chest", "Left click more, right click less", () -> c.fillSlots = (c.fillSlots + 1) % 28)
                .value = () -> "" + c.fillSlots;
        button("Loot", "Copy loot list", "Copies your list to edit", () -> {
            MinecraftClient.getInstance().keyboard.setClipboard(c.loot);
            Hud.notify("Loot list copied");
        });
        button("Loot", "Paste loot list", "Format: diamond:32, elytra:1", () -> {
            c.loot = MinecraftClient.getInstance().keyboard.getClipboard();
            Hud.notify("Loot list updated");
        });
        button("Loot", "Clear fake items", "Removes them from your inventory", FakeBase::clearItems);
        toggle("Loot", "Red dot", "Marks fake items", () -> c.redDot, v -> c.redDot = v);

        toggle("Visuals", "Coordinates", "Small, top left", () -> c.coords, v -> c.coords = v);
        toggle("Visuals", "Module list", "Top right", () -> c.moduleList, v -> c.moduleList = v);
        toggle("Visuals", "Animated gradient", "Sliding accent colours", () -> c.animatedGradient, v -> c.animatedGradient = v);
        toggle("Visuals", "Break sounds", "For fake blocks", () -> c.breakSounds, v -> c.breakSounds = v);
        toggle("Visuals", "Break particles", "For fake blocks", () -> c.particles, v -> c.particles = v);
        toggle("Visuals", "Moving doors", "Doors and levers respond", () -> c.doors, v -> c.doors = v);
        toggle("Visuals", "Click sounds", "Menu sounds", () -> c.clickSounds, v -> c.clickSounds = v);
        toggle("Visuals", "Background blur", "Blur behind the menu", () -> c.blur, v -> c.blur = v);

        toggle("Visuals", "Fullbright", "See in the dark", () -> c.fullbright, v -> c.fullbright = v);
        toggle("Visuals", "Freecam", "Fly the camera around", () -> Freecam.on, Freecam::set);
        button("Visuals", "Freecam speed", "Click to cycle", () -> c.freecamSpeed = c.freecamSpeed >= 3 ? 0.5f : c.freecamSpeed + 0.5f)
                .value = () -> c.freecamSpeed + "x";
        button("Settings", "Freecam key", "Click, then press a key", () -> waitingKey = "freecam").value = () -> key(c.freecamKey);
        button("Settings", "Menu key", "Click, then press a key", () -> waitingKey = "open").value = () -> key(c.openKey);
        button("Settings", "Hide HUD key", "For recording", () -> waitingKey = "hide").value = () -> key(c.hideKey);
        button("Settings", "Animation speed", "Click to cycle", () -> c.animSpeed = c.animSpeed >= 2 ? 0.5f : c.animSpeed + 0.5f)
                .value = () -> c.animSpeed + "x";
        button("Settings", "Profile", "Click to switch (3 slots)", () -> {
            Config.save();
            String next = Config.profile.equals("default") ? "profile2" : Config.profile.equals("profile2") ? "profile3" : "default";
            var bases = Config.c.bases;
            int open = Config.c.openKey;
            Config.load(next);
            if (Config.c == c) Config.c = new Config();
            Config.c.bases = bases;
            Config.c.openKey = open;
            Config.c.setupDone = true;
            refresh();
        }).value = () -> Config.profile;
    }
}
