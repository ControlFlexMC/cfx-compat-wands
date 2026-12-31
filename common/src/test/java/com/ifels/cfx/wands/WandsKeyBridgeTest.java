package com.ifels.cfx.wands;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Building Wands registers its key mappings under the {@code key.wands.} translation-key
 * namespace and, on 1.21.11, the {@code wands:wands} {@code KeyMapping.Category} identifier.
 * The bridge must only consult those mappings when it translates the raw key code Building
 * Wands polls back into a KeyMapping state, otherwise an unrelated mod's binding on the same
 * key could press a wand key.
 */
class WandsKeyBridgeTest {

    @Test
    void acceptsBuildingWandsKeyMappings() {
        assertTrue(WandsKeyBridge.isWandKeyMapping("key.wands.wand_menu", "wands:wands"));
        assertTrue(WandsKeyBridge.isWandKeyMapping("key.wands.handbook", "minecraft:misc"));
        assertTrue(WandsKeyBridge.isWandKeyMapping("key.jump", "wands:wands"));
    }

    @Test
    void rejectsForeignKeyMappings() {
        assertFalse(WandsKeyBridge.isWandKeyMapping("key.jump", "minecraft:movement"));
        assertFalse(WandsKeyBridge.isWandKeyMapping("my.key.wands.x", "minecraft:movement"));
        assertFalse(WandsKeyBridge.isWandKeyMapping("key.jump", "wands:key.categories.wands"));
        assertFalse(WandsKeyBridge.isWandKeyMapping("key.jump", "key.categories.wands"));
        assertFalse(WandsKeyBridge.isWandKeyMapping("", ""));
        assertFalse(WandsKeyBridge.isWandKeyMapping(null, null));
    }
}
