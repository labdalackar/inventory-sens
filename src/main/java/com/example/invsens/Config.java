package com.example.invsens;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Tiny JSON config: config/inventory-sensitivity.json */
public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("inventory-sensitivity.json");

    /** 1.0 = normal cursor speed, 0.5 = half speed, 2.0 = double speed. */
    public double multiplier = 0.5;
    /** false = only the player inventory (survival + creative). true = chests, furnaces, etc. too. */
    public boolean allContainers = false;

    private static Config instance = new Config();

    public static Config get() {
        return instance;
    }

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                Config c = GSON.fromJson(Files.readString(FILE), Config.class);
                if (c != null) instance = c;
            }
        } catch (Exception e) {
            InventorySensitivityClient.LOGGER.warn("Could not read config, using defaults", e);
        }
        instance.multiplier = clamp(instance.multiplier);
        save();
    }

    public static void save() {
        try {
            Files.writeString(FILE, GSON.toJson(instance));
        } catch (IOException e) {
            InventorySensitivityClient.LOGGER.warn("Could not save config", e);
        }
    }

    public static double clamp(double v) {
        if (Double.isNaN(v)) return 1.0;
        return Math.max(0.05, Math.min(5.0, v));
    }
}
