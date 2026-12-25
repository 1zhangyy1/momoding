# Build an interactive Android checklist widget with AI

[简体中文](android-ai-widget.md) · [About Momoding](../../README.en.md) · [Download the APK](https://github.com/1zhangyy1/momoding/releases/latest) · [Watch the demo and copy the checklist prompt on the website](https://momoding.pages.dev/en/android-ai-widget/)

Pack your passport and tap it on your home screen. The next item moves up. Open the full packing list and the passport is already checked off.

**Momoding** is an open-source Android AI assistant. Ask it for a mini app and an interactive home screen widget that share one list. Checking items off on the home screen requires **Android 12 or later** and a launcher that supports third-party widgets.

## Make a packing list

1. Install Momoding, choose a model provider and enter your API key. Your provider receives the prompt and relevant context and may charge for usage. [Privacy details](../../PRIVACY.md)
2. Try this prompt in the main chat.

   > Make a packing list for four days in Kyoto. Group items by documents, clothes and electronics. Add a home screen widget showing progress and unpacked items. Tap a row to check it off. Use the same list in the mini app and widget.

3. Tap **Open** on the app card to try the list. Then tap **Add widget** and confirm in the launcher. **Add to home screen** adds a shortcut that opens the app.
4. Check an item on the widget and look for it in the app. Check another in the app and go back to the home screen to see the count change.

## What if the card has no Add widget button?

If the card says **✓ Widget added**, check the other pages of your home screen. To add another copy, use the launcher's **Widgets** menu.

- **Only this card is missing the button.** Open the list once. If the Bot only built the full mini app, tap the pencil and ask it to “add a home screen widget to this list. Let me tap an item to check it off. Keep my existing entries.”
- **The button is missing on every card.** Momoding may hide it if your launcher cannot add widgets from an app or a previous request never showed a confirmation. Long-press an empty area of the home screen, open **Widgets**, add the Momoding widget and select the list under **Which app?** Menu names vary by launcher. This is how we added the widget in the demo below.
- **The widget says “Not set up yet: open the app once”.** Tap it to open the list, then check the home screen again. The launcher can offer a list before the Bot has created any widget content for it.
- **The launcher refuses the widget.** Momoding widgets are currently unsupported on OPPO and OnePlus phones running ColorOS. You can still use the mini app inside Momoding or add a shortcut where supported.

## Why doesn't tapping an item check it off?

- **Tapping opens the app.** This is expected before Android 12. On newer devices, tap a list row. Empty space can open the app too. If the rows still do nothing, tap the pencil in the mini app and ask its Bot to “add an interactive widget.html that toggles each item when tapped.”
- **The counts disagree.** Ask the Bot to check that both views read and write the same list in `momoding.store`. Data changes trigger a redraw. Android may delay the separate background refresh scheduled about every 30 minutes.

## One list in two places

This was the exact prompt used for the recording. The prompt above adds more detail so you can adapt it.

> Make a Kyoto packing list app with an interactive Android widget. Forest green and lime. English only.

The Bot reported 51 steps in 4 minutes 27 seconds and returned 34 items in six groups. That was one run. The 12-second clip shows the finished checklist in use. Generation time varies with the model and task.

<p>
  <img src="../assets/kyoto-widget.png" width="42%" alt="Kyoto home screen widget at 4 of 34 packed, with the transit card next" />
  <img src="../assets/kyoto-app.png" width="42%" alt="Kyoto mini app showing the same 4 of 34 packed and a checked passport" />
</p>

The home screen on the left and the mini app on the right both show 4/34. We captured this example on an Android 15 emulator with a development build of Momoding 1.0.15. Interactive widgets shipped in [1.0.16](../releases/1.0.16.md). The model generates the layout and items, so your results may vary.

[Edit your mini app](android-mini-app.en.md) · [Widget interaction code](../../src/android/app/src/main/java/app/momoding/apps/AppWidget.kt) · [Refresh logic](../../src/android/app/src/main/java/app/momoding/apps/WidgetWork.kt)
