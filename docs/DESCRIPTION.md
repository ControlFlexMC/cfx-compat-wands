# Control Flex × Building Wands

A compatibility add-on for [Control Flex](https://www.curseforge.com/minecraft/mc-mods/control-flex) that makes [Building Wands](https://www.curseforge.com/minecraft/mc-mods/building-wands) respond to controller input.

## What It Does

Building Wands checks its wand keybinds (including the **Wand Menu**) by reading the raw keyboard state directly instead of going through Minecraft's key system. Controller inputs delivered by ControlFlex never reach that raw read, so the wand keys do nothing on a gamepad.

This add-on hooks Building Wands' key read so it also sees ControlFlex's controller input — the default **Key Mapping** channel works, with **GLFW Poll** and **Virtual KBM** still supported. A physical keyboard key always takes priority.
