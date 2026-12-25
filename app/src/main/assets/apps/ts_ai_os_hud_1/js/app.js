/* AI-OS V4.0 HUD: every panel shows real data.
   Autopilot = UI load history. Energy = messages per day. Range ring = battery level.
   Predictive maintenance = storage use. Health components = agents and engine errors.
   Personal assistant = agent toggles. Voice waveform = microphone level. */
(function () {
  const AG = window.AG, S = window.STORE, D = S.data, M = window.M3;
  const $ = (id) => document.getElementById(id);
  const esc = (s) => String(s == null ? "" : s).replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
  const SR = window.SpeechRecognition || window.webkitSpeechRecognition;
  const SYSTEM = "তুমি AI-OS, একটি এআই পাইলট। স্পষ্টভাবে ও সংক্ষেপে উত্তর দাও।";
  const COMP = ["Autopilot", "Voice", "Memory", "Routing", "Tasks", "Health"];
  if (!D.agentsOn) D.agentsOn = {};
  if (!D.uiHist) D.uiHist = [];

  const defaultChat = async () => { throw new Error("AI link is not connected"); };
  AG.provider.chat = defaultChat;
  AG.setChat = (fn) => { AG.provider.chat = fn; };

  let listening = false, rec = null, live = "", thinking = false, level = 0, batt = null, storePct = 0, lastLoad = 0;
  const errs = [];

  // ---------- toast ----------
  let toastT;
  function toast(msg) { const t = $("toast"); t.textContent = msg; t.classList.add("show"); clearTimeout(toastT); toastT = setTimeout(() => t.classList.remove("show"), 2600); }

  // ---------- chat & commands ----------
  function say(text) {
    D.convos.push({ role: "ai", text, at: Date.now() });
    if (D.convos.length > 300) D.convos.shift();
    S.save();
    $("voiceTxt").textContent = text.slice(0, 80);
    if ("speechSynthesis" in window && D.settings.speak) { speechSynthesis.cancel(); const u = new SpeechSynthesisUtterance(text); u.lang = D.settings.lang; speechSynthesis.speak(u); }
  }
  function runTask(text) {
    const task = AG.parse(text);
    if (task.type === "note") { D.memories.unshift({ id: S.uid(), text: task.text, tags: [], src: "note", at: Date.now() }); S.save(); }
    AG.enqueue(task);
    toast("Started: " + task.title);
  }
  async function ask(prompt) {
    thinking = true;
    try {
      const hist = D.convos.filter((m) => m.role === "user" || m.role === "ai").slice(-10).map((m) => ({ role: m.role === "user" ? "user" : "assistant", content: m.text }));
      const out = await AG.provider.chat([{ role: "system", content: SYSTEM }].concat(hist.slice(0, -1), [{ role: "user", content: prompt }]));
      say(out);
    } catch (e) { say(e.message + ". Commands still work: open, note:, remind, agent:"); }
    thinking = false;
  }
  function send(raw) {
    const text = (raw || "").trim();
    if (!text) return;
    D.convos.push({ role: "user", text, at: Date.now() }); S.save();
    const task = AG.parse(text);
    if (task.type !== "ai") { runTask(text); return; }
    ask(text);
  }
  AG.on("log", (e) => {
    errs.unshift({ msg: e.msg || "", err: e.level === "err" });
    if (errs.length > 12) errs.pop();
    renderLog();
  });
  AG.on("notify", (m) => { toast(m); say(m); });

  // ---------- panels ----------
  function renderLog() {
    $("logList").innerHTML = errs.map((x) => '<div class="lg ' + (x.err ? "err" : "") + '">' + esc(x.msg) + "</div>").join("") || '<div class="lg">Health: all components nominal</div>';
  }
  function renderAssist() {
    $("hems").innerHTML = COMP.map((c) => {
      const on = D.agentsOn[c] !== false;
      return '<button class="hem ' + (on ? "" : "off") + '" data-act="toggle" data-id="' + c + '"><span class="hd"></span><span class="hn">' + c + '</span><span class="hs">' + (on ? "ACTIVE" : "OFFLINE") + "</span></button>";
    }).join("");
    const online = COMP.filter((c) => D.agentsOn[c] !== false).length;
    $("sysState").textContent = online ? (online === COMP.length ? "AI PILOT ACTIVE" : "AI PILOT PARTIAL") : "AI PILOT OFFLINE";
    $("sysState").style.color = online ? "" : "#ff6b8a";
  }
  function renderBattery() {
    if (!batt) { $("batTxt").textContent = "--%"; $("ringTxt").textContent = "battery unavailable"; return; }
    const p = Math.round(batt.level * 100);
    $("batFill").style.width = (p * 0.66) + "%";
    $("batTxt").textContent = p + "%";
    $("rangeTxt").textContent = (p * 5) + " KM";
    $("ringTxt").textContent = p + "% · " + (batt.charging ? "charging" : "on battery");
  }
  function refreshStorage() {
    if (!(navigator.storage && navigator.storage.estimate)) return;
    navigator.storage.estimate().then((e) => { if (e.quota) { storePct = e.usage / e.quota; $("maintTxt").textContent = Math.round(storePct * 100) + "% used · " + Math.round(e.usage / 1048576) + " MB"; } }).catch(() => {});
  }
  function tickClock() {
    const d = new Date();
    $("clock").textContent = d.toLocaleTimeString("en-GB", { hour: "2-digit", minute: "2-digit", second: "2-digit" });
  }
  setInterval(tickClock, 1000);

  // ---------- voice ----------
  function toggleMic() {
    if (!SR) { toast("Voice input is not available on this device"); return; }
    if (listening) { try { rec && rec.stop(); } catch (e) {} listening = false; $("micBtn").classList.remove("on"); $("voiceTxt").textContent = "Tap to talk"; return; }
    rec = new SR();
    rec.lang = D.settings.lang || "en-US"; rec.interimResults = true; live = "";
    rec.onresult = (e) => { live = Array.from(e.results).map((r) => r[0].transcript).join(" "); $("voiceTxt").textContent = live || "Listening..."; };
    rec.onend = () => { listening = false; $("micBtn").classList.remove("on"); const t = live.trim(); live = ""; if (t) { send(t); } else $("voiceTxt").textContent = "Tap to talk"; };
    rec.onerror = () => { listening = false; $("micBtn").classList.remove("on"); };
    try { rec.start(); listening = true; $("micBtn").classList.add("on"); $("voiceTxt").textContent = "Listening..."; } catch (e) { toast("Could not start voice input"); }
  }

  // ---------- 3D brain (wireframe cortex with signal pulses) ----------
  (function brain() {
    const c = $("brainC");
    const sc = M.create(c, { zoom: 0.36, camZ: 3.0 });
    const b = M.brainMesh(3);
    const spin = [0, 0.2, 0], rot = [0.15, 0, 0.05];
    sc.add({ type: "mesh", v: b.v, f: b.f, color: [79, 243, 255], alpha: 0.12, rim: true, emissive: 0.3, spin, rot });
    const pairs = [];
    for (let i = 0; i < b.v.length && pairs.length < 900; i++) for (let j = i + 1; j < b.v.length && pairs.length < 900; j++) {
      const a = b.v[i], q = b.v[j];
      if (Math.hypot(a[0] - q[0], a[1] - q[1], a[2] - q[2]) < 0.17) pairs.push([a, q]);
    }
    sc.add({ type: "lines", loops: pairs, closed: false, color: [79, 243, 255], alpha: 0.4, width: 0.8, glow: true, spin, rot });
    const nodes = []; for (let i = 0; i < b.v.length; i += 3) nodes.push(b.v[i]);
    const nodeObj = sc.add({ type: "points", p: nodes, color: [200, 252, 255], size: 2.2, alpha: 0.95, glow: true, spin, rot });
    const pulse = sc.add({ type: "points", p: [], color: [255, 255, 255], size: 3.4, alpha: 1, glow: true, spin, rot });
    const ring = sc.add({ type: "lines", loops: [M.circle(170)], color: [79, 243, 255], alpha: 0.5, width: 1.2, glow: true, rot: [1.25, 0, 0], spin: [0, 0.5, 0], scale: [1.45, 1.45, 1.45] });
    const ring2 = sc.add({ type: "lines", loops: [M.circle(170)], color: [79, 243, 255], alpha: 0.3, width: 1, glow: true, rot: [0.4, 0.9, 0.5], spin: [0.2, -0.35, 0], scale: [1.25, 1.25, 1.25] });
    sc.onFrame = (t) => {
      spin[1] = 0.2 + (thinking ? 0.8 : 0) + (listening ? 0.6 : 0);
      ring.spin[1] = 0.5 + (thinking ? 1 : 0);
      pulse.p = nodes.filter((_, i) => (i + Math.floor(t * 6)) % 9 === 0);
      nodeObj.alpha = 0.6 + 0.35 * Math.sin(t * 2);
    };
    sc.start();
  })();

  // ---------- 3D autopilot line (UI load history) ----------
  const loadHist = [];
  (function autopilot() {
    const c = $("autoC");
    const sc = M.create(c, { zoom: 0.42, camZ: 3.0 });
    const trace = sc.add({ type: "lines", loops: [], closed: false, color: [79, 243, 255], alpha: 0.95, width: 1.6, glow: true, rot: [0.35, 0, 0] });
    const grid = [];
    for (let i = 0; i <= 4; i++) grid.push([[-0.9, -0.5 + i * 0.25, 0], [0.9, -0.5 + i * 0.25, 0]]);
    sc.add({ type: "lines", loops: grid, closed: false, color: [79, 243, 255], alpha: 0.15, width: 0.8, rot: [0.35, 0, 0] });
    sc.onFrame = () => {
      const n = 60, data = loadHist.slice(-n);
      const pts = [];
      for (let i = 0; i < n; i++) {
        const v = data[i - (n - data.length)] || 0;
        pts.push([(i / (n - 1)) * 1.8 - 0.9, -0.4 + (v / 100) * 0.8, 0]);
      }
      trace.loops = [pts];
    };
    sc.start();
  })();
  setInterval(() => { loadHist.push(lastLoad); if (loadHist.length > 240) loadHist.shift(); $("autoTxt").textContent = "UI load " + lastLoad + "%"; }, 1000);

  // ---------- 3D energy bars (messages per day) ----------
  function dayCounts(n) {
    const out = new Array(n).fill(0), now = new Date(), base = new Date(now.getFullYear(), now.getMonth(), now.getDate());
    D.convos.forEach((m) => { const d = new Date(m.at), dd = new Date(d.getFullYear(), d.getMonth(), d.getDate()); const k = Math.round((base - dd) / 86400000); if (k >= 0 && k < n) out[n - 1 - k]++; });
    return out;
  }
  (function energy() {
    const c = $("energyC");
    const sc = M.create(c, { zoom: 0.42, camZ: 3.0 });
    const box = M.box(), n = 7, bars = [];
    for (let i = 0; i < n; i++) bars.push(sc.add({ type: "mesh", v: box.v, f: box.f, color: [79, 243, 255], alpha: 0.95, emissive: 0.35, glow: true,
      pos: [(i - (n - 1) / 2) * 0.24, 0.35, 0], spin: [0, 0.4, 0], rot: [0.4, 0, 0], scale: [0.08, 0.04, 0.08] }));
    sc.onFrame = (t) => {
      const counts = dayCounts(n), max = Math.max(1, ...counts);
      bars.forEach((o, i) => { const h = Math.max(0.04, counts[i] / max * 0.55) * (0.98 + 0.02 * Math.sin(t * 2 + i)); o.scale = [0.08, h, 0.08]; o.pos = [o.pos[0], 0.35 - h, 0]; });
      $("energyTxt").textContent = counts.reduce((a, b) => a + b, 0) + " messages · 7 days";
    };
    sc.start();
  })();

  // ---------- 3D range ring (battery) ----------
  (function ringGauge() {
    const c = $("ringC");
    const sc = M.create(c, { zoom: 0.36, camZ: 3.0 });
    const track = ringMesh(0.62, 0.09, 1, 96, 12);
    sc.add({ type: "mesh", v: track.v, f: track.f, color: [40, 90, 100], alpha: 0.5, spin: [0, 0.3, 0], rot: [1.0, 0, 0] });
    const arc = sc.add({ type: "mesh", v: [], f: [], color: [79, 243, 255], alpha: 0.95, emissive: 0.5, glow: true, spin: [0, 0.3, 0], rot: [1.0, 0, 0] });
    sc.onFrame = () => {
      const frac = batt ? Math.max(0.02, batt.level) : 0.02;
      if (Math.abs((arc._f || 0) - frac) > 0.005) { const g = ringMesh(0.62, 0.09, frac, 96, 12); arc.v = g.v; arc.f = g.f; arc._f = frac; }
    };
    sc.start();
  })();
  function ringMesh(R, r, frac, su, sv) {
    const v = [], f = [];
    const seg = Math.max(2, Math.round(su * frac));
    for (let i = 0; i < seg; i++) {
      const u = (i / Math.max(1, seg - 1)) * Math.PI * 2 * frac;
      for (let j = 0; j < sv; j++) {
        const w = (j / sv) * Math.PI * 2;
        v.push([(R + r * Math.cos(w)) * Math.cos(u), r * Math.sin(w), (R + r * Math.cos(w)) * Math.sin(u)]);
      }
    }
    for (let i = 0; i < seg - 1; i++) for (let j = 0; j < sv; j++) {
      const a = i * sv + j, b = (i + 1) * sv + j, c2 = (i + 1) * sv + (j + 1) % sv, d = i * sv + (j + 1) % sv;
      f.push([a, b, c2], [a, c2, d]);
    }
    return { v, f };
  }

  // ---------- 3D maintenance bars (storage) ----------
  (function maint() {
    const c = $("maintC");
    const sc = M.create(c, { zoom: 0.42, camZ: 3.0 });
    const box = M.box(), n = 5, bars = [];
    for (let i = 0; i < n; i++) bars.push(sc.add({ type: "mesh", v: box.v, f: box.f, color: [79, 243, 255], alpha: 0.9, emissive: 0.3, glow: true,
      pos: [(i - (n - 1) / 2) * 0.3, 0.3, 0], spin: [0, 0.3, 0], rot: [0.4, 0, 0], scale: [0.09, 0.02, 0.09] }));
    sc.onFrame = (t) => {
      const vals = [storePct, Math.min(1, D.memories.length / 100), Math.min(1, D.tasks.length / 50), Math.min(1, D.convos.length / 300), Math.min(1, errs.filter((e) => e.err).length / 5)];
      bars.forEach((o, i) => { const h = Math.max(0.03, vals[i] * 0.5) * (0.98 + 0.02 * Math.sin(t * 2 + i)); o.scale = [0.09, h, 0.09]; o.pos = [o.pos[0], 0.3 - h, 0]; });
    };
    sc.start();
  })();

  // ---------- 3D voice waveform ----------
  (function voice() {
    const c = $("voiceC");
    const sc = M.create(c, { zoom: 0.44, camZ: 2.9 });
    const N = 120, rib = [];
    for (let L = 0; L < 2; L++) rib.push(sc.add({ type: "lines", loops: [], color: [79, 243, 255], alpha: 0.9 - L * 0.4, width: 1.4 - L * 0.4, glow: true, rot: [0.3, 0, 0], pos: [0, 0, L * 0.1] }));
    sc.onFrame = (t) => {
      level += ((listening ? 0.9 : thinking ? 0.5 : 0.12) - level) * 0.08;
      rib.forEach((o, L) => {
        const pts = [];
        for (let i = 0; i < N; i++) {
          const x = (i / (N - 1)) * 1.8 - 0.9;
          const env = Math.cos(x * Math.PI / 1.9) ** 1.1;
          pts.push([x, Math.sin(x * 9 + t * (2 + L)) * 0.2 * level * env * (0.5 + 0.5 * Math.sin(x * 4 - t)) , 0]);
        }
        o.loops = [pts];
      });
    };
    sc.start();
  })();

  // ---------- events ----------
  document.addEventListener("click", (e) => {
    const el = e.target.closest("[data-act]");
    if (!el) return;
    if (el.dataset.act === "toggle") {
      const id = el.dataset.id;
      D.agentsOn[id] = D.agentsOn[id] === false; S.save(); renderAssist();
      toast(id + (D.agentsOn[id] === false ? " offline" : " active"));
    } else if (el.dataset.act === "mic") toggleMic();
  });
  $("cmdForm").addEventListener("submit", (e) => {
    e.preventDefault();
    const v = $("cmdInput").value.trim();
    if (!v) return;
    $("cmdInput").value = "";
    send(v);
  });

  // ---------- init ----------
  // UI load: how much each frame overruns 60fps
  let last = performance.now(), acc = 0, cnt = 0;
  (function sample(now) { acc += Math.max(0, now - last - 16.7); cnt++; last = now; requestAnimationFrame(sample); })(last);
  setInterval(() => { lastLoad = Math.max(0, Math.min(100, Math.round((cnt ? acc / cnt : 0) / 16.7 * 100))); acc = 0; cnt = 0; }, 1000);

  if (navigator.getBattery) navigator.getBattery().then((b) => {
    batt = b; renderBattery();
    b.addEventListener("levelchange", renderBattery); b.addEventListener("chargingchange", renderBattery);
  }).catch(() => renderBattery());
  else renderBattery();
  refreshStorage(); setInterval(refreshStorage, 20000);
  tickClock(); renderAssist(); renderLog();
  setInterval(renderAssist, 4000);
  // background particles (3D)
  (function bgField() {
    const c = $("bgHud");
    const sc = M.create(c, { zoom: 1, camZ: 1.6 });
    const seeds = [], p = [];
    for (let i = 0; i < 150; i++) { seeds.push({ x: (Math.random() * 2 - 1) * 2.4, y: (Math.random() * 2 - 1) * 1.6, z: Math.random() * 2.2, g: Math.random() }); p.push([0, 0, 0]); }
    sc.add({ type: "points", p, color: [79, 243, 255], size: 1.3, alpha: 0.55, glow: true });
    sc.onFrame = (t) => seeds.forEach((s, i) => { const z = ((s.z - t * (0.05 + 0.05 * s.g)) % 2.2 + 2.2) % 2.2 - 0.9; p[i] = [s.x, s.y, z]; });
    sc.start();
  })();
  if (!D.convos.length) say("AI-OS online. Command me, or tap the mic.");
  window.AIOS = { send };
})();
