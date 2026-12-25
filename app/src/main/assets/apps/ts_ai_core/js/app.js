(function () {
  const AG = window.AG;
  const $ = (id) => document.getElementById(id);
  const logEl = $("log"), chatEl = $("chat");
  const pctEl = $("pct"), arcEl = $("arc"), statusEl = $("status"), pulseEl = $("pulse");
  const qicon = $("qicon"), qhead = $("qhead"), qbar = $("qbar"), stepsEl = $("steps"), recentEl = $("recent");
  const screen = $("screen"), appname = $("appname"), rows = $("rows"), field = $("field"), badge = $("badge");
  const input = $("cmd"), sendBtn = $("send"), toggleBtn = $("toggle"), toastEl = $("toast");

  const STEP_ICON = { pending: "circle", running: "loader", done: "check", failed: "x" };
  const STATUS_TEXT = { queued: "অপেক্ষায়", running: "চলছে", done: "সম্পন্ন", failed: "ব্যর্থ" };
  const TYPE_ICON = { device: "layers", agent: "cpu", ai: "spark", note: "note", remind: "clock", csv: "table", wait: "clock" };

  function addBubble(text, kind) {
    const d = document.createElement("div");
    d.className = "bubble " + kind;
    d.textContent = text;
    chatEl.appendChild(d);
    while (chatEl.children.length > 4) chatEl.removeChild(chatEl.firstChild);
  }

  function addLog(msg, level) {
    const d = document.createElement("div");
    d.textContent = msg;
    if (level === "ok") d.style.color = "#3ff5e0";
    if (level === "err") d.style.color = "#ff7a9a";
    logEl.appendChild(d);
    while (logEl.children.length > 80) logEl.removeChild(logEl.firstChild);
    logEl.scrollTop = logEl.scrollHeight;
  }

  function renderTimeline(state) {
    const cur =
      state.queue.find((t) => t.status === "running") ||
      [...state.queue].reverse().find((t) => t.status !== "queued") || null;

    qicon.innerHTML = AG.icon(cur ? TYPE_ICON[cur.type] || "activity" : "eye", "qh-ico");
    qhead.textContent = cur ? cur.title : "কোনো কাজ নেই। নিচে কমান্ড লিখুন";
    stepsEl.textContent = "";

    if (cur && cur.steps && cur.steps.length) {
      const done = cur.steps.filter((s) => s.state === "done").length;
      qbar.style.width = (done / cur.steps.length) * 100 + "%";
      cur.steps.slice(-8).forEach((s) => {
        const row = document.createElement("div");
        row.className = s.state;
        row.innerHTML = "<i>" + AG.icon(STEP_ICON[s.state] || "circle") + "</i><span></span>";
        row.querySelector("span").textContent = s.label;
        stepsEl.appendChild(row);
      });
    } else if (cur) {
      qbar.style.width = cur.status === "done" ? "100%" : cur.status === "running" ? "50%" : "0%";
      const row = document.createElement("div");
      row.className = cur.status;
      row.innerHTML = "<i>" + AG.icon(cur.status === "done" ? "check" : cur.status === "failed" ? "x" : "loader") + "</i><span></span>";
      row.querySelector("span").textContent = STATUS_TEXT[cur.status];
      stepsEl.appendChild(row);
    } else {
      qbar.style.width = "0%";
    }

    recentEl.textContent = "";
    state.queue.filter((t) => t !== cur).slice(-3).forEach((t) => {
      const row = document.createElement("div");
      row.className = "tl-row " + t.status;
      const a = document.createElement("span");
      a.textContent = t.title;
      const b = document.createElement("span");
      b.innerHTML = AG.icon(STEP_ICON[t.status === "queued" ? "pending" : t.status] || "circle", "tl-ico");
      row.append(a, b);
      recentEl.appendChild(row);
    });
  }

  function renderStatus(state) {
    const total = state.done + state.failed + state.queue.filter((t) => t.status === "queued" || t.status === "running").length;
    const pct = total ? Math.round((state.done / total) * 100) : 0;
    pctEl.textContent = pct + "%";
    arcEl.setAttribute("stroke-dashoffset", String(226 * (1 - pct / 100)));
    const busy = state.running || state.queue.some((t) => t.status === "queued");
    statusEl.textContent = state.paused ? "Agent paused" : busy ? "Agent working" : "Agent ready";
    toggleBtn.innerHTML = AG.icon(state.paused ? "play" : "pause") + "<span>" + (state.paused ? "Resume" : "Pause") + "</span>";
  }

  AG.on("queue", (state) => { renderStatus(state); renderTimeline(state); });

  // ----- device view -----
  function ripple(x, y) {
    const r = document.createElement("div");
    r.className = "ripple";
    r.style.left = x + "%";
    r.style.top = y + "%";
    screen.appendChild(r);
    setTimeout(() => r.remove(), 900);
  }
  function restartAnim(el, cls) {
    el.classList.remove(cls);
    void el.offsetWidth;
    el.classList.add(cls);
  }
  function typeInto(text) {
    field.textContent = "";
    const t = text.slice(0, 40);
    let i = 0;
    const timer = setInterval(() => {
      field.textContent += t[i++];
      if (i >= t.length) clearInterval(timer);
    }, 70);
  }
  AG.on("device", (a) => {
    switch (a.kind) {
      case "open":
        appname.textContent = String(a.app).toUpperCase();
        field.textContent = "";
        restartAnim(screen, "opened");
        break;
      case "scan":
        screen.classList.add("scanning");
        setTimeout(() => screen.classList.remove("scanning"), 1250);
        break;
      case "tap":
        ripple(a.x || 50, a.y || 50);
        break;
      case "type":
        typeInto(a.text);
        break;
      case "swipe":
        restartAnim(rows, a.dir === "up" ? "swipe-up" : "swipe-down");
        break;
      case "verify":
        restartAnim(badge, "show");
        break;
    }
  });

  // ----- chat, log, toast -----
  AG.on("log", (e) => addLog(e.msg, e.level));
  AG.on("notify", (msg) => {
    toastEl.innerHTML = AG.icon("bell") + "<span></span>";
    toastEl.querySelector("span").textContent = msg;
    toastEl.classList.add("show");
    clearTimeout(toastEl._t);
    toastEl._t = setTimeout(() => toastEl.classList.remove("show"), 4000);
  });
  AG.on("ai-result", (e) => addBubble(e.text, "ai"));
  AG.on("ai-error", (msg) => addBubble("সমস্যা: " + msg, "ai"));

  function submit() {
    const text = input.value.trim();
    if (!text) return;
    input.value = "";
    addBubble(text, "user");
    AG.enqueue(AG.parse(text));
  }
  sendBtn.innerHTML = AG.icon("send") + "<span>Run</span>";
  sendBtn.addEventListener("click", submit);
  input.addEventListener("keydown", (e) => { if (e.key === "Enter") submit(); });

  toggleBtn.addEventListener("click", () => {
    if (AG.state.paused) AG.resume();
    else AG.pause();
    document.querySelectorAll(".panel, .ring").forEach((el) => {
      el.style.animationPlayState = AG.state.paused ? "paused" : "running";
    });
  });

  pulseEl.innerHTML = AG.icon("cpu");
  badge.innerHTML = AG.icon("check");
  addBubble("কমান্ড লিখুন। যেমন: open YouTube", "ai");
  addBubble("agent: Gmail খুলে নতুন মেইল লেখো", "ai");
  addLog("> engine online");
  renderStatus(AG.state);
  renderTimeline(AG.state);
})();
