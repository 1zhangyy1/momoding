# 用 AI 做一个能直接打勾的安卓桌面小组件

[English](android-ai-widget.en.md) · [Momoding 项目主页](../../README.md) · [下载 APK](https://github.com/1zhangyy1/momoding/releases/latest) · [去官网看实录、复制清单提示词](https://momoding.pages.dev/android-ai-widget/)

把护照放进行李箱，在手机桌面点一下「护照」，剩下要装的东西就往上挪。打开完整清单，护照也已经打了勾。

用开源安卓 AI 助手 **Momoding** 做这个清单，需要让它同时生成小 App 和交互式桌面小组件。两边共用一份数据。直接在桌面勾选需要 **Momoding 1.0.16 及以上**、**Android 12 及以上**，系统桌面也要支持添加第三方小组件。

## 从一句话开始

1. 安装 Momoding，选择模型服务并填入自己的 API Key。生成时，请求和相关上下文会发给所选服务，可能产生费用。[隐私说明](../../PRIVACY.md)
2. 在主对话里试试这句话。

   > 做一个京都四天的打包清单，按证件、衣物、电子产品分组。再做一个桌面小组件，显示进度和没装的东西。点一行就打勾，和小 App 共用一份清单。

3. 在返回的 App 卡片上点「打开」，确认清单能用。再点「加小组件」，按系统提示确认。「放到桌面」添加的是快捷图标，点它会打开小 App。
4. 在桌面勾一项，打开清单检查。再在清单里勾一项，回桌面看进度有没有变。

## 没看到「加小组件」怎么办？

先看卡片上有没有「✓ 已有小组件」。如果有，回桌面找一下，其他屏幕也看看。想再放一个，可以从系统的「小组件」菜单添加。

- **只有这张卡片没有按钮。** 先打开清单一次。如果只有完整的小 App，点铅笔告诉 Bot「给现有清单加一个桌面小组件，点一项就打勾，保留原来的记录」。
- **所有卡片都没有按钮。** 有些桌面不支持从 App 里添加，或者上次请求时没有弹出确认框，Momoding 就可能隐藏这个按钮。长按桌面空白处，打开「小组件」，找到 Momoding，添加后在「放哪个 App？」里选清单。菜单名称因桌面而异。下面的演示用的就是这种方法。
- **桌面显示「还没准备好：先打开一次这个 App」。** 点小组件打开清单，再回到桌面检查。能在系统菜单里选到清单，也可能还没生成小组件内容。
- **系统不让添加**。OPPO 和一加的 ColorOS 目前不支持 Momoding 小组件。仍可以在 Momoding 里使用清单，桌面支持快捷图标时也能添加图标。

## 加好后，为什么点了没打勾？

**先看版本号。** 在系统设置里查看 Momoding 的「应用信息」和「关于手机」里的 Android 版本。菜单名称因手机而异。

- **Momoding 低于 1.0.16。** 以 [1.0.11](https://github.com/1zhangyy1/momoding/blob/v1.0.11/src/android/app/src/main/java/app/momoding/apps/AppWidget.kt#L118-L121) 为例，在 Android 12 上点小组件也会打开小 App。先看[官方升级说明](https://momoding.pages.dev/download/)。
- **Android 11 或更早。** 请在小 App 里勾选。只升级 Momoding 也不能直接在桌面打勾。
- **版本都符合要求。** 点具体的清单行试试，点空白处会打开小 App。如果只有数字，或点清单行仍会打开小 App，点原来那个小 App 里的铅笔，把下面这段话发给它的 Bot。

> 保留现有清单和每一项的勾选状态。加一个可交互的 widget.html，只显示还没装的东西，点一行就打勾。让桌面和小 App 通过 momoding.store 读写同一份清单。

**来回试一次。** 在桌面勾一项，打开清单，取消刚才的勾选。等桌面刷新，这一项应该重新出现。如果没出现，让 Bot 核对两边读写清单用的键名是否相同。数据变化会触发重绘，另有约每 30 分钟一次的后台刷新，系统可能推迟。

## 京都清单的实际效果

实录里用的是下面这句英文。本页第一段提示词把分组和交互写得更具体，方便你按自己的需要改。

> Make a Kyoto packing list app with an interactive Android widget. Forest green and lime. English only.

这一次，Bot 显示用了 4 分 27 秒，执行了 51 步，做出 6 组、共 34 项的清单。12 秒录屏展示的是做好之后的操作。不同模型和任务的生成时间会有差异。

<p>
  <img src="../assets/kyoto-widget.png" width="42%" alt="安卓桌面上的 Kyoto 小组件显示已装 4/34，下一件是交通卡" />
  <img src="../assets/kyoto-app.png" width="42%" alt="Kyoto 小 App 同样显示 4/34，护照、机酒确认单和旅行保险已勾选" />
</p>

这是 Android 15 模拟器上的英文示例，使用 Momoding 1.0.15 开发版录制。左边是桌面，右边是完整清单，两处都是 4/34。交互式小组件随 [1.0.16 正式发布](../releases/1.0.16.md)。示例中的布局和条目由模型生成，每次可能不同。

[继续改自己的小 App](android-mini-app.md) · [桌面交互源码](../../src/android/app/src/main/java/app/momoding/apps/AppWidget.kt) · [刷新机制](../../src/android/app/src/main/java/app/momoding/apps/WidgetWork.kt)
