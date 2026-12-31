# cfx-compat-wands

[ControlFlex](https://www.curseforge.com/minecraft/mc-mods/control-flex) 的 Building Wands 手柄桥：
让 Building Wands 的法杖键位（包括 Wand Menu）能被手柄输入驱动。

[English](README.md)

Minecraft **26.4**，同时支持 **NeoForge** 与 **Fabric**。

## 为什么要单独做一个桥

Building Wands 3.3.5 在游戏内（手持法杖或调色板、且没有打开任何界面时）通过
`net.nicguzzo.wands.compat.Compat#isKeyDown(long, int)` 直接轮询原生键盘状态——MC 26.4 起是
`SDL_GetKeyboardState()`（MC 把输入从 GLFW 换成了 SDL），26.1.2/26.2 上是 `GLFW.glfwGetKey`；
这条路径既不读 `KeyMapping.isDown()`，也不读 `InputConstants.isKeyDown()`，原生层同样无法 Mixin。
ControlFlex 现有通道（Key Mapping、Event Bus、GLFW Poll、Virtual KBM）写入的都是 Java 层状态，
都到不了原始读取。所以桥只能坐在 Building Wands 自己的读取点上。

把这段 mixin 留在兼容模组而不是塞进 ControlFlex 核心，核心才能不依赖任何第三方模组；这里出问题
也只影响本模组，不会波及所有玩家。

## 工作方式

* `WandsKeyPollMixin` 注入 `net.nicguzzo.wands.compat.Compat#isKeyDown(long, int)` 的返回点。
  原始 GLFW 读取已经是按下时原样返回——物理键始终优先。
* 否则由 `WandsKeyBridge.isControllerKeyDown` 判断，满足任一条件即返回 true：
  * `InputConstants.isKeyDown(key)` 为 true——ControlFlex 的 `InputConstantsMixin` 在这里合并了
    **GLFW Poll** 通道与 **Virtual KBM** 的合成状态（26.4 该查询只收 SDL scancode，没有 Window 参数）；
  * 某个绑定到该键码的 Building Wands `KeyMapping`（`key.wands.*` / 分类标识 `wands:wands`）
    处于按下状态（用 `KeyMapping.matches(KeyEvent)` 匹配）——对应默认的 **Key Mapping** 通道。
* 桥是只读的：从不调用 `setDown` / `setPressed`，也不写 GLFW 状态。
* `@Pseudo` + `require = 0` 让补丁软失败：将来 Building Wands 若改了方法，模组照常加载、什么都不做，
  而不是崩溃。

## 用法

与 ControlFlex、Building Wands 3.3.5+ 一起安装即可。照常在 ControlFlex 里绑定 Building Wands 的动作
（`wands:key.wands.*`，例如 **Wand Menu** `wands:key.wands.wand_menu`）——默认的 **Key Mapping**
通道就能生效，不需要额外勾选通道或加 Virtual KBM 覆盖。此前已经为这些动作开启 **GLFW Poll** 或加了
**Virtual KBM** 按住覆盖的配置也仍然有效。

日志里会有这些标记：模组加载时：

```
[cfx_compat_wands] <Loader> entry ready — Building Wands raw key poll bridged to ControlFlex input channels
```

Mixin 接受钩子时：

```
[cfx_compat_wands] applying WandsKeyPollMixin -> net.nicguzzo.wands.compat.Compat (Building Wands raw GLFW key poll)
```

以及首次真正把按键递给 Building Wands 时：

```
[cfx_compat_wands] delivering controller key <key> to Building Wands (Compat.isKeyDown)
```

## 依赖

| | |
|---|---|
| Minecraft | 26.4 |
| 加载器 | NeoForge 26.4+ / Fabric Loader 0.20.1+ |
| ControlFlex | 0.9.1+ —— **必需** |
| Building Wands | 3.3.5+ —— **必需** |

## 项目结构

```
common/     共享桥接：mixin、键位判定、启动日志——两个加载器完全一致
neoforge/   @Mod 入口、neoforge.mods.toml、pack.mcmeta、NeoForge 专用 mixin 配置
fabric/     ClientModInitializer 入口、fabric.mod.json
tools/      各加载器的构建 + 部署脚本
```

每个加载器只有入口和模组元数据不同；桥本身在两个 jar 里是同一份代码。

## 构建

```bash
./gradlew :neoforge:build  # jar 在 neoforge/build/libs/
./gradlew :fabric:build    # jar 在 fabric/build/libs/
./gradlew test             # 共享测试，两个加载器都跑

tools/build-neoforge.sh    # 构建并部署 NeoForge jar 到 $MC_26_4_NEOFORGE_PATH
tools/build-fabric.sh      # 构建并部署 Fabric jar 到 $MC_26_4_FABRIC_PATH
```

`--release` 额外拷贝到 `$RELEASE_DEPLOY_PATH`；`--clean` 先执行 `clean`。

## 已知限制

* 针对 Building Wands 3.3.5 的 `Compat#isKeyDown` 签名。若未来版本改名或移除，mixin 会软失败、
  桥失效；可看日志里有没有 "delivering controller key" 这行确认。
* 只桥接 Building Wands 通过 `Compat.isKeyDown` 轮询的按键——即游戏内路径上的全部法杖键位。
  打开界面时它改走 `KeyMapping.consumeClick()`，那条路径 ControlFlex 现有通道本来就能驱动。
* 本分支仅支持 26.4。
