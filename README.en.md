<p align="center">
  <img src="docs/assets/logo.png" width="96" alt="Momoding" />
</p>

<h1 align="center">Momoding</h1>

<p align="center"><strong>Describe an app. Put it on your Android home screen.</strong><br/>
Momoding is an open-source AI assistant for Android. Set reminders, look things up or describe a mini app you want to build.<br/>
Each mini app has its own Bot. Ask it for changes as you use the app.</p>

<p align="center">
  <a href="https://momoding.pages.dev/en/">Website and demo</a>
  · <a href="https://github.com/1zhangyy1/momoding/releases/latest"><strong>Download the APK</strong></a>
  · <a href="CHANGELOG.md">Changelog</a>
  · <a href="#get-started">Get started</a>
  · <a href="README.md">简体中文</a>
</p>

<p align="center">
  <a href="https://github.com/1zhangyy1/momoding/releases"><img alt="release" src="https://img.shields.io/github/v/release/1zhangyy1/momoding?include_prereleases&label=release" /></a>
  <a href="LICENSE"><img alt="GPLv3" src="https://img.shields.io/badge/license-GPLv3-blue" /></a>
  <img alt="Android 8+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white" />
  <a href="https://github.com/1zhangyy1/momoding/stargazers"><img alt="stars" src="https://img.shields.io/github/stars/1zhangyy1/momoding?style=social" /></a>
</p>

## What would you like to do?

Try two examples in your browser before installing. [Check off an item and watch the packing list sync](https://momoding.pages.dev/en/#demo) or [add two glasses of water and undo one](https://momoding.pages.dev/en/android-mini-app/#demo). These web examples reset on reload. [Watch the Android recording](https://momoding.pages.dev/en/android-widget-demo/).

| Project | What you need |
| --- | --- |
| [Make a water tracker in chat](docs/guides/android-mini-app.en.md) and ask its Bot to change it later | Android 8.0+ on a 64-bit ARM device and a model provider. The mini app runs inside Momoding, even from a home screen shortcut. |
| [Check off a packing list on your home screen](docs/guides/android-ai-widget.en.md) | Android 12+ and a compatible launcher for interactive widgets. On older versions, a tap opens the mini app. |
| [Try ChatGPT Skydive on Android](docs/guides/skydive-android.en.md) | Unofficial experiment. Requires Android 14+, hardware H.264 encoding and a ChatGPT account with Skydive access. Sharing sends your entire screen and microphone audio to OpenAI. |

Momoding is free and open source. For mini apps, you can use your own API key. Your model provider may charge for usage. [Get started](#get-started)

<p align="center">
  <img src="docs/assets/hero-en.jpg" alt="Momoding: turn your phone into an AI phone" width="960" />
</p>

<p align="center"><sub>Screenshots from an Android emulator with the English interface (DeepSeek V4.1 Flash); the train app and photo album screens are illustrations.</sub></p>

> **Current version: 1.0.17, still moving fast.** Small apps from a chat, several Bots, trackable tasks and memory, and the whole phone: scripts against Android's API, system access and a hidden screen. Most polishing so far happened on an emulator and a few real phones; background reliability on heavily customised Android builds is still being tested. Please [open an issue](https://github.com/1zhangyy1/momoding/issues/new/choose) when something goes wrong.

## From an idea to an app on your home screen

**Describe it → a Bot builds it → open it from your home screen → ask for changes.**

Try an idea like “make a 3D landmark gallery I can rotate,” “build a poster tool using my photos,” or an expense tracker that fits your habits. Momoding hands the request to a dedicated Bot, which reports back in the original conversation with a card to open the app.

Small apps run inside Momoding and can have a home-screen shortcut. Tap the icon next time to keep using it. They are not standalone APKs.

**Small apps and multiple Bots · Illustrative walkthrough · 32 seconds, with audio · Chinese interface**

https://github.com/user-attachments/assets/23a38fc7-352b-4260-b561-b34490856553

<p align="center"><img src="docs/assets/multi-bot-en.jpg" alt="Momoding: separate Bot reports and a small app you can open" width="960" /></p>

## Each app has its own Bot

The app is the interface you use. Its Bot takes care of building and changing it. App data, the Bot's conversation and its project memory are kept so you can pick up where you left off.

- **Ask for changes inside the app.** Tap the pencil and say “make it nighttime, with warmer lights” or “make the title bigger and leave more space.” You can also ask in the main chat.
- **Hand off several jobs.** The main Momoding sends work to the relevant Bots. Each works on its own and reports back. You can go straight to a particular Bot's chat too.
- **Use phone capabilities.** With permission, apps can use photos, the camera and location, and receive texts or notifications when relevant to their purpose.
- **Keep your screen free while it checks.** A Bot checks its app on a background stage. File choices and permission requests wait for you to take over.

<p align="center"><sub>Android emulator screenshots; the interface shown is Chinese. These are model-generated examples, and results vary by model and task. Widgets are available on supported phones; Momoding widgets are currently unavailable on OPPO / OnePlus ColorOS.</sub></p>

## Everyday tasks start in the same chat

Ask Momoding to create a calendar event, set a reminder, look something up, remember a preference or set up a routine.

We want a useful personal agent on the phone you already have. Hand it a one-off task; turn a recurring need into an app of your own. Start with something useful, try it, and keep changing it to fit you.

## Why it feels good to use

What we care about most is not the number of features. It is how light it feels to hand something off:

- **Start in one main chat.** Hand the job to Momoding. When you need a particular Bot, tap the name at the top to switch, or talk to it inside its app.
- **Results first.** When it's done, you get the result in a sentence plus a button to check it ("See in Calendar"). The steps fold into "Did N steps" for when you want them.
- **At most one question.** If something is missing, it asks only the one thing that matters and offers choices. No guessing, no interrogation.
- **It asks before acting.** Deleting, sending and paying show an approval card. Tap "Always allow" once and it just does it next time, leaving one line in the chat.
- **Quiet.** Routines don't notify you unless something matters.
- **Smooth.** It reacts 👀 the moment you send and ✅ when it's done. Replies pop in bubble by bubble, cards rise when they need you and fold to a line once settled.
- **Pick one provider and go.** First run asks for one provider and one key; chat and vision models are set up for you.

## Who we learned from

**OpenMinis is the code foundation**, providing the on-device agent, Linux environment and phone capabilities. We build on that to turn personal needs into small apps with Bots that keep looking after them.

- **[Fibona](https://github.com/FibonaAI/fibona-agent)** inspired making tools on the phone, changing them in place and keeping them for later use.
- **Grok Bot** informed having several Bots, each responsible for something with its own conversation and memory. In Momoding, each Bot can also have its own small app.
- **Instinct and Grok Bot** informed the result, handoff and approval cards in the conversation.
- **[DeepSeek Harness (DSH)](https://github.com/deepseek-ai/deepseek-harness)** is a research reference for ongoing improvements to task execution and recovery.

Here, improving an app means a Bot changing its own small app. The Momoding host updates by checking for and downloading published releases.

## What it can do today

<p align="center"><img src="docs/assets/cases-en.jpg" alt="Pickup codes, storage cleanup, booking a train in an app, photo albums, texting, a daily brief" width="880" /></p>

**Say it once, in the chat:**

- **Reminders, events and alarms**: "Remind me to call the dentist at 3pm tomorrow" creates the reminder and shows a "See in Calendar" button.
- **Preferences**: "From now on, no meetings before 10am, I do school drop-off" adds a small "Remembered" note, and future scheduling follows it.
- **One question when it needs one**: "Set an alarm for me" gets a reply of "What time?" instead of a guess.
- **Drafts you approve**: "Text Sarah: running 10 minutes late" produces an editable draft card. Nothing is sent until you tap Send.
- **Web lookups**: "Will I need an umbrella in London this Saturday?" checks the forecast and answers in a sentence, with next-step buttons when there is something to do.
- **Routines**: "Every weekday at 7:30am, give me a quick brief: weather and my first meeting" does a trial run first, then reports on schedule, and stays quiet when there's nothing that matters.
- **Operating other apps on your screen** (experimental): with the Accessibility permission on, it can tap, scroll and type for you. A capsule on screen shows that it's working, and you can stop it at any time.

**You stay in charge:**

- **It asks first.** Touching files on your phone, messaging other people and paying all show an approval card; work inside its own sandbox doesn't. "Always allow" turns your answer into a rule, which you can remove under its home → Other permissions and asking first → Allow rules.
- **See every step.** The "Did N steps" line above each reply opens the exact steps it took.
- **Permissions asked in context.** When it needs your calendar, location or Accessibility, a card in the chat explains why. Once you grant the permission, it picks up where it left off.

## Privacy, in plain terms

- **No Momoding account is required.** Chats, memory, mini app data, rules and routines are stored on your phone.
- **Community skill sharing is on by default.** When a Bot shares a method, Momoding attempts to send the skill name and text, a random installation ID and the app version to the [community review service](src/android/app/src/main/java/app/momoding/know/CommunitySkills.kt). To disable automatic submissions, tap the assistant’s avatar → Skills → turn off **Share what works**.
- **Your model API key is stored encrypted on the phone** and is only used to call the provider you picked.
- **It is not offline, though.** For the model to understand a request, the conversation and whatever Momoding reads while working on it (a calendar entry, a web page) are sent to **the model provider you chose**. Which provider gets that data is up to you.
- **Skydive (experimental)** sends your entire screen, including visible notifications, and microphone audio to OpenAI during sharing. It can operate other apps. Keep passwords, payments and private content off screen.
- **When it looks something up on the web**, the search words go to Exa, a free search service; pages it reads are fetched by the phone directly from the site.
- **No analytics, ads or third-party tracking SDKs.**

## Get started

1. Use a **64-bit ARM (arm64-v8a) phone with Android 8.0 or newer**. Choose GitHub or Gitee on the [download page](https://momoding.pages.dev/en/download/), open the `.apk` and follow the installation prompts.
2. Open Momoding, pick a model provider and paste your API key. The first-run presets are DeepSeek, Kimi, Qwen, Zhipu GLM, Doubao and SiliconFlow. OpenRouter, OpenAI, Claude, Gemini and others also work. Picking a provider sets up both a chat model and a vision model.
3. Type your first request, or tap one of the examples on the empty chat.
4. To let it change settings, manage apps and work on the hidden screen: tap its face at the top of a chat → Permissions → **Advanced access**, then pair in three steps (Android 11+). Everything else works without it.

> **Updating to 1.0.17:** Official versions 1.0.1–1.0.16 can be updated in place, keeping your data. Version 0.1.0-alpha and early test builds signed with a different key cannot be updated in place; back up the data you need before removing an incompatible build.

## New in 1.0.17 · ChatGPT’s Skydive on Android (experimental)

**Momoding now includes an unofficial Android client for ChatGPT’s Skydive.** Skydive listens to your instructions, reads the screen and decides what to do next. Momoding streams your screen and microphone audio and performs the taps and swipes on your phone.

Try asking it to make a chess move in Duolingo or turn a line of text into a draft card in Xiaohongshu (RedNote).

**Sign in with a ChatGPT account that has Skydive access.** No API key is needed. Your phone needs Android 14 or later and hardware H.264 encoding.

> During sharing, OpenAI receives your microphone audio and your entire screen, including any notifications that appear. Skydive can operate other apps. Keep passwords, payments and private content off screen.

1. Tap **Skydive** at the top of the main chat and sign in to ChatGPT. **Test connection** checks whether the service can create a session without sharing your screen or audio.
2. Enable accessibility and screen control, start Skydive, then grant microphone and full-screen sharing permissions.
3. Open an app and say what you want to do. Stop at any time from the floating control or notification. Sessions last up to 10 minutes.

Following [Joyride](https://github.com/fundotinc/joyride), this integration identifies the platform as macOS when connecting. Even after sign-in, the service may reject or drop a connection.

[Release notes](docs/releases/1.0.17.md) · [Download 1.0.17](https://github.com/1zhangyy1/momoding/releases/tag/v1.0.17) · [Troubleshoot Skydive on Android](docs/guides/skydive-android.en.md)

### 1.0.16 · Interactive home screen widgets

> “Make me a packing list with a widget so I can check things off as I pack.”

Add the widget from the app card in chat. Check off your passport on the home screen and it stays checked when you switch back to the open app. Add a charger in the app and it shows up on the widget.

The app and its `widget.html` share data through `momoding.store`. On supported launchers, Android 12+ lets you tap buttons and enter text from the widget. On older versions, tapping opens the app. Background refresh runs roughly every 30 minutes and Android may delay it.

[Full release notes](docs/releases/1.0.16.md) · [Download 1.0.16](https://github.com/1zhangyy1/momoding/releases/tag/v1.0.16)

### 1.0.14: It texts you

It now talks to you in messages, one at a time: a few lines each, two messages when it has two things to say, a long explanation as several short ones. On a job with several steps it first tells you what it's doing, then the result; its thinking along the way stays out of the reply and shows under the "Did N steps" line above the reply. A routine with nothing to say sends nothing and doesn't notify you.

[Full release notes](docs/releases/1.0.14.md)

### 1.0.13: Its home page

Tap its face or name at the top of a chat to open its home: models, the three permissions that matter most, the apps it made, routines, memory, skills and the virtual machine, all on one page, with **Turn on** right next to anything that's off. Memory shows as the files it wrote. A version is saved after each chat, labelled with the words you said; open one to see which lines changed, and undo it if it's wrong. Settings now holds only app things: appearance, backup, logs.

[Full release notes](docs/releases/1.0.13.md)

### 1.0.12: The whole phone

- **Scripts against Android's API, written on the spot.** Momoding embeds Rhino. When there's no ready-made command, it writes a few lines of JavaScript and runs them inside Momoding, calling Android's API directly: the torch, volume, media, Bluetooth, sensors, notifications, links into other apps. Scripts that worked are kept and reused. A script that would send a text, place a call or delete or change your data stops and asks first.
- **System access without Shizuku or a computer.** The phone pairs with itself over wireless debugging and Momoding gets the same shell rights as adb: change settings, manage apps, grant permissions. It then stays running even with wireless debugging off, and on most phones comes back by itself after a restart. Android 11 or later.
- **A hidden screen.** Apps it works on open on an invisible virtual display, so your own screen stays yours. Watch it live, tap **Take over** to do a step yourself, then **Hand back**.
- **Permissions when needed.** When a job needs the calendar, location and so on, a card appears in the chat. It switches the permission on in place where it can, otherwise opens the right system page, then carries on when you're back.
- **Another route when blocked.** If Android or the phone maker refuses one way, it tries a script, a command or the screen before asking you.

**Turning on advanced access:** tap its face to open its home → Permissions → Advanced access, then in Developer options turn on **Wireless debugging**, tap **Pair device with pairing code** and type the 6-digit code into Momoding's notification. If you used Shizuku before, pair once here. On Xiaomi / Redmi, also turn on "USB debugging (Security settings)" to let it grant permissions to apps; the hidden screen and everything else work without it.

[Full release notes](docs/releases/1.0.12.md)

### 1.0.11: Memory system

- Memory is a git repository on the phone: `MEMORY.md` plus topic files, one dated fact per line, a commit for every change naming the chat and the words behind it.
- Long chats work within 200K tokens, with summaries written ahead in the background and the full history kept word for word.

[Full release notes](docs/releases/1.0.11.md)

### 1.0.10: Every job you hand off is a task

- Ask for several things at once and each gets its own line, showing in progress, done or stopped. Keep chatting while it works, add to a job or stop it, or say "don't send yet, wait for me".
- If the app is closed mid-job, the work picks up when you return. If it can't tell whether a text already went out, it asks instead of sending it twice.

[Full release notes](docs/releases/1.0.10.md)

### 1.0.8: Small apps and multiple Bots

- **Create a small app in a chat.** Each app has its own Bot, which brings back a card to open it. Ask for changes in the main chat or tap the pencil inside the app.
- **Hand off several jobs.** Bots work and report back separately. Tap the name at the top to switch between or manage Bots; each Bot can also have its own app.
- **Open from your home screen.** Add a shortcut with your confirmation. Widgets depend on the phone and launcher.
- **Use phone capabilities.** Apps can pick photos, use the camera or location, and read texts or notifications with permission. Access can be revoked in Settings.
- **Check apps without taking over your screen.** Bots open and check their apps on a background stage. File choices and permission requests wait for you to take over.
- **Fixes and compatibility.** Fixed some missing completion reports; approval notifications follow the app language. ColorOS widgets are unsupported. Some phones pause background work, which resumes when you return.

[Full release notes](docs/releases/1.0.8.md) · [Download 1.0.8](https://github.com/1zhangyy1/momoding/releases/tag/v1.0.8)

## Build from source

Momoding includes an on-device Linux sandbox. Its native dependencies (PRoot, FFmpeg, LAME, rclone) and the Alpine rootfs are built from source:

```sh
git clone --recurse-submodules https://github.com/1zhangyy1/momoding.git
cd momoding

# Needs Android NDK r28+, Go 1.25+ and gomobile
./deps/build_proot.sh && ./scripts/prepare_android_sandbox.sh
./deps/build_rclone_android.sh
mkdir -p src/android/app/libs && cp deps/build/rclone/rclone.aar src/android/app/libs/
cd src/android && ./gradlew :app:assembleDebug
```

[BUILDING.md](BUILDING.md) lists the toolchain requirements and the build failures you're most likely to hit.

**Where the code is:** Momoding's own interface and logic live in `src/android/app/src/main/java/app/momoding/`: the chat cards, first run, permissions, routines, prompts and so on. Everything else stays close to upstream so that OpenMinis updates keep merging cleanly.

## Get involved

- **Bugs and ideas:** [GitHub Issues](https://github.com/1zhangyy1/momoding/issues/new/choose). The most useful report says what you asked it to do and what it actually did.
- **Questions and use cases:** [Discussions](https://github.com/1zhangyy1/momoding/discussions)
- **Code:** pull requests are welcome. Please read [CONTRIBUTING.md](CONTRIBUTING.md) first.

If Momoding saves you some re-typing, remembering or checking, a ⭐ helps a lot.

## License

[GNU General Public License v3.0](LICENSE). Momoding is based on OpenMinis, which is licensed under GPLv3, and it links GPL components (PRoot is GPLv2), so the combined work is released under GPLv3.

## Thanks

Momoding is a fork of [OpenMinis](https://github.com/OpenMinis/OpenMinis), and it exists because of the OpenMinis team. They open-sourced a carefully built on-device agent in full: the agent loop, a Linux sandbox that runs on the phone, device integrations, browser automation, skills, memory and support for many model providers. That is the foundation Momoding stands on. What we add is the product on top: a single assistant conversation, a Chinese-first voice, cards inside the chat, routines and a full visual design. If you like Momoding, please give OpenMinis a ⭐ too, and on iPhone use [Minis](https://apps.apple.com/app/id6759188481). Thanks also to [nanoMuse](https://github.com/nano-muse/nanoMuse) (several modules are ported from it), [Mobilerun (droidrun)](https://github.com/droidrun/droidrun) and [RikkaHub](https://github.com/rikkahub/rikkahub) (ideas behind screen operation), Instinct and Grok Bot (product design references), and iSH, PRoot, Alpine Linux, FFmpeg and the other projects listed in [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md). Momoding is not affiliated with any of these projects.
