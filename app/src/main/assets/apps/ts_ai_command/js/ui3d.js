/* 3D interaction for UI elements: pointer tilt in 3D, shared by all AI Agent apps. */
(function () {
  const SEL = ".card,.row,.agent-card,.float,.panel,.msg,.bubble,.crow,.dock-btn,.round,.icon-btn,.btn,.ctrl," +
    ".llm,.tl,.qc-btn,.ov-row,.sheet-row,.sres,.fab,.send-round,.send,.chip-btn,.avatar,.ibtn,.switch,.chk,.acts button,.menu button";
  let queued = false;
  function apply() {
    queued = false;
    document.querySelectorAll(SEL).forEach((el) => { if (!el.classList.contains("u3d")) el.classList.add("u3d"); });
  }
  function schedule() {
    if (!queued) { queued = true; requestAnimationFrame(apply); }
  }
  new MutationObserver(schedule).observe(document.body, { childList: true, subtree: true });
  apply();

  function setTilt(el, rx, ry, tz) {
    el.style.setProperty("--rx", rx.toFixed(2) + "deg");
    el.style.setProperty("--ry", ry.toFixed(2) + "deg");
    el.style.setProperty("--tz", tz + "px");
  }
  document.addEventListener("pointermove", (e) => {
    const el = e.target.closest && e.target.closest(".u3d");
    if (!el) return;
    const r = el.getBoundingClientRect();
    if (!r.width || !r.height) return;
    const px = (e.clientX - r.left) / r.width - 0.5;
    const py = (e.clientY - r.top) / r.height - 0.5;
    setTilt(el, -py * 12, px * 14, 8);
  }, { passive: true });
  document.addEventListener("pointerout", (e) => {
    const el = e.target.closest && e.target.closest(".u3d");
    if (!el) return;
    if (e.relatedTarget && el.contains(e.relatedTarget)) return;
    setTilt(el, 0, 0, 0);
  }, { passive: true });
})();
