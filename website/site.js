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
