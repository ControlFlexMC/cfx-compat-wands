package com.ifels.cfx.wands;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The mixin plugin writes one INFO line at startup on both loaders, so a support log shows the
 * hook is live without enabling Mixin debug logging. It must allow the hook itself and never
 * gate any other mixin.
 */
class WandsMixinPluginTest {

    private static String read(String relative) throws IOException {
        Path path = Paths.get(relative);
        if (!Files.isRegularFile(path)) {
            path = Paths.get("..").resolve(relative);
        }
        assertTrue(Files.isRegularFile(path), "file not found: " + relative);
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    @Test
    void allowsTheHookAndUnrelatedMixins() {
        WandsMixinPlugin plugin = new WandsMixinPlugin();
        assertTrue(plugin.shouldApplyMixin("net.nicguzzo.wands.compat.Compat",
                "com.ifels.cfx.wands.mixin.WandsKeyPollMixin"));
        assertTrue(plugin.shouldApplyMixin("net.minecraft.client.Minecraft",
                "com.ifels.cfx.wands.mixin.SomeOtherMixin"));
    }

    @Test
    void pluginIsLoaderAgnosticAndLogsTheHook() throws IOException {
        String plugin = read("common/src/main/java/com/ifels/cfx/wands/WandsMixinPlugin.java");
        assertTrue(plugin.contains("WandsKeyPollMixin"));
        assertTrue(plugin.contains("applying {} -> {}"));
        assertTrue(plugin.contains("WandsCompat.MOD_ID"));
    }

    @Test
    void sharedMixinConfigRegistersThePluginAtJava17() throws IOException {
        // 1.20.1 has Forge and Fabric only; both loaders consume the single common config.
        String config = "common/src/main/resources/cfx-compat-wands.mixins.json";
        String json = read(config);
        assertTrue(json.contains("\"plugin\": \"com.ifels.cfx.wands.WandsMixinPlugin\""), config);
        assertTrue(json.contains("\"compatibilityLevel\": \"JAVA_17\""), config);
    }
}
