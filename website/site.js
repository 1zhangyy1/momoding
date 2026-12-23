const dialog = document.querySelector("dialog");
if (dialog) {
  const video = dialog.querySelector("video");
  document.querySelector(".watch").addEventListener("click", () => {
    dialog.showModal();
    video.play().catch(() => {});
  });
  dialog.addEventListener("click", (event) => {
    if (event.target === dialog) dialog.close();
  });
  dialog.addEventListener("close", () => {
    video.pause();
    video.currentTime = 0;
  });
}

// A prompt stays selectable even when the browser blocks clipboard access.
for (const block of document.querySelectorAll("article blockquote")) {
  const prompt = block.textContent.trim();
  const en = document.documentElement.lang === "en";
  const button = document.createElement("button");
  button.className = "copy";
  button.type = "button";
  button.setAttribute("aria-live", "polite");
  const label = en ? "Copy prompt" : "复制提示词";
  button.textContent = label;
  block.append(button);
  button.addEventListener("click", async () => {
    try {
      await navigator.clipboard.writeText(prompt);
      button.textContent = en ? "Copied" : "已复制";
    } catch {
      const range = document.createRange();
      range.selectNodeContents(block.querySelector("p"));
      const selection = window.getSelection();
      selection.removeAllRanges();
      selection.addRange(range);
      button.textContent = en
        ? "Selected · copy manually"
        : "已选中，请手动复制";
    }
    window.setTimeout(() => {
      button.textContent = label;
    }, 2500);
  });
}
