package com.antibat.nobats.mixin;

import com.antibat.nobats.NoBats;
import com.antibat.nobats.NoBatsConfig;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Blocks bats from ever entering a level.
 * <p>
 * {@code PersistentEntitySectionManager#addEntity(T, boolean)} is the single funnel every entity goes
 * through when it is added to a level: fresh spawns ({@code addNewEntity}), spawners, spawn eggs,
 * {@code /summon}, world generation ({@code addWorldGenChunkEntities}), legacy chunk data and entities
 * loaded from a save file ({@code processPendingLoads}). Returning {@code false} here means the entity
 * is simply never added, which is exactly what cancelling the equivalent Forge/NeoForge event does.
 * <p>
 * The handler deliberately never touches the level (no block lookups, no chunk access): the method can
 * run before the underlying chunk reaches {@code ChunkStatus.FULL}, and touching the world at that
 * point can deadlock chunk loading.
 */
@Mixin(PersistentEntitySectionManager.class)
public abstract class BatJoinBlockerMixin {
    @Inject(
            method = "addEntity(Lnet/minecraft/world/level/entity/EntityAccess;Z)Z",
            at = @At("HEAD"),
            cancellable = true
    )
    private void nobats$blockBatFromJoiningLevel(EntityAccess entity, boolean loadedFromDisk,
                                                 CallbackInfoReturnable<Boolean> callback) {
        if (!(entity instanceof Bat)) {
            return;
        }
        if (!NoBatsConfig.isRemoveBatsEnabled()) {
            return;
        }

        // Bats restored from a save file are only dropped when the user asked for a bat-free world.
        if (loadedFromDisk && !NoBatsConfig.isRemoveExistingBatsEnabled()) {
            return;
        }

        callback.setReturnValue(false);

        if (NoBats.LOGGER.isDebugEnabled()) {
            NoBats.LOGGER.debug("Blocked a bat from joining a level (loadedFromDisk={})", loadedFromDisk);
        }
    }
}
