# cfx-compat-wands

Building Wands controller bridge for [ControlFlex](https://www.curseforge.com/minecraft/mc-mods/control-flex) —
makes Building Wands' wand keybinds (including the Wand Menu) respond to controller input.

[中文文档](README_ZH.md)

Supports **NeoForge** and **Fabric** on Minecraft **26.3**.

## Why a separate mod

Building Wands 3.3.4 reads its wand keys by polling the native keyboard state directly through
`net.nicguzzo.wands.compat.Compat#isKeyDown(long, int)` — on MC 26.3 that is
`SDL_GetKeyboardState()` (Minecraft moved input from GLFW to SDL), on 26.1.2/26.2 it was
`GLFW.glfwGetKey` — while a wand or palette is held and no screen is open. It never looks at
`KeyMapping.isDown()` or `InputConstants.isKeyDown()` on that path, and the native layer cannot be
mixin'd. ControlFlex's existing channels (Key Mapping, Event Bus, GLFW Poll, Virtual KBM) all write
Java-layer state, so none of them can reach the raw read. The bridge has to sit on Building Wands'
own read point.

Keeping that mixin in a compat mod instead of ControlFlex core means the core stays free of
third-party dependencies, and a failure here is contained to this mod.

## How it works

* `WandsKeyPollMixin` injects at the return of `net.nicguzzo.wands.compat.Compat#isKeyDown(long, int)`.
  If the raw GLFW read already says pressed, it returns untouched — a physical key always wins.
* Otherwise `WandsKeyBridge.isControllerKeyDown` answers true when either:
  * `InputConstants.isKeyDown(key)` is true — ControlFlex's `InputConstantsMixin` merges the
    synthetic state of the **GLFW Poll** channel and **Virtual KBM** there (26.3's lookup takes the
    SDL scancode; the Window argument is gone); or
  * a Building Wands `KeyMapping` (`key.wands.*` / category `wands:wands`) bound to that key is
    down (`KeyMapping.matches(new KeyEvent(key, 0, 0))`) — that is the default
    **Key Mapping** channel.
* The bridge is read-only: it never calls `setDown` / `setPressed` and never touches GLFW state.
* `@Pseudo` + `require = 0` keep the patch fail-soft: if a future Building Wands changes the method,
  the mod loads and does nothing instead of crashing.

## Usage

Install alongside ControlFlex and Building Wands 3.3.4+. Bind the Building Wands actions
(`wands:key.wands.*`, e.g. **Wand Menu** `wands:key.wands.wand_menu`) in ControlFlex as usual — the
default **Key Mapping** channel works, no extra channel or Virtual KBM override is needed. If you
already enabled **GLFW Poll** or added a **Virtual KBM** holding override for these actions, those
keep working too.

The log shows one line when the bridge loads:

```
[cfx_compat_wands] <Loader> entry ready — Building Wands raw key poll bridged to ControlFlex input channels
```

one when Mixin accepts the hook:

```
[cfx_compat_wands] applying WandsKeyPollMixin -> net.nicguzzo.wands.compat.Compat (Building Wands raw GLFW key poll)
```

and one when it first delivers a key to Building Wands:

```
[cfx_compat_wands] delivering controller key <key> to Building Wands (Compat.isKeyDown)
```

## Requirements

| | |
|---|---|
| Minecraft | 26.3 |
| Loader | NeoForge 26.3+ / Fabric Loader 0.20.1+ |
| ControlFlex | 0.9.1+ — **required** |
| Building Wands | 3.3.4+ — **required** |

## Project layout

```
common/     shared bridge: mixin, key predicate, startup log — identical on both loaders
neoforge/   @Mod entry, neoforge.mods.toml, pack.mcmeta, NeoForge-only mixin config
fabric/     ClientModInitializer entry, fabric.mod.json
tools/      per-loader build + deploy scripts
```

Only the entry point and the mod metadata differ per loader; the bridge itself is the same code in
both jars.

## Building

```bash
./gradlew :neoforge:build  # jar in neoforge/build/libs/
./gradlew :fabric:build    # jar in fabric/build/libs/
./gradlew test             # shared tests, run on both loaders

tools/build-neoforge.sh    # build + deploy NeoForge jar to $MC_26_3_NEOFORGE_PATH
tools/build-fabric.sh      # build + deploy Fabric jar to $MC_26_3_FABRIC_PATH
```

`--release` adds a copy to `$RELEASE_DEPLOY_PATH`; `--clean` runs `clean` first.

## Known limitations

* Targets Building Wands 3.3.4's `Compat#isKeyDown` signature. If a future version renames or
  removes it, the mixin stops applying (fail-soft) and the bridge becomes inert; check the log for
  the "delivering controller key" line.
* Only keys Building Wands polls through `Compat.isKeyDown` are bridged — that is every wand key on
  the in-game path. With a screen open Building Wands uses `KeyMapping.consumeClick()` instead,
  which ControlFlex's existing channels already drive.
* 26.3 only on this branch.
