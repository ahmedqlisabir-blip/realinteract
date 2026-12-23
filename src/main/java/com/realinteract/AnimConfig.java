package com.realinteract;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraftforge.fml.loading.FMLPaths;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class AnimConfig {
    public boolean walk = true, run = true, crouch = true, jump = true, fall = true;
    public boolean swim = true, climb = true, turn = true, idle = true, interact = true;

    public static AnimConfig INSTANCE = new AnimConfig();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FMLPaths.CONFIGDIR.get().resolve("realinteract.json");

    public static void load() {
        try {
            if (!Files.exists(FILE)) { save(); return; }
            AnimConfig loaded = GSON.fromJson(Files.readString(FILE, StandardCharsets.UTF_8), AnimConfig.class);
            if (loaded != null) INSTANCE = loaded;
        } catch (Exception ignored) {}
    }

    public static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, GSON.toJson(INSTANCE), StandardCharsets.UTF_8);
        } catch (Exception ignored) {}
    }
}
