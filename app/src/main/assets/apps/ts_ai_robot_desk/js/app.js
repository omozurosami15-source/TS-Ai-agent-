/* AI Robot Desk: a 3D robot face (blinks, reacts to thinking and speaking), server modules that are
   real system states (AI, memory, notes, tasks, engine, voice), a network graph of agents, a memory
   core, and four tools: terminal (commands and chat), notes, voice settings, and tasks. */
(function () {
  const AG = window.AG, S = window.STORE, D = S.data, M = window.M3;
  const $ = (id) => document.getElementById(id);
  const $$ = (s) => Array.from(document.querySelectorAll(s));
  const esc = (s) => String(s == null ? "" : s).replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
  const SR = window.SpeechRecognition || window.webkitSpeechRecognition;
  const SYSTEM = "তুমি একটি রোবট ডেস্কের সহকারী। স্পষ্টভাবে ও সংক্ষেপে উত্তর দাও।";
  const defaultChat = async () => { throw new Error("AI connection is not set up yet"); };
  AG.provider.chat = defaultChat;
  AG.setChat = (fn) => { AG.provider.chat = fn; };

  let thinking = false, speaking = false, listening = false, rec = null, live = "", sheetMode = "";
  let blink = 0, nextBlink = 2;

  let toastT;
  function toast(msg) { const t = $("toast"); t.textContent = msg; t.classList.add("show"); clearTimeout(toastT); toastT = setTimeout(() => t.classList.remove("show"), 2600); }
  function speak(text) {
    if (!("speechSynthesis" in window) || !D.settings.speak) return;
    speechSynthesis.cancel();
    const u = new SpeechSynthesisUtterance(text); u.lang = D.settings.lang; u.rate = D.settings.rate || 1;
    u.onstart = () => { speaking = true; $("say").textContent = text.slice(0, 90); }; u.onend = () => { speaking = false; };
    speechSynthesis.speak(u);
  }

  // ---------- chat ----------
  function addMsg(role, text) {
    D.convos.push({ role, text, at: Date.now() });
    if (D.convos.length > 300) D.convos.shift();
    S.save(); renderSheet();
    if (role === "ai") { $("say").textContent = text.slice(0, 90); speak(text); }
  }
  function runTask(text) {
    const task = AG.parse(text);
    if (task.type === "note") { D.memories.unshift({ id: S.uid(), text: task.text, tags: [], src: "note", at: Date.now() }); S.save(); }
    AG.enqueue(task); addMsg("sys", "Started: " + task.title);
  }
  async function askAI(prompt) {
    thinking = true; renderSheet();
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
  AG.on("notify", (m) => { toast(m); addMsg("sys", m); });

  // ---------- sheets ----------
  function renderSheet() {
    if (!$("sheet").hidden) {
      if (sheetMode === "terminal") {
        const box = $("shBody");
        box.innerHTML = D.convos.slice(-60).map((m) => m.role === "user" ? '<div class="bu">' + esc(m.text) + "</div>"
          : m.role === "ai" ? '<div class="ba">' + esc(m.text) + "</div>" : '<div class="bs">' + esc(m.text) + "</div>").join("") + (thinking ? '<div class="bs">Working…</div>' : "");
        box.scrollTop = box.scrollHeight;
      }
    }
  }
  function openSheet(mode) {
    sheetMode = mode;
    const titles = { terminal: "Terminal", files: "Notes", settings: "Voice", reminders: "Tasks" };
    $("shTitle").textContent = titles[mode];
    $("chatForm").style.display = mode === "terminal" ? "" : "none";
    if (mode === "terminal") renderSheet();
    if (mode === "files") {
      $("shBody").innerHTML = D.memories.length ? D.memories.slice(0, 60).map((m) => '<div class="row">' + esc(m.text) + "<small>" + (m.src || "") + "</small></div>").join("") : '<div class="row">No notes yet. Use note: in the terminal.</div>';
    }
    if (mode === "settings") {
      $("shBody").innerHTML = '<div class="tgl"><span>Speak replies</span><button class="sw ' + (D.settings.speak ? "on" : "") + '" data-set="speak"><i></i></button></div>' +
        '<div class="tgl"><span>Language: ' + esc(D.settings.lang) + '</span><button class="btn2" data-set="lang">Switch</button></div>';
    }
    if (mode === "reminders") {
      $("shBody").innerHTML = D.tasks.length ? D.tasks.slice().reverse().map((t) => '<div class="row ' + (t.done ? "" : "") + '">' + esc(t.title) + "<small>" + (t.done ? "done" : "open") + "</small></div>").join("") : '<div class="row">No tasks yet. Use task: in the terminal.</div>';
    }
    $("sheet").hidden = false;
    if (mode === "terminal") setTimeout(() => $("chatInput").focus(), 300);
  }
  function closeSheet() { $("sheet").hidden = true; sheetMode = ""; }

  // ---------- voice ----------
  function toggleMic() {
    if (!SR) { toast("Voice input is not available on this device"); return; }
    if (listening) { try { rec && rec.stop(); } catch (e) {} listening = false; return; }
    rec = new SR(); rec.lang = D.settings.lang; rec.interimResults = true; live = "";
    rec.onresult = (e) => { live = Array.from(e.results).map((r) => r[0].transcript).join(" "); $("say").textContent = live || "Listening…"; };
    rec.onend = () => { listening = false; const t = live.trim(); live = ""; if (t) send(t); };
    rec.onerror = () => { listening = false; };
    try { rec.start(); listening = true; $("say").textContent = "Listening…"; } catch (e) { toast("Could not start voice input"); }
  }

  // ---------- 3D robot face ----------
  (function face() {
    const c = $("faceC");
    const sc = M.create(c, { zoom: 0.4, camZ: 3.0 });
    const s = M.icosphere(3);
    const spin = [0, 0.25, 0], rot = [0.1, 0, 0];
    const head = sc.add({ type: "mesh", v: s.v, f: s.f, color: [200, 252, 255], alpha: 0.92, emissive: 0.3, spin, rot });
    const eyeL = sc.add({ type: "mesh", v: M.icosphere(1).v, f: M.icosphere(1).f, color: [127, 246, 255], alpha: 1, emissive: 0.9, glow: true, pos: [-0.36, -0.08, 0.84], scale: [0.2, 0.26, 0.12], spin, rot });
    const eyeR = sc.add({ type: "mesh", v: M.icosphere(1).v, f: M.icosphere(1).f, color: [127, 246, 255], alpha: 1, emissive: 0.9, glow: true, pos: [0.36, -0.08, 0.84], scale: [0.2, 0.26, 0.12], spin, rot });
    const ring = sc.add({ type: "lines", loops: [M.circle(150)], color: [127, 246, 255], alpha: 0.6, width: 1.2, glow: true, rot: [1.2, 0, 0], spin: [0, 0.6, 0], scale: [1.4, 1.4, 1.4], pos: [0, 0.9, 0] });
    const mouth = sc.add({ type: "lines", loops: [[[-0.2, 0, 0.9], [0, 0.02, 0.95], [0.2, 0, 0.9]]], closed: false, color: [127, 246, 255], alpha: 0.8, width: 1.5, glow: true, spin, rot });
    sc.onFrame = (t) => {
      spin[1] = 0.25 + (thinking ? 1.2 : 0) + (speaking ? 0.5 : 0);
      ring.spin[1] = 0.6 + (thinking ? 1.6 : 0);
      if (t > nextBlink) { blink = 1; nextBlink = t + 2.5 + Math.random() * 2.5; }
      const b = blink > 0 ? Math.abs(Math.sin(blink * Math.PI)) : 1; blink = blink > 0 ? blink - 0.14 : 0;
      eyeL.scale = [0.2, 0.26 * (0.25 + 0.75 * b), 0.12]; eyeR.scale = [0.2, 0.26 * (0.25 + 0.75 * b), 0.12];
      const open = speaking ? 0.12 + 0.1 * Math.abs(Math.sin(t * 14)) : 0;
      mouth.loops = [[[-0.2, 0, 0.9], [0, 0.02 + open, 0.95], [0.2, 0, 0.9]]];
      const k = 1 + (speaking ? 0.02 : 0.008) * Math.sin(t * 3); head.scale = [k, k, k];
    };
    sc.start();
  })();

  // ---------- modules (real states) ----------
  function renderModules() {
    const onl = (v) => v ? "" : "off";
    const left = [
      ["AI Link", !!AG.provider.chat && AG.provider.chat !== defaultChat, "ready"],
      ["Memory", D.memories.length > 0, D.memories.length + " items"],
      ["Notes", D.memories.length > 0, "saved"],
    ];
    const right = [
      ["Tasks", D.tasks.some((t) => !t.done), D.tasks.filter((t) => !t.done).length + " open"],
      ["Engine", AG.state.failed === 0, AG.state.done + " done"],
      ["Voice", !!SR, SR ? "available" : "none"],
    ];
    const row = (m) => '<div class="m ' + onl(m[1]) + '"><i></i><span>' + m[0] + '</span><small>' + esc(m[2]) + "</small></div>";
    $("modL").innerHTML = left.map(row).join("");
    $("modR").innerHTML = right.map(row).join("");
    $("stateTxt").textContent = thinking ? "Thinking" : speaking ? "Speaking" : listening ? "Listening" : "Ready";
  }

  // ---------- network graph & memory core (3D) ----------
  (function net() {
    const c = $("netC");
    const sc = M.create(c, { zoom: 0.42, camZ: 3.0 });
    const pos = [[-0.7, 0, 0], [0, -0.3, 0.2], [0.7, 0, 0], [0.1, 0.4, -0.1], [-0.2, 0.3, 0.3]];
    const links = [[0, 1], [1, 2], [1, 3], [3, 4], [0, 4], [2, 3]].map(([a, b]) => [pos[a], pos[b]]);
    sc.add({ type: "lines", loops: links, closed: false, color: [127, 246, 255], alpha: 0.6, width: 1, glow: true, rot: [0.3, 0, 0], spin: [0, 0.35, 0] });
    sc.add({ type: "points", p: pos, color: [127, 246, 255], size: 4, alpha: 1, glow: true, rot: [0.3, 0, 0], spin: [0, 0.35, 0] });
    sc.onFrame = () => { $("netTxt").textContent = "agents: " + (D.agentsOn ? 6 : 6) + " · messages " + D.convos.length; };
    sc.start();
  })();
  (function brain() {
    const c = $("brainC");
    const sc = M.create(c, { zoom: 0.36, camZ: 3.0 });
    const b = M.brainMesh(2);
    const spin = [0, 0.3, 0], rot = [0.2, 0, 0];
    const pairs = [];
    for (let i = 0; i < b.v.length && pairs.length < 500; i++) for (let j = i + 1; j < b.v.length && pairs.length < 500; j++) {
      const a = b.v[i], q = b.v[j];
      if (Math.hypot(a[0] - q[0], a[1] - q[1], a[2] - q[2]) < 0.28) pairs.push([a, q]);
    }
    sc.add({ type: "lines", loops: pairs, closed: false, color: [127, 246, 255], alpha: 0.5, width: 0.8, glow: true, spin, rot });
    sc.add({ type: "points", p: b.v, color: [200, 252, 255], size: 1.6, alpha: 0.85, glow: true, spin, rot });
    sc.onFrame = () => { spin[1] = 0.3 + (thinking ? 1 : 0); $("memTxt").textContent = D.memories.length + " memories"; };
    sc.start();
  })();

  // ---------- background ----------
  (function bg() {
    const c = $("bgDesk");
    const sc = M.create(c, { zoom: 1, camZ: 1.7 });
    const seeds = [], p = [];
    for (let i = 0; i < 140; i++) { seeds.push({ x: (Math.random() * 2 - 1) * 2.4, y: (Math.random() * 2 - 1) * 1.6, z: Math.random() * 2.2, g: Math.random() }); p.push([0, 0, 0]); }
    sc.add({ type: "points", p, color: [127, 246, 255], size: 1.2, alpha: 0.45, glow: true });
    sc.onFrame = (t) => seeds.forEach((s, i) => { const z = ((s.z - t * (0.04 + 0.05 * s.g)) % 2.2 + 2.2) % 2.2 - 0.9; p[i] = [s.x, s.y, z]; });
    sc.start();
  })();

  // ---------- events ----------
  document.addEventListener("click", (e) => {
    const el = e.target.closest("[data-act],[data-set]"); if (!el) return;
    if (el.dataset.set === "speak") { D.settings.speak = !D.settings.speak; S.save(); openSheet("settings"); return; }
    if (el.dataset.set === "lang") { D.settings.lang = D.settings.lang === "en-US" ? "bn-BD" : "en-US"; S.save(); openSheet("settings"); return; }
    switch (el.dataset.act) {
      case "talk": openSheet("terminal"); break;
      case "terminal": openSheet("terminal"); break;
      case "files": openSheet("files"); break;
      case "settings": openSheet("settings"); break;
      case "reminders": openSheet("reminders"); break;
      case "close": closeSheet(); break;
    }
  });
  $("sheet").addEventListener("click", (e) => { if (e.target === $("sheet")) closeSheet(); });
  $("chatForm").addEventListener("submit", (e) => { e.preventDefault(); const v = $("chatInput").value.trim(); if (!v) return; $("chatInput").value = ""; send(v); });
  document.querySelector(".center").addEventListener("dblclick", toggleMic);

  function tickClock() { $("clock").textContent = new Date().toLocaleTimeString("en-GB", { hour: "2-digit", minute: "2-digit" }); }
  tickClock(); setInterval(tickClock, 15000);
  setInterval(renderModules, 2000);
  renderModules();
  if (!D.convos.length) addMsg("ai", "Robot desk online. Tap my face to open the terminal.");
  window.DESK = { send, toggleMic };
})();
