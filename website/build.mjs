import {
  readFileSync as read,
  writeFileSync as write,
  mkdirSync,
  copyFileSync,
  rmSync,
} from "node:fs";
import { marked } from "marked";
import { dirname, posix } from "node:path";

const base = "https://momoding.pages.dev";
const repo = "https://github.com/1zhangyy1/momoding";
const apk = repo + "/releases/latest";
const privacy = repo + "/blob/main/PRIVACY.md";
const key = "47f4b5f29ce8495f8e6ef152b334417a"; // Public proof of host ownership for IndexNow.
const guides = ["android-mini-app", "android-ai-widget", "skydive-android"];
const pages = ["", ...guides];
const url = (en, page = "") => (en ? "/en/" : "/") + (page ? page + "/" : "");
const urls = [];
const output = (path, text) => {
  mkdirSync(dirname("dist/" + path), { recursive: true });
  write("dist/" + path, text);
};
rmSync("dist", { force: true, recursive: true });
mkdirSync("dist");
for (const file of [
  "logo.png",
  "kyoto-app.png",
  "kyoto-widget.png",
  "social-preview.jpg",
])
  copyFileSync("../docs/assets/" + file, "dist/" + file);
for (const file of ["site.css", "site.js", "kyoto.mp4", "_headers"])
  copyFileSync(file, "dist/" + file);

const arrow = '<span aria-hidden="true">↗</span>';
const down =
  '<svg width="20" height="20" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" viewBox="0 0 24 24" aria-hidden="true"><path d="M12 3v12m-5-5 5 5 5-5M4 15v5h16v-5"/></svg>';
const landscape = `<svg class="land" aria-hidden="true" viewBox="0 0 540 510" preserveAspectRatio="xMidYMax slice">
<circle cx="112" cy="151" r="54" fill="#faba76"/>
<path fill="#f7f9df" d="M-25 151h70q8-18 28-8 22-33 50 3l33 6H-25M400 180h50q16-21 37-7 15-33 42-4l43 12Z"/>
<path fill="#badaae" d="M-5 294L83 218l30 11 105-92 76 80 48-31 90 82 72-74 49 41v280H-5Z"/>
<path fill="#82b993" d="M-5 237Q75 257 138 306T280 337Q360 340 460 246L550 208V520H-5Z"/>
<path fill="#4e937a" d="M-5 336Q109 278 219 370T440 340Q540 267 560 300V520H-5Z"/>
<path fill="#265e50" d="M-5 380Q125 329 256 415T560 369V520H-5Z"/>
<g stroke="#386c58" stroke-width="3" stroke-linecap="round" fill="none"><path d="M202 75q8 0 13 8 2-9 14-12M175 97q6 0 10 6 4-7 11-8M64 75q6 0 9 5 3-7 10-8"/></g></svg>`;

for (const en of [false, true]) {
  const t = (cn, eng) => (en ? eng : cn);
  const lang = t("zh-Hans", "en"),
    home = url(en);
  const names = [
    t(
      "Momoding · 开源安卓 AI 助手，用一句话做小 App 和桌面小组件",
      "Momoding · Build mini apps and widgets with AI on Android",
    ),
    t(
      "怎么在安卓手机上用 AI 做自己的小 App？",
      "How to build a mini app with AI on your Android phone",
    ),
    t(
      "用 AI 做一个能直接打勾的安卓桌面小组件",
      "Build an interactive Android checklist widget with AI",
    ),
    t(
      "安卓上使用 ChatGPT Skydive，登录后连不上怎么办？",
      "Troubleshoot ChatGPT Skydive on Android with Momoding",
    ),
  ];
  const desc = [
    t(
      "Momoding 是开源的安卓个人 AI 助手。用日常语言做一个小 App，放到手机桌面，再和负责它的 Bot 一起改。看京都打包清单的操作实录，下载 Android APK。",
      "Momoding is an open-source Android AI assistant. Build a mini app in chat, put it on your home screen and ask its Bot for changes. See the packing list demo and download the APK.",
    ),
    t(
      "从一个喝水计数器开始，学会用自然语言生成小 App、测试数据保存、修改计量单位，并把它放到安卓桌面。",
      "Make a water tracker using a prompt, check that it saves your data and ask its Bot to add milliliters. Learn where the app runs and how to pin it.",
    ),
    t(
      "在安卓桌面勾掉一件行李，打开清单也能看到。附生成提示词、12 秒模拟器录屏、系统桌面添加步骤和兼容性说明。",
      "Check off items on your Android home screen and see the changes in the app. Includes the prompt, a 12-second recording, setup and launcher compatibility.",
    ),
    t(
      "Momoding 的非官方实验接入需要哪些账号和设备条件？先测试连接，了解屏幕和麦克风共享范围，再决定是否开启。",
      "Check account access, Android version and hardware encoding for the unofficial integration. Test the connection before sharing your screen and microphone.",
    ),
  ];
  const short = [
    t("首页", "Home"),
    t("用一句话做小 App", "Build a mini app"),
    t("让桌面清单可以打勾", "Make a checklist widget"),
    t("在安卓上试用 Skydive", "Try Skydive on Android"),
  ];
  const logo = `<a class="brand" href="${home}"><img src="/logo.png" width="30" height="39" alt="">Momoding</a>`;
  const download = `<a class="button" href="${apk}">${down}${t("下载 Android APK", "Download APK")}</a>`;
  const play = `<button class="watch" type="button"><svg width="21" height="21" viewBox="0 0 24 24" aria-hidden="true"><circle cx="12" cy="12" r="10" stroke="currentColor" fill="none" stroke-width="1.6"/><path fill="currentColor" d="m10 7 7 5-7 5Z"/></svg>${t("看 12 秒实录", "Watch 12s demo")}</button>`;
  const demo = `<dialog aria-label="${t("京都清单实录", "Kyoto recording")}"><form method="dialog"><button aria-label="${t("关闭", "Close")}">×</button></form><video src="/kyoto.mp4" poster="/kyoto-widget.png" controls playsinline preload="none"></video><p>${t("京都打包清单 · Android 15 模拟器", "Kyoto packing list · Android 15 emulator")}<br>${t("开发版 1.0.15 · 无声录屏", "1.0.15 development build · Silent recording")}</p></dialog>`;
  const cards = (skip) =>
    guides
      .map((page, j) =>
        page === skip
          ? ""
          : `<a class="row" href="${url(en, page)}"><span>0${j + 1}</span><strong>${short[j + 1]}</strong><span>${[t("以喝水记录为例，做好还能接着改。", "Start with a water tracker you can edit later."), t("在桌面和小 App 里共用一份打包清单。", "Keep your widget and packing list in sync."), t("非官方实验功能，先检查账号和设备。", "An unofficial experiment. Check access first.")][j]}</span><b aria-hidden="true">→</b></a>`,
      )
      .join("");
  function landing() {
    return `<section class="hero"><div class="intro"><div class="kicker"><i></i>${t("开源 · 安卓个人 AI 助手", "Open-source AI assistant for Android")}</div>
  <h1>${t('说一句，<br>做个自己的<br class="mini"> <em>小 App</em>。', "Your own app,<br><em>in your words.</em>")}</h1>
  <p>${t("告诉 Momoding 你想做什么。把做好的小 App 放到安卓桌面，用着想改，直接跟它的 Bot 说。", "Tell Momoding what you need. Put the mini app on your Android home screen. Each app has its own Bot, ready to make changes as you go.")}</p>
  <div class="actions">${download}${play}</div>
  <div class="note">${t("Android 8.0 及以上 · 自选模型服务，调用可能收费", "Android 8.0+ · Choose your AI provider. Usage fees may apply.")}</div></div>
  <figure><div class="scene">${landscape}<img class="phone" width="1080" height="2400" fetchpriority="high" alt="${t("京都打包清单小 App，已装 4 件，共 34 件", "Kyoto packing mini app with 4 of 34 items packed")}" src="/kyoto-app.png"><div class="widget"><img src="/kyoto-widget.png" width="1080" height="2400" alt="${t("安卓桌面小组件显示同样的 4/34 进度", "Home screen widget showing the same 4/34 count")}"></div></div>
  <figcaption>${t("京都打包清单 · Android 15 模拟器实测", "Kyoto packing list · Android 15 emulator")}</figcaption></figure></section>
  <section id="guides"><h2>${t("从一件小事开始", "Start with something small")}</h2>${cards()}</section>
  <section class="qa" id="faq"><h2>${t("安装前，先看看", "Before you install")}</h2>
  ${[
    [
      t("需要写代码或连接电脑吗？", "Do I need to code or connect a computer?"),
      t(
        "做小 App 时，在安卓手机上选好模型服务、填入 API Key，用日常语言描述需求就可以。Momoding 免费开源，模型服务商可能按用量收费。",
        "Choose a model provider, enter your API key and describe your mini app in chat on your phone. You can do this without code or a computer. Momoding is free. Providers may bill for usage.",
      ),
    ],
    [
      t(
        "做出来的小 App 可以独立安装吗？",
        "Does each mini app have its own APK?",
      ),
      t(
        "小 App 在 Momoding 里运行。加到桌面后，点图标就能打开，仍然需要手机上装有 Momoding。",
        "Mini apps run inside Momoding. Even when you open one from a home screen shortcut, you still need Momoding installed.",
      ),
    ],
    [
      t("哪些手机能在桌面直接打勾？", "Can I tap items on the home screen?"),
      t(
        "需要 Android 12 及以上和支持第三方小组件的桌面。旧版安卓点击会打开小 App。OPPO 和一加的 ColorOS 目前不支持 Momoding 小组件。",
        "Direct interaction requires Android 12 or later and a compatible launcher. Older versions open the mini app. OPPO and OnePlus ColorOS currently do not support Momoding widgets.",
      ),
    ],
    [
      t("数据会发给谁？", "What leaves my phone?"),
      t(
        "模型服务会收到请求和相关上下文。内置搜索把搜索词发给 Exa。社区技能自动分享默认开启，可在对话顶部点头像 → 技能 → 关闭「分享经验给社区」。使用 Skydive 共享时，OpenAI 会收到整屏画面和麦克风声音。",
        "Your model provider receives prompts and relevant context. Built-in search sends queries to Exa. Automatic community skill sharing is on by default. Tap the assistant’s avatar → Skills → disable Share what works to opt out. During Skydive sharing, OpenAI receives your full screen and microphone audio.",
      ),
    ],
  ]
    .map(([q, a]) => `<details><summary>${q}</summary><p>${a}</p></details>`)
    .join("")}</section>`;
  }
  function guide(page, i) {
    const filename = page + (en ? ".en" : "") + ".md";
    const source = read("../docs/guides/" + filename, "utf8")
      .split("\n")
      .slice(4)
      .join("\n");
    const content = marked
      .parse(source)
      .replace(/src="\.\.\/assets\//g, 'src="/')
      .replace(/href="([^"]+)"/g, (match, link) => {
        if (link.startsWith("https://")) return match;
        const file = posix.normalize(posix.join("docs/guides", link));
        if (file.startsWith("docs/guides/"))
          return 'href="' + url(en, posix.basename(file).split(".")[0]) + '"';
        return 'href="' + repo + "/blob/main/" + file + '"';
      });
    return `<article><div class="kicker"><a href="${home}#guides">${t("使用指南", "Guides")}</a>　/　0${i}</div><h1>${names[i]}</h1>
   ${i === 2 ? `<aside>${play}<p>${t("在 Android 15 模拟器里，先从小 App 勾一项，再从桌面勾一项。进度从 4/34 变成 6/34。录制使用 1.0.15 开发版。", "Watch the count go from 4/34 to 6/34 with one tap in the app and another on the widget. Recorded on an Android 15 emulator with a 1.0.15 development build.")}</p></aside>` : ""}
   ${content}<div class="actions">${download}<a href="${repo}/blob/main/docs/guides/${filename}">${t("查看原文", "View source")} ${arrow}</a></div></article>
   <section id="guides"><h2>${t("其他指南", "More guides")}</h2>${cards(page)}</section>`;
  }
  for (const [i, page] of pages.entries()) {
    const path = url(en, page),
      canonical = base + path;
    urls.push(canonical);
    const title = names[i] + (i ? " · Momoding" : "");
    const schema = {
      "@context": "https://schema.org",
      "@type": i ? "TechArticle" : "SoftwareApplication",
      name: i ? names[i] : "Momoding",
      url: canonical,
      inLanguage: lang,
      description: desc[i],
      image: base + "/social-preview.jpg",
      ...(i
        ? {
            headline: names[i],
            about: {
              "@type": "SoftwareApplication",
              name: "Momoding",
              operatingSystem: "Android",
            },
            author: { "@type": "Organization", name: "Momoding", url: repo },
          }
        : {
            operatingSystem: "Android 8.0+",
            applicationCategory: "UtilitiesApplication",
            downloadUrl: apk,
            sameAs: [repo],
            license: repo + "/blob/main/LICENSE",
            offers: { "@type": "Offer", price: "0", priceCurrency: "USD" },
          }),
    };
    output(
      path.slice(1) + "index.html",
      `<!doctype html><html lang="${lang}"><head>
<meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>${title}</title><meta name="description" content="${desc[i]}">
<link rel="canonical" href="${canonical}">${[
        ["zh-Hans", false],
        ["en", true],
        ["x-default", false],
      ]
        .map(
          ([lang, isEN]) =>
            `<link rel="alternate" hreflang="${lang}" href="${base + url(isEN, page)}">`,
        )
        .join("")}
<meta property="og:title" content="${title}"><meta property="og:description" content="${desc[i]}"><meta property="og:site_name" content="Momoding"><meta property="og:type" content="${i ? "article" : "website"}"><meta property="og:url" content="${canonical}"><meta property="og:image" content="${base}/social-preview.jpg"><meta property="og:image:width" content="1280"><meta property="og:image:height" content="640"><meta name="twitter:card" content="summary_large_image">
<link rel="icon" href="/logo.png"><link rel="stylesheet" href="/site.css"><script type="application/ld+json">${JSON.stringify(schema)}</script><script src="/site.js" defer></script></head>
<body><header>${logo}<nav><a href="${home}#guides">${t("使用指南", "Guides")}</a><a href="${repo}">GitHub ${arrow}</a><a class="lang" href="${url(!en, page)}" lang="${en ? "zh-Hans" : "en"}">${t("English", "中文")}</a></nav></header>
<main>${i ? guide(page, i) : landing()}</main>${!i || i === 2 ? demo : ""}
<footer>${logo}<nav><a href="${repo}">GitHub</a><a href="${privacy}">${t("隐私说明", "Privacy")}</a><a href="${repo}/issues">${t("反馈", "Issues")}</a><a href="${repo}/blob/main/LICENSE">GPLv3</a></nav></footer></body></html>`,
    );
  }
}
output(
  "sitemap.xml",
  '<?xml version="1.0" encoding="UTF-8"?>\n<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">\n' +
    urls.map((url) => "<url><loc>" + url + "</loc></url>").join("\n") +
    "\n</urlset>\n",
);
output(
  "robots.txt",
  "User-agent: *\nAllow: /\n\nSitemap: " + base + "/sitemap.xml\n",
);
output(key + ".txt", key);
output(
  "404.html",
  '<!doctype html><html lang="zh-Hans"><meta charset="utf-8"><title>404 · Momoding</title><meta name="viewport" content="width=device-width, initial-scale=1"><link rel="stylesheet" href="/site.css"><main><h1>404</h1><a href="/">返回 Momoding</a> · <a href="/en/">Home</a></main></html>',
);
