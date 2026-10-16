package com.antibat.nobats;

import com.mojang.logging.LogUtils;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

/**
 * No Bats - keeps bats out of the world on Forge 1.21.1.
 * <p>
 * See {@link BatSpawnBlocker} for the blocking logic and {@link NoBatsConfig} for the settings.
 * This build is a pure event handler: no Mixin, no changes to vanilla data.
 */
@Mod(NoBats.MOD_ID)
public final class NoBats {
    /** Must match {@code mod_id} in gradle.properties and the modId in META-INF/mods.toml. */
    public static final String MOD_ID = "nobats";

    public static final Logger LOGGER = LogUtils.getLogger();

    // Forge 1.21.x injects the mod loading context into the constructor.
    public NoBats(FMLJavaModLoadingContext context) {
        context.registerConfig(ModConfig.Type.COMMON, NoBatsConfig.SPEC);
        MinecraftForge.EVENT_BUS.addListener(BatSpawnBlocker::onEntityJoinLevel);
        LOGGER.info("No Bats loaded: bats will not be allowed to enter any level");
    }
}
