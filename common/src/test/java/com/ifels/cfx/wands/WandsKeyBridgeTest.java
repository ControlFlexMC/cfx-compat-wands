package com.ifels.cfx.wands;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Building Wands registers its key mappings under the {@code key.wands.} namespace and
 * {@code key.categories.wands} category. The bridge must only consult those mappings when it
 * translates the raw key code Building Wands polls back into a KeyMapping state, otherwise an
 * unrelated mod's binding on the same key could press a wand key.
 */
class WandsKeyBridgeTest {

    @Test
    void acceptsBuildingWandsKeyMappings() {
        assertTrue(WandsKeyBridge.isWandKeyMapping("key.wands.wand_menu", "key.categories.wands"));
        assertTrue(WandsKeyBridge.isWandKeyMapping("key.wands.handbook", "key.categories.misc"));
        assertTrue(WandsKeyBridge.isWandKeyMapping("key.jump", "key.categories.wands"));
    }

    @Test
    void rejectsForeignKeyMappings() {
        assertFalse(WandsKeyBridge.isWandKeyMapping("key.jump", "key.categories.movement"));
        assertFalse(WandsKeyBridge.isWandKeyMapping("my.key.wands.x", "key.categories.movement"));
        assertFalse(WandsKeyBridge.isWandKeyMapping("", ""));
        assertFalse(WandsKeyBridge.isWandKeyMapping(null, null));
    }
}
