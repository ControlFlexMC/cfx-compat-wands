> [English](changelog.md)

## 0.9.1 — 首个版本

让 Building Wands 的法杖键位（包括 Wand Menu）通过 ControlFlex 响应手柄输入。需要 ControlFlex 0.9.1+ 与 Building Wands 3.3.4+。

### 新增

*   **Building Wands 手柄支持** —— 所有 `wands:key.wands.*` 动作（含 **Wand Menu**）均可绑定手柄；在 ControlFlex 里按平时方式绑定即可，默认 **Key Mapping** 通道直接生效，**GLFW Poll** / **Virtual KBM** 覆盖也继续可用。
*   **支持 Minecraft 1.20.1 与 1.21.1** —— 1.20.1 支持 Forge 与 Fabric，1.21.1 支持 NeoForge 与 Fabric。
*   **键盘优先** —— 物理键按下时原样返回，一次按键不会触发两次。
*   **安全失效** —— 若未来 Building Wands 改动按键读取方式，补丁会安全跳过而不是崩溃。
*   **只读桥接** —— 仅回答 Building Wands 的按键查询，不写入按键状态、不伪造输入。
*   **仅客户端** —— 无服务端组件、无网络包。
