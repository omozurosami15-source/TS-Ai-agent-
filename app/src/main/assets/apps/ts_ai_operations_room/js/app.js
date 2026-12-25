/* AI Operations Room: a wall of holographic panels with real data.
   Global load = engine queue and failures; edge nodes = agents (tap to toggle);
   analytics = messages per day; operations log = engine events; figure = 3D presenter. */
(function () {
  const AG = window.AG, S = window.STORE, D = S.data, M = window.M3;
  const $ = (id) => document.getElementById(id);
  const esc = (s) => String(s == null ? "" : s).replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
  const SR = window.SpeechRecognition || window.webkitSpeechRecognition;
  const SYSTEM = "তুমি একটি অপারেশন রুমের এআই অপারেটর। স্পষ্টভাবে ও সংক্ষেপে উত্তর দাও।";
  const NODES = ["Edge-North", "Edge-South", "Edge-East", "Edge-West", "Core-Relay", "Backup"];
  if (!D.nodesOn) D.nodesOn = {};
  const nodeOn = (n) => D.nodesOn[n] !== false;

  const defaultChat = async () => { throw new Error("AI connection is not set up yet"); };
  AG.provider.chat = defaultChat;
  AG.setChat = (fn) => { AG.provider.chat = fn; };

  let thinking = false, listening = false, rec = null, live = "", speaking = false;
  const logs = [];

  let toastT;
  function toast(msg) { const t = $("toast"); t.textContent = msg; t.classList.add("show"); clearTimeout(toastT); toastT = setTimeout(() => t.classList.remove("show"), 2600); }
  function speak(text) {
    if (!("speechSynthesis" in window) || !D.settings.speak) return;
    speechSynthesis.cancel();
    const u = new SpeechSynthesisUtterance(text); u.lang = D.settings.lang; u.rate = D.settings.rate || 1;
    u.onstart = () => { speaking = true; }; u.onend = () => { speaking = false; }; speechSynthesis.speak(u);
  }

  function addMsg(role, text) {
    D.convos.push({ role, text, at: Date.now() });
    if (D.convos.length > 300) D.convos.shift();
    S.save(); renderThread(); renderNodes();
    if (role === "ai") speak(text);
  }
  function renderThread() {
    const box = $("thread");
    box.innerHTML = D.convos.slice(-60).map((m) => m.role === "user" ? '<div class="bu">' + esc(m.text) + "</div>"
      : m.role === "ai" ? '<div class="ba">' + esc(m.text) + "</div>" : '<div class="bs">' + esc(m.text) + "</div>").join("") +
      (thinking ? '<div class="bs">Working…</div>' : "");
    box.scrollTop = box.scrollHeight;
  }
  function runTask(text) {
    const task = AG.parse(text);
    if (task.type === "note") { D.memories.unshift({ id: S.uid(), text: task.text, tags: [], src: "note", at: Date.now() }); S.save(); }
    AG.enqueue(task); addMsg("sys", "Started: " + task.title);
  }
  async function askAI(prompt) {
    thinking = true; renderThread();
    try {
      const hist = D.convos.filter((m) => m.role === "user" || m.role === "ai").slice(-10).map((m) => ({ role: m.role === "user" ? "user" : "assistant", content: m.text }));
      const out = await AG.provider.chat([{ role: "system", content: SYSTEM }].concat(hist.slice(0, -1), [{ role: "user", content: prompt }]));
      thinking = false; addMsg("ai", out);
    } catch (e) { thinking = false; addMsg("ai", e.message + ". Commands still work: open, note:, remind, agent:"); }
  }
  function send(raw) {
    const text = (raw || "").trim(); if (!text) return;
    addMsg("user", text);
    const task = AG.parse(text);
    if (task.type !== "ai") { runTask(text); return; }
    askAI(text);
  }
  AG.on("log", (e) => {
    logs.unshift({ msg: e.msg || "", err: e.level === "err" }); if (logs.length > 30) logs.pop();
    $("logList").innerHTML = logs.slice(0, 20).map((l) => '<div class="le ' + (l.err ? "err" : "") + '">' + esc(l.msg) + "</div>").join("");
  });
  AG.on("queue", () => renderGlobal());
  AG.on("notify", (m) => { toast(m); addMsg("sys", m); });

  // ---------- edge nodes (tap to switch on or off) ----------
  function renderNodes() {
    $("nodeList").innerHTML = NODES.map((n) => {
      const on = nodeOn(n);
      return '<button class="nd ' + (on ? "" : "off") + '" data-act="node" data-id="' + n + '"><i></i><span>' + n + '</span><small>' + (on ? "online" : "offline") + "</small></button>";
    }).join("");
  }
  function renderGlobal() {
    const q = AG.state.queue, running = q.filter((t) => t.status === "running").length, queued = q.filter((t) => t.status === "queued").length;
    const online = NODES.filter(nodeOn).length;
    $("mapTxt").textContent = online + "/" + NODES.length + " nodes · " + running + " running · " + queued + " queued";
  }

  // ---------- 3D hall: starfield of signals ----------
  (function hall() {
    const c = $("hall");
    const sc = M.create(c, { zoom: 1, camZ: 1.7 });
    const seeds = [], p = [];
    for (let i = 0; i < 160; i++) { seeds.push({ x: (Math.random() * 2 - 1) * 2.4, y: (Math.random() * 2 - 1) * 1.6, z: Math.random() * 2.2, g: Math.random() }); p.push([0, 0, 0]); }
    sc.add({ type: "points", p, color: [63, 242, 224], size: 1.2, alpha: 0.5, glow: true });
    sc.onFrame = (t) => seeds.forEach((s, i) => { const z = ((s.z - t * (0.04 + 0.05 * s.g)) % 2.2 + 2.2) % 2.2 - 0.9; p[i] = [s.x, s.y, z]; });
    sc.start();
  })();

  // ---------- 3D global map (sphere of points; nodes pulse; latency from real replies) ----------
  (function map() {
    const c = $("mapC");
    const sc = M.create(c, { zoom: 0.44, camZ: 3.0 });
    const s = M.icosphere(2);
    const spin = [0, 0.25, 0], rot = [0.3, 0, 0];
    sc.add({ type: "lines", loops: M.sphereLoops(8), color: [63, 242, 224], alpha: 0.25, width: 0.8, spin, rot });
    sc.add({ type: "points", p: s.v, color: [120, 255, 240], size: 1.6, alpha: 0.8, glow: true, spin, rot });
    const hubs = NODES.map((_, i) => { const a = i / NODES.length * Math.PI * 2; return [Math.cos(a) * 0.8, Math.sin(a * 1.7) * 0.5, Math.sin(a) * 0.8]; });
    const hubPts = sc.add({ type: "points", p: hubs, color: [255, 179, 92], size: 4, alpha: 1, glow: true, spin, rot });
    const arcs = sc.add({ type: "lines", loops: hubs.map((h, i) => [h, hubs[(i + 2) % hubs.length]]), closed: false, color: [63, 242, 224], alpha: 0.4, width: 1, glow: true, spin, rot });
    sc.onFrame = () => { spin[1] = 0.25 + (thinking ? 0.8 : 0); hubPts.color = NODES.some((n) => !nodeOn(n)) ? [255, 122, 138] : [255, 179, 92]; };
    sc.start();
  })();

  // ---------- 3D analytics (messages per day) ----------
  function dayCounts(n) {
    const out = new Array(n).fill(0), now = new Date(), base = new Date(now.getFullYear(), now.getMonth(), now.getDate());
    D.convos.forEach((m) => { const d = new Date(m.at), dd = new Date(d.getFullYear(), d.getMonth(), d.getDate()); const k = Math.round((base - dd) / 86400000); if (k >= 0 && k < n) out[n - 1 - k]++; });
    return out;
  }
  (function analytics() {
    const c = $("anC");
    const sc = M.create(c, { zoom: 0.42, camZ: 3.0 });
    const box = M.box(), n = 7, bars = [];
    for (let i = 0; i < n; i++) bars.push(sc.add({ type: "mesh", v: box.v, f: box.f, color: [63, 242, 224], alpha: 0.95, emissive: 0.35, glow: true,
      pos: [(i - (n - 1) / 2) * 0.24, 0.35, 0], spin: [0, 0.35, 0], rot: [0.4, 0, 0], scale: [0.08, 0.04, 0.08] }));
    sc.onFrame = (t) => {
      const counts = dayCounts(n), max = Math.max(1, ...counts);
      bars.forEach((o, i) => { const h = Math.max(0.04, counts[i] / max * 0.55) * (0.98 + 0.02 * Math.sin(t * 2 + i)); o.scale = [0.08, h, 0.08]; o.pos = [o.pos[0], 0.35 - h, 0]; });
      $("anTxt").textContent = counts.reduce((a, b) => a + b, 0) + " messages · 7 days";
    };
    sc.start();
  })();

  // ---------- 3D presenter figure (a glowing standing figure built from points) ----------
  (function figure() {
    const c = $("figC");
    const sc = M.create(c, { zoom: 0.38, camZ: 3.0 });
    const head = M.icosphere(2);
    const spin = [0, 0.2, 0], rot = [0.1, 0, 0];
    const body = sc.add({ type: "mesh", v: head.v, f: head.f, color: [63, 242, 224], alpha: 0.18, rim: true, emissive: 0.35, spin, rot });
    const outline = [];
    for (let y = -0.9; y <= 0.9; y += 0.06) outline.push([Math.cos(y * 2.2) * 0.12 * (1 - Math.abs(y) * 0.2), y, 0]);
    sc.add({ type: "points", p: outline, color: [120, 255, 240], size: 2, alpha: 0.9, glow: true, spin, rot });
    const ring = sc.add({ type: "lines", loops: [M.circle(140)], color: [63, 242, 224], alpha: 0.6, width: 1.2, glow: true, rot: [1.2, 0, 0], spin: [0, 0.5, 0], scale: [0.9, 0.9, 0.9], pos: [0, 0.95, 0] });
    sc.onFrame = (t) => { spin[1] = 0.2 + (thinking ? 0.8 : 0); ring.spin[1] = 0.5 + (speaking ? 1 : 0); const k = 1 + (speaking ? 0.03 : 0.01) * Math.sin(t * 4); body.scale = [k, k, k]; };
    sc.start();
  })();

  // ---------- voice & sheets ----------
  function setMic(v) { listening = v; $("micBtn").classList.toggle("on", v); $("hint").textContent = v ? "Listening…" : "Tap the mic or open chat"; }
  function toggleMic() {
    if (!SR) { toast("Voice input is not available on this device"); return; }
    if (listening) { try { rec && rec.stop(); } catch (e) {} setMic(false); return; }
    rec = new SR(); rec.lang = D.settings.lang; rec.interimResults = true; live = "";
    rec.onresult = (e) => { live = Array.from(e.results).map((r) => r[0].transcript).join(" "); $("chatInput").value = live; };
    rec.onend = () => { setMic(false); const t = live.trim(); live = ""; $("chatInput").value = ""; if (t) { openSheet(); send(t); } };
    rec.onerror = () => setMic(false);
    try { rec.start(); setMic(true); } catch (e) { toast("Could not start voice input"); }
  }
  function openSheet() { $("sheet").hidden = false; renderThread(); setTimeout(() => $("chatInput").focus(), 300); }
  function closeSheet() { $("sheet").hidden = true; }

  document.addEventListener("click", (e) => {
    const el = e.target.closest("[data-act]"); if (!el) return;
    switch (el.dataset.act) {
      case "sheet": openSheet(); break;
      case "close": closeSheet(); break;
      case "mic": toggleMic(); break;
      case "node": { const n = el.dataset.id; D.nodesOn[n] = !nodeOn(n); S.save(); renderNodes(); renderGlobal(); toast(n + (nodeOn(n) ? " online" : " offline")); break; }
      case "brief": {
        const today = new Date(), ds = today.getFullYear() + "-" + String(today.getMonth() + 1).padStart(2, "0") + "-" + String(today.getDate()).padStart(2, "0");
        const due = D.tasks.filter((t) => !t.done && (t.due || "").slice(0, 10) === ds).length;
        openSheet();
        addMsg("ai", "Briefing: " + NODES.filter(nodeOn).length + "/" + NODES.length + " nodes online, " + due + " task(s) due today, " + D.memories.length + " memories.");
        break;
      }
    }
  });
  $("sheet").addEventListener("click", (e) => { if (e.target === $("sheet")) closeSheet(); });
  $("chatForm").addEventListener("submit", (e) => { e.preventDefault(); const v = $("chatInput").value.trim(); if (!v) return; $("chatInput").value = ""; send(v); });

  function tickClock() { $("clock").textContent = new Date().toLocaleTimeString("en-GB", { hour: "2-digit", minute: "2-digit" }); }
  tickClock(); setInterval(tickClock, 15000);
  renderNodes(); renderGlobal(); renderThread();
  setInterval(renderGlobal, 2000);
  if (!D.convos.length) addMsg("ai", "Operations room online. Use the mic or open chat.");
  window.OPS = { send };
})();
