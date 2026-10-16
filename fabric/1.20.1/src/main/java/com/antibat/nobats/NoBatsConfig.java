package com.antibat.nobats;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Configuration for the Fabric build. Fabric has no built-in config system (and this mod depends on
 * nothing but the loader), so the two options are stored in {@code config/nobats.json}.
 * <p>
 * The option names are identical to {@code config/nobats-common.toml} on Forge and NeoForge. The file
 * is created with the defaults on the first launch; a missing or unreadable file never crashes the
 * game, it just falls back to the defaults.
 */
public final class NoBatsConfig {
    private static final String FILE_NAME = "nobats.json";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static final String REMOVE_BATS = "remove_bats";
    private static final String REMOVE_EXISTING_BATS = "remove_existing_bats";

    // Defaults are applied before the file is read, so a bat that somehow joins a level before the
    // config is loaded is still handled the same way as with the default configuration.
    private static volatile boolean removeBats = true;
    private static volatile boolean removeExistingBats = true;

    private NoBatsConfig() {}

    /**
     * Loads {@code nobats.json} from the given directory, writing the defaults when the file does
     * not exist yet.
     */
    public static void load(Path configDir) {
        Path file = configDir.resolve(FILE_NAME);
        boolean existent = Files.isRegularFile(file);

        if (existent) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
                if (json.has(REMOVE_BATS)) {
                    removeBats = json.get(REMOVE_BATS).getAsBoolean();
                }
                if (json.has(REMOVE_EXISTING_BATS)) {
                    removeExistingBats = json.get(REMOVE_EXISTING_BATS).getAsBoolean();
                }
                NoBats.LOGGER.info("No Bats config loaded from {}", file);
                return;
            } catch (Exception exception) {
                NoBats.LOGGER.warn("Could not read {}, using the default configuration", file, exception);
            }
        }

        writeDefaults(file);
    }

    private static void writeDefaults(Path file) {
        try {
            Files.createDirectories(file.getParent());
            JsonObject json = new JsonObject();
            json.addProperty(REMOVE_BATS, removeBats);
            json.addProperty(REMOVE_EXISTING_BATS, removeExistingBats);
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                GSON.toJson(json, writer);
            }
            NoBats.LOGGER.info("No Bats wrote the default configuration to {}", file);
        } catch (IOException exception) {
            NoBats.LOGGER.warn("Could not write the default configuration to {}", file, exception);
        }
    }

    public static boolean isRemoveBatsEnabled() {
        return removeBats;
    }

    public static boolean isRemoveExistingBatsEnabled() {
        return removeExistingBats;
    }
}
