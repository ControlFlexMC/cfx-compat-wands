package com.ifels.cfx.wands;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Read-only bridge from ControlFlex's input state to Building Wands' raw key poll on MC 26.4.
 *
 * <p>Building Wands 3.3.5 reads its wand keys by polling the native keyboard state directly
 * ({@code net.nicguzzo.wands.compat.Compat#isKeyDown(long, int)} — on 26.4, where Minecraft moved
 * input from GLFW to SDL, that indexes {@code SDL_GetKeyboardState()} by SDL scancode), so
 * ControlFlex's Java-layer channels cannot reach it. The bridge answers at that read point
 * instead: a key that ControlFlex is driving counts as down, while a physical press still returns
 * through the untouched original path.</p>
 */
public final class WandsKeyBridge {

    /** Translation-key prefix of Building Wands' own {@code KeyMapping}s. */
    public static final String WAND_KEY_PREFIX = "key.wands.";

    /**
     * SDL_NUM_SCANCODES: the size of SDL's keyboard state buffer. 26.4's
     * {@link InputConstants#isKeyDown(int)} indexes that buffer without a bounds check, so keys
     * outside it must never reach it.
     */
    private static final int SDL_SCANCODE_COUNT = 512;

    /**
     * Identifier Building Wands registers its {@code KeyMapping.Category} under on 26.4
     * ({@code KeyMapping.Category.register(Identifier.fromNamespaceAndPath("wands", "wands"))}).
     * Since 1.21.11 a key-mapping category is an identifier rather than the old
     * {@code key.categories.wands} translation-key string.
     */
    public static final String WAND_CATEGORY_ID = "wands:wands";

    private static final Logger LOGGER = LoggerFactory.getLogger(WandsCompat.MOD_ID);

    private static boolean reported;

    private WandsKeyBridge() {
    }

    /**
     * Whether a {@code KeyMapping} belongs to Building Wands. The bridge only consults these
     * mappings when translating a polled key code back into a binding state — an unrelated mod's
     * mapping on the same key must not press a wand key.
     *
     * @param name       the mapping's translation key ({@link KeyMapping#getName()})
     * @param categoryId the mapping category's identifier string, {@code namespace:path}
     *                   ({@link KeyMapping.Category#id()}), or {@code null}
     */
    public static boolean isWandKeyMapping(String name, String categoryId) {
        return (name != null && name.startsWith(WAND_KEY_PREFIX))
                || WAND_CATEGORY_ID.equals(categoryId);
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
        // callers skip non-positive codes), and 26.4 hands over SDL scancodes: InputConstants and
        // SDL_GetKeyboardState index a 512-entry buffer, so bail out on anything outside it before
        // calling InputConstants (whose int overload does not bounds-check).
        if (key <= 0 || key >= SDL_SCANCODE_COUNT) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.getWindow() == null) {
            return false;
        }
        // Only the MC main window carries ControlFlex's synthetic state (its InputConstantsMixin
        // checks the same Window object), and key mappings belong to that window alone. Building
        // Wands still passes the MC window handle (Compat.getWindow()).
        Window mcWindow = mc.getWindow();
        if (mcWindow.handle() != window) {
            return false;
        }
        // glfwPoll + virtualKbm: ControlFlex's InputConstantsMixin makes InputConstants.isKeyDown
        // report its synthetic state (and leaves the physical SDL state alone). 26.4 moved input
        // to SDL and dropped the Window parameter: the int is an SDL scancode.
        if (InputConstants.isKeyDown(key)) {
            return true;
        }
        // keyMapping channel: ControlFlex sets isDown on the bound Building Wands KeyMapping.
        // Building Wands polls a bare key code, so match it against its own mappings only.
        // 26.4 matches bindings through a KeyEvent (event.key() is the SDL scancode); 26.4's
        // constructor takes an extra repeat flag that matches() ignores.
        if (mc.options == null) {
            return false;
        }
        KeyEvent event = new KeyEvent(key, 0, 0, false);
        for (KeyMapping mapping : mc.options.keyMappings) {
            if (mapping.isDown()
                    && mapping.matches(event)
                    && isWandKeyMapping(mapping.getName(), categoryId(mapping.getCategory()))) {
                return true;
            }
        }
        return false;
    }

    /** Identifier string ({@code namespace:path}) of a {@code KeyMapping.Category}, null-safe. */
    private static String categoryId(KeyMapping.Category category) {
        if (category == null || category.id() == null) {
            return null;
        }
        return category.id().toString();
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
