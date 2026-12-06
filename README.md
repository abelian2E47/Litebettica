# Litebettica

Litematica 的投影浏览器增强。所有功能都挂在投影自己的界面（`GuiSchematicLoad`）上，
文件操作走 Litematica / MaLiLib 自带的接口，重命名和删除直接复用投影原版的两套逻辑。
按钮、菜单、面板的观感都保持投影 / MaLiLib 原样，这个 mod 只动**排版**和**操作逻辑**。

## 界面布局

```
┌──────────────────────────────────────────────────────────────┐
│ Load Schematic                        schematics / 机器库    │  投影原版标题 + 可点击路径
│ [新建][改名] [复制][剪切][粘贴] [删除][回收][排序:名称] [信息:繁] │  工具条（MaLiLib 原生按钮）
├──────────────────────────────────────────┬───────────────────┤
│  文件列表（整宽，行尾显示大小 / 时间）        │  版本子窗口（点开折叠行才有）│
├──────────────────────────────────────────┴───────────────────┤
│  信息条：简 = 一行摘要 / 繁 = 两列字段                          │
├──────────────────────────────────────────────────────────────┤
│  投影原版：Create a placement + Load Schematic …              │
└──────────────────────────────────────────────────────────────┘
```

- **工具条**：投影原来那 8 个按钮，只是从标题行里挪到单独一行，按「创建 / 剪贴板 / 删除回收 / 排序」
  分了组；按钮样式、高度、悬停提示全部是 MaLiLib 原生的 `ButtonGeneric`。
  按钮会按当前选择自动启用或变暗（选中投影才能改名 / 复制 / 剪切 / 删除，剪贴板非空才能粘贴）。
- **路径**：标题右侧显示当前路径，每一段都能点击跳转；路径太长时从左侧省略。
- **文件列表**：信息窗不再是右侧一列，列表因此拿到整个宽度；行尾补了大小与相对修改时间
  （文件夹显示条目数、版本组显示版本数）。
- **信息条**：在列表下方、投影原版按钮行上方，用投影原版那种半透明黑框加灰色描边。
  右端的 `信息:繁 / 简` 按钮切换详细程度，高度随窗口自适应（列表至少保留 80px，不会把列表挤没）。
- **版本子窗口**：点开一个折叠的版本行时，列表**向内收窄**，右侧贴出一个 `版本 N` 子窗口列出
  每个版本文件；点别的行或切换文件夹就会收起。信息条始终显示当前选中的那个投影。
- **空文件夹**显示一句引导，不再是空白。

## 工具条

| 按钮 | 行为 |
| --- | --- |
| 新建 / 改名 | 新建文件夹；改的是 `.litematic` 文件内部的投影名（投影原版 `SchematicRenamer` 那套） |
| 复制 / 剪切 / 粘贴 | 多选剪贴板，粘贴时自动避让重名 |
| 删除 | 投影原版的确认对话框（原版 `GuiConfirmAction` 加原版文案），确认后按配置移入回收站或直接删除 |
| 回收 | 打开 `.trash` 回收站，可在右键菜单里还原 |
| 排序 | 名称 / 时间 / 大小循环切换 |
| 信息:繁 / 简 | 信息条详细 / 摘要 |

## 信息条

- **简**：名称、作者、尺寸、方块数、文件大小、修改时间，一行放下。
- **繁**：两列 label/value —— 名称、作者、创建、修改、尺寸、方块、体积、文件大小；
  窗口矮的时候按能放下的行数截断，不会画到框外。

## 右键菜单

在文件或文件夹上右键：加载到内存、打开文件夹、重命名投影名（原版）、重命名文件、
复制、剪切、原地创建副本、粘贴、删除（原版确认）、移到回收站、复制完整路径、
在资源管理器中打开；回收站里则是还原 / 永久删除。

在空白处右键：新建文件夹、粘贴、全选、刷新、切换排序、回收站、清空回收站、
在资源管理器中打开。

菜单的左上角落在鼠标指针上，只在贴近屏幕边缘时才往里收。右键会先选中光标下的那一行
（该行已经在多选里则保持整个多选），批量命令作用于整个选择。

## 鼠标

- **框选**：在列表里任意位置按下左键都能拉出选框——从空白处按住约 160ms 或从任意位置拖动
  超过 3px 即开始；松手选中所有被框到的行，折叠的版本组会展开成它的全部版本。
  从某一行上按下时必须真的拖动才算框选，所以慢速单击和 Ctrl+单击仍然是单击。
- **Ctrl+单击**：加选 / 减选；**Shift+单击**：区间选择；**单击**：单选并进入文件夹。
  单选会同步给投影自己的选择，所以信息条与底部按钮都跟着走。
- **双击**：投影文件直接加载到内存（可在配置里关闭）。
- **单击折叠的版本行**：右侧贴出或收起版本子窗口。
- **切换文件夹**（含路径点击）会清空选择并收起版本子窗口。

## 屏幕上的小标志

| 标志 | 含义 |
| --- | --- |
| 蓝色淡底加左侧蓝条 | 被选中（包含多选、框选，以及投影自己的单选） |
| 琥珀色淡底加左侧琥珀条 | 被剪切，粘贴后会消失 |
| 行尾的小剪贴板 | 该项在剪贴板里：剪切为琥珀色，复制为淡蓝色 |

## 键盘

| 键 | 行为 |
| --- | --- |
| Ctrl+A / Ctrl+C / Ctrl+X / Ctrl+V | 全选 / 复制 / 剪切 / 粘贴 |
| Delete | 删除（原版确认对话框） |
| F2 | 重命名投影名 |
| Ctrl+Shift+N | 新建文件夹 |
| Enter | 进入文件夹 / 加载投影 |
| F5 | 刷新 |
| Esc | 关闭右键菜单 → 取消选择 / 收起版本子窗口 |

快捷键在搜索框有焦点时不会抢键，仍由 Litematica 的搜索框处理。

## 配置

`config/litebettica.properties`

| 键 | 默认 | 说明 |
| --- | --- | --- |
| `sort` | `NAME` | 排序方式 |
| `deleteToTrash` | `true` | 删除时移入回收站；改成 `false` 就是投影原版的直接删除 |
| `doubleClickLoad` | `true` | 双击投影文件直接加载 |
| `infoDetailed` | `true` | 信息条默认显示繁版（false 为一行摘要） |
| `trashKeepDays` | `30` | 回收站保留天数 |
| `tempFolder` | `TEMP` | 快速保存（Ctrl+S）用的文件夹 |

## 实现要点

- 界面元素全部是投影 / MaLiLib 自己的东西：工具条用 `ButtonGeneric`，信息条与版本子窗口用
  `RenderUtils.drawOutlinedBox` 加投影自己的两个文字颜色，菜单、确认框、输入框都走原版。
  这个 mod 只改两件事：控件的**位置**和**尺寸**。
- 排版靠改投影自己的布局参数：`@ModifyArg` 把列表下移一行按钮的高度、`getBrowserHeight`
  的返回值里预留信息条的高度（列表与信息条的 rect 都由 `Browser.bounds` 一处算出）、
  `getBrowserWidthForTotalWidth` 把信息窗让出来的 170px 还给列表，打开版本子窗口时再让出它的宽度。
- 投影每次选择变化都会清空并重建自己的按钮列表，工具条因此在 `onSelectionChange` 末尾重新挂载；
  启用状态每帧按「选择 / 剪贴板的版本号」缓存刷新，不重复读文件系统。
- 左键按下不立即生效，而是记下这一笔待定点击：松手时要么变成框选，要么变成原来的行点击
  （单选 / 进入文件夹 / Ctrl 加选 / Shift 区间 / 双击加载）。
- 拖动没法靠 `mouseDragged`（MaLiLib 的列表控件收不到），所以在每帧渲染末尾轮询鼠标位置和左键状态；
  框选和右键菜单都画在屏幕渲染的最后，所以永远压在列表、信息条和底部按钮之上。
- 折叠版本的分组与排序用文件名末尾的数字做版本号，按 `int` 比较（不会为版本号建 BigInteger）。
- 对 Litematica 的内部结构一律走反射（`Browser`、`Selection`、`Litematica`），只对公开的
  MaLiLib / Litematica API 做静态链接，避免跟着投影的版本漂移而崩。

## 构建

```powershell
# 1. 下载与本分支 Minecraft 版本匹配的 Litematica / MaLiLib 到 libs/（两者不在公共 maven 上）
./tools/fetch-libs.ps1

# 2. 构建
./gradlew build          # 产物：build/libs/litebettica-<version>.jar
./gradlew runClient      # 开发客户端，需要 run/mods 里放同样的两个 jar
```

## 分支

`main` 是 Minecraft 1.21.4；其他目标版本各占一个分支，分支里的 `gradle.properties`、
`libs/` 和少量 API 适配都按该版本走：

| 分支 | Minecraft | Litematica | MaLiLib | 适配点 |
| --- | --- | --- | --- | --- |
| `main` | 1.21.4 | 0.21.4 | 0.23.4 | 原始版本 |
| `1.21` | 1.21 | 0.19.61 | 0.21.10 | Litematica 0.19 的 `GuiSchematicLoad` 没有 `onSelectionChange`（这个界面根本不装选择监听器），工具条改由 `ManagerButtons.sync()` 每帧自检、按钮不在屏幕上就重新挂载 |
| `1.21.8` | 1.21.8 | 0.23.7 | 0.25.7 | `DirectoryEntry`/`DataManager` 的文件 API 从 `File` 换成 `Path`；`RenderUtils.drawOutlinedBox` 多收一个 `GuiGraphics`；`drawAdditionalContents`/`drawSelectedSchematicInfo`/`WidgetDirectoryEntry.render` 的参数顺序变了；又没有 `onSelectionChange`，同样靠 `sync()` 重挂 |
| `1.21.11` | 1.21.11 | 0.26.17 | 0.27.21 | `DirectoryEntry` 变成 final record（版本组不能再继承它，改成旁挂表 + 换行指向具体文件）；MaLiLib 改用自有的 `GuiContext` 与 `MouseButtonEvent`/`KeyEvent` 输入事件，渲染/输入注入签名全换；`RenderUtils.drawOutlinedBox` 收 `GuiContext`；`Screen.hasControlDown`→`Minecraft.hasControlDown`；`Window.getWindow()`→`handle()`；`InputConstants.isKeyDown` 改收 `Window`；`net.minecraft.Util`→`net.minecraft.util.Util`；loom 1.15.5→1.17.21 |

三个分支都跑过：`./gradlew build` 出 `build/libs/litebettica-1.0.0.jar`，`./gradlew runClient`
到标题界面不崩；并临时加 `-Dmixin.debug.export=true` 导出被改写的类，用 `javap` 逐个确认
每个 `@Inject` / `@ModifyArg` 真的落进了 `GuiBase`、`GuiListBase`、`WidgetListBase`、
`WidgetDirectoryEntry`、`GuiSchematicLoad`、`GuiSchematicBrowserBase`、`WidgetSchematicBrowser`
里，没有静默跳过的注入。
