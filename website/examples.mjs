// All playground state is local to the current document. These examples do not call a model.
const symbols = {
  box: '<rect x="4" y="7" width="16" height="14" rx="3"/><path d="M9 7V5q0-2 2-2h2q2 0 2 2v2M9 11v6m6-6v6"/>',
  water:
    '<path d="M12 2C10 6 5 11 5 15a7 7 0 0014 0C19 11 14 6 12 2Z"/><path d="M8.5 15q0 3 3 3"/>',
  screen:
    '<rect x="5" y="2" width="14" height="20" rx="3"/><path d="M10 18h4m-5-7 2 2 4-5"/>',
  check: '<path d="m5 12 5 5L20 7"/>',
  world:
    '<circle cx="12" cy="12" r="9"/><ellipse cx="12" cy="12" rx="4" ry="9"/><path d="M3 12h18"/>',
  next: '<path d="M4 12h16m-7-7 7 7-7 7"/>',
  android:
    '<path d="m4 4 3 5m13-5-3 5"/><path stroke="none" fill="currentColor" fill-rule="evenodd" d="M1 18a11 11 0 0 1 22 0Zm6-5a1.2 1.2 0 1 0 2.4 0A1.2 1.2 0 1 0 7 13m8 0a1.2 1.2 0 1 0 2.4 0A1.2 1.2 0 1 0 15 13"/>',
  link: '<path d="m9 15 6-6M10 6l2-2a5.66 5.66 0 0 1 8 8l-2 2m-4 4-2 2a5.66 5.66 0 0 1-8-8l2-2"/>',
};
export const icon = (id) =>
  `<svg class="icon" width="20" height="20" aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">${symbols[id]}</svg>`;
export function packing(t) {
  const items = [
    t("护照", "Passport"),
    t("交通卡", "Transit card"),
    t("相机", "Camera"),
  ];
  const list = (
    widget,
  ) => `<div class="${widget ? "desk" : "screen-list"}" role="group" aria-label="${widget ? t("桌面小组件", "Home screen widget") : t("小 App", "Mini app")}">
<div class="trip-title">${widget ? icon("box") : ""}<b>${widget ? t("打包清单", "Packing list") : t("京都旅行", "Kyoto trip")}</b><span data-count>1 / 3</span></div>
<progress max="3" value="1" aria-label="${t("已装好", "Packed")}"></progress>
${items.map((label, i) => `<button class="task" type="button" data-item="${i}" aria-pressed="${i === 0}" disabled><span>${icon("check")}</span>${label}</button>`).join("")}</div>`;
  return `<div class="preview" id="demo">
<div class="device"><div class="glass"><div class="status" aria-hidden="true">9:41<span></span><svg width="44" height="12" viewBox="0 0 44 12" fill="currentColor"><path d="M0 10 10 1v9ZM14 4q7-6 14 0l-7 7Z"/><rect x="32" y="2" width="11" height="8" rx="2"/></svg></div>
<div class="trip"><span>KYOTO</span><small>${t("四日游", "4 DAYS")}</small></div>
${list(false)}
<div class="phone-art"><svg viewBox="0 0 144 156" aria-hidden="true" fill="none" stroke="#729966" stroke-width="2.8"><circle cx="76" cy="75" r="60" stroke-dasharray="3 2"/><circle cx="76" cy="75" r="52"/><path d="M25 76h102m-98 12h94M34 99h84"/><path fill="#edf3dc" d="m30 81 44-46 45 46Zm11 0 16-17 20 17Zm41 0 18-19 19 19Z"/><path fill="#fffef1" d="m57 53 17-18 16 17-11-2-4 6-7-6Z"/><circle cx="102" cy="45" r="8" fill="#e78d4c" stroke="none"/><text x="76" y="116" text-anchor="middle" font-family="sans-serif" font-size="12" font-weight="700" fill="#557d52" stroke="none" letter-spacing="2">KYOTO</text></svg></div></div></div>
${list(true)}
<div class="try" hidden>${t("勾一项，试试同步", "Tap to sync")}<svg viewBox="0 0 50 34" width="43" height="30" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" aria-hidden="true"><path d="M2 4q10 25 42 18m-6-9 7 9-8 9"/></svg></div>
<span class="sr" data-status role="status"></span>
</div>`;
}
export function water(t) {
  const sizes = [250, 350, 500].map(ml => `<label>
<input type="radio" autocomplete="off" name="volume" value="${ml}" ${ml === 350 ? "checked" : ""}>
<span>${ml} ml</span></label>`).join("");
  return `<div id="demo" class="water">
<div hidden>
<strong>${t("今天喝了几杯？", "Glasses today")}</strong>
<output aria-live="polite" aria-atomic="true">0 / 8 · 0 ml</output>
<div class="drops" aria-hidden="true">${icon("water").repeat(8)}</div>
<fieldset><legend>${t("下一杯的容量", "Next glass")}</legend>
<div class="sizes">${sizes}</div></fieldset>
<button type="button" class="button" data-add>＋ ${t("喝了一杯", "Add a glass")}</button><button type="button" data-undo disabled>↶ ${t("撤销", "Undo")}</button>
</div>
<div class="experiment">
<strong>${t("换杯子，旧记录会变吗？", "What if you switch glasses?")}</strong>
<p>${t("先记一杯 350 ml，再选 250 ml 记一杯。合计应为 600 ml。撤销一次，应回到 350 ml。", "Add 350 ml, then 250 ml. The total should be 600 ml. Undo the last glass to get back to 350 ml.")}</p>
<a href="#edit-prompt">${t("查看修改提示词", "See the follow-up prompt")} ↓</a>
<small>${t("网页示例 · 刷新后清零，实际生成结果可能不同。", "Web example · Reload to reset. Generated apps vary.")}</small>
<noscript>${t("开启 JavaScript 可操作计数器。", "Enable JavaScript to try the counter.")}</noscript>
</div></div>`;
}
export function examples(t, home, skip) {
  const titles = [
    t("做个喝水计数器", "Build a water tracker"),
    t("在桌面勾掉一件行李", "Pack from your home screen"),
    t("试用 ChatGPT Skydive", "Try ChatGPT Skydive"),
  ];
  const descriptions = [
    t(
      "点一下记一杯，再让 Bot 加上毫升数，保留之前的记录。",
      "Count glasses with one tap. Ask your Bot to add milliliters and keep your entries.",
    ),
    t(
      "用一句话做一份打包清单，把小组件放上桌面，两边都能改。",
      "Build a checklist in chat. Tick a box on the widget and see it change in the app.",
    ),
    t(
      "非官方实验功能。先检查账号权限、设备条件和屏幕共享范围。",
      "Unofficial experiment. Check your account, device and screen sharing settings first.",
    ),
  ];
  return `<div class="examples">${["android-mini-app", "android-ai-widget", "skydive-android"].map((page, i) => (skip === page ? "" : `<a class="example case-${i}" href="${home}${page}/"><span class="badge">${icon(["water", "box", "screen"][i])}</span><small>${["Android 8+", "Android 12+", "Android 14+"][i]}</small><h3>${titles[i]}</h3><p>${descriptions[i]}</p><strong>${[t("试一试计数器", "Try the counter"), t("看清单实录", "See the demo"), t("检查使用条件", "Check requirements")][i]} ${icon("next")}</strong></a>`)).join("")}</div>`;
}
