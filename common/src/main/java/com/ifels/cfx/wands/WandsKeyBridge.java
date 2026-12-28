package com.ifels.cfx.wands;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Read-only bridge from ControlFlex's input state to Building Wands' raw key poll.
 *
 * <p>Building Wands 3.3.4 reads its wand keys by polling {@code GLFW.glfwGetKey} directly
 * ({@code net.nicguzzo.wands.compat.Compat#isKeyDown}), so ControlFlex's Java-layer channels
 * cannot reach it. The bridge answers at that read point instead: a key that ControlFlex is
 * driving counts as down, while a physical press still returns through the untouched original
 * path.</p>
 */
public final class WandsKeyBridge {

    /** Translation-key prefix of Building Wands' own {@code KeyMapping}s. */
    public static final String WAND_KEY_PREFIX = "key.wands.";

    /** Category shared by Building Wands' own {@code KeyMapping}s. */
    public static final String WAND_KEY_CATEGORY = "key.categories.wands";

    private static final Logger LOGGER = LoggerFactory.getLogger(WandsCompat.MOD_ID);

    private static boolean reported;

    private WandsKeyBridge() {
    }

    /**
     * Whether a {@code KeyMapping} belongs to Building Wands. The bridge only consults these
     * mappings when translating a polled key code back into a binding state — an unrelated mod's
     * mapping on the same key must not press a wand key.
     */
    public static boolean isWandKeyMapping(String name, String category) {
        return (name != null && name.startsWith(WAND_KEY_PREFIX))
                || WAND_KEY_CATEGORY.equals(category);
    }

    /**
     * Whether Building Wands' raw GLFW poll for {@code key} should see the key as down because
     * ControlFlex is driving it.
     *
     * <p>Called only after the original GLFW read returned {@code false}, so a physical press
     * never reaches this method and keeps priority.</p>
     */
    public static boolean isControllerKeyDown(long window, int key) {
        // Building Wands only polls keyboard keys (Compat.getKeyCode returns -1 for mouse and
        // callers skip non-positive codes). Bail out before any GLFW query so an invalid code
        // cannot trigger GLFW error spam.
        if (key <= 0) {
            return false;
        }
        // glfwPoll + virtualKbm: ControlFlex's InputConstantsMixin makes InputConstants.isKeyDown
        // report its synthetic state on the MC window (and leaves the physical state alone).
        if (InputConstants.isKeyDown(window, key)) {
            return true;
        }
        // keyMapping channel: ControlFlex sets isDown on the bound Building Wands KeyMapping.
        // Building Wands polls a bare key code, so match it against its own mappings only.
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.getWindow() == null || mc.options == null) {
            return false;
        }
        if (window != mc.getWindow().getWindow()) {
            return false;
        }
        for (KeyMapping mapping : mc.options.keyMappings) {
            if (mapping.isDown()
                    && mapping.matches(key, -1)
                    && isWandKeyMapping(mapping.getName(), mapping.getCategory())) {
                return true;
            }
        }
        return false;
    }

    /**
     * One line per session on the first key the bridge delivers, so a support log shows the hook
     * fired. The mixin itself is fail-soft ({@code require = 0}); this line is the positive
     * signal that Building Wands actually asked about a controller-driven key.
     */
    public static void reportFirstDelivery(int key) {
        if (reported) {
            return;
        }
        reported = true;
        LOGGER.info("[{}] delivering controller key {} to Building Wands (Compat.isKeyDown)",
                WandsCompat.MOD_ID, key);
    }
}
