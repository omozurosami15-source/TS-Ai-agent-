/* Neon voice assistant: a 3D waveform that reacts to the microphone, a rotating 3D core,
   a night-city backdrop, live counters from real data, a transcript, and chat with commands. */
(function () {
  const AG = window.AG, S = window.STORE, D = S.data, M = window.M3;
  const $ = (id) => document.getElementById(id);
  const esc = (s) => String(s == null ? "" : s).replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
  const SR = window.SpeechRecognition || window.webkitSpeechRecognition;
  const SYSTEM = "তুমি একটি ভয়েস এআই সহকারী। স্পষ্টভাবে ও সংক্ষেপে উত্তর দাও।";

  const defaultChat = async () => { throw new Error("AI connection is not set up yet"); };
  AG.provider.chat = defaultChat;
  AG.setChat = (fn) => { AG.provider.chat = fn; };

  let listening = false, rec = null, live = "", thinking = false, speaking = false, level = 0, audioCtx = null, analyser = null, freq = null, stream = null;
  let streamPct = 0;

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
    S.save(); renderThread(); renderCounters();
    if (role === "ai") { $("trTxt").textContent = text; speak(text); }
  }
  function renderThread() {
    const box = $("thread");
    const near = box.scrollHeight - box.scrollTop - box.clientHeight < 90;
    box.innerHTML = D.convos.slice(-80).map((m) => m.role === "user" ? '<div class="bu">' + esc(m.text) + "</div>"
      : m.role === "ai" ? '<div class="ba">' + esc(m.text) + "</div>" : '<div class="bs">' + esc(m.text) + "</div>").join("") +
      (thinking ? '<div class="bs">Thinking…</div>' : "");
    if (near || thinking) box.scrollTop = box.scrollHeight;
  }
  function runTask(text) {
    const task = AG.parse(text);
    if (task.type === "note") { D.memories.unshift({ id: S.uid(), text: task.text, tags: [], src: "note", at: Date.now() }); S.save(); }
    AG.enqueue(task);
    addMsg("sys", "Started: " + task.title);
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
    const text = (raw || "").trim();
    if (!text) return;
    addMsg("user", text);
    const task = AG.parse(text);
    if (task.type !== "ai") { runTask(text); return; }
    askAI(text);
  }
  AG.on("notify", (m) => { toast(m); addMsg("sys", m); });
  AG.on("log", () => renderCounters());

  // ---------- counters & stream bar ----------
  function renderCounters() {
    $("ndTxt").textContent = D.memories.length;
    $("msgTxt").textContent = D.convos.length;
    $("taskTxt").textContent = D.tasks.filter((t) => !t.done).length;
  }
  function renderStream() {
    const online = navigator.onLine;
    $("streamTxt").textContent = online ? (listening ? "LISTENING" : "CONNECTED") : "OFFLINE";
    $("stTxt").textContent = listening ? "LISTENING" : thinking ? "THINKING" : "ACTIVE";
    $("streamBar").style.width = (listening ? 90 : thinking ? 60 : 100) + "%";
  }

  // ---------- microphone level (real audio when permitted) ----------
  async function startMic() {
    try {
      stream = await navigator.mediaDevices.getUserMedia({ audio: true });
      audioCtx = new (window.AudioContext || window.webkitAudioContext)();
      const src = audioCtx.createMediaStreamSource(stream);
      analyser = audioCtx.createAnalyser(); analyser.fftSize = 256; src.connect(analyser);
      freq = new Uint8Array(analyser.frequencyBinCount);
    } catch (e) { analyser = null; }
  }
  function stopMic() {
    if (stream) stream.getTracks().forEach((t) => t.stop());
    stream = null; if (audioCtx) { try { audioCtx.close(); } catch (e) {} } audioCtx = null; analyser = null;
  }
  function micLevel() {
    if (!analyser) return 0;
    analyser.getByteFrequencyData(freq);
    let s = 0; for (let i = 0; i < freq.length; i++) s += freq[i];
    return s / (freq.length * 255);
  }

  // ---------- voice ----------
  function setListening(v) { listening = v; $("micBtn").classList.toggle("on", v); renderStream(); }
  async function toggleMic() {
    if (!SR) { toast("Voice input is not available on this device"); return; }
    if (listening) { try { rec && rec.stop(); } catch (e) {} setListening(false); stopMic(); return; }
    await startMic();
    rec = new SR(); rec.lang = D.settings.lang || "en-US"; rec.interimResults = true; live = "";
    rec.onresult = (e) => { live = Array.from(e.results).map((r) => r[0].transcript).join(" "); $("trTxt").textContent = live || "Listening…"; };
    rec.onend = () => { setListening(false); stopMic(); const t = live.trim(); live = ""; if (t) { openSheet(); send(t); } else $("trTxt").textContent = "Waiting for your voice…"; };
    rec.onerror = () => { setListening(false); stopMic(); };
    try { rec.start(); setListening(true); $("trTxt").textContent = "Listening…"; } catch (e) { toast("Could not start voice input"); stopMic(); }
  }

  // ---------- sheets ----------
  function openSheet() { $("sheet").hidden = false; renderThread(); setTimeout(() => $("chatInput").focus(), 300); }
  function closeSheet() { $("sheet").hidden = true; }

  // ---------- 3D waveform (ribbons; height from the microphone) ----------
  (function wave() {
    const c = $("waveC");
    const sc = M.create(c, { zoom: 0.46, camZ: 2.8 });
    const N = 200, ribs = [];
    const cols = [[95, 243, 255], [255, 95, 210], [160, 120, 255]];
    for (let L = 0; L < 3; L++) ribs.push(sc.add({ type: "lines", loops: [], color: cols[L], alpha: 0.9 - L * 0.2, width: 1.5 - L * 0.3, glow: true,
      pos: [0, 0, (L - 1) * 0.16], rot: [0.5, 0, 0], spin: [0, 0.08 + L * 0.03, 0] }));
    sc.onFrame = (t) => {
      const mic = micLevel();
      const target = listening ? Math.max(0.35, mic * 1.6) : thinking ? 0.45 : speaking ? 0.55 : 0.16;
      level += (target - level) * 0.1;
      ribs.forEach((o, L) => {
        const up = [], dn = [];
        for (let i = 0; i < N; i++) {
          const x = (i / (N - 1)) * 2 - 1;
          const env = Math.cos(x * Math.PI / 2) ** 1.5;
          const v = Math.sin(x * (6 + L) + t * (1.8 + L * 0.4)) * 0.5 + 0.5;
          const y = (0.04 + level * 0.46 * v) * env * (1 - L * 0.15);
          up.push([x, -y, 0]); dn.push([x, y * 0.85, 0]);
        }
        o.loops = [up, dn];
      });
    };
    sc.start();
  })();

  // ---------- 3D rotating core ----------
  (function core() {
    const c = $("coreC");
    const sc = M.create(c, { zoom: 0.4, camZ: 3.0 });
    const s = M.icosphere(2);
    const spin = [0, 0.4, 0], rot = [0.3, 0, 0.1];
    const body = sc.add({ type: "mesh", v: s.v, f: s.f, color: [255, 95, 210], alpha: 0.2, rim: true, emissive: 0.45, spin, rot });
    const pts = sc.add({ type: "points", p: s.v.filter((_, i) => i % 3 === 0), color: [200, 240, 255], size: 1.8, alpha: 0.9, glow: true, spin, rot });
    const r1 = sc.add({ type: "lines", loops: [M.circle(140)], color: [95, 243, 255], alpha: 0.7, width: 1.2, glow: true, rot: [1.2, 0, 0], spin: [0, 0.8, 0], scale: [1.35, 1.35, 1.35] });
    const r2 = sc.add({ type: "lines", loops: [M.circle(140)], color: [255, 95, 210], alpha: 0.5, width: 1, glow: true, rot: [0.4, 0.9, 0.3], spin: [0.3, -0.6, 0], scale: [1.2, 1.2, 1.2] });
    sc.onFrame = (t) => {
      const sp = listening ? 2.4 : thinking ? 1.6 : 0.4;
      spin[1] = 0.4 * (sp / 0.4) * 0.5 + 0.2;
      r1.spin[1] = 0.8 * (1 + level * 2); r2.spin[1] = -0.6 * (1 + level);
      const k = 1 + level * 0.25 * Math.sin(t * 6);
      body.scale = [k, k, k]; pts.scale = [k, k, k];
      body.alpha = listening ? 0.32 : 0.2;
    };
    sc.start();
  })();

  // ---------- 3D night city (starfield with a drifting skyline grid) ----------
  (function city() {
    const c = $("city");
    const sc = M.create(c, { zoom: 1, camZ: 1.8 });
    const seeds = [], p = [];
    for (let i = 0; i < 220; i++) { seeds.push({ x: (Math.random() * 2 - 1) * 2.6, y: (Math.random() * 1 - 0.7), z: Math.random() * 2.4, g: Math.random() }); p.push([0, 0, 0]); }
    sc.add({ type: "points", p, color: [200, 230, 255], size: 1.2, alpha: 0.6, glow: true });
    const grid = [];
    for (let i = -8; i <= 8; i++) grid.push([[i * 0.28, 0.55, -1.2], [i * 0.28 * 2.2, 1.6, 1.8]]);
    sc.add({ type: "lines", loops: grid, closed: false, color: [255, 95, 210], alpha: 0.12, width: 1, rot: [0, 0, 0] });
    sc.onFrame = (t) => seeds.forEach((s, i) => { const z = ((s.z - t * (0.05 + 0.05 * s.g)) % 2.4 + 2.4) % 2.4 - 1.0; p[i] = [s.x, s.y, z]; });
    sc.start();
  })();

  // ---------- events ----------
  document.addEventListener("click", (e) => {
    const el = e.target.closest("[data-act]");
    if (!el) return;
    switch (el.dataset.act) {
      case "mic": toggleMic(); break;
      case "sheet-chat": openSheet(); break;
      case "sheet-close": closeSheet(); break;
      case "brief": {
        const today = new Date(), ds = today.getFullYear() + "-" + String(today.getMonth() + 1).padStart(2, "0") + "-" + String(today.getDate()).padStart(2, "0");
        const due = D.tasks.filter((t) => !t.done && (t.due || "").slice(0, 10) === ds).length;
        openSheet();
        addMsg("ai", "Briefing: " + due + " task(s) due today, " + D.tasks.filter((t) => !t.done).length + " open in total, " + D.memories.length + " memories.");
        break;
      }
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
  function tickClock() { $("clock").textContent = new Date().toLocaleTimeString("en-GB", { hour: "2-digit", minute: "2-digit" }); }
  tickClock(); setInterval(tickClock, 15000);
  renderCounters(); renderStream(); renderThread();
  setInterval(renderStream, 2000);
  window.addEventListener("online", renderStream); window.addEventListener("offline", renderStream);
  if (!D.convos.length) addMsg("ai", "Ready. Tap the mic to talk, or open the chat.");
  window.NEON = { send };
})();
