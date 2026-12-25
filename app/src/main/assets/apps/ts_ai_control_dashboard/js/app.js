/* AI Control Dashboard: every card is backed by real data.
   System status = UI load; RAM = JS heap; battery = device battery; voice = microphone level;
   chat = assistant; personalization = settings; automation = tasks; insights = counts. */
(function () {
  const AG = window.AG, S = window.STORE, D = S.data, M = window.M3;
  const $ = (id) => document.getElementById(id);
  const esc = (s) => String(s == null ? "" : s).replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
  const SR = window.SpeechRecognition || window.webkitSpeechRecognition;
  const SYSTEM = "তুমি একটি নিয়ন্ত্রণ ড্যাশবোর্ডের এআই সহকারী। স্পষ্টভাবে ও সংক্ষেপে উত্তর দাও।";
  if (!D.settings.lang) D.settings.lang = "en-US";

  const defaultChat = async () => { throw new Error("AI connection is not set up yet"); };
  AG.provider.chat = defaultChat;
  AG.setChat = (fn) => { AG.provider.chat = fn; };

  let thinking = false, listening = false, rec = null, live = "", level = 0, batt = null, cpu = 0, audioCtx = null, analyser = null, freq = null, stream = null;

  let toastT;
  function toast(msg) { const t = $("toast"); t.textContent = msg; t.classList.add("show"); clearTimeout(toastT); toastT = setTimeout(() => t.classList.remove("show"), 2600); }
  function speak(text) {
    if (!("speechSynthesis" in window) || !D.settings.speak) return;
    speechSynthesis.cancel();
    const u = new SpeechSynthesisUtterance(text); u.lang = D.settings.lang; u.rate = D.settings.rate || 1; speechSynthesis.speak(u);
  }

  // ---------- chat ----------
  function addMsg(role, text) {
    D.convos.push({ role, text, at: Date.now() });
    if (D.convos.length > 300) D.convos.shift();
    S.save(); renderThread(); renderInsights();
    if (role === "ai") { $("voiceTxt").textContent = text.slice(0, 90); speak(text); }
  }
  function renderThread() {
    const box = $("thread");
    box.innerHTML = D.convos.slice(-40).map((m) => m.role === "user" ? '<div class="bu">' + esc(m.text) + "</div>"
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
  AG.on("notify", (m) => { toast(m); addMsg("sys", m); });
  $("chatForm").addEventListener("submit", (e) => { e.preventDefault(); const v = $("chatInput").value.trim(); if (!v) return; $("chatInput").value = ""; send(v); });

  // ---------- automation tasks (real tasks; toggle = done) ----------
  function renderTasks() {
    $("taskList").innerHTML = D.tasks.length ? D.tasks.slice().reverse().map((t) => '<div class="li ' + (t.done ? "done" : "") + '"><span>' + esc(t.title) +
      '</span><button class="tg ' + (t.done ? "" : "on") + '" data-act="task" data-id="' + t.id + '" aria-label="toggle"><i></i></button></div>').join("")
      : '<div class="li"><span>No tasks yet</span></div>';
  }
  $("taskForm").addEventListener("submit", (e) => {
    e.preventDefault();
    const v = new FormData(e.target).get("t").trim(); if (!v) return;
    D.tasks.push({ id: S.uid(), title: v, due: "", done: false, notified: false, at: Date.now() });
    S.save(); e.target.reset(); renderTasks(); renderInsights(); toast("Task added");
  });

  // ---------- personalization (real settings) ----------
  function renderSettings() {
    $("rate").value = D.settings.rate || 1;
    $("rateTxt").textContent = (+($("rate").value)).toFixed(1);
    $("speakTog").checked = !!D.settings.speak;
    $("langSel").value = D.settings.lang;
  }
  $("rate").addEventListener("input", (e) => { D.settings.rate = Number(e.target.value); $("rateTxt").textContent = Number(e.target.value).toFixed(1); S.save(); });
  $("speakTog").addEventListener("change", (e) => { D.settings.speak = e.target.checked; S.save(); });
  $("langSel").addEventListener("change", (e) => { D.settings.lang = e.target.value; S.save(); toast("Language set"); });

  // ---------- insights ----------
  function renderInsights() {
    $("memTxt").textContent = D.memories.length;
    $("msgTxt").textContent = D.convos.length;
  }
  (function insightBars() {
    const c = $("bars");
    c.innerHTML = [0, 1, 2, 3, 4].map(() => "<div></div>").join("");
    setInterval(() => {
      const vals = [D.tasks.length, D.tasks.filter((t) => t.done).length, D.memories.length, D.convos.length, D.convos.filter((m) => m.role === "user").length];
      const max = Math.max(1, ...vals);
      [...c.children].forEach((d, i) => { d.style.height = Math.max(8, vals[i] / max * 100) + "%"; });
    }, 1500);
  })();

  // ---------- system status: UI load, RAM, battery ----------
  let last = performance.now(), acc = 0, cnt = 0;
  (function sample(now) { acc += Math.max(0, now - last - 16.7); cnt++; last = now; requestAnimationFrame(sample); })(last);
  const rings = {};
  function torus(R, r, frac, su, sv) {
    const v = [], f = [], seg = Math.max(2, Math.round(su * frac));
    for (let i = 0; i < seg; i++) {
      const u = (i / Math.max(1, seg - 1)) * Math.PI * 2 * frac;
      for (let j = 0; j < sv; j++) { const w = (j / sv) * Math.PI * 2; v.push([(R + r * Math.cos(w)) * Math.cos(u), r * Math.sin(w), (R + r * Math.cos(w)) * Math.sin(u)]); }
    }
    for (let i = 0; i < seg - 1; i++) for (let j = 0; j < sv; j++) {
      const a = i * sv + j, b = (i + 1) * sv + j, c = (i + 1) * sv + (j + 1) % sv, d = i * sv + (j + 1) % sv;
      f.push([a, b, c], [a, c, d]);
    }
    return { v, f };
  }
  function drawRing(canvas, pct) {
    if (!rings[canvas.id]) {
      const sc = M.create(canvas, { zoom: 0.4, camZ: 3.0 });
      const base = torus(0.62, 0.1, 1, 96, 12);
      sc.add({ type: "mesh", v: base.v, f: base.f, color: [40, 90, 130], alpha: 0.5, spin: [0, 0.3, 0], rot: [1.0, 0, 0] });
      const arc = sc.add({ type: "mesh", v: [], f: [], color: [111, 227, 255], alpha: 0.95, emissive: 0.5, glow: true, spin: [0, 0.3, 0], rot: [1.0, 0, 0] });
      rings[canvas.id] = { arc, f: -1 };
      sc.start();
    }
    const r = rings[canvas.id], frac = Math.max(0.02, Math.min(1, pct / 100));
    if (Math.abs(r.f - frac) > 0.005) { const g = torus(0.62, 0.1, frac, 96, 12); r.arc.v = g.v; r.arc.f = g.f; r.f = frac; }
  }
  setInterval(() => {
    cpu = Math.max(0, Math.min(100, Math.round((cnt ? acc / cnt : 0) / 16.7 * 100))); acc = 0; cnt = 0;
    const ram = performance.memory ? Math.round(performance.memory.usedJSHeapSize / performance.memory.jsHeapSizeLimit * 100) : null;
    const bp = batt ? Math.round(batt.level * 100) : null;
    $("cpuTxt").textContent = cpu + "%";
    $("batTxt").textContent = bp == null ? "N/A" : bp + "%";
    $("sysTxt").textContent = cpu + "%";
    $("ramTxt").textContent = ram == null ? "not available" : ram + "% of JS heap";
    drawRing($("sysC"), cpu);
    if (ram != null) drawRing($("ramC"), ram);
  }, 1000);
  if (navigator.getBattery) navigator.getBattery().then((b) => { batt = b; b.addEventListener("levelchange", () => {}); }).catch(() => {});

  // ---------- voice waveform (3D ribbon) and mic level ----------
  async function startMic() {
    try {
      stream = await navigator.mediaDevices.getUserMedia({ audio: true });
      audioCtx = new (window.AudioContext || window.webkitAudioContext)();
      analyser = audioCtx.createAnalyser(); analyser.fftSize = 256; audioCtx.createMediaStreamSource(stream).connect(analyser);
      freq = new Uint8Array(analyser.frequencyBinCount);
    } catch (e) { analyser = null; }
  }
  function stopMic() { if (stream) stream.getTracks().forEach((t) => t.stop()); stream = null; if (audioCtx) { try { audioCtx.close(); } catch (e) {} } audioCtx = null; analyser = null; }
  function micLevel() { if (!analyser) return 0; analyser.getByteFrequencyData(freq); let s = 0; for (let i = 0; i < freq.length; i++) s += freq[i]; return s / (freq.length * 255); }
  async function toggleMic() {
    if (!SR) { toast("Voice input is not available on this device"); return; }
    if (listening) { try { rec && rec.stop(); } catch (e) {} listening = false; $("micBtn").classList.remove("on"); stopMic(); return; }
    await startMic();
    rec = new SR(); rec.lang = D.settings.lang; rec.interimResults = true; live = "";
    rec.onresult = (e) => { live = Array.from(e.results).map((r) => r[0].transcript).join(" "); $("voiceTxt").textContent = live || "Listening…"; };
    rec.onend = () => { listening = false; $("micBtn").classList.remove("on"); stopMic(); const t = live.trim(); live = ""; if (t) send(t); else $("voiceTxt").textContent = "Tap to speak"; };
    rec.onerror = () => { listening = false; $("micBtn").classList.remove("on"); stopMic(); };
    try { rec.start(); listening = true; $("micBtn").classList.add("on"); $("voiceTxt").textContent = "Listening…"; } catch (e) { toast("Could not start voice input"); stopMic(); }
  }
  document.addEventListener("click", (e) => {
    const el = e.target.closest("[data-act]"); if (!el) return;
    if (el.dataset.act === "mic") toggleMic();
    else if (el.dataset.act === "task") { const t = D.tasks.find((x) => x.id === el.dataset.id); if (t) { t.done = !t.done; S.save(); renderTasks(); renderInsights(); } }
    else if (el.dataset.act === "notify") toast("Open tasks: " + D.tasks.filter((t) => !t.done).length);
  });
  (function wave() {
    const c = $("voiceC");
    const sc = M.create(c, { zoom: 0.44, camZ: 2.8 });
    const N = 140, rib = [];
    for (let L = 0; L < 2; L++) rib.push(sc.add({ type: "lines", loops: [], color: [111, 227, 255], alpha: 0.95 - L * 0.4, width: 1.5 - L * 0.5, glow: true, rot: [0.35, 0, 0], pos: [0, 0, L * 0.12] }));
    sc.onFrame = (t) => {
      const mic = micLevel();
      const target = listening ? Math.max(0.3, mic * 1.6) : thinking ? 0.4 : 0.1;
      level += (target - level) * 0.1;
      rib.forEach((o, L) => {
        const pts = [];
        for (let i = 0; i < N; i++) {
          const x = (i / (N - 1)) * 2 - 1, env = Math.cos(x * Math.PI / 2) ** 1.3;
          pts.push([x, Math.sin(x * (7 + L) + t * (2 + L)) * 0.45 * level * env, 0]);
        }
        o.loops = [pts];
      });
    };
    sc.start();
  })();

  // ---------- background grid (3D perspective floor) ----------
  (function floor() {
    const c = $("grid");
    const sc = M.create(c, { zoom: 0.9, camZ: 2.2 });
    const lines = [];
    for (let i = -10; i <= 10; i++) lines.push([[i * 0.22, 0.9, -2], [i * 0.22, 0.9, 2]]);
    for (let j = 0; j < 12; j++) { const z = -2 + j * 0.36; lines.push([[-2.4, 0.9, z], [2.4, 0.9, z]]); }
    sc.add({ type: "lines", loops: lines, closed: false, color: [58, 166, 255], alpha: 0.14, width: 1, rot: [0.4, 0, 0] });
    sc.onFrame = (t) => {};
    sc.start();
  })();

  function tickClock() { $("clock").textContent = new Date().toLocaleTimeString("en-GB", { hour: "2-digit", minute: "2-digit" }); }
  tickClock(); setInterval(tickClock, 15000);
  renderTasks(); renderSettings(); renderInsights(); renderThread();
  if (!D.convos.length) addMsg("ai", "Control dashboard online. Use the voice card or the chat.");
  window.CONTROL = { send };
})();
