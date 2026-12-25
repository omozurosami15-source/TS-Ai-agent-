/* AI Core v4.2: neural pathways from the real agent set, a data stream from the engine log,
   a glowing 3D brain that reacts to thinking, latency from real AI replies, and message analytics. */
(function () {
  const AG = window.AG, S = window.STORE, D = S.data, M = window.M3;
  const $ = (id) => document.getElementById(id);
  const $$ = (s) => Array.from(document.querySelectorAll(s));
  const esc = (s) => String(s == null ? "" : s).replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
  const SYSTEM = "তুমি AI Core, একটি এআই সহকারী। স্পষ্টভাবে ও সংক্ষেপে উত্তর দাও।";
  const NODES = ["Input", "Context", "Memory", "Reason", "Tasks", "Output"];
  if (!D.perf) D.perf = [];

  const defaultChat = async () => { throw new Error("AI connection is not set up yet"); };
  AG.provider.chat = defaultChat;
  AG.setChat = (fn) => { AG.provider.chat = fn; };

  let thinking = false;
  const logs = [];

  let toastT;
  function toast(msg) { const t = $("toast"); t.textContent = msg; t.classList.add("show"); clearTimeout(toastT); toastT = setTimeout(() => t.classList.remove("show"), 2600); }
  function speak(text) {
    if (!("speechSynthesis" in window) || !D.settings.speak) return;
    speechSynthesis.cancel();
    const u = new SpeechSynthesisUtterance(text); u.lang = D.settings.lang; u.rate = D.settings.rate || 1; speechSynthesis.speak(u);
  }

  function addMsg(role, text) {
    D.convos.push({ role, text, at: Date.now() });
    if (D.convos.length > 300) D.convos.shift();
    S.save(); renderThread();
    if (role === "ai") speak(text);
  }
  function renderThread() {
    const box = $("thread");
    box.innerHTML = D.convos.slice(-60).map((m) => m.role === "user" ? '<div class="bu">' + esc(m.text) + "</div>"
      : m.role === "ai" ? '<div class="ba">' + esc(m.text) + "</div>" : '<div class="bs">' + esc(m.text) + "</div>").join("") +
      (thinking ? '<div class="bs">Thinking…</div>' : "");
    box.scrollTop = box.scrollHeight;
  }
  function runTask(text) {
    const task = AG.parse(text);
    if (task.type === "note") { D.memories.unshift({ id: S.uid(), text: task.text, tags: [], src: "note", at: Date.now() }); S.save(); }
    AG.enqueue(task); addMsg("sys", "Started: " + task.title);
  }
  async function askAI(prompt) {
    thinking = true; $("liveTxt").textContent = "THINKING"; renderThread();
    const t0 = performance.now();
    try {
      const hist = D.convos.filter((m) => m.role === "user" || m.role === "ai").slice(-10).map((m) => ({ role: m.role === "user" ? "user" : "assistant", content: m.text }));
      const out = await AG.provider.chat([{ role: "system", content: SYSTEM }].concat(hist.slice(0, -1), [{ role: "user", content: prompt }]));
      D.perf.push(Math.round(performance.now() - t0)); if (D.perf.length > 30) D.perf.shift(); S.save();
      thinking = false; $("liveTxt").textContent = "ONLINE"; addMsg("ai", out);
    } catch (e) { thinking = false; $("liveTxt").textContent = "ONLINE"; addMsg("ai", e.message + ". Commands still work: open, note:, remind, agent:"); }
  }
  function send(raw) {
    const text = (raw || "").trim(); if (!text) return;
    addMsg("user", text);
    const task = AG.parse(text);
    if (task.type !== "ai") { runTask(text); return; }
    askAI(text);
  }
  AG.on("log", (e) => {
    logs.unshift({ msg: e.msg || "", err: e.level === "err" });
    if (logs.length > 30) logs.pop();
    $("streamList").innerHTML = logs.slice(0, 20).map((l) => '<div class="ln ' + (l.err ? "err" : "") + '">' + esc(l.msg) + "</div>").join("");
  });
  AG.on("notify", (m) => { toast(m); addMsg("sys", m); });

  function dayCounts(n) {
    const out = new Array(n).fill(0), now = new Date(), base = new Date(now.getFullYear(), now.getMonth(), now.getDate());
    D.convos.forEach((m) => { const d = new Date(m.at), dd = new Date(d.getFullYear(), d.getMonth(), d.getDate()); const k = Math.round((base - dd) / 86400000); if (k >= 0 && k < n) out[n - 1 - k]++; });
    return out;
  }

  // ---------- 3D: room light and neural pathways (agents as nodes, pulses along links) ----------
  (function room() {
    const c = $("room");
    const sc = M.create(c, { zoom: 1, camZ: 1.8 });
    const seeds = [], p = [];
    for (let i = 0; i < 180; i++) { seeds.push({ x: (Math.random() * 2 - 1) * 2.4, y: (Math.random() * 2 - 1) * 1.6, z: Math.random() * 2.2, g: Math.random() }); p.push([0, 0, 0]); }
    sc.add({ type: "points", p, color: [200, 180, 255], size: 1.2, alpha: 0.55, glow: true });
    sc.onFrame = (t) => seeds.forEach((s, i) => { const z = ((s.z - t * (0.04 + 0.05 * s.g)) % 2.2 + 2.2) % 2.2 - 0.9; p[i] = [s.x, s.y, z]; });
    sc.start();
  })();

  (function net() {
    const c = $("netC");
    const sc = M.create(c, { zoom: 0.44, camZ: 3.0 });
    const pos = NODES.map((_, i) => { const a = (i / NODES.length) * Math.PI * 2; return [Math.cos(a) * 0.7, Math.sin(a) * 0.45, Math.sin(a * 2) * 0.15]; });
    const links = [];
    for (let i = 0; i < NODES.length; i++) links.push([pos[i], pos[(i + 1) % NODES.length]], [pos[i], pos[(i + 2) % NODES.length]]);
    const lines = sc.add({ type: "lines", loops: links, closed: false, color: [138, 109, 255], alpha: 0.55, width: 1, glow: true, rot: [0.4, 0, 0], spin: [0, 0.25, 0] });
    const nodes = sc.add({ type: "points", p: pos, color: [110, 240, 255], size: 4.5, alpha: 1, glow: true, rot: [0.4, 0, 0], spin: [0, 0.25, 0] });
    const pulses = sc.add({ type: "points", p: [], color: [255, 255, 255], size: 2.4, alpha: 1, glow: true, rot: [0.4, 0, 0], spin: [0, 0.25, 0] });
    sc.onFrame = (t) => {
      const n = links.length;
      pulses.p = links.map((l, i) => { const k = ((t * 0.5 + i / n) % 1); return [l[0][0] + (l[1][0] - l[0][0]) * k, l[0][1] + (l[1][1] - l[0][1]) * k, l[0][2] + (l[1][2] - l[0][2]) * k]; });
      lines.spin[1] = 0.25 + (thinking ? 0.8 : 0);
    };
    sc.start();
  })();

  (function brain() {
    const c = $("brainC");
    const sc = M.create(c, { zoom: 0.36, camZ: 3.0 });
    const b = M.brainMesh(3);
    const spin = [0, 0.2, 0], rot = [0.15, 0, 0.05];
    const body = sc.add({ type: "mesh", v: b.v, f: b.f, color: [138, 109, 255], alpha: 0.2, rim: true, emissive: 0.5, spin, rot });
    const pairs = [];
    for (let i = 0; i < b.v.length && pairs.length < 800; i++) for (let j = i + 1; j < b.v.length && pairs.length < 800; j++) {
      const a = b.v[i], q = b.v[j];
      if (Math.hypot(a[0] - q[0], a[1] - q[1], a[2] - q[2]) < 0.16) pairs.push([a, q]);
    }
    const links = sc.add({ type: "lines", loops: pairs, closed: false, color: [110, 240, 255], alpha: 0.4, width: 0.8, glow: true, spin, rot });
    const nodes = []; for (let i = 0; i < b.v.length; i += 3) nodes.push(b.v[i]);
    const pts = sc.add({ type: "points", p: nodes, color: [230, 220, 255], size: 2, alpha: 0.95, glow: true, spin, rot });
    const ring = sc.add({ type: "lines", loops: [M.circle(170)], color: [215, 140, 255], alpha: 0.6, width: 1.2, glow: true, rot: [1.2, 0, 0], spin: [0, 0.6, 0], scale: [1.45, 1.45, 1.45] });
    sc.onFrame = (t) => {
      spin[1] = 0.2 + (thinking ? 1.2 : 0);
      ring.spin[1] = 0.6 + (thinking ? 1.5 : 0);
      const k = 1 + (thinking ? 0.04 : 0.012) * Math.sin(t * (thinking ? 6 : 2)); body.scale = [k, k, k];
      links.alpha = thinking ? 0.7 : 0.4;
      pts.alpha = 0.6 + 0.35 * Math.sin(t * 2);
    };
    sc.start();
  })();

  // ---------- 3D bottom panels ----------
  (function latency() {
    const c = $("latC");
    const sc = M.create(c, { zoom: 0.42, camZ: 3.0 });
    const trace = sc.add({ type: "lines", loops: [], closed: false, color: [110, 240, 255], alpha: 0.95, width: 1.6, glow: true, rot: [0.4, 0, 0] });
    sc.onFrame = () => {
      const data = D.perf.slice(-30), max = Math.max(1000, ...data), n = Math.max(2, data.length);
      const pts = [];
      for (let i = 0; i < n; i++) { const v = data[i - (n - data.length)] || 0; pts.push([(i / (n - 1)) * 1.8 - 0.9, 0.3 - (v / max) * 0.6, 0]); }
      trace.loops = [pts];
      const last = data[data.length - 1];
      $("latTxt").textContent = (last ? last : "—") + " ms";
    };
    sc.start();
  })();
  (function pred() {
    const c = $("predC");
    const sc = M.create(c, { zoom: 0.42, camZ: 3.0 });
    const box = M.box(), n = 7, bars = [];
    for (let i = 0; i < n; i++) bars.push(sc.add({ type: "mesh", v: box.v, f: box.f, color: [138, 109, 255], alpha: 0.95, emissive: 0.35, glow: true,
      pos: [(i - (n - 1) / 2) * 0.24, 0.35, 0], spin: [0, 0.35, 0], rot: [0.4, 0, 0], scale: [0.08, 0.04, 0.08] }));
    sc.onFrame = (t) => {
      const counts = dayCounts(n), max = Math.max(1, ...counts);
      bars.forEach((o, i) => { const h = Math.max(0.04, counts[i] / max * 0.55) * (0.98 + 0.02 * Math.sin(t * 2 + i)); o.scale = [0.08, h, 0.08]; o.pos = [o.pos[0], 0.35 - h, 0]; });
      $("predTxt").textContent = counts.reduce((a, b) => a + b, 0) + " messages · 7 days";
    };
    sc.start();
  })();

  // ---------- events ----------
  document.addEventListener("click", (e) => {
    const el = e.target.closest("[data-act]");
    if (!el) return;
    if (el.dataset.act === "chat") { $("sheet").hidden = false; renderThread(); setTimeout(() => $("cmdInput").focus(), 300); }
    else if (el.dataset.act === "sheet-close") { $("sheet").hidden = true; }
  });
  $("sheet").addEventListener("click", (e) => { if (e.target === $("sheet")) $("sheet").hidden = true; });
  $("cmdForm").addEventListener("submit", (e) => {
    e.preventDefault();
    const v = $("cmdInput").value.trim(); if (!v) return;
    $("cmdInput").value = ""; $("sheet").hidden = false; renderThread(); send(v);
  });

  function tickClock() { $("clock").textContent = new Date().toLocaleTimeString("en-GB", { hour: "2-digit", minute: "2-digit" }); }
  tickClock(); setInterval(tickClock, 15000);
  $("streamList").innerHTML = '<div class="ln">Engine ready.</div>';
  renderThread();
  if (!D.convos.length) addMsg("ai", "AI Core online. Tap the brain or type below.");
  window.CORE = { send };
})();
