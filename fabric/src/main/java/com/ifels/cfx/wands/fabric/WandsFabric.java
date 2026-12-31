package com.ifels.cfx.wands.fabric;

import com.ifels.cfx.wands.WandsCompat;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

/**
 * Fabric entry point (MC 1.21.11).
 *
 * <p>All behavior lives in {@code WandsKeyPollMixin}; this initializer only writes one startup
 * log line so a support log shows the mod loaded. {@code fabric.mod.json} declares
 * {@code "environment": "client"}, so it never runs on a dedicated server.</p>
 */
@Environment(EnvType.CLIENT)
public final class WandsFabric implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        WandsCompat.logStatus("Fabric");
    }
}
