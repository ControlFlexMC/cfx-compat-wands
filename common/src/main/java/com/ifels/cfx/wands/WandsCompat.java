package com.ifels.cfx.wands;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Shared startup logging for the loader entry points. */
public final class WandsCompat {

    public static final String MOD_ID = "cfx_compat_wands";

    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private WandsCompat() {
    }

    /**
     * One startup line so a support log shows the bridge loaded. Whether the mixin actually
     * hooked Building Wands' read point shows up later, on the first delivered key
     * ({@link WandsKeyBridge#reportFirstDelivery(int)}) and in the Mixin debug log.
     */
    public static void logStatus(String loader) {
        LOGGER.info("[{}] {} entry ready — Building Wands raw key poll bridged to ControlFlex input channels",
                MOD_ID, loader);
    }
}
