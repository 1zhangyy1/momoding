# 用 AI 做一个能直接打勾的安卓桌面小组件

[English](android-ai-widget.en.md) · [Momoding 项目主页](../../README.md) · [下载 APK](https://github.com/1zhangyy1/momoding/releases/latest) · [去官网看实录、复制清单提示词](https://momoding.pages.dev/android-ai-widget/)

把护照放进行李箱，在手机桌面点一下「护照」，剩下要装的东西就往上挪。打开完整清单，护照也已经打了勾。

用开源安卓 AI 助手 **Momoding** 做这个清单，需要让它同时生成小 App 和交互式桌面小组件。两边共用一份数据。直接在桌面勾选需要 **Android 12 及以上**，系统桌面也要支持添加第三方小组件。

## 从一句话开始

1. 安装 Momoding，选择模型服务并填入自己的 API Key。生成时，请求和相关上下文会发给所选服务，可能产生费用。[隐私说明](../../PRIVACY.md)
2. 在主对话里试试这句话。

   > 做一个京都四天的打包清单，按证件、衣物、电子产品分组。再做一个桌面小组件，显示进度和没装的东西。点一行就打勾，和小 App 共用一份清单。

3. 在返回的 App 卡片上点「打开」，确认清单能用。再点「加小组件」，按系统提示确认。「放到桌面」添加的是快捷图标，点它会打开小 App。
4. 在桌面勾一项，打开清单检查。再在清单里勾一项，回桌面看进度有没有变。

## 没看到「加小组件」怎么办？

长按桌面空白处，打开系统的「小组件」，找到 Momoding，添加后选择刚才的清单。不同桌面的菜单名称可能不同。下面这次演示就走了这条路。

- **只有数字，点了就打开 App**。Android 12 以下会打开小 App。在新系统上，先试着点具体的清单行，点空白区域也会打开 App。如果还是不行，点小 App 里的铅笔，告诉它「给这个清单加一个可交互的 widget.html，点击待办项直接修改勾选状态」。
- **桌面和清单对不上**。让负责这个 App 的 Bot 检查两边是否都通过 `momoding.store` 读写同一份清单。数据变化会触发重绘，另有约每 30 分钟一次的后台刷新，系统可能推迟。
- **系统不让添加**。OPPO 和一加的 ColorOS 目前不支持 Momoding 小组件。仍可以在 Momoding 里使用清单，桌面支持快捷图标时也能添加图标。

## 京都清单的实际效果

实录里用的是下面这句英文。前面的教学示例把分组和交互写得更具体，方便你按自己的需要改。

> Make a Kyoto packing list app with an interactive Android widget. Forest green and lime. English only.

这一次，Bot 显示用了 4 分 27 秒，执行了 51 步，做出 6 组、共 34 项的清单。12 秒录屏展示的是做好之后的操作。不同模型和任务的生成时间会有差异。

<p>
  <img src="../assets/kyoto-widget.png" width="42%" alt="安卓桌面上的 Kyoto 小组件显示已装 4/34，下一件是交通卡" />
  <img src="../assets/kyoto-app.png" width="42%" alt="Kyoto 小 App 同样显示 4/34，护照、机酒确认单和旅行保险已勾选" />
</p>

这是 Android 15 模拟器上的英文示例，使用 Momoding 1.0.15 开发版录制。左边是桌面，右边是完整清单，两处都是 4/34。交互式小组件随 [1.0.16 正式发布](../releases/1.0.16.md)。示例中的布局和条目由模型生成，每次可能不同。

[继续改自己的小 App](android-mini-app.md) · [桌面交互源码](../../src/android/app/src/main/java/app/momoding/apps/AppWidget.kt) · [刷新机制](../../src/android/app/src/main/java/app/momoding/apps/WidgetWork.kt)
