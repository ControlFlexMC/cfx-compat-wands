# cfx-compat-wands — Building Wands 手柄按键桥（MC 1.21.1）设计

日期：2026-12-28
状态：已确认，按此实现

## 背景

Building Wands 3.3.4（`wands`）在游戏内、`screen == null` 且手持 wand / palette 时，
`WandsModClient.client_tick` 遍历自己的 `KeyMapping`，用
`Compat.isKeyDown(window, keyCode)` 直接调 `GLFW.glfwGetKey(window, key) == GLFW_PRESS`
轮询原生键状态，并用自建的 `prevKeyState` 做边沿检测；只有 `screen != null` 时才走
`KeyMapping.consumeClick()`。无屏分支末尾还会把所有 `consumeClick()` 排空。

因此 ControlFlex 现有通道都到不了它：

| 通道 | 写入位置 | Building Wands 是否读取 |
|---|---|---|
| Key Mapping | `KeyMapping.setPressed`（`isDown` / `clickCount`） | 否（无屏分支只读原始 GLFW） |
| Event Bus | `InputEvent.Key` 广播 | 否（不监听事件） |
| GLFW Poll | `GlfwPollKeyState` + `InputConstantsMixin`（只拦 `InputConstants.isKeyDown`） | 否（直调 `GLFW.glfwGetKey`） |
| Virtual KBM | `KeyboardHandler.keyPress` + `GlfwPollKeyState` | 否（不改变 GLFW 原生键状态） |

`GLFW.glfwGetKey` 所在的 LWJGL 类由系统类加载器加载，Mixin 不可达（见 ControlFlex
`docs/compat/glfw-layer-not-injectable.md`）。唯一可行的注入点是 Building Wands 自己的读取点。
Fabric 与 NeoForge 1.21.1 的 Building Wands 3.3.4 jar 里 `net.nicguzzo.wands.compat.Compat`
的 `isKeyDown(JI)Z` 字节码一致，都是直调 `GLFW.glfwGetKey`。

## 目标

安装桥接模组后，Building Wands 的所有 wand 键位（`wands:key.wands.*`，含
`wands:key.wands.wand_menu`）都能被 ControlFlex 的手柄绑定驱动，Fabric 与 NeoForge
两个加载器行为一致。物理键盘行为不变。

## 非目标

- 不修改 ControlFlex 核心，不向核心加入 Building Wands 依赖。
- 不伪造 OS 级按键，不写 GLFW 内部状态。
- 不注册新动作、不捆绑 compat 配置；`wands:key.wands.*` 动作由 ControlFlex 从
  Building Wands 的 `KeyMapping` 自动发现，用户照常绑定即可。
- 本分支只覆盖 MC 1.21.1。

## 方案

一个纯客户端、双加载器的小模组 `cfx_compat_wands`（版本 `0.9.1`），`common/` 放共享
代码，`fabric/`、`neoforge/` 只放元数据与入口。

### 唯一注入点

`WandsKeyPollMixin` 注入 `net.nicguzzo.wands.compat.Compat#isKeyDown(long, int)`
（`@At("RETURN")`、`cancellable = true`、`remap = false`、`require = 0`、`@Pseudo`）。
仅当原返回值为 `false` 时，调用 `WandsKeyBridge.isControllerKeyDown(window, key)`，
为 `true` 则 `cir.setReturnValue(true)`。原值为 `true`（物理键按下）直接返回，物理键优先。

### `WandsKeyBridge.isControllerKeyDown` 判定顺序

1. `key <= 0` → `false`（Building Wands 只轮询键盘 KEYSYM；避免非法键码触发 GLFW 日志）。
2. `InputConstants.isKeyDown(window, key)` → `true`。ControlFlex 的 `InputConstantsMixin`
   已在 `InputConstants.isKeyDown` 上合并 `glfwPoll` 与 `virtualKbm` 的合成状态
   （`VirtualKbmInjector` 按下/抬起都会调 `GlfwPollKeyState.applyKey`），所以这一条同时
   覆盖 GLFW Poll 通道和 Virtual KBM。
3. 仅对 MC 主窗口：遍历 `mc.options.keyMappings`，若某映射
   `isDown() && matches(key, -1) && isWandKeyMapping(name, category)` → `true`。
   这一条覆盖默认 Key Mapping 通道（ControlFlex 对绑定的 Building Wands `KeyMapping`
   调用 `setPressed(true)`），使默认配置无需额外勾选 GLFW Poll 或加 Virtual KBM。
4. 否则 `false`。

`isWandKeyMapping(name, category)`：`name` 以 `key.wands.` 开头，或
`category` 等于 `key.categories.wands`。

只读：不调用 `setDown` / `setPressed`，不写任何状态。

### 诊断日志

- 入口各打一行 `[cfx_compat_wands] <Loader> entry ready — ...`（启动即可见）。
- `WandsMixinPlugin`（`IMixinConfigPlugin`，两份 mixin 配置都注册）在启动时打
  `mixin plugin loaded — hook=WandsKeyPollMixin` 与
  `applying WandsKeyPollMixin -> net.nicguzzo.wands.compat.Compat (Building Wands raw GLFW key poll)`，
  两个加载器的 `latest.log` 都能直接看到钩子被接受（不依赖 debug.log）。
- 首次真正把某个键判为按下时打一行 `[cfx_compat_wands] delivering controller key <key> to Building Wands (Compat.isKeyDown)`，
  每会话一次；日志里没有这行说明注入没生效或没按到键。

## 依赖与元数据

| 项 | 值 |
|---|---|
| mod id / version | `cfx_compat_wands` / `0.9.1` |
| package | `com.ifels.cfx.wands` |
| MC / Java | 1.21.1 / 21 |
| ControlFlex | `>=0.9.1` / `[0.9.1,)`，required |
| Building Wands (`wands`) | `>=3.3.4` / `[3.3.4,)`，required |
| Fabric | loader `0.19.5`，Loom `1.7-SNAPSHOT`，不依赖 fabric-api |
| NeoForge | `21.1.265`，moddev `2.0.141` |

Mixin 配置：`common` 一份带 `refmap`（Fabric 用），`neoforge` 一份不带 `refmap`。

## 验证

- 单元测试（两端共享）：`isWandKeyMapping` 边界；mixin 源结构守卫（必须同时含
  `InputConstants.isKeyDown` 与 `mapping.isDown()`，不得含 `setDown(` / `setPressed(` /
  `GLFW.glfwGetKey`）。
- 构建：`:fabric:build`、`:neoforge:build` 通过；jar 内含入口、mixin 配置、mixin 类。
- 运行：部署到 `1.21.1-fabric` / `1.21.1-neoforge` Prism 实例，日志出现入口 ready 行、
  `debug.log` 出现 `Mixing WandsKeyPollMixin ... into net.nicguzzo.wands.compat.Compat`，
  无 mixin 报错、无 crash；真机手柄按键由用户验证。
