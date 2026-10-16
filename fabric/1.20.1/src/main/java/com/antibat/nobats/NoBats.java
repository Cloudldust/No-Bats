package com.antibat.nobats;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * No Bats - keeps bats out of the world on Fabric.
 * <p>
 * Fabric has no cancellable "entity joins the level" event, so the blocking itself lives in
 * {@link com.antibat.nobats.mixin.BatJoinBlockerMixin}, which hooks the single place every entity
 * passes through when it is added to a level. This is the only Mixin in the mod; the Forge and
 * NeoForge targets are pure event handlers.
 */
public final class NoBats implements ModInitializer {
    /** Must match {@code mod_id} in gradle.properties and the "id" in fabric.mod.json. */
    public static final String MOD_ID = "nobats";

    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        // Reads (or creates) config/nobats.json. The mixin keeps working even if this never runs,
        // because NoBatsConfig falls back to its defaults.
        NoBatsConfig.load(FabricLoader.getInstance().getConfigDir());
        LOGGER.info("No Bats loaded: bats will not be allowed to enter any level");
    }
}
