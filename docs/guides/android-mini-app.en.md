# How to build a mini app with AI on your Android phone

[简体中文](android-mini-app.md) · [About Momoding](../../README.en.md) · [Download the APK](https://github.com/1zhangyy1/momoding/releases/latest) · [Try the tracker and copy both prompts](https://momoding.pages.dev/en/android-mini-app/#demo)

**Momoding is an open-source Android AI assistant.** Ask it to build a water tracker, then teach the same Bot to handle different glass sizes. You only need your phone.

## Make a water tracker

1. **Choose a model.** Install Momoding on a 64-bit ARM phone running Android 8.0 or later. Pick a provider such as DeepSeek or Kimi and enter your API key. Momoding is free and open source. Your provider may charge for model calls.
2. **Describe the first screen.** Try this prompt in the main chat.

   > Make a water tracker mini app. Show how many glasses I’ve had today out of eight. Give me two buttons, “Add a glass” and “Undo”. Start a new count at midnight and keep each day’s total.

3. **Try it.** When the Bot returns an app card, tap **Open**. Add two glasses and undo one. Close and reopen the app. Does it still show one glass?
4. **Ask the same Bot to add glass sizes.** Back up important entries first, then tap the pencil in the lower right. This example assumes your original glass held 350 ml. Adjust that number before copying if needed.

   > Keep my dates and glass counts. Use 350 ml for each old glass with no size recorded. For new entries let me choose 250, 350 or 500 ml. Save the size with each glass. Show today's count and total milliliters. Changing sizes affects only the next glass. Undo removes only the last entry.

5. **Check your history.** Your first glass should show 350 ml. Switch to 250 ml and add one glass. Expect 600 ml, then 350 ml after Undo. Close the app and reopen it to check again. If you saw 500 ml, the app may have applied the new size to both glasses. Tell the same Bot what you expected and what you saw, and ask it to sum the individual amounts. Results vary by model.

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
