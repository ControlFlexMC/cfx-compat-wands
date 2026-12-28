package com.ifels.cfx.wands;

import org.objectweb.asm.tree.ClassNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/**
 * Writes one INFO line when Mixin accepts the hook, so a support log shows the bridge is live
 * without enabling Mixin debug logging (the "Mixing ..." line is DEBUG-only, and Fabric has no
 * debug.log by default). It never gates a mixin: the target is a required dependency and the
 * injection itself is fail-soft ({@code require = 0}).
 */
public final class WandsMixinPlugin implements IMixinConfigPlugin {

    private static final Logger LOGGER = LoggerFactory.getLogger(WandsCompat.MOD_ID);
    private static final String HOOK = "WandsKeyPollMixin";

    @Override
    public void onLoad(String mixinPackage) {
        LOGGER.info("[{}] mixin plugin loaded — hook={}", WandsCompat.MOD_ID, HOOK);
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.endsWith("." + HOOK)) {
            LOGGER.info("[{}] applying {} -> {} (Building Wands raw GLFW key poll)",
                    WandsCompat.MOD_ID, HOOK, targetClassName);
        }
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
