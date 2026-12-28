package com.ifels.cfx.wands.forge;

import com.ifels.cfx.wands.WandsCompat;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Forge entry point (MC 1.20.1).
 *
 * <p>All behavior lives in {@code WandsKeyPollMixin}; this entry point only writes one startup
 * log line so a support log shows the mod loaded.</p>
 *
 * <p>The mod is declared {@code side="CLIENT"} in {@code mods.toml}; the distance check here is a
 * second guard so a dedicated server never runs the client log path.</p>
 */
@Mod(WandsCompat.MOD_ID)
public final class WandsForge {

    public WandsForge() {
        if (FMLEnvironment.dist != Dist.CLIENT) {
            return;
        }
        WandsCompat.logStatus("Forge");
    }
}
