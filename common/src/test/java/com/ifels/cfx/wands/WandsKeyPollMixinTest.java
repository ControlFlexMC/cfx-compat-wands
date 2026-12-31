package com.ifels.cfx.wands;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Structural guard for the two pieces that cannot be unit-tested without launching Minecraft:
 * the mixin at Building Wands' read point and the bridge's key-state query.
 *
 * <p>It pins the two input channels the bridge has to consult (the {@code InputConstants} query
 * that carries ControlFlex's glfwPoll / virtualKbm synthetic state, and Building Wands'
 * {@code KeyMapping.isDown()} for the default keyMapping channel) and keeps the bridge read-only:
 * no global key state may be written and raw GLFW must not be called from the bridge.</p>
 */
class WandsKeyPollMixinTest {

    private static String read(String relative) throws IOException {
        Path path = Paths.get(relative);
        if (!Files.isRegularFile(path)) {
            path = Paths.get("..").resolve(relative);
        }
        assertTrue(Files.isRegularFile(path), "source not found: " + relative);
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    @Test
    void mixinTargetsBuildingWandsRawKeyPollAtReturn() throws IOException {
        String mixin = read("common/src/main/java/com/ifels/cfx/wands/mixin/WandsKeyPollMixin.java");
        assertTrue(mixin.contains("net.nicguzzo.wands.compat.Compat"));
        assertTrue(mixin.contains("isKeyDown"));
        assertTrue(mixin.contains("@Pseudo"));
        assertTrue(mixin.contains("require = 0"));
        assertTrue(mixin.contains("getReturnValueZ()"));
        assertTrue(mixin.contains("isControllerKeyDown"));
        assertTrue(mixin.contains("setReturnValue(true)"));
    }

    @Test
    void bridgeConsultsBothControllerChannels() throws IOException {
        String bridge = read("common/src/main/java/com/ifels/cfx/wands/WandsKeyBridge.java");
        assertTrue(bridge.contains("InputConstants.isKeyDown"));
        assertTrue(bridge.contains("isDown()"));
        assertTrue(bridge.contains("matches(event)"));
        assertTrue(bridge.contains("new KeyEvent(key, 0, 0, false)"));
        assertTrue(bridge.contains("InputConstants.isKeyDown(key)"));
        assertTrue(bridge.contains("isWandKeyMapping"));
        assertTrue(bridge.contains("key <= 0 || key >= SDL_SCANCODE_COUNT"));
        assertTrue(bridge.contains("InputConstants.isKeyDown(key)"));
        assertTrue(bridge.contains("mcWindow.handle() != window"));
        assertTrue(bridge.contains("categoryId(mapping.getCategory())"));
    }

    /** Comments explain why raw GLFW / setDown are avoided; only executable code is checked. */
    private static String stripComments(String source) {
        return source.replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("(?m)//.*$", "");
    }

    @Test
    void bridgeNeverWritesKeyStateOrCallsRawGlfw() throws IOException {
        String mixin = stripComments(
                read("common/src/main/java/com/ifels/cfx/wands/mixin/WandsKeyPollMixin.java"));
        String bridge = stripComments(
                read("common/src/main/java/com/ifels/cfx/wands/WandsKeyBridge.java"));
        String[] forbidden = {"setDown(", "setPressed(", "GLFW.glfwGetKey", "GlfwPollKeyState"};
        for (String source : new String[]{mixin, bridge}) {
            for (String token : forbidden) {
                assertFalse(source.contains(token), "bridge must stay read-only: found " + token);
            }
        }
    }
}
