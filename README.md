<p align="center">
  <img src="docs/assets/logo.png" width="96" alt="Momoding" />
</p>

<h1 align="center">Momoding</h1>

<p align="center"><strong>说一句，做个自己的小 App，放到手机桌面。</strong><br/>
Momoding 是开源的安卓个人 AI 助手。你可以让它设提醒、查资料，也可以用一句话做个自己的小 App。<br/>
每个小 App 都有自己的 Bot。用着想改，直接跟它说。</p>

<p align="center">
  <a href="https://momoding.pages.dev/">官网与操作实录</a>
  · <a href="https://github.com/1zhangyy1/momoding/releases/latest"><strong>下载 APK</strong></a>
  · <a href="CHANGELOG.md">版本记录</a>
  · <a href="#三分钟上手">三分钟上手</a>
  · <a href="README.en.md">English</a>
</p>

<p align="center">
  <a href="https://github.com/1zhangyy1/momoding/releases"><img alt="release" src="https://img.shields.io/github/v/release/1zhangyy1/momoding?include_prereleases&label=%E7%89%88%E6%9C%AC" /></a>
  <a href="LICENSE"><img alt="GPLv3" src="https://img.shields.io/badge/%E8%AE%B8%E5%8F%AF%E8%AF%81-GPLv3-blue" /></a>
  <img alt="Android 8+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white" />
  <a href="https://github.com/1zhangyy1/momoding/stargazers"><img alt="stars" src="https://img.shields.io/github/stars/1zhangyy1/momoding?style=social" /></a>
</p>

**Build a mini app in chat on Android.** [Try the water tracker](https://momoding.pages.dev/en/android-mini-app/#demo) in your browser. Log 350 ml, switch to a 250 ml glass and add it. The total should be 600 ml. [Build it with Momoding](docs/guides/android-mini-app.en.md) and run it inside the assistant.

## 你想用 Momoding 做什么？

不用安装，先试两个网页示例。[勾一下行李，看桌面和清单同步](https://momoding.pages.dev/#demo)，或[记两杯水，再撤销一杯](https://momoding.pages.dev/android-mini-app/#demo)。刷新后示例会重置。[看安卓操作实录](https://momoding.pages.dev/android-widget-demo/)。

| 想做的事 | 需要什么 |
| --- | --- |
| [做个喝水记录小 App](docs/guides/android-mini-app.md)，换了杯子再让 Bot 改成按毫升计量 | Android 8.0 及以上的 64 位 ARM 手机，接入模型服务。小 App 在 Momoding 里运行，也能从桌面快捷图标打开。 |
| [在安卓桌面直接勾选打包清单](docs/guides/android-ai-widget.md)，打开清单也能看到进度 | 桌面交互需要 Android 12 及以上和支持小组件的桌面。旧版安卓点击后会打开小 App。 |
| [在安卓上体验 ChatGPT Skydive](docs/guides/skydive-android.md) | 非官方实验功能，需要 Android 14 及以上、H.264 硬件编码和有 Skydive 权限的 ChatGPT 账号。开启共享后，整屏画面和麦克风声音会发给 OpenAI。 |

Momoding 免费开源。做小 App 可以用自己的 API Key，模型服务商可能按用量收费。[三分钟上手](#三分钟上手)

<p align="center">
  <img src="docs/assets/hero-zh.jpg" alt="Momoding：把你的手机变成 AI 手机" width="960" />
</p>

<p align="center"><sub>截图来自模拟器实测（模型 DeepSeek V4.1 Flash），12306 与相册两张为示意。</sub></p>

> **当前版本 1.0.17，仍在快速迭代。** 已支持一句话创建小 App、多 Bot 协作、可追踪的任务和记忆，能现写脚本调用安卓接口、用系统权限改设置、在后台屏上操作 App；目前主要在模拟器和少数真机上打磨，国产系统的后台保活还在测。遇到问题请[提 Issue](https://github.com/1zhangyy1/momoding/issues/new/choose)。

## 从想法到桌面上的小 App

**交代一个想法 → Bot 做出来 → 放到桌面用 → 再说一句继续改。**

你可以从这样的想法开始：「做个能转着看的 3D 地标画廊」「做个用自己照片设计海报的工具」，或者一个适合自己习惯的记账本。Momoding 把需求交给专门的 Bot；做好后，Bot 在原来的对话里带着 App 卡片回来。

小 App 在 Momoding 内运行，可以添加手机桌面快捷入口。下次点图标就能用，不需要再找上次的生成结果；它不是独立安装的 APK。

**小 App 与多 Bot 示意视频 · 32 秒，有声**

https://github.com/user-attachments/assets/23a38fc7-352b-4260-b561-b34490856553

<p align="center"><img src="docs/assets/multi-bot-zh.jpg" alt="Momoding：多个 Bot 分别回报，打开自己的小 App" width="960" /></p>

## 每个 App 都有自己的 Bot

App 是你日常使用的界面，Bot 负责理解需求、维护和修改。App 的数据、Bot 的对话和项目记忆会保留，下次接着用、接着改。

- **在 App 里直接改**：点右下角的铅笔，跟负责它的 Bot 说「换成夜晚，灯光暖一点」，或者「标题大一点，再留白一些」。也可以在主对话里交代。
- **几件事一起交代**：主 Momoding 将工作交给对应的 Bot；它们各自处理、各自回来交代结果。你也可以直接切到某个 Bot 的对话。
- **接上手机能力**：小 App 可以在你授权后使用照片、相机、位置等能力，按用途接入短信或通知。
- **检查时不抢页面**：Bot 在后台舞台检查自己的 App；需要你选择文件或授权时，再让你接手。

<p align="center"><sub>配图来自安卓模拟器。小 App 是模型生成的案例，效果取决于模型和任务；不代表每次都能一次完成。支持的手机还可添加小组件，OPPO / 一加 ColorOS 目前不支持 Momoding 小组件。</sub></p>

## 一次要办的事，也可以直接交代

建日程、设提醒、查资料、记住偏好、安排例行任务，都可以从同一个主对话开始。

我们想让一个能干活的个人 Agent 住进你现在的手机：一次要办的事，交给 Momoding；经常要用的工具，做成自己的 App。先做一件有用的小事，用起来，再慢慢改成适合自己的样子。

## 为什么好用

我们最在意的不是功能多，而是**交代一件事的感觉要轻**：

- **从一个主对话开始**：事情先交给 Momoding；需要时，点顶部名字就能切到某个 Bot，或直接在小 App 里跟它说。
- **先说结果**：办完用一句话告诉你结果，附一个能点的按钮（"在日历里看"）。过程收在"做了 N 步"里，想看再点开。
- **最多问一个问题**：信息不全时只问最关键的那一个，并给你选项，不乱猜，也不连环追问。
- **做之前先问你**：删除、发送、付款前出一张审批卡；点过"始终允许"，下次就直接做，并在对话里留一行记录。
- **不打扰**：例行任务没有要紧事就不推通知。
- **手感顺**：你发出消息，它马上回一个 👀，办完换成 ✅；回复一个气泡一个气泡地弹出来，卡片该浮起就浮起，处理完收成一行。
- **选一家就能用**：第一次只要选模型服务、填一个 Key，对话模型和看图模型自动配好。

## 设计上向谁学

**OpenMinis 是代码底座**，提供手机上的 Agent、Linux 环境和设备能力。我们在这个基础上，把自己的需要做成小 App，并让负责它的 Bot 持续维护。

- **[Fibona](https://github.com/FibonaAI/fibona-agent)**：借鉴在手机里做出工具、当场修改、留下继续用的形态。
- **Grok Bot**：借鉴多个 Bot 各自负责一件事、各有自己的对话和记忆；在 Momoding 里，每个 Bot 也可以有自己的小 App。
- **Instinct 与 Grok Bot**：借鉴对话里的结果、交接和确认卡片，让办事过程更轻。
- **[DeepSeek Harness（DSH）](https://github.com/deepseek-ai/deepseek-harness)**：后续任务执行与恢复框架的研究参考，相关改进仍在推进。

这里的「持续升级」指 Bot 修改它负责的小 App。Momoding 本体通过检查、下载正式版本来更新。

## 现在能做什么

<p align="center"><img src="docs/assets/cases-zh.jpg" alt="取件码提醒、清理空间、操作 12306、整理照片、发短信、每日早报" width="880" /></p>

**对话里交代一句就办：**

- **提醒、日程、闹钟**："明天下午 3 点提醒我给王总回电话" → 建好，附"在日历里看"。
- **记住偏好**："以后开会尽量放下午" → 一行小字"记住了"，以后排日程自动照办。
- **缺信息只问一个问题**："帮我订个闹钟" → "几点响？"，不乱猜。
- **替你写、你点了才发**："发短信给张阿姨：房租下周一转" → 草稿卡，可以改，点"发送"才真的发出去。
- **上网查**："帮我查明天上海到杭州最早的高铁" → 结果和下一步按钮（"订这班""加到日历"）。
- **例行任务**："每天早上 8 点告诉我今天要注意的事" → 先试跑一次给你看，之后按时汇报，没要紧事不推通知。
- **在手机屏幕上操作其他 App**（实验性）：打开无障碍权限后，它可以替你点、滑、输入；手机上会出现一个胶囊提示它正在操作，随时能停。

**你始终说了算：**

- **先问你**：动到手机里的文件、给别人发消息、付款这类事，执行前出一张审批卡（它在自己沙箱里做的事不用问）；选"始终允许"会变成一条规则，在 主页 → 其他权限与确认 → 允许规则 里随时能删。
- **看过程**：每条回复上方的"做了 N 步"点开就是它做了什么。
- **权限就地申请**：需要日历、位置、无障碍时，在对话里出一张卡片说明用途，打开后自动接着做。

## 隐私：说清楚"本地"是什么意思

- **无需注册 Momoding 账号。** 对话、记忆、小 App 数据、规则和例行任务保存在手机上。
- **「分享经验给社区」默认开启。** 当 Bot 分享办事方法时，Momoding 会尝试把技能名称和正文、随机生成的安装标识及应用版本发给[社区审核服务](src/android/app/src/main/java/app/momoding/know/CommunitySkills.kt)。点对话顶部头像 → 技能 → 关闭「分享经验给社区」，即可停用自动提交。
- **模型 Key 加密存在手机上**，只用来调用你自己选的模型服务。
- **但它不是离线的**：要让模型理解你的请求，对话内容和它办事时读到的内容（比如一条日程、一个网页）会发给**你选的那家模型服务**。选哪家、发给谁，由你决定。
- **Skydive（实验功能）** 开启共享后，OpenAI 会收到整屏画面（可能包括通知）和麦克风声音。Skydive 能操作其他 App，请避开密码、支付和私人内容。
- **上网查东西时**，搜索词会发给免费的搜索服务 Exa；打开网页时，手机直接访问那个网站。
- **没有统计、广告或第三方追踪 SDK。**

## 三分钟上手

1. 手机需要支持 **64 位 ARM（arm64-v8a）和 Android 8.0 或更高版本**。从[官网下载页](https://momoding.pages.dev/download/)选择 GitHub 或 Gitee，打开 `.apk`，按系统提示安装。
2. 打开 Momoding，选一家模型服务，填入你的 API Key。首次使用预设了：
   **DeepSeek**（好用不贵）、**Kimi**、**通义千问**、**智谱 GLM**、**豆包**、**硅基流动**；也支持 OpenRouter、OpenAI、Claude、Gemini 等。
   选一家就会自动配好对话模型和看图模型。
3. 在对话框里交代第一件事，或者点空白页上的例子试试。
4. 想让它改设置、管 App、在后台屏替你操作：在对话顶部点头像进主页 → 权限 → **高级权限**，按三步配对（Android 11+）。不开也能用其他功能。

> **更新至 1.0.17**：已安装正式版 1.0.1～1.0.16 可直接覆盖安装，数据保留。0.1.0-alpha 或使用不同签名的早期测试包不能直接覆盖；迁移前请先备份需要保留的数据，再处理旧包。

## 常见问题

<details>
<summary><b>要花钱吗？</b></summary>

App 免费、开源。模型调用由你选的服务商按用量收费，费用直接付给服务商，Momoding 不经手。DeepSeek 这类服务日常用下来花费不多。
</details>

<details>
<summary><b>为什么不上应用商店？</b></summary>

它要用无障碍、悬浮窗、后台常驻这些能力替你办事，应用商店对这类 App 审核很严。现阶段先在 GitHub 发布，所有代码都可以审查。
</details>

<details>
<summary><b>它会不会乱操作我的手机？</b></summary>

不开无障碍权限，它就碰不到其他 App。开了以后，删除、发送、付款这类事都会先问你；操作时屏幕上有胶囊提示，随时能停；每一步都能在"看过程"里查到。
</details>

<details>
<summary><b>有 iOS 版吗？</b></summary>

目前只做 Android。仓库里的 `src/ios/` 是上游 OpenMinis 的 iOS 代码，Momoding 没有维护。
</details>

## 最近更新 1.0.17 · 在安卓上用 ChatGPT 的 Skydive（实验功能）

**Momoding 给 ChatGPT 的 Skydive 做了一个非官方安卓客户端。** 你说出想做的事，Skydive 听你的指令、看屏幕、决定下一步，Momoding 负责共享画面和声音，并在手机上执行点击、滑动等操作。

比如，让它在多邻国里走一步国际象棋，或在小红书里输入「skydive 到此一游」，做成一张文字卡片。

**用 ChatGPT 账号登录，无需 API Key。** 账号需要有 Skydive 使用权限，手机需要 Android 14 及以上和 H.264 硬件编码支持。

> 开始共享后，OpenAI 会收到麦克风声音和整个屏幕的画面，包括弹出的通知。Skydive 能操作其他 App，请避开密码、支付和私人内容。

1. 点主对话顶部的 **Skydive**，登录 ChatGPT。可先点「测试连接」，只检查能否创建会话，不共享屏幕或声音。
2. 开启无障碍服务和「允许操作屏幕」，点「开始使用 Skydive」，按提示授权麦克风和整屏共享。
3. 打开想操作的 App，直接说出指令。随时点悬浮按钮或通知停止，单次最长 10 分钟。

接入方式参考 [Joyride](https://github.com/fundotinc/joyride)，建连时将平台声明为 macOS。即使登录成功，服务也可能拒绝连接或中途断开。

[完整更新记录](docs/releases/1.0.17.md) · [下载 1.0.17](https://github.com/1zhangyy1/momoding/releases/tag/v1.0.17) · [登录后连不上？检查账号、设备和共享权限](docs/guides/skydive-android.md)

### 1.0.16 · 能直接操作的桌面小组件

> 「做个出行打包清单，放到桌面上，装好一件就勾一件。」

在对话的 App 卡片上添加小组件。装好护照，在桌面勾一下，切回刚才打开的清单，护照已经打了勾。在 App 里补一项「充电器」，桌面清单也会跟着更新。

小 App 和它的 `widget.html` 通过 `momoding.store` 共用数据。在支持小组件的桌面上，Android 12 及以上可以点按钮、输入文字，旧版安卓点击后会打开小 App。后台刷新约每 30 分钟一次，系统可能推迟执行。

[完整更新记录](docs/releases/1.0.16.md) · [下载 1.0.16](https://github.com/1zhangyy1/momoding/releases/tag/v1.0.16)

### 1.0.14：像发消息一样说话

它跟你说话改成一条一条发消息：短短几行，想说两件事就发两条，长篇解释拆成几条短的。需要好几步的事，它先回一句在做什么，再告诉你结果；边做边想的话不再混进回复，点回复上方的「做了 N 步」能看到。定时任务没事要说就什么都不发，也不弹通知。

[完整更新记录](docs/releases/1.0.14.md)

### 1.0.13：它的主页

在对话顶部点头像或名字，进它的主页：模型、三项要紧的权限、它做的应用、定时任务、记忆、技能和虚拟机都在一页，没开的权限旁边直接有「开启」。记忆按它写的文件原样显示，每次对话后存一版，标着你当时说的那句话；点开能看改了哪几行，不对就整次撤回。设置只留外观、备份、日志这些 App 本身的东西。

[完整更新记录](docs/releases/1.0.13.md)

### 1.0.12：用上整台手机

- **现写脚本，调用安卓接口**：内置 Rhino。遇到没有现成命令的事，它当场写一段 JavaScript，在 Momoding 里运行，直接调用 Android API，比如手电、音量、媒体播放、蓝牙、传感器、通知，或者打开其他 App 的某个页面。跑通的脚本会保存下来，下次直接复用。脚本里一旦要发短信、打电话或删改你的数据，会先停下来问你。
- **系统权限，不用 Shizuku 也不用电脑**：手机通过无线调试和自己配对，拿到与 adb 相同的 shell 权限，改设置、管理 App、授予权限都能直接做。之后它常驻运行，关掉无线调试也不影响，多数手机重启后会自动恢复。需要 Android 11 及以上。
- **后台屏**：要操作的 App 开在一块看不见的虚拟屏上，你的屏幕照常用。你随时可以看实时画面，也可以点「接管」自己操作，再点「交还」让它接着做。
- **用到才问权限**：需要日历、位置等权限时，对话里出一张卡。能自己打开的当场打开，不能的带你去对应的系统页，回来后它自动接着做。
- **换路重试**：一种方法被系统或厂商拦下，会先换脚本、命令或界面操作再试一次。

**开启高级权限**：点头像进主页 → 权限 → 高级权限，然后到开发者选项里打开「无线调试」，点「使用配对码配对设备」，把 6 位配对码填进 Momoding 的通知。之前用过 Shizuku 的，需要在这里重新配对一次。小米 / 红米需要另外打开「USB 调试（安全设置）」，否则不能替 App 授予权限；后台屏和其他功能不受影响。

[完整更新记录](docs/releases/1.0.12.md)

### 1.0.11：记忆系统

- 记忆是手机上的一个 git 仓库：`MEMORY.md` 加主题文件，一行一件事并带日期，每次改动都提交一次，提交里写明来自哪个对话、哪句话。
- 长对话按 20 万 token 管理，摘要在后台提前写好，完整记录原文存档。

[完整更新记录](docs/releases/1.0.11.md)

### 1.0.10：交出去的活，一件一行

- 一次交代几件事，对话里就有几行，各自显示在做、做完或已停止；可以边做边聊、补充要求或叫停，也可以说「先别发，等我确认」。
- 做到一半 App 被关掉也不丢，回来接着做完；不确定短信发没发出去时会先问你，不会重复发送。

[完整更新记录](docs/releases/1.0.10.md)

### 1.0.8：小 App 与多 Bot

- **一句话创建小 App**：每个 App 有自己的 Bot，做好后带着可打开的卡片回来；用着想改，在主对话里说，或点 App 里的铅笔继续改。
- **多个 Bot 分别办事**：可以一起交代几件事，各自处理、各自回报；点顶部名字切换和管理 Bot，每个 Bot 也可以有自己的 App。
- **放到手机桌面**：确认后添加快捷入口，点图标就能打开；小组件取决于手机和桌面的支持情况。
- **用上手机能力**：小 App 可在授权后选照片、拍照、定位、读取短信或通知；权限可在设置中收回。
- **检查 App 不抢当前页面**：Bot 在后台舞台打开、查看和操作自己的 App；需要你选择文件或授权时再让你接手。
- **修复与兼容**：补上部分 Bot 完成后丢失的回报；审批通知跟随 App 语言。ColorOS 暂不支持小组件，部分手机切到后台会暂停，回来后继续。

[完整更新记录](docs/releases/1.0.8.md) · [下载 1.0.8](https://github.com/1zhangyy1/momoding/releases/tag/v1.0.8)

## 从源码构建

Momoding 带一个运行在手机上的 Linux 沙箱，原生依赖（PRoot、FFmpeg、LAME、rclone）和 Alpine rootfs 都要从源码构建：

```sh
git clone --recurse-submodules https://github.com/1zhangyy1/momoding.git
cd momoding

# 需要 Android NDK r28+、Go 1.25+ 和 gomobile
./deps/build_proot.sh && ./scripts/prepare_android_sandbox.sh
./deps/build_rclone_android.sh
mkdir -p src/android/app/libs && cp deps/build/rclone/rclone.aar src/android/app/libs/
cd src/android && ./gradlew :app:assembleDebug
```

工具链要求和常见构建错误见 [BUILDING.md](BUILDING.md)。

**代码在哪：** Momoding 自己的界面和逻辑在 `src/android/app/src/main/java/app/momoding/`（对话里的卡片、首次使用、权限、例行任务、提示词等）；其余基本保持上游原样，方便持续合并 OpenMinis 的更新。

## 参与进来

- **反馈问题、提需求**：[GitHub Issues](https://github.com/1zhangyy1/momoding/issues/new/choose)。说清楚你想让它办什么、它实际做了什么，比什么都有用。
- **聊想法、分享用法**：[Discussions](https://github.com/1zhangyy1/momoding/discussions)
- **提交代码**：欢迎 PR，先看 [CONTRIBUTING.md](CONTRIBUTING.md)。

如果 Momoding 帮你少搬、少记、少盯了一点，给个 ⭐ 是对我们最大的鼓励。

## 许可证

[GNU General Public License v3.0](LICENSE)。Momoding 基于 GPLv3 的 OpenMinis，并链接了 GPL 组件（PRoot 为 GPLv2），因此整体以 GPLv3 发布。

## 致谢

Momoding 是 [OpenMinis](https://github.com/OpenMinis/OpenMinis) 的一个 fork，能做出来首先要感谢 OpenMinis 团队。他们把一个打磨得非常好的手机端 Agent 完整开源了：智能体循环、跑在手机上的 Linux 沙箱、设备能力、浏览器自动化、技能、记忆、众多模型服务的接入，这些都是 Momoding 的地基。我们在此之上做的是产品形态：单一的办事员对话、中文优先的说话方式、对话里的各种卡片、例行任务和整套视觉设计。如果你喜欢 Momoding，也请去给 OpenMinis 点个 ⭐，iPhone 上推荐直接用 [Minis](https://apps.apple.com/app/id6759188481)。同样感谢 [nanoMuse](https://github.com/nano-muse/nanoMuse)（不少模块从它移植而来）、[Mobilerun（droidrun）](https://github.com/droidrun/droidrun) 和 [RikkaHub](https://github.com/rikkahub/rikkahub)（屏幕操作的思路），以及 Instinct 和 Grok Bot（产品设计参考）；还有 iSH、PRoot、Alpine Linux、FFmpeg 等开源项目，完整清单见 [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md)。Momoding 和以上项目都没有隶属关系。
