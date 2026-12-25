/* Command room: 3D scene, agent network, telemetry, live stream, waveform, console, chat.
   Everything shown is real: engine logs, conversations, memories, tasks, and agent toggles. */
(function () {
  const AG = window.AG, S = window.STORE, D = S.data, M = window.M3;
  const $ = (id) => document.getElementById(id);
  const $$ = (s) => Array.from(document.querySelectorAll(s));
  const esc = (s) => String(s == null ? "" : s).replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
  const SR = window.SpeechRecognition || window.webkitSpeechRecognition;
  const SYSTEM = "তুমি একটি কমান্ড রুমের এআই এজেন্ট। বাংলায়, সংক্ষেপে ও স্পষ্টভাবে উত্তর দাও।";
  const AGENTS = ["Core", "Voice", "Memory", "Routing", "Tasks", "System"];
  if (!D.agentsOn) D.agentsOn = {};

  const defaultChat = async () => { throw new Error("এআই সংযোগ এখনো যুক্ত হয়নি"); };
  AG.provider.chat = defaultChat;
  AG.setChat = (fn) => { AG.provider.chat = fn; };

  let listening = false, rec = null, live = "", thinking = false, speaking = false, level = 0;

  // ---------- toast ----------
  let toastT;
  function toast(msg) {
    const t = $("toast");
    t.textContent = msg; t.classList.add("show");
    clearTimeout(toastT); toastT = setTimeout(() => t.classList.remove("show"), 2600);
  }
  function speak(text) {
    if (!("speechSynthesis" in window) || !D.settings.speak) return;
    speechSynthesis.cancel();
    const u = new SpeechSynthesisUtterance(text);
    u.lang = D.settings.lang; u.rate = D.settings.rate || 1;
    u.onstart = () => { speaking = true; }; u.onend = () => { speaking = false; };
    speechSynthesis.speak(u);
  }

  // ---------- chat ----------
  function addMsg(role, text) {
    D.convos.push({ role, text, at: Date.now() });
    if (D.convos.length > 300) D.convos.shift();
    S.save(); renderThread(); renderTelemetry();
    if (role === "ai") speak(text);
    $("tickTxt").textContent = role === "ai" ? text.slice(0, 120) : $("tickTxt").textContent;
  }
  function renderThread() {
    const box = $("thread");
    const near = box.scrollHeight - box.scrollTop - box.clientHeight < 90;
    box.innerHTML = D.convos.slice(-80).map((m) => m.role === "user" ? '<div class="bu">' + esc(m.text) + "</div>"
      : m.role === "ai" ? '<div class="ba">' + esc(m.text) + "</div>" : '<div class="bs">' + esc(m.text) + "</div>").join("") +
      (thinking ? '<div class="bs">প্রক্রিয়াকরণ চলছে…</div>' : "");
    if (near || thinking) box.scrollTop = box.scrollHeight;
  }
  function runTask(text) {
    const task = AG.parse(text);
    if (task.type === "note") { D.memories.unshift({ id: S.uid(), text: task.text, tags: [], src: "note", at: Date.now() }); S.save(); }
    AG.enqueue(task);
    addMsg("sys", "কাজ শুরু হলো: " + task.title);
  }
  async function askAI(prompt) {
    thinking = true; renderThread();
    try {
      const hist = D.convos.filter((m) => m.role === "user" || m.role === "ai").slice(-10)
        .map((m) => ({ role: m.role === "user" ? "user" : "assistant", content: m.text }));
      const out = await AG.provider.chat([{ role: "system", content: SYSTEM }].concat(hist.slice(0, -1), [{ role: "user", content: prompt }]));
      thinking = false; addMsg("ai", out);
    } catch (e) {
      thinking = false; addMsg("ai", e.message + "। কমান্ড দিতে পারেন: open, note:, remind, agent:");
    }
  }
  function send(raw) {
    const text = (raw || "").trim();
    if (!text) return;
    addMsg("user", text);
    const task = AG.parse(text);
    if (task.type !== "ai") { runTask(text); return; }
    askAI(text);
  }
  function briefing() {
    const today = new Date(); const ds = today.getFullYear() + "-" + String(today.getMonth() + 1).padStart(2, "0") + "-" + String(today.getDate()).padStart(2, "0");
    const due = D.tasks.filter((t) => !t.done && (t.due || "").slice(0, 10) === ds).length;
    const open = D.tasks.filter((t) => !t.done).length;
    openSheet();
    addMsg("ai", "ব্রিফিং: আজ " + due + "টি নির্ধারিত কাজ, মোট খোলা কাজ " + open + "টি, মেমোরি " + D.memories.length + "টি, কথোপকথন " + D.convos.length + "টি।");
  }

  // ---------- live stream ----------
  const stream = [];
  AG.on("log", (e) => {
    stream.unshift({ msg: e.msg || "", err: e.level === "err" });
    if (stream.length > 14) stream.pop();
    $("logList").innerHTML = stream.map((s) => '<div class="ln ' + (s.err ? "err" : "") + '">' + esc(s.msg) + "</div>").join("");
    $("statusTxt").textContent = AG.state.running ? "Working" : "Online";
  });
  AG.on("notify", (m) => { toast(m); addMsg("sys", m); });

  // ---------- telemetry ----------
  function renderTelemetry() {
    $("tTasks").textContent = D.tasks.filter((t) => !t.done).length;
    $("tMem").textContent = D.memories.length;
    const on = AGENTS.filter((a) => D.agentsOn[a] !== false).length;
    $("netFoot").innerHTML = "<span>" + on + "</span> of " + AGENTS.length + " agents online";
  }

  // ---------- voice ----------
  function setListening(v) {
    listening = v;
    $("micBtn").classList.toggle("on", v);
    $("tickTxt").textContent = v ? "শুনছি…" : "Engine online · Awaiting command";
  }
  function toggleMic() {
    if (!SR) { toast("এই ডিভাইসে ভয়েস ইনপুট নেই"); return; }
    if (listening) { try { rec && rec.stop(); } catch (e) {} setListening(false); return; }
    rec = new SR();
    rec.lang = D.settings.lang; rec.interimResults = true; live = "";
    rec.onresult = (e) => { live = Array.from(e.results).map((r) => r[0].transcript).join(" "); $("tickTxt").textContent = live || "শুনছি…"; };
    rec.onend = () => { setListening(false); const t = live.trim(); live = ""; if (t) { openSheet(); send(t); } };
    rec.onerror = () => setListening(false);
    try { rec.start(); setListening(true); } catch (e) { toast("ভয়েস শুরু করা যায়নি"); }
  }

  // ---------- sheets ----------
  function openSheet() { $("sheet").hidden = false; setTimeout(() => $("chatInput").focus(), 300); renderThread(); }
  function closeSheet() { $("sheet").hidden = true; }

  // ---------- 3D: background scene (grid floor, starfield, sphere network, console rings) ----------
  (function scene() {
    const c = $("scene");
    const sc = M.create(c, { zoom: 0.5, camZ: 3.0 });
    const grid = [];
    for (let i = -6; i <= 6; i++) {
      grid.push([[i * 0.25, 0.9, -2.4], [i * 0.25, 0.9, 2.4]]);
      grid.push([[-1.6, 0.9, -2.4 + Math.abs(i) * 0.0 + i * 0.0 + (i + 6) * 0.2], [1.6, 0.9, -2.4 + (i + 6) * 0.2]]);
    }
    sc.add({ type: "lines", loops: grid, closed: false, color: [57, 255, 154], alpha: 0.12, width: 1, rot: [0.5, 0, 0] });
    const s = M.icosphere(2);
    const netSpin = [0, 0.18, 0];
    sc.add({ type: "lines", loops: M.sphereLoops(10), color: [86, 240, 255], alpha: 0.18, width: 1, spin: netSpin, rot: [0.25, 0, 0], scale: [0.7, 0.7, 0.7], pos: [0, -0.1, 0] });
    sc.add({ type: "points", p: s.v.map((p) => [p[0] * 0.7, p[1] * 0.7 - 0.1, p[2] * 0.7]), color: [57, 255, 154], size: 2, alpha: 0.8, glow: true, spin: netSpin, rot: [0.25, 0, 0] });
    const ring = [M.circle(140), M.circle(140)];
    sc.add({ type: "lines", loops: [M.circle(160)], color: [57, 255, 154], alpha: 0.55, width: 1.3, glow: true, pos: [0, 0.95, 0], scale: [0.95, 0.95, 0.95], rot: [0.2, 0, 0] });
    sc.add({ type: "lines", loops: [M.circle(160)], color: [86, 240, 255], alpha: 0.35, width: 1, glow: true, pos: [0, 0.98, 0], scale: [0.7, 0.7, 0.7], spin: [0, -0.4, 0], rot: [0.2, 0, 0] });
    const stars = [], sp = [];
    for (let i = 0; i < 160; i++) { stars.push({ x: (Math.random() * 2 - 1) * 2.4, y: (Math.random() * 2 - 1) * 1.8, z: Math.random() * 2.4, g: Math.random() }); sp.push([0, 0, 0]); }
    sc.add({ type: "points", p: sp, color: [160, 255, 220], size: 1.2, alpha: 0.6, glow: true });
    sc.onFrame = (t) => {
      stars.forEach((st, i) => { const z = ((st.z - t * (0.05 + 0.05 * st.g)) % 2.4 + 2.4) % 2.4 - 1.1; sp[i] = [st.x, st.y, z]; });
      netSpin[1] = 0.18 + 0.1 * Math.sin(t * 0.2);
    };
    sc.start();
  })();

  // ---------- 3D: green waveform band (flowing ribbons; driven by mic level when listening) ----------
  (function wave() {
    const c = $("waveC");
    const sc = M.create(c, { zoom: 0.46, camZ: 2.8 });
    const N = 180, ribs = [];
    for (let L = 0; L < 4; L++) ribs.push(sc.add({ type: "lines", loops: [], color: L % 2 ? [86, 240, 255] : [57, 255, 154], alpha: 0.85 - L * 0.12,
      width: 1.4 - L * 0.2, glow: true, pos: [0, 0, (L - 1.5) * 0.12], rot: [0.35, 0, 0], spin: [0, 0.06 + L * 0.02, 0] }));
    sc.onFrame = (t) => {
      level += ((listening ? 0.9 : speaking ? 0.6 : thinking ? 0.45 : 0.18) - level) * 0.08;
      ribs.forEach((o, L) => {
        const pts = [];
        for (let i = 0; i < N; i++) {
          const x = (i / (N - 1)) * 2.2 - 1.1;
          const env = Math.cos(x * Math.PI / 2.1) ** 1.2;
          const y = Math.sin(x * 7 + t * (1.6 + L * 0.3)) * 0.12 * level * (0.6 + 0.4 * Math.sin(x * 3 - t)) * env + Math.sin(x * 15 - t * 2.2) * 0.02 * env;
          pts.push([x, y, 0]);
        }
        o.loops = [pts];
      });
    };
    sc.start();
  })();

  // ---------- 3D: agent network panel ----------
  (function netPanel() {
    const c = $("netC");
    const sc = M.create(c, { zoom: 0.4, camZ: 3.0 });
    const pos = AGENTS.map((_, i) => { const a = i / AGENTS.length * Math.PI * 2; return [Math.cos(a) * 0.62, Math.sin(a) * 0.5, Math.sin(a * 2) * 0.22]; });
    const links = [];
    for (let i = 0; i < AGENTS.length; i++) for (let j = i + 1; j < AGENTS.length; j++) if ((j - i) % 2 === 1 || j - i === AGENTS.length - 1 || i === 0) links.push([pos[i], pos[j]]);
    const lines = sc.add({ type: "lines", loops: links, closed: false, color: [86, 240, 255], alpha: 0.5, width: 1, glow: true, spin: [0, 0.3, 0], rot: [0.4, 0, 0] });
    const nodes = sc.add({ type: "points", p: pos.concat([[0, 0, 0]]), color: [57, 255, 154], size: 4, alpha: 1, glow: true, spin: [0, 0.3, 0], rot: [0.4, 0, 0] });
    const pulse = sc.add({ type: "points", p: [], color: [200, 255, 230], size: 2.4, alpha: 1, glow: true, spin: [0, 0.3, 0], rot: [0.4, 0, 0] });
    sc.onFrame = (t) => {
      pulse.p = pos.map((p, i) => { const k = ((t * 0.3 + i * 0.16) % 1); return [p[0] * (1 - k), p[1] * (1 - k), p[2] * (1 - k)]; });
      nodes.p = pos.concat([[0, 0, 0]]).map((p, i) => (i < AGENTS.length && D.agentsOn[AGENTS[i]] === false) ? [p[0] * 1.02, p[1] * 1.02, p[2]] : p);
    };
    sc.start();
  })();

  // ---------- 3D: telemetry bars (messages per day, last 6 days) ----------
  (function tele() {
    const c = $("telC");
    const sc = M.create(c, { zoom: 0.42, camZ: 3.0 });
    const box = M.box(), n = 6, bars = [];
    for (let i = 0; i < n; i++) bars.push(sc.add({ type: "mesh", v: box.v, f: box.f, color: [57, 255, 154], alpha: 0.95, emissive: 0.35, glow: true,
      pos: [(i - (n - 1) / 2) * 0.27, 0.35, 0], spin: [0, 0.35, 0], rot: [0.4, 0, 0], scale: [0.085, 0.04, 0.085] }));
    sc.onFrame = (t) => {
      const counts = dayCounts(n), max = Math.max(1, ...counts);
      bars.forEach((o, i) => { const h = Math.max(0.04, counts[i] / max * 0.55) * (0.98 + 0.02 * Math.sin(t * 2 + i)); o.scale = [0.085, h, 0.085]; o.pos = [o.pos[0], 0.35 - h, 0]; });
    };
    sc.start();
  })();
  function dayCounts(n) {
    const out = new Array(n).fill(0), now = new Date(), base = new Date(now.getFullYear(), now.getMonth(), now.getDate());
    D.convos.forEach((m) => { const d = new Date(m.at), dd = new Date(d.getFullYear(), d.getMonth(), d.getDate()); const k = Math.round((base - dd) / 86400000); if (k >= 0 && k < n) out[n - 1 - k]++; });
    return out;
  }

  // ---------- events ----------
  document.addEventListener("click", (e) => {
    const el = e.target.closest("[data-act]");
    if (!el) return;
    switch (el.dataset.act) {
      case "sheet-chat": openSheet(); break;
      case "sheet-close": closeSheet(); break;
      case "brief": briefing(); break;
      case "mic": toggleMic(); break;
      case "sheet-tools": openSheet(); send("note: কমান্ড রুম থেকে একটি নোট"); break;
      case "clear": D.convos = []; S.save(); renderThread(); renderTelemetry(); toast("কথোপকথন মুছে ফেলা হলো"); break;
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
  renderTelemetry(); renderThread();
  setInterval(renderTelemetry, 3000);
  if (!D.convos.length) addMsg("ai", "কমান্ড রুম চালু। মাইক বা Chat থেকে কমান্ড দিন।");
  window.ROOM = { send, briefing };
})();
