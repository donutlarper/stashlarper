package com.stashlarper;

import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.*;
import java.util.*;

/** All settings. Saved as config/stashlarper/<profile>.json */
public class Config {
    public static class Base {
        public String file, place;
        public int x, y, z, turns;
        public boolean mirror;
    }

    public boolean setupDone = false, fullbright = false;
    public int freecamKey = 71; // G
    public float freecamSpeed = 1f;
    public int openKey = 344, hideKey = 295; // Right Shift, F6
    public float hue1 = 0f, sat1 = 0f, bri1 = 0.05f;   // black
    public float hue2 = 0f, sat2 = 0f, bri2 = 0.75f;   // light grey
    public boolean animatedGradient = true, blur = false;
    public float animSpeed = 1f;
    public boolean moduleList = true, coords = true, notifications = true;
    public boolean breakSounds = true, particles = true, clickSounds = true;
    public boolean arrowMove = true, remember = true, chestLoot = false, doors = true, redDot = true;
    public int appear = 0;      // 0 instant, 1 layers, 2 random
    public int fillSlots = 14;  // loot slots per chest
    public String loot = "diamond:32, netherite_ingot:8, enchanted_golden_apple:4, totem_of_undying:1, shulker_box:1";
    public Set<String> favorites = new HashSet<>(), favoriteFiles = new HashSet<>();
    public List<Base> bases = new ArrayList<>();

    public static Config c = new Config();
    public static String profile = "default";

    private static Path dir() { return FabricLoader.getInstance().getConfigDir().resolve("stashlarper"); }

    public static void save() {
        try {
            Files.createDirectories(dir());
            Files.writeString(dir().resolve(profile + ".json"), new GsonBuilder().setPrettyPrinting().create().toJson(c));
            Files.writeString(dir().resolve("active.txt"), profile);
        } catch (Exception e) { e.printStackTrace(); }
    }

    public static void load(String name) {
        profile = name;
        try {
            Path f = dir().resolve(name + ".json");
            if (Files.exists(f)) {
                Config read = new GsonBuilder().create().fromJson(Files.readString(f), Config.class);
                if (read != null) c = read;
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    public static void loadActive() {
        String name = "default";
        try { name = Files.readString(dir().resolve("active.txt")).trim(); } catch (Exception ignored) { }
        load(name);
    }
}
