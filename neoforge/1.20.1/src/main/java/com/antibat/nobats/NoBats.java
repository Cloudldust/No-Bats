package com.antibat.nobats;

import com.mojang.logging.LogUtils;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import org.slf4j.Logger;

/**
 * No Bats - keeps bats out of the world on NeoForge 1.20.1.
 * <p>
 * NeoForge 1.20.1 is API-compatible with Legacy Forge 1.20.1 (the loader registers itself under the
 * {@code forge} mod id and uses the {@code net.minecraftforge.*} packages), so this build is the
 * same pure event handler as the Forge 1.20.1 target.
 * See {@link BatSpawnBlocker} for the blocking logic and {@link NoBatsConfig} for the settings.
 */
@Mod(NoBats.MOD_ID)
public final class NoBats {
    /** Must match {@code mod_id} in gradle.properties and the modId in META-INF/mods.toml. */
    public static final String MOD_ID = "nobats";

    public static final Logger LOGGER = LogUtils.getLogger();

    public NoBats() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, NoBatsConfig.SPEC);
        MinecraftForge.EVENT_BUS.addListener(BatSpawnBlocker::onEntityJoinLevel);
        LOGGER.info("No Bats loaded: bats will not be allowed to enter any level");
    }
}
