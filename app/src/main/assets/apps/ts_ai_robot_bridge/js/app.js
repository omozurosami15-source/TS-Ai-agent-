/* Robot bridge: three robot agents (tap to send them a task or take them offline), a live mission
   flow of real queue states, a message chart, the engine log, and the console. All data is real. */
(function () {
  const AG = window.AG, S = window.STORE, D = S.data, M = window.M3;
  const $ = (id) => document.getElementById(id);
  const esc = (s) => String(s == null ? "" : s).replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
  const SR = window.SpeechRecognition || window.webkitSpeechRecognition;
  const SYSTEM = "তুমি একটি রোবট ব্রিজের এআই কমান্ডার। স্পষ্টভাবে ও সংক্ষেপে উত্তর দাও।";
  const ROBOTS = [
    { id: "security", name: "Security Robot", role: "নিরাপত্তা পর্যবেক্ষণ ও সতর্কতা" },
    { id: "data", name: "Data-Processing Bot", role: "ডেটা প্রক্রিয়াকরণ ও বিশ্লেষণ" },
    { id: "explorer", name: "Explorer Bot", role: "তথ্য অনুসন্ধান ও সারসংক্ষেপ" },
  ];
  if (!D.robotsOn) D.robotsOn = {};
  const robotOn = (id) => D.robotsOn[id] !== false;

  const defaultChat = async () => { throw new Error("এআই সংযোগ এখনো যুক্ত হয়নি"); };
  AG.provider.chat = defaultChat;
  AG.setChat = (fn) => { AG.provider.chat = fn; };

  let listening = false, rec = null, live = "", thinking = false, speaking = false, level = 0, pendingRobot = "";
  const logs = [];

  // ---------- toast & speech ----------
  let toastT;
  function toast(msg) { const t = $("toast"); t.textContent = msg; t.classList.add("show"); clearTimeout(toastT); toastT = setTimeout(() => t.classList.remove("show"), 2600); }
  function speak(text) {
    if (!("speechSynthesis" in window) || !D.settings.speak) return;
    speechSynthesis.cancel();
    const u = new SpeechSynthesisUtterance(text); u.lang = D.settings.lang; u.rate = D.settings.rate || 1;
    u.onstart = () => { speaking = true; }; u.onend = () => { speaking = false; };
    speechSynthesis.speak(u);
  }

  // ---------- chat ----------
  function addMsg(role, text) {
    D.convos.push({ role, text, at: Date.now() });
    if (D.convos.length > 300) D.convos.shift();
    S.save(); renderThread(); renderStat();
    if (role === "ai") speak(text);
  }
  function renderThread() {
    const box = $("thread");
    const near = box.scrollHeight - box.scrollTop - box.clientHeight < 90;
    box.innerHTML = D.convos.slice(-80).map((m) => m.role === "user" ? '<div class="bu">' + esc(m.text) + "</div>"
      : m.role === "ai" ? '<div class="ba">' + esc(m.text) + "</div>" : '<div class="bs">' + esc(m.text) + "</div>").join("") +
      (thinking ? '<div class="bs">Processing…</div>' : "");
    if (near || thinking) box.scrollTop = box.scrollHeight;
  }
  function runTask(text) {
    const task = AG.parse(text);
    if (task.type === "note") { D.memories.unshift({ id: S.uid(), text: task.text, tags: [], src: "note", at: Date.now() }); S.save(); }
    AG.enqueue(task);
    addMsg("sys", "Mission started: " + task.title);
  }
  async function askAI(prompt, robot) {
    thinking = true; renderThread();
    try {
      const hist = D.convos.filter((m) => m.role === "user" || m.role === "ai").slice(-10).map((m) => ({ role: m.role === "user" ? "user" : "assistant", content: m.text }));
      const who = robot ? " আপনি " + robot.name + " হিসেবে কাজ করছেন: " + robot.role + "।" : "";
      const out = await AG.provider.chat([{ role: "system", content: SYSTEM + who }].concat(hist.slice(0, -1), [{ role: "user", content: prompt }]));
      thinking = false; addMsg("ai", out);
    } catch (e) { thinking = false; addMsg("ai", e.message + ". Commands work: open, note:, remind, agent:"); }
  }
  function send(raw, robot) {
    const text = (raw || "").trim();
    if (!text) return;
    addMsg("user", text);
    const task = AG.parse(text);
    if (task.type !== "ai") { runTask(text); return; }
    askAI(text, robot);
  }
  AG.on("log", (e) => {
    logs.unshift({ msg: e.msg || "", err: e.level === "err" });
    if (logs.length > 14) logs.pop();
    renderLog(); renderFlow();
  });
  AG.on("queue", () => { renderFlow(); });
  AG.on("notify", (m) => { toast(m); addMsg("sys", m); });

  // ---------- robots ----------
  function renderRobots() {
    ROBOTS.forEach((r, i) => {
      const on = robotOn(r.id);
      const btn = document.querySelector('[data-id="' + r.id + '"]');
      if (btn) btn.classList.toggle("off", !on);
      $("rs" + i).textContent = on ? (thinking && pendingRobot === r.id ? "working" : "ready · tap to command") : "offline";
    });
    const onCount = ROBOTS.filter((r) => robotOn(r.id)).length;
    $("stateTxt").textContent = onCount === ROBOTS.length ? "All systems go" : onCount ? "Partial: " + onCount + "/" + ROBOTS.length + " online" : "Bridge offline";
    document.querySelector(".pill").classList.toggle("warn", onCount < ROBOTS.length);
  }
  function commandRobot(id) {
    const r = ROBOTS.find((x) => x.id === id);
    if (!r) return;
    if (!robotOn(id)) { D.robotsOn[id] = true; S.save(); renderRobots(); toast(r.name + " back online"); return; }
    const q = $("chatInput").value.trim();
    $("chatInput").value = "";
    openSheet(r.name);
    if (q) { pendingRobot = id; send(q, r); pendingRobot = ""; }
    else { addMsg("sys", r.name + " ready. Type a command for it."); }
  }

  // ---------- panels ----------
  function renderLog() {
    $("logList").innerHTML = logs.map((l) => '<div class="lg ' + (l.err ? "err" : "") + '">' + esc(l.msg) + "</div>").join("") || '<div class="lg">No events yet.</div>';
  }
  function renderFlow() {
    const q = AG.state.queue;
    const queued = q.filter((t) => t.status === "queued").length;
    const running = q.filter((t) => t.status === "running").length;
    const done = AG.state.done, failed = AG.state.failed;
    $("flowTxt").textContent = queued + " queued · " + running + " running · " + done + " done · " + failed + " failed";
  }
  function renderStat() { /* chart redraws each frame */ }
  function dayCounts(n) {
    const out = new Array(n).fill(0), now = new Date(), base = new Date(now.getFullYear(), now.getMonth(), now.getDate());
    D.convos.forEach((m) => { const d = new Date(m.at), dd = new Date(d.getFullYear(), d.getMonth(), d.getDate()); const k = Math.round((base - dd) / 86400000); if (k >= 0 && k < n) out[n - 1 - k]++; });
    return out;
  }

  // ---------- 3D: starfield bridge window ----------
  (function space() {
    const c = $("space");
    const sc = M.create(c, { zoom: 1, camZ: 1.6 });
    const seeds = [], p = [];
    for (let i = 0; i < 200; i++) { seeds.push({ x: (Math.random() * 2 - 1) * 2.4, y: (Math.random() * 2 - 1) * 1.6, z: Math.random() * 2.2, g: Math.random() }); p.push([0, 0, 0]); }
    sc.add({ type: "points", p, color: [200, 240, 255], size: 1.3, alpha: 0.6, glow: true });
    const arc = [];
    for (let i = 0; i <= 40; i++) { const a = -0.8 + (i / 40) * 1.6; arc.push([Math.sin(a) * 1.5, -0.8 + Math.cos(a) * 0.4, 0.6]); }
    sc.add({ type: "lines", loops: [arc], closed: false, color: [94, 231, 255], alpha: 0.25, width: 1, glow: true, rot: [0.2, 0, 0] });
    sc.onFrame = (t) => seeds.forEach((s, i) => { const z = ((s.z - t * (0.05 + 0.05 * s.g)) % 2.2 + 2.2) % 2.2 - 0.9; p[i] = [s.x, s.y, z]; });
    sc.start();
  })();

  // ---------- 3D: robot portraits (each a small glossy robot head with eyes) ----------
  ROBOTS.forEach((r, i) => {
    const c = $("rc" + i);
    const sc = M.create(c, { zoom: 0.34, camZ: 3.0 });
    const s = M.icosphere(2);
    const spin = [0, 0.4 + i * 0.1, 0], rot = [0.15, 0, 0];
    const head = sc.add({ type: "mesh", v: s.v, f: s.f, color: i === 0 ? [94, 231, 255] : i === 1 ? [255, 179, 92] : [150, 255, 200], alpha: 0.9, emissive: 0.35, spin, rot });
    const eyes = sc.add({ type: "points", p: [[-0.3, -0.05, 0.9], [0.3, -0.05, 0.9]], color: [255, 255, 255], size: 9, alpha: 1, glow: true, spin, rot });
    const ring = sc.add({ type: "lines", loops: [M.circle(140)], color: [94, 231, 255], alpha: 0.5, width: 1, glow: true, rot: [1.2, 0, 0], spin: [0, 0.6, 0], scale: [1.4, 1.4, 1.4] });
    sc.onFrame = (t) => {
      const busy = thinking && pendingRobot === r.id;
      spin[1] = 0.4 + i * 0.1 + (busy ? 1.8 : 0);
      ring.spin[1] = busy ? 2.5 : 0.6;
      const k = 1 + (busy ? 0.05 : 0.015) * Math.sin(t * 3);
      head.scale = [k, k, k];
      eyes.size = (Math.sin(t * 1.3 + i) > 0.97) ? 2 : 9;
      head.alpha = robotOn(r.id) ? 0.9 : 0.25;
    };
    sc.start();
  });

  // ---------- 3D: mission flow (queue states as glowing nodes on a line) ----------
  (function flow() {
    const c = $("flowC");
    const sc = M.create(c, { zoom: 0.4, camZ: 3.0 });
    const nodes = sc.add({ type: "points", p: [], color: [94, 231, 255], size: 5, alpha: 1, glow: true, rot: [0.3, 0, 0] });
    const link = sc.add({ type: "lines", loops: [], closed: false, color: [94, 231, 255], alpha: 0.5, width: 1.2, glow: true, rot: [0.3, 0, 0] });
    sc.onFrame = (t) => {
      const q = AG.state.queue.slice(-8);
      const n = Math.max(2, q.length);
      const pts = [];
      for (let i = 0; i < n; i++) pts.push([-0.9 + (i / (n - 1)) * 1.8, Math.sin(i * 1.3 + t) * 0.12, 0]);
      link.loops = [pts];
      nodes.p = pts.map((p, i) => p);
      nodes.color = q.some((x) => x.status === "running") ? [255, 179, 92] : [94, 231, 255];
    };
    sc.start();
  })();

  // ---------- 3D: messages chart ----------
  (function stat() {
    const c = $("statC");
    const sc = M.create(c, { zoom: 0.42, camZ: 3.0 });
    const box = M.box(), n = 7, bars = [];
    for (let i = 0; i < n; i++) bars.push(sc.add({ type: "mesh", v: box.v, f: box.f, color: [94, 231, 255], alpha: 0.95, emissive: 0.35, glow: true,
      pos: [(i - (n - 1) / 2) * 0.24, 0.35, 0], spin: [0, 0.35, 0], rot: [0.4, 0, 0], scale: [0.08, 0.04, 0.08] }));
    sc.onFrame = (t) => {
      const counts = dayCounts(n), max = Math.max(1, ...counts);
      bars.forEach((o, i) => { const h = Math.max(0.04, counts[i] / max * 0.55) * (0.98 + 0.02 * Math.sin(t * 2 + i)); o.scale = [0.08, h, 0.08]; o.pos = [o.pos[0], 0.35 - h, 0]; });
      $("statTxt").textContent = counts.reduce((a, b) => a + b, 0) + " messages · 7 days";
    };
    sc.start();
  })();

  // ---------- voice & sheets ----------
  function setMic(v) { listening = v; $("micBtn").classList.toggle("on", v); }
  function toggleMic() {
    if (!SR) { toast("Voice input is not available on this device"); return; }
    if (listening) { try { rec && rec.stop(); } catch (e) {} setMic(false); return; }
    rec = new SR(); rec.lang = D.settings.lang || "bn-BD"; rec.interimResults = true; live = "";
    rec.onresult = (e) => { live = Array.from(e.results).map((r) => r[0].transcript).join(" "); $("chatInput").value = live; };
    rec.onend = () => { setMic(false); const t = live.trim(); live = ""; $("chatInput").value = ""; if (t) { openSheet("Bridge Chat"); send(t); } };
    rec.onerror = () => setMic(false);
    try { rec.start(); setMic(true); } catch (e) { toast("Could not start voice input"); }
  }
  function openSheet(title) { $("sheetTitle").textContent = title || "Bridge Chat"; $("sheet").hidden = false; renderThread(); }
  function closeSheet() { $("sheet").hidden = true; }

  // ---------- events ----------
  document.addEventListener("click", (e) => {
    const el = e.target.closest("[data-act]");
    if (!el) return;
    switch (el.dataset.act) {
      case "robot": commandRobot(el.dataset.id); break;
      case "sheet-chat": openSheet("Bridge Chat"); break;
      case "sheet-close": closeSheet(); break;
      case "brief": {
        const today = new Date(), ds = today.getFullYear() + "-" + String(today.getMonth() + 1).padStart(2, "0") + "-" + String(today.getDate()).padStart(2, "0");
        const due = D.tasks.filter((t) => !t.done && (t.due || "").slice(0, 10) === ds).length;
        openSheet("Bridge Chat");
        addMsg("ai", "Briefing: " + due + " mission(s) due today, " + D.tasks.filter((t) => !t.done).length + " open in total, " + D.memories.length + " memories, " + D.convos.length + " messages.");
        break;
      }
      case "mic": toggleMic(); break;
      case "sheet-tools": openSheet("Bridge Chat"); send("note: ব্রিজ থেকে একটি নোট"); break;
      case "clear": D.convos = []; S.save(); renderThread(); renderStat(); toast("Log cleared"); break;
      case "notify": toast("Bridge is " + (ROBOTS.filter((r) => robotOn(r.id)).length) + "/3 online"); break;
    }
  });
  $("sheet").addEventListener("click", (e) => { if (e.target === $("sheet")) closeSheet(); });
  $("chatForm").addEventListener("submit", (e) => {
    e.preventDefault();
    const v = $("chatInput").value.trim();
    if (!v) return;
    $("chatInput").value = "";
    send(v);
  });

  // ---------- init ----------
  function tickClock() { const d = new Date(); $("clock").textContent = d.toLocaleDateString("en-US", { weekday: "short", day: "numeric", month: "short" }) + " · " + d.toLocaleTimeString("en-GB", { hour: "2-digit", minute: "2-digit" }); }
  tickClock(); setInterval(tickClock, 20000);
  renderRobots(); renderFlow(); renderLog(); renderThread();
  setInterval(() => { renderRobots(); renderFlow(); }, 1500);
  if (!D.convos.length) addMsg("ai", "Bridge online. Command a robot, or tap the mic.");
  window.BRIDGE = { send };
})();
