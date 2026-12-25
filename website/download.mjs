// Keep the installer, checksum and mirror on the same verified release.
export const version = "1.0.17";
export const bytes = 48135468;
export const sha256 =
  "521de351e98f7ea5fbe3678a139cc3cb449ef7523ffb4fd71c7eb68a6a692406";
export const released = "2026-12-17";
const suffix = `/releases/download/v${version}/Momoding-${version}.apk`;
export const apk = "https://github.com/1zhangyy1/momoding" + suffix;
export const mirror = "https://gitee.com/nuomijizhangyy/momoding" + suffix;
export const size = (bytes / 1e6).toFixed(1) + " MB";

export function installPage({ t, home, repo, button, cards, scan }) {
  const notes = repo + "/releases/tag/v" + version;
  const history = repo + "/blob/main/CHANGELOG.md";
  return `<article class="install">
    <div class="kicker"><a href="${home}">Momoding</a>　/　${t("下载与安装", "Download and setup")}</div>
    <h1>${t("下载 Momoding 安卓版", "Download Momoding for Android")}</h1>
    <p>${t("支持 Android 8.0 及以上的 64 位 ARM 手机。安装后，选一家模型服务就能开始做小 App。", "For Android 8.0 or later on 64-bit ARM phones. Install Momoding and choose a model provider to start building mini apps.")}</p>
    <aside class="release"><div>
      <strong>Momoding ${version} · ${size}</strong>
      <div class="note">${released} · arm64-v8a · app.momoding</div>
      <div class="actions">${button}<a href="${mirror}">${t("国内下载（Gitee）", "Gitee mirror")} ↗</a></div>
      <p>${t("两个入口提供相同的安装包。", "Both links serve the same APK.")} <a href="${notes}">${t("版本说明", "Release notes")}</a> · <a href="${repo}/releases/latest">${t("检查是否有新版", "Check for updates")}</a></p>
    </div>${scan}</aside>
    <details><summary>${t("如何核对下载文件？", "How do I verify the file?")}</summary>
    <p>${t("计算下载文件的 SHA-256，与下方数值或", "Compare the SHA-256 hash of the APK with the value below or the ")}<a href="${apk}.sha256">${t("官方校验文件", "official checksum")}</a>${t("对照。不同版本的文件校验值不同。", " for this exact version.")}</p>
    <code class="digest">${sha256}</code>
    <p>${t("例如，在 macOS 的下载目录中运行", "For example, in your download directory on macOS, run")}</p>
    <code class="digest">shasum -a 256 Momoding-${version}.apk</code></details>
    <h2>${t("第一次打开，怎么开始？", "How do I get started?")}</h2>
    <ol><li>${t("在手机上打开下载的 .apk 文件，确认文件来自本页列出的项目，再按安卓系统提示安装。", "Open the downloaded .apk on your phone. Check that the file came from the project linked above and follow the Android installation prompts.")}</li>
    <li>${t("打开 Momoding，选择 DeepSeek、Kimi 等模型服务，填入自己的 API Key。App 免费开源，模型服务商会收到你的请求和相关上下文，可能按用量收费。", "Open Momoding, pick a model provider such as DeepSeek or Kimi and enter your API key. The app is free and open source. Your provider receives prompts and relevant context and may charge for usage.")}</li>
    <li>${t("试试发一句「做个喝水记录，每喝一杯点一下，今天的目标是 8 杯。」等 App 卡片出现，点「打开」。", "Try “Make a water tracker. Let me tap once per glass and set today’s goal to eight.” Tap Open on the app card when it appears.")} <a href="${home}android-mini-app/">${t("查看完整步骤", "See the walkthrough")}</a></li></ol>
    <h2>${t("我的手机能用哪些功能？", "What can my phone run?")}</h2>
    <table><thead><tr><th>${t("功能", "Feature")}</th><th>${t("要求", "Requirements")}</th></tr></thead><tbody>
    <tr><td>${t("对话和小 App", "Chat and mini apps")}</td><td>${t("Android 8.0 及以上，系统支持 arm64-v8a。小 App 在 Momoding 内运行，无法单独安装。", "Android 8.0+ with arm64-v8a support. Mini apps run inside Momoding and cannot be installed separately.")}</td></tr>
    <tr><td><a href="${home}android-ai-widget/">${t("桌面小组件", "Widgets")}</a></td><td>${t("直接交互需要 Android 12 及以上和兼容桌面。OPPO 和一加的 ColorOS 目前不支持。", "Direct interaction requires Android 12+ and a compatible launcher. OPPO and OnePlus ColorOS are currently unsupported.")}</td></tr>
    <tr><td><a href="${home}skydive-android/">Skydive</a></td><td>${t("非官方实验功能。需要 Android 14 及以上、H.264 硬件编码和有 Skydive 权限的 ChatGPT 账号。共享时 OpenAI 会收到整屏画面和麦克风声音。", "Unofficial experiment. Requires Android 14+, hardware H.264 encoding and a ChatGPT account with Skydive access. Sharing sends the full screen and microphone audio to OpenAI.")}</td></tr>
    </tbody></table>
    <h2>${t("升级前要卸载吗？", "Should I uninstall before updating?")}</h2>
    <p>${t("从 1.0.1 至 1.0.16 正式版升级到 1.0.17 可直接覆盖安装，保留已有数据。早期 0.1.0-alpha 或使用其他签名的测试包无法直接覆盖。先备份重要数据，避免因卸载而丢失。", "Official builds 1.0.1 through 1.0.16 can update to 1.0.17 in place and keep their data. Early 0.1.0-alpha builds and test builds with a different signing key cannot. Back up important data before removing an incompatible build.")}</p>
    <a href="${history}">${t("按版本查看更新记录", "Browse the changelog")} ↗</a>
    </article><section id="guides" class="wrap guide-list"><h2>${t("接下来试试", "Try a project")}</h2>${cards()}</section>`;
}
