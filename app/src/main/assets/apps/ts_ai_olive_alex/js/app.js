/* Olive app: home (real-time card, tools, explore), listening (language, chips, voice bar), chat.
   The 3D character orb blinks, bobs, and reacts to listening, thinking, and speaking. */
(function () {
  const AG = window.AG, S = window.STORE, D = S.data, M = window.M3;
  const $ = (id) => document.getElementById(id);
  const $$ = (s) => Array.from(document.querySelectorAll(s));
  const esc = (s) => String(s == null ? "" : s).replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
  const SR = window.SpeechRecognition || window.webkitSpeechRecognition;
  const AT = window.Capacitor && window.Capacitor.Plugins && window.Capacitor.Plugins.AgentAccess;
  const SYSTEM = "তুমি একটি এআই সহকারী। স্পষ্টভাবে ও সংক্ষেপে উত্তর দাও। ভাষা প্রশ্নকারীর ভাষা অনুযায়ী হোক।";
  const LANGS = [
    { code: "bn-BD", label: "বাংলা (Auto Detect)" },
    { code: "en-US", label: "English Auto Detect" },
  ];
  if (!D.name || D.name === "Operator") D.name = "Alex";
  if (!D.settings.lang || D.settings.lang === "bn-BD") D.settings.lang = "en-US";

  const defaultChat = async () => { throw new Error("AI connection is not set up yet"); };
  AG.provider.chat = defaultChat;
  AG.setChat = (fn) => { AG.provider.chat = fn; };

  let thinking = false, listening = false, rec = null, live = "", speaking = false;
  const pending = {};

  // ---------- toast & speech ----------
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
    u.onstart = () => { speaking = true; mood(); }; u.onend = () => { speaking = false; mood(); };
    speechSynthesis.speak(u);
  }

  // ---------- screens ----------
  function show(name) {
    $$(".screen").forEach((s) => s.classList.toggle("active", s.id === "s-" + name));
    if (name !== "listen" && listening) stopListen();
    if (name === "chat") renderThread();
    if (name === "home") renderHome();
  }

  // ---------- data ----------
  function addMsg(role, text) {
    D.convos.push({ role, text, at: Date.now() });
    if (D.convos.length > 300) D.convos.shift();
    S.save(); renderHome();
    if ($("s-chat").classList.contains("active")) renderThread();
    if (role === "ai") {
      if (AT && AT.overlayReply) AT.overlayReply({ text }).then((r) => { if (!(r && r.shown)) speak(text); }).catch(() => speak(text));
      else speak(text);
    }
  }
  function renderThread() {
    const box = $("thread");
    const near = box.scrollHeight - box.scrollTop - box.clientHeight < 90;
    let html = "";
    D.convos.forEach((m) => {
      if (m.role === "user") html += '<div class="um">' + esc(m.text) + "</div>";
      else if (m.role === "ai") html += '<div class="am">' + esc(m.text) + "</div>";
      else html += '<div class="sy">' + esc(m.text) + "</div>";
    });
    if (thinking) html += '<div class="am">…</div>';
    box.innerHTML = html;
    if (near || thinking) box.scrollTop = box.scrollHeight;
  }
  function renderHome() {
    $("avatarInit").textContent = (D.name || "A").charAt(0).toUpperCase();
    $("nameLine").textContent = D.name || "Alex";
    const h = new Date().getHours();
    $("greet").textContent = h < 12 ? "Good morning," : h < 17 ? "Good afternoon," : "Good evening,";
    const n = D.convos.filter((m) => m.role === "ai").length;
    $("badge").textContent = n > 9 ? "9+" : n;
    $("badge").hidden = n === 0;
  }

  // ---------- AI & commands ----------
  function runTask(text) {
    const task = AG.parse(text);
    if (task.type === "note") { D.memories.unshift({ id: S.uid(), text: task.text, tags: [], src: "note", at: Date.now() }); S.save(); }
    AG.enqueue(task);
    pending[task.title] = true;
    addMsg("sys", "Started: " + task.title);
  }
  async function askAI(prompt) {
    thinking = true; mood(); renderThread();
    try {
      const hist = D.convos.filter((m) => m.role === "user" || m.role === "ai").slice(-12)
        .map((m) => ({ role: m.role === "user" ? "user" : "assistant", content: m.text }));
      const out = await AG.provider.chat([{ role: "system", content: SYSTEM }].concat(hist.slice(0, -1), [{ role: "user", content: prompt }]));
      thinking = false; mood(); addMsg("ai", out);
    } catch (e) {
      thinking = false; mood();
      addMsg("ai", e.message + ". You can still run commands: open, note:, remind, agent:");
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
  AG.on("log", (e) => {
    const msg = e.msg || "";
    Object.keys(pending).forEach((t) => {
      if (msg.indexOf("✔ " + t) === 0 || msg.indexOf("✖ " + t) === 0) {
        delete pending[t];
        addMsg("sys", (msg.indexOf("✔") === 0 ? "Done: " : "Failed: ") + msg.replace(/^[✔✖] /, ""));
      }
    });
  });
  AG.on("notify", (m) => { toast(m); addMsg("sys", m); });

  // ---------- 3D character orb (olive, glossy, with blinking eyes) ----------
  const orbs = [];
  function makeOrb(id, size) {
    const c = $(id);
    if (!c) return null;
    const sc = M.create(c, { zoom: size, camZ: 2.9 });
    const s = M.icosphere(3);
    const spin = [0, 0.25, 0], rot = [0.15, 0, 0.05];
    const body = sc.add({ type: "mesh", v: s.v, f: s.f, color: [201, 196, 107], alpha: 0.96, emissive: 0.3, spin, rot });
    const glossHi = sc.add({ type: "points", p: [[-0.4, -0.5, 0.62]], color: [255, 255, 240], size: 9, alpha: 0.9, glow: true, spin, rot });
    const eyeL = sc.add({ type: "points", p: [[-0.3, -0.05, 0.9], [-0.3, -0.05, 0.95]], color: [255, 255, 255], size: 11, alpha: 1, glow: true, spin, rot });
    const eyeR = sc.add({ type: "points", p: [[0.3, -0.05, 0.9], [0.3, -0.05, 0.95]], color: [255, 255, 255], size: 11, alpha: 1, glow: true, spin, rot });
    const o = { sc, body, eyeL, eyeR, glossHi, spin, rot, blinkAt: 0, blinking: 0 };
    orbs.push(o);
    sc.onFrame = (t) => {
      const m = orbMode();
      const sp = m === "listen" ? 2.4 : m === "speak" ? 1.7 : m === "think" ? 1.3 : 1;
      o.spin[1] = 0.25 * sp;
      const bob = Math.sin(t * (m === "listen" ? 5 : 1.8)) * 0.04;
      const k = 1 + (m === "listen" ? 0.07 : 0.02) * Math.sin(t * (m === "listen" ? 7 : 2)) ;
      body.scale = [k, k, k];
      body.pos = [0, bob, 0];
      glossHi.pos = [0, bob, 0];
      eyeL.pos = [0, bob, 0]; eyeR.pos = [0, bob, 0];
      if (t > o.blinkAt) { o.blinking = 1; o.blinkAt = t + 2.5 + Math.random() * 2.5; }
      const blink = o.blinking > 0 ? 1 - Math.min(1, o.blinking) : 1;
      if (o.blinking > 0) o.blinking -= 0.12;
      const ey = 0.25 + 0.75 * Math.abs(Math.sin(blink * Math.PI));
      eyeL.size = 11 * (0.4 + 0.6 * ey); eyeR.size = 11 * (0.4 + 0.6 * ey);
      if (m === "think") { eyeL.p = [[-0.3, 0.05, 0.9], [-0.3, 0.05, 0.95]]; eyeR.p = [[0.3, 0.05, 0.9], [0.3, 0.05, 0.95]]; }
      else { eyeL.p = [[-0.3, -0.05, 0.9], [-0.3, -0.05, 0.95]]; eyeR.p = [[0.3, -0.05, 0.9], [0.3, -0.05, 0.95]]; }
    };
    sc.start();
    return o;
  }
  function orbMode() { return listening ? "listen" : speaking ? "speak" : thinking ? "think" : "idle"; }
  function mood() { /* orbs read orbMode() each frame */ }
  makeOrb("orbHome", 0.46);
  makeOrb("orbListen", 0.34);

  // ---------- voice ----------
  function setListenUI() {
    $("lMic").classList.toggle("on", listening);
    $("voiceTxt").textContent = listening ? "Listening..." : "Voice Assistant Ready";
    $("langTxt").textContent = (LANGS.find((l) => l.code === D.settings.lang) || LANGS[1]).label;
  }
  function startListen() {
    if (!SR) { toast("Voice input is not available on this device"); return; }
    if (listening) { stopListen(); return; }
    rec = new SR();
    rec.lang = D.settings.lang; rec.interimResults = true; live = "";
    rec.onresult = (e) => { live = Array.from(e.results).map((r) => r[0].transcript).join(" "); $("voiceTxt").textContent = live || "Listening..."; };
    rec.onend = () => { listening = false; mood(); setListenUI(); const t = live.trim(); live = ""; if (t) { show("chat"); send(t); } };
    rec.onerror = () => { listening = false; mood(); setListenUI(); };
    try { rec.start(); listening = true; mood(); setListenUI(); } catch (e) { toast("Could not start voice input"); }
  }
  function stopListen() { try { rec && rec.stop(); } catch (e) {} listening = false; mood(); setListenUI(); }

  // ---------- language sheet ----------
  function openLang() {
    $("sheetTitle").textContent = "Language";
    $("sheetBody").innerHTML = LANGS.map((l) => '<button class="opt ' + (l.code === D.settings.lang ? "on" : "") + '" data-act="pick-lang" data-code="' + l.code + '"><span>' +
      esc(l.label) + '</span><span class="ck">' + (l.code === D.settings.lang ? AG.icon("check") : "") + "</span></button>").join("");
    $("sheet").hidden = false;
  }

  // ---------- events ----------
  document.addEventListener("click", (e) => {
    const el = e.target.closest("[data-act]");
    if (!el) return;
    switch (el.dataset.act) {
      case "go-home": show("home"); break;
      case "go-chat": show("chat"); break;
      case "listen": show("listen"); setTimeout(startListen, 300); break;
      case "listen-toggle": startListen(); break;
      case "lang": openLang(); break;
      case "pick-lang": D.settings.lang = el.dataset.code; S.save(); $("sheet").hidden = true; setListenUI(); toast("Language set"); break;
      case "sheet-close": $("sheet").hidden = true; break;
      case "chip": show("chat"); send(el.dataset.q); break;
      case "notify": show("chat"); toast("Recent activity is in the chat"); break;
      case "clear": D.convos = []; S.save(); renderHome(); renderThread(); toast("Chat cleared"); break;
    }
  });
  $("sheet").addEventListener("click", (e) => { if (e.target === $("sheet")) $("sheet").hidden = true; });
  $("homeForm").addEventListener("submit", (e) => {
    e.preventDefault();
    const v = $("homeInput").value.trim();
    if (!v) return;
    $("homeInput").value = "";
    show("chat"); send(v);
  });
  $("chatForm").addEventListener("submit", (e) => {
    e.preventDefault();
    const v = $("chatInput").value.trim();
    if (!v) return;
    $("chatInput").value = "";
    send(v);
  });

  // ---------- init ----------
  renderHome(); renderThread(); setListenUI();
  if (!D.convos.length) addMsg("ai", "Hello " + (D.name || "Alex") + ". Ask me anything, or tap the mic to talk.");
  if (AT && AT.addListener) AT.addListener("overlayMessage", (d) => { if (d && d.text) send(d.text); });
  if (AT && AT.overlayStatus) {
    AT.overlayStatus().then((st) => { if (st.granted) AT.showOrb(); }).catch(() => {});
    document.addEventListener("visibilitychange", () => { if (AT.setOrbVisible) AT.setOrbVisible({ visible: !document.hidden }).catch(() => {}); });
  }
  window.OLIVE = { send, show };
})();
