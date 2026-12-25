/* Advanced AI Voice Assistant: 3D analytics, live waveform from the microphone,
   call routing to agents, call and AI metrics, team, history, and settings. */
(function () {
  const AG = window.AG, S = window.STORE, D = S.data, M = window.M3;
  const $ = (id) => document.getElementById(id);
  const $$ = (s) => Array.from(document.querySelectorAll(s));
  const ico = (n, c) => AG.icon(n, c || "");
  const esc = (s) => String(s == null ? "" : s).replace(/[&<>"']/g, (c) =>
    ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
  const TAU = Math.PI * 2;
  const SR = window.SpeechRecognition || window.webkitSpeechRecognition;
  const SYSTEM = "তুমি একটি ভয়েস এআই সহকারী। বাংলায়, সংক্ষেপে উত্তর দাও। কল রাউটিং ও টিম সম্পর্কে প্রশ্ন এলে স্পষ্টভাবে বলো।";

  // ---------- data defaults for this app ----------
  if (!D.team) D.team = ["Alexa", "Sam", "Nova"];
  if (!D.teamActive) D.teamActive = D.team[0];
  if (!D.calls) D.calls = [];
  if (!D.perf) D.perf = [];
  if (!D.agentsOn) D.agentsOn = {};
  if (!D.activeAgent) D.activeAgent = "";
  const AGENTS = [
    { id: "A", name: "Agent A", ico: "headset" },
    { id: "B", name: "Agent B", ico: "phone" },
    { id: "C", name: "Agent C", ico: "phone" },
    { id: "D", name: "Agent D", ico: "activity" },
    { id: "TS", name: "Technical Support", ico: "headset" },
    { id: "SL", name: "Sales", ico: "table" },
  ];
  const agentOn = (id) => D.agentsOn[id] !== false;

  // ---------- AI ----------
  const defaultChat = async () => { throw new Error("এআই সংযোগ এখনো যুক্ত হয়নি"); };
  AG.provider.chat = defaultChat;
  AG.setChat = (fn) => { AG.provider.chat = fn; };

  // ---------- toast ----------
  let toastT;
  function toast(msg) {
    const t = $("toast");
    t.textContent = msg; t.classList.add("show");
    clearTimeout(toastT); toastT = setTimeout(() => t.classList.remove("show"), 2800);
  }
  function speak(text) {
    if (!("speechSynthesis" in window) || !D.settings.speak) return;
    speechSynthesis.cancel();
    const u = new SpeechSynthesisUtterance(text);
    u.lang = D.settings.lang; u.rate = D.settings.rate || 1;
    u.onstart = () => { speakingNow = true; };
    u.onend = () => { speakingNow = false; };
    speechSynthesis.speak(u);
  }

  // ---------- conversation ----------
  let speakingNow = false, thinking = false;
  function addMsg(role, text) {
    D.convos.push({ role, text, at: Date.now() });
    if (D.convos.length > 400) D.convos.shift();
    S.save();
    renderHistory(); renderCharts();
    if (role === "ai") speak(text);
  }
  function runTask(text) {
    const task = AG.parse(text);
    if (task.type === "note") {
      D.memories.unshift({ id: S.uid(), text: task.text, tags: [], src: "note", at: Date.now() });
      S.save();
    }
    AG.enqueue(task);
    addMsg("ai", "কাজ শুরু হলো: " + task.title);
  }
  async function askAI(prompt, label) {
    thinking = true;
    const t0 = performance.now();
    try {
      const hist = D.convos.filter((m) => m.role === "user" || m.role === "ai").slice(-10)
        .map((m) => ({ role: m.role === "user" ? "user" : "assistant", content: m.text }));
      const out = await AG.provider.chat([{ role: "system", content: SYSTEM + (label ? " আপনি " + label + " হিসেবে কাজ করছেন।" : "") }].concat(hist, [{ role: "user", content: prompt }]));
      D.perf.push(Math.round(performance.now() - t0));
      if (D.perf.length > 30) D.perf.shift();
      S.save();
      addMsg("ai", out);
    } catch (e) {
      addMsg("ai", e.message + "। এখনো কমান্ড দিতে পারেন: open, note:, remind, agent:");
    }
    thinking = false;
  }
  function send(raw, label) {
    const text = (raw || "").trim();
    if (!text) return;
    addMsg("user", text);
    const task = AG.parse(text);
    if (task.type !== "ai") { runTask(text); return; }
    askAI(text, label);
  }
  AG.on("notify", (m) => { toast(m); addMsg("ai", m); });
  AG.on("log", (e) => {
    if (e.level === "err") { $("bellDot").hidden = false; }
  });

  // ---------- microphone & voice ----------
  let audioCtx = null, analyser = null, micStream = null, freq = null, rec = null, live = "", listening = false, callStart = 0;
  async function startMic() {
    try {
      micStream = await navigator.mediaDevices.getUserMedia({ audio: true });
      audioCtx = new (window.AudioContext || window.webkitAudioContext)();
      const src = audioCtx.createMediaStreamSource(micStream);
      analyser = audioCtx.createAnalyser();
      analyser.fftSize = 256;
      src.connect(analyser);
      freq = new Uint8Array(analyser.frequencyBinCount);
    } catch (e) { analyser = null; }
  }
  function stopMic() {
    if (micStream) micStream.getTracks().forEach((t) => t.stop());
    micStream = null;
    if (audioCtx) { try { audioCtx.close(); } catch (e) {} }
    audioCtx = null; analyser = null;
  }
  function setListening(v) {
    listening = v;
    $("micBtn").classList.toggle("on", v);
    $("status").classList.toggle("off", !v);
    $("status").lastChild.textContent = v ? "Listening" : "Status";
    $("waveNote").textContent = v ? "Listening… speak now" : "Tap to start listening";
  }
  async function startVoice() {
    if (listening) { stopVoice(); return; }
    await startMic();
    callStart = Date.now();
    setListening(true);
    if (!SR) { toast("ভয়েস রিকগনিশন এই ডিভাইসে নেই। লিখে কমান্ড দিন।"); return; }
    rec = new SR();
    rec.lang = D.settings.lang; rec.interimResults = true; live = "";
    rec.onresult = (e) => { live = Array.from(e.results).map((r) => r[0].transcript).join(" "); $("waveNote").textContent = live || "শুনছি…"; };
    rec.onend = () => {
      const t = live.trim(); live = "";
      endCall();
      if (t) send(t, D.teamActive ? null : null);
    };
    rec.onerror = () => endCall();
    try { rec.start(); } catch (e) { endCall(); }
  }
  function stopVoice() { try { rec && rec.stop(); } catch (e) {} endCall(); }
  function endCall() {
    if (callStart) {
      const dur = Math.max(1, Math.round((Date.now() - callStart) / 1000));
      D.calls.push({ at: Date.now(), sec: dur });
      if (D.calls.length > 60) D.calls.shift();
      S.save(); callStart = 0;
    }
    setListening(false); stopMic(); renderCharts();
  }

  // ---------- 3D scenes ----------
  const scenes = {};
  let waveLevelSmooth = 0;
  function level(i, t, n) {
    if (analyser) {
      analyser.getByteFrequencyData(freq);
      return freq[Math.floor(i / n * (freq.length - 1))] / 255;
    }
    const base = listening ? 0.55 : speakingNow ? 0.45 : 0.14;
    return base * (0.55 + 0.45 * Math.sin(t * 2.3 + i * 0.35)) * (0.6 + 0.4 * Math.sin(t * 0.9 + i * 0.11));
  }

  // waveform: three layered 3D ribbons that breathe with the microphone
  (function waveScene() {
    const c = $("waveC");
    const sc = M.create(c, { zoom: 0.5, camZ: 3.2 });
    const N = 150, layers = [];
    for (let L = 0; L < 3; L++) {
      const o = sc.add({ type: "lines", loops: [], color: [63, 240, 160], alpha: 0.9 - L * 0.22, width: 1.4 - L * 0.3, glow: true,
        pos: [0, 0, (L - 1) * 0.22], rot: [0.5, 0, 0], spin: [0, 0.12 - L * 0.03, 0] });
      layers.push(o);
    }
    const dots = sc.add({ type: "points", p: [], color: [200, 255, 230], size: 2.2, alpha: 0.9, glow: true, rot: [0.5, 0, 0], spin: [0, 0.12, 0] });
    scenes.wave = sc;
    sc.onFrame = (t) => {
      waveLevelSmooth += (level(0, t, N) - waveLevelSmooth) * 0.1;
      const pts = [];
      layers.forEach((o, L) => {
        const up = [], dn = [];
        for (let i = 0; i < N; i++) {
          const x = (i / (N - 1)) * 2 - 1;
          const env = Math.cos(x * Math.PI / 2) ** 1.4;
          const v = level(i, t + L * 0.4, N);
          const a = (0.05 + v * 0.42) * env * (1 - L * 0.18);
          up.push([x, -a, 0]);
          dn.push([x, a * 0.7, 0]);
          if (i % 9 === 0 && v > 0.4 && L === 1) pts.push([x, -a, 0]);
        }
        o.loops = [up, dn];
      });
      dots.p = pts.slice(0, 40);
    };
    sc.start();
  })();

  // routing: 3D bezier links from a node cluster to each agent card, with travelling pulses
  (function routeScene() {
    const c = $("routeC");
    const sc = M.create(c, { zoom: 0.5, camZ: 3.2 });
    const stage = c.parentElement;
    const links = sc.add({ type: "lines", loops: [], closed: false, color: [63, 240, 160], alpha: 0.5, width: 1, glow: true });
    const pulses = sc.add({ type: "points", p: [], color: [200, 255, 230], size: 2.4, alpha: 1, glow: true });
    const nodes = sc.add({ type: "points", p: [], color: [63, 240, 160], size: 4, alpha: 1, glow: true });
    const toW = (px, py) => {
      const F = Math.min(sc.W, sc.H) * sc.zoom;
      return [(px - sc.W / 2) * sc.camZ / F, (py - sc.H / 2) * sc.camZ / F, 0];
    };
    scenes.route = sc;
    sc.onFrame = (t) => {
      const cards = $$(".agent");
      if (!cards.length || !sc.W || sc.W < 10) return;
      const sr = stage.getBoundingClientRect();
      const hub = [sr.width * 0.14, sr.height * 0.5];
      const cluster = [-0.3, -0.2, 0.15, 0.2, 0.3].map((k, i) => [hub[0] + (i - 2) * 9, hub[1] + (i % 2 ? 1 : -1) * (14 + i * 14)]);
      nodes.p = cluster.map((p) => toW(p[0], p[1]));
      const curves = [];
      const endPts = cards.map((el) => {
        const r = el.getBoundingClientRect();
        return [r.left - sr.left, r.top - sr.top + r.height / 2];
      });
      endPts.forEach((e, k) => {
        const s = cluster[k % cluster.length];
        const dx = e[0] - s[0];
        const P = [s, [s[0] + dx * 0.45, s[1]], [e[0] - dx * 0.45, e[1]], e].map((p) => toW(p[0], p[1]));
        const loop = [];
        for (let i = 0; i <= 26; i++) {
          const u = i / 26, v = 1 - u;
          const b = [0, 1, 2, 3].map((j) => [v * v * v, 3 * v * v * u, 3 * v * u * u, u * u * u][j]);
          loop.push([0, 1, 2].map((ax) => P[0][ax] * b[0] + P[1][ax] * b[1] + P[2][ax] * b[2] + P[3][ax] * b[3]));
        }
        curves.push(loop);
      });
      links.loops = curves;
      pulses.p = curves.map((loop, k) => loop[Math.floor(((t * 0.35 + k * 0.17) % 1) * 26)]);
    };
    sc.start();
  })();

  // 3D call-volume columns (last 7 days)
  (function barScene() {
    const c = $("barC");
    const sc = M.create(c, { zoom: 0.5, camZ: 3.2 });
    const box = M.box(), n = 7, bars = [];
    for (let i = 0; i < n; i++) {
      bars.push(sc.add({ type: "mesh", v: box.v, f: box.f, color: [63, 240, 160], alpha: 0.95, emissive: 0.35, glow: true,
        pos: [(i - (n - 1) / 2) * 0.22, 0.3, 0], spin: [0, 0.35 + i * 0.02, 0], rot: [0.35, 0, 0], scale: [0.07, 0.04, 0.07] }));
    }
    sc.onFrame = (t) => {
      const counts = dayCounts(n);
      const max = Math.max(1, ...counts);
      bars.forEach((o, i) => {
        const h = Math.max(0.04, (counts[i] / max) * 0.55) * (0.97 + 0.03 * Math.sin(t * 2 + i));
        o.scale = [0.07, h, 0.07];
        o.pos = [o.pos[0], 0.3 - h, 0];
      });
    };
    scenes.bars = sc;
    sc.start();
  })();
  function dayCounts(n) {
    const out = new Array(n).fill(0), now = new Date();
    D.convos.forEach((m) => {
      const d = Math.floor((new Date(now.getFullYear(), now.getMonth(), now.getDate()) - new Date(new Date(m.at).getFullYear(), new Date(m.at).getMonth(), new Date(m.at).getDate())) / 86400000);
      if (d >= 0 && d < n) out[n - 1 - d]++;
    });
    return out;
  }

  // 3D torus gauge for average call duration (target 5 minutes)
  function ring(R, r, frac, su, sv) {
    const v = [], f = [];
    const seg = Math.max(2, Math.round(su * frac));
    for (let i = 0; i < seg; i++) {
      const u = (i / Math.max(1, seg - 1)) * TAU * frac;
      for (let j = 0; j < sv; j++) {
        const w = (j / sv) * TAU;
        v.push([(R + r * Math.cos(w)) * Math.cos(u), r * Math.sin(w), (R + r * Math.cos(w)) * Math.sin(u)]);
      }
    }
    for (let i = 0; i < seg - 1; i++) {
      for (let j = 0; j < sv; j++) {
        const a = i * sv + j, b = (i + 1) * sv + j, c2 = (i + 1) * sv + (j + 1) % sv, d = i * sv + (j + 1) % sv;
        f.push([a, b, c2], [a, c2, d]);
      }
    }
    return { v, f };
  }
  (function donutScene() {
    const c = $("donutC");
    const sc = M.create(c, { zoom: 0.36, camZ: 3.0 });
    const base = ring(0.62, 0.11, 1, 96, 14);
    sc.add({ type: "mesh", v: base.v, f: base.f, color: [40, 80, 64], alpha: 0.5, spin: [0, 0.25, 0], rot: [1.0, 0, 0] });
    const arcObj = sc.add({ type: "mesh", v: [], f: [], color: [63, 240, 160], alpha: 0.95, emissive: 0.45, glow: true, spin: [0, 0.25, 0], rot: [1.0, 0, 0] });
    sc.onFrame = () => {
      const frac = Math.min(1, avgSeconds() / 300);
      if (Math.abs((arcObj._frac || 0) - frac) > 0.01) {
        const g = ring(0.62, 0.11, Math.max(0.02, frac), 96, 14);
        arcObj.v = g.v; arcObj.f = g.f; arcObj._frac = frac;
      }
      $("avgTxt").textContent = fmt(avgSeconds());
    };
    sc.start();
  })();
  function avgSeconds() {
    if (!D.calls.length) return 0;
    return Math.round(D.calls.reduce((a, c) => a + c.sec, 0) / D.calls.length);
  }
  function fmt(s) { return Math.floor(s / 60) + ":" + String(s % 60).padStart(2, "0"); }

  // 3D performance trace: AI latency as a glowing ribbon
  (function perfScene() {
    const c = $("perfC");
    const sc = M.create(c, { zoom: 0.42, camZ: 3.0 });
    const trace = sc.add({ type: "lines", loops: [], closed: false, color: [63, 240, 160], alpha: 0.95, width: 1.6, glow: true, rot: [0.3, 0, 0] });
    const dots = sc.add({ type: "points", p: [], color: [200, 255, 230], size: 2.4, alpha: 0.9, glow: true, rot: [0.3, 0, 0] });
    sc.onFrame = (t) => {
      const data = D.perf.slice(-30);
      const max = Math.max(1000, ...data);
      const n = Math.max(2, data.length);
      const pts = [];
      for (let i = 0; i < n; i++) {
        const val = data.length ? data[i - (n - data.length)] || 0 : 0;
        const x = (i / (n - 1)) * 1.8 - 0.9;
        const y = 0.35 - (val / max) * 0.7;
        pts.push([x, y, 0]);
      }
      trace.loops = [pts];
      dots.p = pts;
      const last = data[data.length - 1];
      $("perfTxt").textContent = last ? last + " ms" : "—";
    };
    sc.start();
  })();

  // ---------- routing cards ----------
  function renderAgents() {
    $("agents").innerHTML = AGENTS.map((a, i) => {
      const on = agentOn(a.id);
      return '<button class="agent ' + (D.activeAgent === a.id ? "sel" : "") + '" data-act="route" data-id="' + a.id + '">' +
        '<span class="ai">' + ico(a.ico) + '</span><span class="nm">' + esc(a.name) + '<small>' +
        (on ? "Available for routing" : "Offline") + '</small></span>' +
        '<span class="dot ' + (on ? "" : "off") + '" data-act="toggle-agent" data-id="' + a.id + '"></span>' +
        '<span class="tag ' + (on ? "" : "off") + '">' + (on ? "active" : "offline") + "</span></button>";
    }).join("");
  }
  function routeTo(id) {
    const a = AGENTS.find((x) => x.id === id);
    if (!a) return;
    if (!agentOn(id)) { toast(a.name + " এখন অফলাইন"); return; }
    D.activeAgent = id; S.save(); renderAgents();
    const q = $("cmdInput").value.trim();
    $("cmdInput").value = "";
    if (q) { send(q, a.name); }
    else { toast("এখন থেকে কল " + a.name + "-এ যাবে"); }
  }

  // ---------- team ----------
  function renderTeam() {
    $("teamSel").innerHTML = D.team.map((m) => '<option value="' + esc(m) + '"' + (m === D.teamActive ? " selected" : "") + ">" + esc(m) + "</option>").join("");
    $("teamList").innerHTML = D.team.map((m, i) =>
      '<div class="lrow"><span>' + esc(m) + (m === D.teamActive ? " <small>· সক্রিয়</small>" : "") + '</span>' +
      '<button class="x" data-act="team-del" data-i="' + i + '" aria-label="remove">' + ico("trash") + "</button></div>").join("") ||
      '<div class="empty">কোনো সদস্য নেই</div>';
  }

  // ---------- history & settings ----------
  function renderHistory() {
    $("histList").innerHTML = D.convos.length ? D.convos.slice().reverse().slice(0, 200).map((m) =>
      '<div class="lrow"><span>' + esc(m.text) + "<br><small>" + (m.role === "user" ? "আপনি" : "সহকারী") + " · " +
      new Date(m.at).toLocaleTimeString("en-GB", { hour: "2-digit", minute: "2-digit" }) + "</small></span></div>").join("")
      : '<div class="empty">এখনো কোনো কল বা কথোপকথন নেই</div>';
  }
  function renderSettings() {
    $("sName").value = D.name || "Operator";
    $("sLang").value = D.settings.lang;
    $("sRate").value = D.settings.rate;
    $("sSpeak").checked = !!D.settings.speak;
    $("meInit").textContent = (D.name || "O").charAt(0).toUpperCase();
  }
  function renderCharts() { /* charts redraw continuously; this keeps text metrics in sync */ }

  // ---------- events ----------
  document.addEventListener("click", (e) => {
    const el = e.target.closest("[data-act]");
    if (!el) return;
    const act = el.dataset.act;
    switch (act) {
      case "view": {
        $$(".nav-btn").forEach((b) => b.classList.toggle("active", b === el));
        $$(".view").forEach((v) => v.classList.toggle("active", v.id === "v-" + el.dataset.view));
        break;
      }
      case "voice-toggle": startVoice(); break;
      case "route": routeTo(el.dataset.id); break;
      case "toggle-agent": {
        e.stopPropagation();
        const id = el.dataset.id;
        D.agentsOn[id] = !agentOn(id); S.save(); renderAgents();
        toast(AGENTS.find((x) => x.id === id).name + (agentOn(id) ? " অনলাইন" : " অফলাইন"));
        break;
      }
      case "team-del": {
        const i = Number(el.dataset.i);
        const removed = D.team.splice(i, 1)[0];
        if (D.teamActive === removed) D.teamActive = D.team[0] || "";
        S.save(); renderTeam(); toast("সদস্য সরানো হলো");
        break;
      }
      case "clear-hist": D.convos = []; S.save(); renderHistory(); toast("ইতিহাস মুছে ফেলা হলো"); break;
      case "notify": $("bellDot").hidden = true; toast("কোনো নতুন সতর্কতা নেই"); break;
      case "logout": {
        if (listening) stopVoice();
        toast("সেশন বন্ধ করা হয়েছে");
        break;
      }
    }
  });
  $("teamSel").addEventListener("change", (e) => { D.teamActive = e.target.value; S.save(); renderTeam(); toast("সক্রিয় সদস্য: " + D.teamActive); });
  $("cmdForm").addEventListener("submit", (e) => {
    e.preventDefault();
    const v = $("cmdInput").value.trim();
    if (!v) return;
    $("cmdInput").value = "";
    const route = D.activeAgent ? AGENTS.find((a) => a.id === D.activeAgent) : null;
    send(v, route && agentOn(route.id) ? route.name : null);
  });
  $("teamForm").addEventListener("submit", (e) => {
    e.preventDefault();
    const name = new FormData(e.target).get("member").trim();
    if (!name) return;
    if (D.team.indexOf(name) < 0) D.team.push(name);
    e.target.reset(); S.save(); renderTeam(); toast(name + " যোগ হলো");
  });
  $("setForm").addEventListener("submit", (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    D.name = (fd.get("name") || "Operator").trim() || "Operator";
    D.settings.lang = fd.get("lang") || "bn-BD";
    D.settings.rate = Number(fd.get("rate")) || 1;
    D.settings.speak = !!fd.get("speak");
    S.save(); renderSettings(); toast("সেটিংস সংরক্ষিত");
  });

  // ---------- init ----------
  function tickClock() {
    const d = new Date();
    $("clockLine").textContent = d.toLocaleDateString("en-US", { weekday: "long", month: "short", day: "numeric" }) + " · " +
      d.toLocaleTimeString("en-GB", { hour: "2-digit", minute: "2-digit" });
  }
  tickClock(); setInterval(tickClock, 20000);
  renderAgents(); renderTeam(); renderHistory(); renderSettings();
  setListening(false);
  if (!D.convos.length) addMsg("ai", "স্বাগতম। মাইক বোতাম চেপে কথা বলুন, অথবা নিচের বক্সে কমান্ড লিখুন।");
  window.VOICE_DASH = { send, startVoice, routeTo };
})();
