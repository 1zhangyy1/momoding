# 安卓上用 ChatGPT Skydive，为什么登录后还连不上？

[English](skydive-android.en.md) · [Momoding 1.0.17 发布说明](../releases/1.0.17.md) · [下载 APK](https://github.com/1zhangyy1/momoding/releases/latest)

Momoding 从 1.0.17 起提供**非官方、实验性**的 Skydive 安卓客户端。登录 ChatGPT 成功后，账号仍需有 Skydive 使用权限，手机需要 Android 14 及以上并支持 H.264 硬件编码。此模式无需 API Key，填入模型密钥也不能开通 Skydive。

[OpenAI 的使用说明](https://learn.chatgpt.com/docs/features/skydive)介绍的是桌面客户端。Momoding 参考 [Joyride](https://github.com/fundotinc/joyride)，连接时将平台声明为 macOS。服务可能拒绝连接或中途断开。

## 只想确认能不能用

在 Momoding 主对话顶部点「Skydive」，用 ChatGPT 登录，点「测试连接」。看到「连接正常，未开启共享」就可以停在这里。这一步只测试能否建立会话，不发送屏幕画面或麦克风声音，也无法验证后续触控是否正常。

| 看到的提示 | 下一步 |
| --- | --- |
| 此设备缺少兼容编码器 | 检查 Android 版本和 H.264 硬件编码支持。切换账号无法解决设备问题。 |
| 当前账号没有 Skydive 权限 | 确认该账号有使用权限。无需反复开启手机权限。 |
| 暂不支持当前客户端平台 | 服务拒绝了这个非官方客户端。此时可以停止尝试，无需继续授权。 |
| 无法启动共享 | 在你决定共享后，检查麦克风和整屏共享授权。 |
| 屏幕尺寸已变化 | 确认屏幕上没有隐私内容后重新共享。 |

## 准备好了再共享

**OpenAI 会收到整个屏幕的画面，包括弹出的通知，以及麦克风声音。Skydive 可以操作其他 App。** 请先关掉敏感页面，避免密码、支付和私人信息出现在屏幕上。

开启无障碍服务和「允许操作屏幕」，点「开始使用 Skydive」，按系统提示授权。可以先说「打开计算器」。点悬浮按钮或通知即可停止，单次最长 10 分钟。

[隐私说明](../../PRIVACY.md) · [界面提示原文](../../src/android/app/src/main/res/values-zh/momoding_live_strings.xml) · [返回 Momoding](../../README.md)
