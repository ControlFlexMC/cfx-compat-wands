# Building Wands Bridge (MC 1.21.1) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Make Building Wands 3.3.4 wand keybinds (including the Wand Menu) respond to ControlFlex controller input on MC 1.21.1, on Fabric and NeoForge.

**Architecture:** Client-only compat mod with one mixin at Building Wands' raw key read point, `net.nicguzzo.wands.compat.Compat#isKeyDown(JI)Z`. When raw GLFW reports the key up, the bridge reports it down if `InputConstants.isKeyDown` sees ControlFlex's `glfwPoll`/`virtualKbm` synthetic state, or if a Building Wands `KeyMapping` bound to that key is down (default `keyMapping` channel). Read-only. `common/` is shared by `:fabric` and `:neoforge`; only metadata and entry points differ.

**Tech Stack:** Java 21, Gradle 8.8, Fabric Loom 1.7-SNAPSHOT + fabric-loader 0.19.5, NeoForge ModDev 2.0.141 + NeoForge 21.1.265, Sponge Mixin 0.8.5, JUnit 5.

**Spec:** `docs/superpowers/specs/2026-12-28-wands-bridge-design.md`

## Global Constraints

- MC 1.21.1 only; mod id `cfx_compat_wands`, version `0.9.1`, group `com.ifels`, package `com.ifels.cfx.wands`.
- Runtime deps: ControlFlex >= 0.9.1 required; Building Wands (`wands`) >= 3.3.4 required; Fabric Loader >= 0.19.5 / NeoForge 21.1+.
- Bridge is read-only: never call `KeyMapping.setDown` / `setPressed`, never mutate GLFW or ControlFlex state.
- Physical key always wins: a raw `true` from `Compat.isKeyDown` is never overridden.
- Fail soft on a changed Building Wands method: `@Pseudo`, `@Inject(require = 0)`, `defaultRequire: 0`.
- Local commits only; never push.

## Review Focus

- Building Wands polls a key that is not its own mapping (e.g. Y also bound to another mod's action): bridge must only look at `key.wands.*` / `key.categories.wands` mappings, so an unrelated mapping's `isDown()` cannot press a wand key.
- Invalid or mouse key codes reaching `Compat.isKeyDown` (<= 0): must return false without calling `InputConstants.isKeyDown`, avoiding GLFW invalid-key log spam.
- A future Building Wands removes/renames `Compat#isKeyDown`: mod must still load and do nothing, not crash.
- Physical keyboard held while a controller binding is also active: raw true must pass through untouched (no double handling, no state written).
- `window` handle is not Minecraft's main window: KeyMapping `isDown()` must not be consulted for a foreign window.

---

### Task 1: Scaffold the 1.21.1 multi-loader project

**Files:**
- Create: `settings.gradle`, `gradle.properties`, `fabric/build.gradle`, `neoforge/build.gradle`
- Create: `fabric/src/main/resources/fabric.mod.json`, `neoforge/src/main/resources/META-INF/neoforge.mods.toml`, `neoforge/src/main/resources/pack.mcmeta`
- Create: `common/src/main/java/com/ifels/cfx/wands/WandsCompat.java`
- Create: `fabric/src/main/java/com/ifels/cfx/wands/fabric/WandsFabric.java`, `neoforge/src/main/java/com/ifels/cfx/wands/neoforge/WandsNeoForge.java`
- Create: `tools/build-fabric.sh`, `tools/build-neoforge.sh`

**Interfaces:**
- Produces: `WandsCompat.MOD_ID = "cfx_compat_wands"`, `WandsCompat.logStatus(String loader)`.
- Produces: `:fabric` and `:neoforge` subprojects compiling `common/src/main/java` and `common/src/test/java`; `common/src/main/resources` copied into both jars.

- [x] **Step 1: Write Gradle root files** — copy the 1.21.1 layout from `cfx-compat-spookydoors` (`settings.gradle` with Loom 1.7-SNAPSHOT / moddev 2.0.141 / foojay 0.8.0, `include 'fabric', 'neoforge'`, `rootProject.name = 'cfx-compat-wands'`); `gradle.properties` with the Global Constraints values and `target_mod_id=wands`, `target_mod_version_range=>=3.3.4`, `target_mod_version_range_neoforge=[3.3.4,)`, `controlflex_version_range=>=0.9.1`, `controlflex_version_range_neoforge=[0.9.1,)`.
- [x] **Step 2: Write loader build scripts** — `fabric/build.gradle` and `neoforge/build.gradle` sharing `common/` sources; no fabric-api, no ControlFlex API dependency; Loom `defaultRefmapName = 'cfx_compat_wands.refmap.json'`; JUnit 5 on both.
- [x] **Step 3: Write loader metadata and entry points** — `fabric.mod.json` (`environment: client`, depends `controlflex`, `wands`), `neoforge.mods.toml` (deps `controlflex`, `wands` mandatory, `[[mixins]] config = "cfx-compat-wands.neoforge.mixins.json"`), entry points calling `WandsCompat.logStatus("Fabric"/"NeoForge")`.
- [x] **Step 4: Write build scripts** `tools/build-fabric.sh`, `tools/build-neoforge.sh` (build + deploy to `$MC_1_21_1_FABRIC_PATH` / `$MC_1_21_1_NEOFORGE_PATH`, `--release`, `--clean`).
- [x] **Step 5: Verify compile** — run `./gradlew :fabric:compileJava :neoforge:compileJava`; expected `BUILD SUCCESSFUL`.
- [x] **Step 6: Commit** — `feat: scaffold 1.21.1 Fabric and NeoForge bridge`.

### Task 2: Wand key mapping predicate (TDD)

**Files:**
- Create: `common/src/main/java/com/ifels/cfx/wands/WandsKeyBridge.java`
- Test: `common/src/test/java/com/ifels/cfx/wands/WandsKeyBridgeTest.java`

**Interfaces:**
- Produces: `public static boolean WandsKeyBridge.isWandKeyMapping(String name, String category)` — true when `name` starts with `"key.wands."` or `category` equals `"key.categories.wands"`; null-safe.

- [x] **Step 1: Write failing tests** — cases: `("key.wands.wand_menu", "key.categories.wands")` true; `("key.wands.handbook", "key.categories.misc")` true; `("key.jump", "key.categories.wands")` true; `("key.jump", "key.categories.movement")` false; `("my.key.wands.x", "key.categories.movement")` false; `("", "")` false; `(null, null)` false.
- [x] **Step 2: Run tests, watch RED** — `./gradlew :neoforge:test --tests '*WandsKeyBridgeTest*'`; expected compile failure: `WandsKeyBridge` / `isWandKeyMapping` missing.
- [x] **Step 3: Implement** `WandsKeyBridge` with constants `WAND_KEY_PREFIX`, `WAND_KEY_CATEGORY` and `isWandKeyMapping`.
- [x] **Step 4: Run tests, watch GREEN** — same command; expected PASS. Run `./gradlew :fabric:test`; expected PASS.
- [x] **Step 5: Commit** — `feat: match Building Wands key mappings by name or category`.

### Task 3: Key poll bridge + mixin (TDD)

**Files:**
- Modify: `common/src/main/java/com/ifels/cfx/wands/WandsKeyBridge.java` (add `isControllerKeyDown(long, int)`, `reportFirstDelivery(int)`)
- Create: `common/src/main/java/com/ifels/cfx/wands/mixin/WandsKeyPollMixin.java`
- Create: `common/src/main/resources/cfx-compat-wands.mixins.json`, `neoforge/src/main/resources/cfx-compat-wands.neoforge.mixins.json`
- Test: `common/src/test/java/com/ifels/cfx/wands/WandsKeyPollMixinTest.java`

**Interfaces:**
- Consumes: `WandsKeyBridge.isWandKeyMapping(String, String)`.
- Produces: `public static boolean WandsKeyBridge.isControllerKeyDown(long window, int key)`:
  1. `key <= 0` → false.
  2. `InputConstants.isKeyDown(window, key)` → true.
  3. `window == mc.getWindow().getWindow()` and any `mc.options.keyMappings` entry with `isDown() && matches(key, -1) && isWandKeyMapping(name, category)` → true.
  4. else false.
- Produces: `WandsKeyBridge.reportFirstDelivery(int key)` logs once per session.
- Produces: `WandsKeyPollMixin` injects `Compat#isKeyDown(JI)Z` at RETURN (cancellable, require = 0, remap = false), calls `isControllerKeyDown` only when the original value is false, logs delivery, `cir.setReturnValue(true)`.

- [x] **Step 1: Write failing structural test** — read the two sources; assert mixin mentions target `net.nicguzzo.wands.compat.Compat`, `isKeyDown`, `@Pseudo`, `require = 0`, `setReturnValue(true)`; bridge uses `InputConstants.isKeyDown`, `isDown()`, `matches(key, -1)`, `isWandKeyMapping`, and guards `key <= 0`; neither file contains `setDown(`, `setPressed(`, `GLFW.glfwGetKey`.
- [x] **Step 2: Run test, watch RED** — expected fail (mixin file missing).
- [x] **Step 3: Implement bridge + mixin + mixin configs.**
- [x] **Step 3b: Mixin plugin startup marker** — add `WandsMixinPlugin` (`IMixinConfigPlugin`, logs `mixin plugin loaded` and `applying WandsKeyPollMixin -> net.nicguzzo.wands.compat.Compat`), registered as `"plugin"` in both mixin configs, so both loaders show a positive hook line in `latest.log` without debug logging; covered by `WandsMixinPluginTest`.
- [x] **Step 4: Run tests, watch GREEN** — `./gradlew :neoforge:test :fabric:test`; expected PASS.
- [x] **Step 5: Build both loaders** — `./gradlew :fabric:build :neoforge:build`; inspect jars: entry classes, both mixin configs in NeoForge jar / Fabric jar has `cfx-compat-wands.mixins.json`, mixin class present, `fabric.mod.json`/`neoforge.mods.toml` expanded.
- [x] **Step 6: Commit** — `feat: bridge Building Wands raw GLFW key poll to ControlFlex channels`.

### Task 4: Docs + runtime verification

**Files:**
- Create: `README.md`, `README_ZH.md`

- [x] **Step 1: Write README.md / README_ZH.md** — why a bridge, how it works, usage (default binding works; GLFW Poll / Virtual KBM also work), requirements, layout, building, limitations.
- [x] **Step 2: Deploy and launch NeoForge** — `MC_1_21_1_NEOFORGE_PATH=/Users/ifels/.prism/instances/1.21.1-neoforge/minecraft ./tools/build-neoforge.sh`; launch instance; check `latest.log` for `[cfx_compat_wands] NeoForge entry ready`, `debug.log` for `Mixing WandsKeyPollMixin ... into net.nicguzzo.wands.compat.Compat`, no crash.
- [x] **Step 3: Deploy and launch Fabric** — install `BuildingWands_3.3.4_release_fabric_1.21.1.jar` + `cloth-config-15.0.166-fabric.jar` into `1.21.1-fabric` if absent; `MC_1_21_1_FABRIC_PATH=/Users/ifels/.prism/instances/1.21.1-fabric/minecraft ./tools/build-fabric.sh`; launch; check same log markers.
- [x] **Step 4: Commit** — `docs: describe the Building Wands bridge`.
