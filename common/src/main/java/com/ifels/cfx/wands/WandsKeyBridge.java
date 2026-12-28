package com.ifels.cfx.wands;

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
}
