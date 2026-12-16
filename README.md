<h1 align="center">Appreciation</h1>

<p align="center">
  <em>Give Minecraft a typeface of your own.</em>
</p>

<p align="center">
  <a href="https://github.com/asutoroko/appreciation_neoforge_1.21.1"><img src="https://img.shields.io/badge/GitHub-asutoroko%2Fappreciation__neoforge__1.21.1-181717?logo=github" alt="GitHub repository"></a>
  <img src="https://img.shields.io/badge/Minecraft-1.21.1-3C8527" alt="Minecraft 1.21.1">
  <img src="https://img.shields.io/badge/NeoForge-21.1.x-E04E14" alt="NeoForge 21.1.x">
  <img src="https://img.shields.io/badge/Environment-Client--only-4C8DFF" alt="Client-side only">
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-2EA44F" alt="MIT License"></a>
</p>

<p align="center">
  by <a href="https://github.com/asutoroko">asutoroko</a>
  &nbsp;·&nbsp;
  <a href="#english">English</a>
  &nbsp;·&nbsp;
  <a href="#简体中文">简体中文</a>
</p>

---

## English

**Appreciation** is a client-side Minecraft mod that lets you replace the game's default font with local font files. Drop `.ttf` or `.otf` files into the `fonts/` folder and preview or switch fonts used in menus, chat, item tooltips, and more — no resource pack and no game restart required.

You can even mix fonts within a single line. In `铜锭 Copper Ingot × 64`, for example, use a CJK font for the Chinese text, a monospace font for the Latin text, and keep the vanilla pixel style for the numbers.

### Requirements

| Requirement | Value |
| --- | --- |
| Minecraft | Java Edition **1.21.1** |
| Loader | **NeoForge 21.1.x** |
| Environment | **Client-side only** — no server installation needed |
| Java | **21** |
| Font formats | **`.ttf`** and **`.otf`** |

### Quick start

1. Place the Appreciation `.jar` file in the instance's `mods/` folder and launch the game with NeoForge. Nothing is required on the server.
2. Press **F8** in-game to open the font settings. You can also open Appreciation's configuration screen from the mod list.
3. Click **Open fonts folder** and drop `.ttf` or `.otf` files directly into it. Only the top level is scanned, so do not place fonts in subfolders.
4. Back in the settings screen, click **Default**, search by file name, and choose a font. The list updates automatically, or click **Refresh fonts** to rescan immediately.
5. Check the preview at the top, then click **Save & close** when you are happy. **Cancel** discards the current changes.

> **Back to vanilla?** Click **Reset to vanilla**, then **Save & close**. Your font files stay where they are.

### Features

| Feature | Description |
| --- | --- |
| **Auto selection** | On first use, the mod sorts fonts by file name and picks the first readable one. If no font is available, Minecraft's original font is kept. |
| **Per-script fonts** | Choose separate fonts for **CJK**, **Latin**, **Digits**, and **Symbols**. Each slot can also be set to **Use default** or **Minecraft**. |
| **Display tuning** | Font size from **7 to 13**, vertical offset from **−3 to +3**, and independent toggles for **Bold**, **Shadow**, and **Smooth** (antialiasing). |
| **Missing-glyph fallback** | If a script font lacks a character, the mod tries the default font, then Minecraft's original font. Other characters on the same line are unaffected. |
| **Saved settings** | Font choices and display parameters are stored in `config/appreciation-client.json` for the current instance and loaded automatically on the next launch. |

### Try the mixed-font example

Set **Default** to **Minecraft**, choose a CJK font for **CJK**, and a monospace font for **Latin**. Leave **Digits** and **Symbols** on **Use default**, and `× 64` keeps the vanilla pixel style. If you only want to change Chinese text, **Latin** can also stay on **Use default**.

### How it works

When Minecraft draws an item tooltip, for example, Appreciation decides how each character is rendered:

1. **Discover font files.** [`FontLibrary`](src/main/java/dev/iku/appreciation/FontLibrary.java) records each file's name, size, and modified time. [`Appreciation`](src/main/java/dev/iku/appreciation/Appreciation.java) checks the folder every **40 client ticks** and reloads when it changes. Font files are parsed only when needed, and recently used fonts are cached in memory.
2. **Join Minecraft's default font.** [`FontSetMixin`](src/main/java/dev/iku/appreciation/mixin/FontSetMixin.java) places the local glyph provider ahead of the existing providers when Minecraft reloads the default font set. Screens with their own font sets keep their own glyphs.
3. **Pick a font for each character.** [`FontSettings`](src/main/java/dev/iku/appreciation/FontSettings.java) classifies characters by Unicode. For example, `铜` is **CJK**, `C` is **Latin**, and `6` is **Digits**. [`LocalGlyphs`](src/main/java/dev/iku/appreciation/LocalGlyphs.java) checks the selected script font and then the default font. If neither can display the character, Minecraft's own lookup continues.
4. **Draw the glyphs.** `LocalGlyphs` rasterizes only the characters that are needed with Java AWT, calculates their width and position, and hands them to Minecraft's font texture system. There is no need to convert an entire CJK font into images at startup.

### Roadmap

Ideas under consideration, not yet implemented:

- **Per-script size and vertical offset** — all categories currently share one set of values, which can make mixed CJK/Latin text hard to align.
- **Multiple presets** — save different font combinations and switch quickly between vanilla, comfortable reading, and high-information-density modpack UIs.
- **Missing-glyph diagnostics** — enter a sample string and see which font is actually used for each character, making isolated glyph or symbol issues easier to trace.
- **Automated tests** — cover corrupted font files, replacing fonts at runtime, missing-glyph fallback, and cancelling a preview.

### License

Appreciation is released under the [MIT License](LICENSE). Copyright notices from the NeoForge MDK template are retained. The mod does not include any font files.

---

## 简体中文

**Appreciation** 是一款让你用本地字体替换 Minecraft 默认字体的客户端模组。把 `.ttf` 或 `.otf` 字体文件放进游戏目录下的 `fonts/` 文件夹，就能预览并切换菜单、聊天消息、物品提示等处的字体，无需制作资源包，也无需重启游戏。

你也可以只替换一部分文字。例如在同一行 `铜锭 Copper Ingot × 64` 中，让中文使用黑体、英文使用等宽字体，数字则保留原版的像素风格。

### 环境要求

| 项目 | 要求 |
| --- | --- |
| Minecraft | Java 版 **1.21.1** |
| 加载器 | **NeoForge 21.1.x** |
| 运行环境 | **仅客户端**，服务器无需安装 |
| Java | **21** |
| 字体格式 | **`.ttf`** 与 **`.otf`** |

### 第一次换字体

1. 将 Appreciation 的 `.jar` 文件放入当前游戏实例的 `mods/` 文件夹，使用 NeoForge 启动游戏。服务器无需安装。
2. 进入世界后按 **F8** 打开字体设置；也可以从模组列表进入 Appreciation 的配置界面。
3. 点击 **打开字体文件夹**，将解压后的 `.ttf` 或 `.otf` 文件直接放进去。模组只扫描这一层目录，请勿把字体放在子文件夹里。
4. 回到设置界面，点击 **默认字体**，按文件名搜索并选择字体。列表会自动更新，也可以点击 **刷新字体** 立即重新扫描。
5. 查看顶部的预览文字，满意后点击 **保存并关闭**；点击 **取消** 会放弃本次调整。

> **想换回原版？** 点击 **恢复原版**，再点击 **保存并关闭**。字体文件会留在原处。

### 已实现的功能

| 功能 | 说明 |
| --- | --- |
| **自动选择** | 首次使用时，模组按文件名排序，选用第一款可读取的字体；没有可用字体时沿用游戏原有字体。 |
| **分别设置字体** | 为 **中日韩**、**英文**、**数字** 和 **符号** 单独选择字体。每一项也可以设为 **跟随默认** 或 **原版字体**。 |
| **调整显示效果** | 字号范围为 **7 到 13**，垂直偏移为 **−3 到 +3**；加粗、阴影和抗锯齿均可独立开关。 |
| **缺字回退** | 分类字体缺少某个字时，先尝试默认字体，再交给游戏原有字体显示；同一行里的其他字不受影响。 |
| **保存设置** | 字体选择和显示参数保存到当前实例的 `config/appreciation-client.json`，下次启动时自动读取。 |

### 试试开头的混排效果

把 **默认字体** 设为 **原版字体**，再为 **中日韩** 选择黑体，为 **英文** 选择等宽字体。让 **数字** 和 **符号** 保持 **跟随默认**，`× 64` 就会保留原版的像素风格。如果只想改中日韩文字，英文也可以跟随默认。

### 工作原理

以游戏绘制一行物品提示为例，Appreciation 按以下步骤决定每个字的显示方式。

1. **发现字体文件。** [`FontLibrary`](src/main/java/dev/iku/appreciation/FontLibrary.java) 记录文件名、大小和修改时间。[`Appreciation`](src/main/java/dev/iku/appreciation/Appreciation.java) 每隔 **40 个客户端 tick** 检查一次目录，发现变化后更新字体。模组只在需要时读取字体文件，并在内存中缓存最近使用的字体。
2. **接入游戏的默认字体。** [`FontSetMixin`](src/main/java/dev/iku/appreciation/mixin/FontSetMixin.java) 在 Minecraft 重新加载默认字体集时，将本地字体提供器排在原有提供器之前。使用独立字体集的界面会保留自己的字形。
3. **为每个字符选字体。** [`FontSettings`](src/main/java/dev/iku/appreciation/FontSettings.java) 根据 Unicode 字符分类。例如，`铜` 对应「中日韩」，`C` 对应「英文」，`6` 对应「数字」。[`LocalGlyphs`](src/main/java/dev/iku/appreciation/LocalGlyphs.java) 依次检查分类字体和默认字体能否显示这个字符；如果都不能，就交给游戏继续查找。
4. **绘制字形。** `LocalGlyphs` 用 Java AWT 只将实际需要的字符绘制成位图，计算字符宽度和位置，再交给 Minecraft 的字体纹理系统。无需在启动时把整套中文字库转成图片。

### 后续可以做什么

以下是候选改进方向，尚未实现。

- **为每类字体单独调整字号和垂直偏移。** 目前各类字体共用一套参数，混用中英文字体时，字高和基线有时难以对齐。
- **支持多套预设。** 保存不同的字体组合，在原版风格、中文阅读和高信息密度的整合包界面之间快速切换。
- **增加缺字诊断。** 允许玩家输入一段文字，查看每个字符实际使用了哪款字体，定位个别汉字或符号显示异常的原因。
- **补充自动化测试。** 覆盖字体文件损坏、运行中替换字体、缺字回退和取消预览等场景。

### 许可证

Appreciation 采用 [MIT 许可证](LICENSE)。NeoForge MDK 模板保留原作者的版权声明。模组不附带字体文件。
