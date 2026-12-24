# How to build a mini app with AI on your Android phone

[简体中文](android-mini-app.md) · [About Momoding](../../README.en.md) · [Download the APK](https://github.com/1zhangyy1/momoding/releases/latest) · [Copy the water tracker prompt on the website](https://momoding.pages.dev/en/android-mini-app/)

**Momoding is an open-source AI assistant for Android.** Describe a tool in chat, open the mini app it builds, then ask the same Bot for changes as you use it. You can do this on your phone without a computer or Android Studio.

For example, make a counter you can open with one tap to see how much water you’ve had today.

## Make a water tracker

1. **Choose a model.** Install Momoding on a 64-bit ARM phone running Android 8.0 or later. Pick a provider such as DeepSeek or Kimi and enter your API key. Momoding is free and open source. Your provider may charge for model calls.
2. **Describe the first screen.** Try this prompt in the main chat.

   > Make a water tracker mini app. Show how many glasses I’ve had today out of eight. Give me two buttons, “Add a glass” and “Undo”. Start a new count at midnight and keep each day’s total.

3. **Try it.** When the Bot returns an app card, tap **Open**. Add two glasses and undo one. Close and reopen the app. Does it still show one glass?
4. **Change the same app.** Tap the pencil in the lower right and say “My new glass holds 350 ml. Show milliliters below the glass count. Keep my previous entries.” Check the count again. Results vary by model, so back up important data before changes.

## How do I get back to it?

| What you want | What to do |
| --- | --- |
| Use it occasionally | Find the app card in chat and tap **Open**. |
| Open the full tracker from an icon | Tap **Add to home screen** and confirm if your launcher supports shortcuts. |
| Log a glass on the home screen | Ask the Bot to add an interactive widget to this app, then tap **Add widget**. This requires Android 12 or later and a compatible launcher. [See the packing list example](android-ai-widget.en.md). |

## Can I send the mini app to someone as an APK?

The APK you download installs Momoding. The tools you create run inside Momoding, even when opened from a home screen icon. This workflow does not produce standalone APKs for distribution or publication on an app store.

## Where does my data go?

The phone stores mini app data and chat history. When you generate or edit a tool, your chosen model provider receives the request and relevant context. Try the counter with sample numbers first. [Read the privacy details](../../PRIVACY.md).

[Watch the mini app and multi-Bot walkthrough](../../README.en.md#from-an-idea-to-an-app-on-your-home-screen) · [View the home screen integration](../../src/android/app/src/main/java/app/momoding/apps/AppHome.kt)
