> [中文版](changelog.zh.md)

## 0.9.1 — First Release

Makes Building Wands' wand keys (including the Wand Menu) work with controller input via ControlFlex. Requires ControlFlex 0.9.1+ and Building Wands 3.3.4+.

### Added

*   **Controller support for Building Wands** — every `wands:key.wands.*` action, including **Wand Menu**, now responds to gamepad bindings. Bind them in ControlFlex as usual; the default **Key Mapping** channel works, and **GLFW Poll** / **Virtual KBM** overrides keep working too.
*   **Works on Minecraft 1.20.1 and 1.21.1** — 1.20.1 on Forge & Fabric, 1.21.1 on NeoForge & Fabric.
*   **Keyboard still wins** — a physically held key is returned untouched, so one press never fires twice.
*   **Fail-soft** — if a future Building Wands changes its key read, the patch is skipped safely instead of crashing.
*   **Read-only bridge** — answers Building Wands' key query; it never writes key state or fakes an input.
*   **Client-side only** — no server component, no packets.
