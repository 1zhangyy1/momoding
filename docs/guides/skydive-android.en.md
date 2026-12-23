# Why can’t I connect to ChatGPT Skydive on Android after signing in to Momoding?

[简体中文](skydive-android.md) · [Momoding 1.0.17 release](https://github.com/1zhangyy1/momoding/releases/tag/v1.0.17) · [Download the APK](https://github.com/1zhangyy1/momoding/releases/latest)

Momoding introduced an **unofficial, experimental Android client** for Skydive in 1.0.17. After signing in to ChatGPT, you still need an account with Skydive access and an Android 14 or newer phone with hardware H.264 encoding. This mode needs no API key. A model API key cannot grant access.

[OpenAI’s Skydive guide](https://learn.chatgpt.com/docs/features/skydive) covers the desktop app. Following [Joyride](https://github.com/fundotinc/joyride), Momoding identifies the platform as macOS when connecting. The service may reject or drop a connection.

## Check access without sharing

Tap **Skydive** at the top of the main chat, sign in with ChatGPT and tap **Test connection**. You can stop at “Connected. Sharing is off.” This checks whether a session can be created without sending your screen or microphone audio. It does not test touch controls.

| Message | What to check |
| --- | --- |
| No compatible encoder found | Check the Android version and hardware H.264 encoder. Switching accounts cannot fix a missing encoder. |
| This account lacks access | Check Skydive access for that account. Changing phone permissions will not grant access. |
| Skydive declined this client platform | The service rejected the unofficial client. You can stop here without granting further permissions. |
| Cannot start sharing | If you decide to share, check microphone and full-screen capture permissions. |
| Screen size changed | Check for sensitive content before restarting sharing. |

## When you are ready to share

**OpenAI receives your microphone audio and the entire screen, including notifications. Skydive can control other apps.** Close sensitive pages first. Keep passwords, payments and private content off screen.

Enable accessibility and screen control, tap **Start Skydive** and follow the permission prompts. Try “Open Calculator.” Stop with the floating control or notification at any time. Each session lasts up to 10 minutes.

[Privacy details](../../PRIVACY.md) · [Messages in the app](../../src/android/app/src/main/res/values/momoding_live_strings.xml) · [About Momoding](../../README.en.md)
