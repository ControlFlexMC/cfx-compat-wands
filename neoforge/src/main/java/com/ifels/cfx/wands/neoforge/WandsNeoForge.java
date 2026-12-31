package com.ifels.cfx.wands.neoforge;

import com.ifels.cfx.wands.WandsCompat;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;

/**
 * NeoForge entry point (MC 1.21.11).
 *
 * <p>All behavior lives in {@code WandsKeyPollMixin}; this entry point only writes one startup
 * log line so a support log shows the mod loaded.</p>
 *
 * <p>{@code dist = Dist.CLIENT} keeps the class out of a dedicated server.</p>
 */
@Mod(value = WandsCompat.MOD_ID, dist = Dist.CLIENT)
public final class WandsNeoForge {

    public WandsNeoForge() {
        WandsCompat.logStatus("NeoForge");
    }
}
