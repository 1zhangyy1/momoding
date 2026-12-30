const en = document.documentElement.lang === "en";
const dialog = document.querySelector("dialog");
if (dialog) {
  const video = dialog.querySelector("video");
  document.querySelector(".watch").hidden = false;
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
const demo = document.querySelector(".preview");
if (demo) {
  const buttons = demo.querySelectorAll("[data-item]");
  const packed = new Set(["0"]);
  demo.querySelector(".try").hidden = false;
  for (const button of buttons) {
    button.disabled = false;
    button.addEventListener("click", () => {
      const id = button.dataset.item;
      if (packed.has(id)) packed.delete(id);
      else packed.add(id);
      for (const item of buttons)
        item.setAttribute("aria-pressed", packed.has(item.dataset.item));
      for (const counter of demo.querySelectorAll("[data-count]"))
        counter.textContent = packed.size + " / 3";
      for (const bar of demo.querySelectorAll("progress"))
        bar.value = packed.size;
      const status =
        packed.size === 3
          ? en
            ? "All packed!"
            : "全部装好了！"
          : en
            ? "Synced!"
            : "已同步！";
      demo.querySelector(".try").firstChild.textContent = status;
      demo.querySelector("[data-status]").textContent =
        status + " " + packed.size + " / 3";
    });
  }
}
const water = document.querySelector(".water");
if (water) {
  water.firstElementChild.hidden = false;
  const glasses = [];
  const undo = water.querySelector("[data-undo]");
  function render() {
    const total = glasses.reduce((sum, ml) => sum + ml, 0);
    undo.disabled = glasses.length === 0;
    water.querySelector("output").textContent = `${glasses.length} / 8 · ${total} ml`;
    water.querySelectorAll(".drops .icon").forEach((icon, i) => {
      icon.classList.toggle("full", i < glasses.length);
    });
  }
  water.querySelector("[data-add]").onclick = () => {
    glasses.push(Number(water.querySelector("input:checked").value));
    render();
  };
  undo.onclick = () => {
    glasses.pop();
    render();
  };
}
for (const button of document.querySelectorAll("[data-link]")) {
  button.hidden = false;
  const label = button.lastChild,
    original = label.textContent;
  button.addEventListener("click", async () => {
    const step = document.querySelector("#timeline [aria-current]");
    const fragment = step && step.dataset.second !== "0" ? "#" + step.parentElement.dataset.step : "";
    const link = document.querySelector("link[rel=canonical]").href + fragment;
    try {
      await navigator.clipboard.writeText(link);
      label.textContent = en ? "Copied!" : "已复制";
      setTimeout(() => (label.textContent = original), 2000);
    } catch {
      window.prompt(en ? "Copy this link" : "复制链接", link);
    }
  });
}
const toc = document.querySelector(".contents");
if (toc) {
  const headings = [...document.querySelectorAll("article h2[id]")];
  function current() {
    const chosen = headings
      .filter((h) => h.getBoundingClientRect().top <= 100)
      .pop();
    for (const link of toc.querySelectorAll("a")) {
      if (chosen && link.hash === "#" + chosen.id)
        link.setAttribute("aria-current", "location");
      else link.removeAttribute("aria-current");
    }
  }
  current();
  document.addEventListener("scroll", current, { passive: true });
}

// With scripts disabled the time links open the MP4 at the same offset.
const player = document.querySelector(".player video");
if (player) {
  const cues = [...document.querySelectorAll("#timeline a")];
  const current = () => [...cues].reverse().find(a => player.currentTime >= Number(a.dataset.second));
  function highlight() {
    const active = current();
    for (const a of cues) {
      if (a === active) a.setAttribute("aria-current", "step");
      else a.removeAttribute("aria-current");
    }
  }
  // Static hosts may send 200 for a Range request. For explicit time jumps,
  // make the small recording locally seekable even on those connections.
  let localClip;
  async function loadClip() {
    const response = await fetch(player.src);
    if (!response.ok) throw new Error("Recording unavailable");
    const url = URL.createObjectURL(await response.blob());
    player.src = url;
    player.preload = "auto";
    await new Promise((resolve, reject) => {
      player.addEventListener("loadedmetadata", resolve, { once: true });
      player.addEventListener("error", reject, { once: true });
    });
  }
  async function seek(a, play) {
    const offset = Number(a.dataset.second);
    const rect = player.getBoundingClientRect();
    if (rect.y < 0 || rect.bottom > innerHeight)
      player.scrollIntoView({ block: "center" });
    try {
      if (offset && (!player.seekable.length || player.seekable.end(0) < offset))
        localClip ??= loadClip();
      if (localClip) await localClip;
      player.currentTime = offset;
      if (play) await player.play();
    } catch {
      if (!localClip || !player.src.startsWith("blob:")) localClip = null;
      player.focus();
    }
  }
  for (const a of cues) {
    a.addEventListener("click", event => {
      if (event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
      event.preventDefault();
      seek(a, true);
    });
  }
  player.addEventListener("timeupdate", highlight);
  highlight();
  function restore() {
    const cue = cues.find(a => "#" + a.parentElement.dataset.step === location.hash);
    if (cue) seek(cue, false);
  }
  window.addEventListener("hashchange", restore);
  window.addEventListener("load", restore);
}
