# Building Wands Bridge (MC 1.20.1) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Port the Building Wands bridge from the 1.21.1 branch (Fabric + NeoForge) to MC 1.20.1 (Forge + Fabric), keeping the same mixin/bridge logic.

**Architecture:** Unchanged from 1.21.1: `WandsKeyPollMixin` at `net.nicguzzo.wands.compat.Compat#isKeyDown(JI)Z`, `WandsKeyBridge` reading `InputConstants.isKeyDown` (glfwPoll / virtualKbm) and Building Wands `KeyMapping.isDown()` (keyMapping). `common/` is shared by `:forge` (moddev legacyforge 2.0.141, reobfJar, manifest `MixinConfigs`) and `:fabric` (Loom 1.6-SNAPSHOT); one shared mixin config (`JAVA_17`, refmap, mixin plugin) serves both loaders.

**Tech Stack:** Java 17, Gradle 8.8, Forge 47.4.4, Fabric Loader 0.15.11, Sponge Mixin 0.8.5, JUnit 5.

**Spec:** `docs/superpowers/specs/2026-12-28-wands-bridge-design.md`

## Global Constraints

- MC 1.20.1 only; mod id `cfx_compat_wands`, version `0.9.1`, package `com.ifels.cfx.wands`.
- Runtime deps: ControlFlex >= 0.9.1 required; Building Wands (`wands`) >= 3.3.4 required; Forge 47+ / Fabric Loader 0.15.11+.
- Bridge stays read-only and fail-soft; physical key always wins.
- Local commits only; never push.

## Review Focus

- Forge runtime uses SRG names: the reobfuscated jar must call `InputConstants.m_84830_`, `KeyMapping.m_90857_` etc., and the jar manifest must list `MixinConfigs: cfx-compat-wands.mixins.json`.
- Mixin config compatibility level must be `JAVA_17` on 1.20.1 (Java 21 level would be rejected at runtime).
- Shared test runtime on Forge must have a matching SLF4J API (Forge test classpath ships an older one while log4j binding needs 2.x).

---

### Task 1: Port scaffold to Forge + Fabric

**Files:**
- Modify: `settings.gradle`, `gradle.properties`, `fabric/build.gradle`, `tools/build-fabric.sh`
- Delete: `neoforge/`, `tools/build-neoforge.sh`
- Create: `forge/build.gradle`, `forge/src/main/java/com/ifels/cfx/wands/forge/WandsForge.java`, `forge/src/main/resources/META-INF/mods.toml`, `forge/src/main/resources/pack.mcmeta`, `tools/build-forge.sh`

- [x] **Step 1:** Rewrite `settings.gradle` (legacyforge 2.0.141, Loom 1.6-SNAPSHOT, `include 'forge', 'fabric'`) and `gradle.properties` (1.20.1, Java 17, Forge 47.4.4, Fabric loader 0.15.11, `*_forge` ranges).
- [x] **Step 2:** Add `forge/` subproject mirroring `cfx-compat-spookydoors` 1.20.1 (mixin block, manifest `MixinConfigs`, `reobfJar`); entry point `WandsForge` logs `WandsCompat.logStatus("Forge")` on client.
- [x] **Step 3:** Remove `neoforge/` tracked files and `tools/build-neoforge.sh`; add `tools/build-forge.sh` (`MC_1_20_1_FORGE_PATH`), retarget `tools/build-fabric.sh` to `MC_1_20_1_FABRIC_PATH`.
- [x] **Step 4:** Add `testImplementation 'org.slf4j:slf4j-api:2.0.9'` to both loader builds (Forge test runtime had an older SLF4J API).

### Task 2: Shared mixin config + tests for 1.20.1

**Files:**
- Modify: `common/src/main/resources/cfx-compat-wands.mixins.json` (`compatibilityLevel: JAVA_17`)
- Modify: `common/src/test/java/com/ifels/cfx/wands/WandsMixinPluginTest.java` (single shared config, JAVA_17)

- [x] **Step 1:** Update test to assert the shared config registers the plugin at `JAVA_17`.
- [x] **Step 2:** Run tests, watch RED (config still `JAVA_21` / neoforge config removed).
- [x] **Step 3:** Set `compatibilityLevel` to `JAVA_17`; run `./gradlew test` → PASS on both loaders.

### Task 3: Build, inspect jars, runtime verification

- [x] **Step 1:** `./gradlew clean test build` → `BUILD SUCCESSFUL`; jars:
  `forge/build/libs/cfx-compat-wands-0.9.1-mc1.20.1-forge.jar`, `fabric/build/libs/cfx-compat-wands-0.9.1-mc1.20.1-fabric.jar`.
- [x] **Step 2:** Inspect jars: Forge manifest `MixinConfigs`, refmap, `mods.toml`, SRG bytecode; Fabric `fabric.mod.json`, mixin config, intermediary bytecode.
- [x] **Step 3:** Deploy + launch `1.20.1-forge` (`MC_1_20_1_FORGE_PATH`): `latest.log` has plugin/entry lines, `debug.log` has `Mixing WandsKeyPollMixin ... into net.nicguzzo.wands.compat.Compat`, 22 wands dynamic actions, no crash.
- [x] **Step 4:** Install `BuildingWands_3.3.4_release_fabric_1.20.1.jar` + `cloth-config-11.1.165-fabric.jar` into `1.20.1-fabric`, deploy (`MC_1_20_1_FABRIC_PATH`), launch: plugin/entry lines, 22 wands actions, TitleScreen, no crash.
- [x] **Step 5:** Commit — `feat: port Building Wands bridge to MC 1.20.1 (Forge + Fabric)`.
