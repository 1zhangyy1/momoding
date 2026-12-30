// Original publication of the silent emulator recording, not the watch page.
const published = "2026-12-23";
export const recordingPath = "android-widget-demo";

export function recording(t, home, base, share) {
  const name = t("安卓桌面清单，打勾后两边同步", "Check off items on your Android widget");
  const description = t(
    "12 秒无声实录。先在 Momoding 小 App 里勾选交通卡，再从安卓桌面小组件勾选现金，回到清单核对 6/34。",
    "Watch a 12-second silent Android demo. Check off a transit card in the Momoding mini app, tick cash on the home screen widget, then verify 6/34 in the app.",
  );
  const steps = [
    [0, "start", t("还差 30 件。点开京都清单。", "Open the Kyoto list from the widget. 30 items left."), 4],
    [3, "app", t("在小 App 里勾选交通卡，回到桌面。", "Tick the transit card in the app. Return home."), 5],
    [8, "widget", t("等桌面刷新，再勾选现金。", "After the widget updates, tick cash right on it."), 6],
    [11, "result", t("再打开清单，交通卡和现金都已勾选。", "Reopen the list. Both items are checked."), 6],
  ];
  const src = "/kyoto.mp4";
  const poster = "/kyoto-widget.webp";
  const transcript = steps.map(([, , label]) => label).join(" ");
  const schema = {
    "@type": "VideoObject",
    name, description, uploadDate: published,
    thumbnailUrl: base + poster,
    contentUrl: base + src,
    duration: "PT12S",
    transcript,
    isAccessibleForFree: true,
  };
  const html = `<div class="wrap screening">
    <div class="film-title">
      <div class="film-info">${t("安卓实录 · 12 秒 · 无声", "Android recording · 12s · Silent")}</div>
      <h1>${name}</h1>
    </div>
    <div class="player">
      ${steps.map(([, id]) => `<span id="${id}" aria-hidden="true"></span>`).join("")}
      <video width="1080" height="2400" controls playsinline preload="none" src="${src}" poster="${poster}" aria-label="${name}" aria-describedby="timeline"></video>
    </div>
    <div class="film-notes">
      <ol id="timeline">${steps.map(([sec, id, label, count]) =>
        `<li data-step="${id}"><a href="${src}#t=${sec}" data-second="${sec}"><span>0:${String(sec).padStart(2, "0")}</span>${label}<b>${count}/34</b></a></li>`).join("")}</ol>
      <p>${t("Android 15 模拟器，Momoding 1.0.15 开发版。录屏展示清单生成后的操作。在桌面勾选需要 Android 12 及以上和兼容的桌面。", "Recorded after generation on an Android 15 emulator with a 1.0.15 development build. Interactive widgets require Android 12+ and a compatible launcher.")}</p>
      <div class="film-actions"><a class="button" href="${home}#demo">${t("试试打包清单", "Try the 3-item demo")} →</a>${share}</div>
      <a class="film-guide" href="${home}android-ai-widget/">${t("复制提示词，在安卓手机上做这份清单", "Get the widget prompt and setup steps")} →</a>
    </div>
  </div>`;
  return { name, description, html, schema };
}

export function videoEntry(video) {
  if (!video) return "";
  const escape = (s) => s.replaceAll("&", "&amp;").replaceAll("<", "&lt;").replaceAll(">", "&gt;");
  return Object.entries({
    thumbnail_loc: video.thumbnailUrl,
    title: video.name,
    description: video.description,
    content_loc: video.contentUrl,
    duration: "12",
    publication_date: video.uploadDate,
  }).reduce((xml, [key, value]) => xml + `<video:${key}>${escape(value)}</video:${key}>`, "<video:video>") + "</video:video>";
}
