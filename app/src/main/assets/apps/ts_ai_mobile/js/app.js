/* AI Agent mobile: home, chat, voice. Every control does something real. */
(function () {
  const AG = window.AG, S = window.STORE, D = S.data;
  const $ = (id) => document.getElementById(id);
  const $$ = (s) => Array.from(document.querySelectorAll(s));
  const ico = (n, c) => AG.icon(n, c || "");
  const esc = (s) => String(s == null ? "" : s).replace(/[&<>"']/g, (c) =>
    ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
  const pad = (n) => String(n).padStart(2, "0");
  const localInput = (m) => { const d = new Date(Date.now() + (m || 0) * 60000); return d.getFullYear() + "-" + pad(d.getMonth() + 1) + "-" + pad(d.getDate()) + "T" + pad(d.getHours()) + ":" + pad(d.getMinutes()); };
  const SR = window.SpeechRecognition || window.webkitSpeechRecognition;
  const AT = window.Capacitor && window.Capacitor.Plugins && window.Capacitor.Plugins.AgentAccess;
  const SYSTEM = "তুমি একটি মোবাইল এআই এজেন্ট। বাংলায়, সংক্ষেপে ও বন্ধুত্বপূর্ণভাবে উত্তর দাও। ফোনে কাজ করতে বললে ধাপগুলো বলো।";

  // ---------- AI provider ----------
  const defaultChat = async () => { throw new Error("এআই সংযোগ এখনো যুক্ত হয়নি"); };
  AG.provider.chat = defaultChat;
  AG.setChat = (fn) => { AG.provider.chat = fn; };

  // ---------- state ----------
  const pending = {};
  const feedLines = [];
  let rec = null, listening = false, liveText = "", thinking = false, speaking = false;
  let greetName = D.name;

  // ---------- helpers ----------
  let toastT;
  function toast(msg) {
    const t = $("toast");
    t.textContent = msg;
    t.classList.add("show");
    clearTimeout(toastT);
    toastT = setTimeout(() => t.classList.remove("show"), 2600);
  }
  function fit(c) {
    const d = window.devicePixelRatio || 1, r = c.getBoundingClientRect();
    c.width = Math.max(1, Math.round(r.width * d));
    c.height = Math.max(1, Math.round(r.height * d));
    const x = c.getContext("2d");
    x.setTransform(d, 0, 0, d, 0, 0);
    return { x, W: r.width, H: r.height };
  }
  function speak(text) {
    if (!("speechSynthesis" in window) || !D.settings.speak) return;
    speechSynthesis.cancel();
    const u = new SpeechSynthesisUtterance(text);
    u.lang = D.settings.lang;
    u.rate = D.settings.rate || 1;
    u.onstart = () => { speaking = true; };
    u.onend = () => { speaking = false; };
    speechSynthesis.speak(u);
  }

  // ---------- 3D orb ----------
  const orbs = {};
  function makeOrb(id) {
    const c = $(id);
    if (!c) return null;
    const M = window.M3;
    const sc = M.create(c, { zoom: 0.36, camZ: 3.0 });
    const s = M.icosphere(3);
    const spin = [0, 0.3, 0], rot = [0.2, 0, 0.1];
    const core = sc.add({ type: "mesh", v: s.v, f: s.f, color: [110, 245, 220], alpha: 0.9, rim: true, emissive: 0.35, spin, rot });
    const shell = sc.add({ type: "points", p: s.v, color: [200, 255, 246], size: 1.5, alpha: 0.85, glow: true, spin, rot });
    const r1 = sc.add({ type: "lines", loops: [M.circle(150)], color: [120, 255, 230], alpha: 0.6, width: 1.1, glow: true,
      rot: [1.2, 0, 0], spin: [0, 0.5, 0], scale: [1.42, 1.42, 1.42] });
    const r2 = sc.add({ type: "lines", loops: [M.circle(150)], color: [200, 255, 246], alpha: 0.35, width: 0.9, glow: true,
      rot: [0.35, 0.8, 0.5], spin: [0.2, -0.4, 0.1], scale: [1.25, 1.25, 1.25] });
    const o = { mode: "idle" };
    orbs[id] = o;
    sc.onFrame = (t) => {
      const m = o.mode;
      const sp = m === "listen" ? 2.8 : m === "think" ? 1.7 : m === "speak" ? 2.1 : 1;
      spin[1] = 0.3 * sp;
      r1.spin[1] = 0.5 * sp;
      r2.spin[0] = 0.2 * sp; r2.spin[1] = -0.4 * sp;
      const amp = 1 + (m === "listen" ? 0.08 : 0.03) * Math.sin(t * (m === "listen" ? 9 : 2.4));
      core.scale = [amp, amp, amp];
      shell.scale = [amp, amp, amp];
      core.emissive = m === "idle" ? 0.35 : 0.6;
    };
    sc.start();
    return o;
  }
  function setOrb(mode) {
    Object.values(orbs).forEach((o) => { o.mode = mode; });
  }
  // sound bars: 3D columns that rise and fall with activity
  (function miniWave() {
    const c = $("miniWave");
    if (!c) return;
    const M = window.M3, box = M.box();
    const sc = M.create(c, { zoom: 0.9, camZ: 2.6 });
    const bars = [];
    for (let i = 0; i < 7; i++) {
      bars.push(sc.add({ type: "mesh", v: box.v, f: box.f, color: [92, 242, 211], alpha: 0.95, emissive: 0.5, glow: true,
        pos: [(i - 3) * 0.17, 0, 0], spin: [0, 0.35, 0], scale: [0.03, 0.2, 0.03] }));
    }
    sc.onFrame = (t) => {
      bars.forEach((o, i) => {
        const h = 0.12 + 0.5 * Math.abs(Math.sin(t * 2.2 + i * 0.7));
        o.scale = [0.03, h, 0.03];
      });
    };
    sc.start();
  })();

  function orbMode() {
    if (listening) return "listen";
    if (speaking) return "speak";
    if (thinking) return "think";
    return "idle";
  }
  function syncOrbs() { setOrb(orbMode()); }

  // ---------- screens ----------
  function show(name) {
    $$(".screen").forEach((s) => s.classList.toggle("active", s.id === "s-" + name));
    $("chatMenu").hidden = true;
    if (name === "chat") { renderChat(); }
    if (name !== "voice" && listening) stopVoice();
    if (name === "voice") $("voiceText").textContent = lastAiText() || "বলুন, আমি শুনছি।";
  }
  function lastAiText() {
    for (let i = D.convos.length - 1; i >= 0; i--) if (D.convos[i].role === "ai") return D.convos[i].text;
    return "";
  }

  // ---------- chat data ----------
  function addMsg(role, text) {
    D.convos.push({ role, text, at: Date.now() });
    if (D.convos.length > 300) D.convos.shift();
    S.save();
    if ($("s-chat").classList.contains("active")) renderChat();
    if (role === "ai" && $("s-voice").classList.contains("active")) $("voiceText").textContent = text;
    if (role === "ai" && AT && AT.overlayReply) {
      AT.overlayReply({ text }).then((r) => { if (!(r && r.shown)) speak(text); }).catch(() => speak(text));
    } else if (role === "ai") {
      speak(text);
    }
  }
  function renderChat() {
    const box = $("chatList");
    const nearBottom = box.scrollHeight - box.scrollTop - box.clientHeight < 80;
    let html = "";
    if (!D.convos.length) {
      html = '<div class="crow sys"><div class="bubble">কথা শুরু করুন। লিখুন, বলুন, অথবা: open YouTube, note: আজকের কাজ, remind 5 ...</div></div>';
    }
    D.convos.forEach((m) => {
      if (m.role === "user") {
        html += '<div class="crow user"><div class="bubble">' + esc(m.text) + "</div></div>";
      } else if (m.role === "ai") {
        html += '<div class="crow ai"><div class="crow-ai-row"><span class="mini-orb"></span><div class="bubble">' + esc(m.text) +
          '</div></div><div class="acts">' +
          '<button data-act="regen">' + ico("refresh") + " Regenerate</button>" +
          '<button data-act="copy" data-text="' + esc(m.text) + '">' + ico("copy") + " Copy</button>" +
          '<button data-act="share" data-text="' + esc(m.text) + '">' + ico("share") + " Share</button></div></div>";
      } else {
        html += '<div class="crow sys"><div class="bubble">' + esc(m.text) + "</div></div>";
      }
    });
    if (thinking) html += '<div class="crow ai"><div class="crow-ai-row"><span class="mini-orb"></span><div class="bubble typing"><span></span><span></span><span></span></div></div></div>';
    box.innerHTML = html;
    if (nearBottom || thinking) box.scrollTop = box.scrollHeight;
  }

  // ---------- commands & AI ----------
  function runTask(text) {
    const task = AG.parse(text);
    if (task.type === "note") {
      D.memories.unshift({ id: S.uid(), text: task.text, tags: [], src: "note", at: Date.now() });
      S.save();
    }
    AG.enqueue(task);
    pending[task.title] = true;
    addMsg("sys", "কাজ শুরু হলো: " + task.title);
  }
  async function askAI() {
    thinking = true; syncOrbs(); renderChat();
    try {
      const hist = D.convos.filter((m) => m.role === "user" || m.role === "ai").slice(-12)
        .map((m) => ({ role: m.role === "user" ? "user" : "assistant", content: m.text }));
      const out = await AG.provider.chat([{ role: "system", content: SYSTEM }].concat(hist));
      thinking = false; syncOrbs();
      addMsg("ai", out);
    } catch (e) {
      thinking = false; syncOrbs();
      addMsg("ai", e.message + "। এখনো কমান্ড দিতে পারেন: open, tap, type, note:, remind, agent:");
    }
  }
  async function send(raw) {
    const text = (raw || "").trim();
    if (!text) return;
    addMsg("user", text);
    const task = AG.parse(text);
    if (task.type !== "ai") { runTask(text); return; }
    await askAI();
  }
  function regen() {
    let idx = -1;
    for (let i = D.convos.length - 1; i >= 0; i--) if (D.convos[i].role === "ai") { idx = i; break; }
    if (idx >= 0) D.convos.splice(idx, 1);
    S.save();
    askAI();
  }

  // task results appear in the chat when they finish
  AG.on("log", (e) => {
    const msg = e.msg || "";
    feedLines.unshift({ msg, t: Date.now(), level: e.level });
    if (feedLines.length > 40) feedLines.pop();
    Object.keys(pending).forEach((title) => {
      if (msg.indexOf("✔ " + title) === 0 || msg.indexOf("✖ " + title) === 0) {
        delete pending[title];
        const ok = msg.indexOf("✔") === 0;
        addMsg("sys", (ok ? "সম্পন্ন: " : "ব্যর্থ: ") + msg.replace(/^[✔✖] /, ""));
      }
    });
  });
  AG.on("notify", (m) => { toast(m); addMsg("ai", m); });
  AG.on("queue", () => { if (AG.state.running) { /* keep orb calm while tasks run */ } });

  // ---------- voice ----------
  function setVoiceUI() {
    $("voiceMic").classList.toggle("on", listening);
    $("voiceState").textContent = listening ? "Listening..." : speaking ? "Speaking..." : thinking ? "Thinking..." : "Tap the mic to talk";
  }
  function startVoice() {
    if (!SR) { toast("এই ডিভাইসে ভয়েস ইনপুট নেই"); return; }
    if (listening) return stopVoice();
    rec = new SR();
    rec.lang = D.settings.lang;
    rec.interimResults = true;
    liveText = "";
    rec.onresult = (e) => {
      liveText = Array.from(e.results).map((r) => r[0].transcript).join(" ");
      $("voiceText").textContent = liveText || "শুনছি…";
    };
    rec.onend = () => {
      listening = false; syncOrbs(); setVoiceUI();
      const t = liveText.trim(); liveText = "";
      if (t) send(t);
    };
    rec.onerror = () => { listening = false; syncOrbs(); setVoiceUI(); };
    try {
      rec.start();
      listening = true; syncOrbs(); setVoiceUI();
    } catch (e) { toast("ভয়েস শুরু করা যায়নি"); }
  }
  function stopVoice() {
    try { rec && rec.stop(); } catch (e) {}
    listening = false; syncOrbs(); setVoiceUI();
  }

  // ---------- home cards ----------
  function card(kind) {
    if (kind === "visual") {
      show("chat");
      send("একটি ভিজ্যুয়াল ডিজাইনের আইডিয়া দাও");
    } else if (kind === "meeting") {
      D.tasks.push({ id: S.uid(), title: "Organization meeting", due: localInput(60), done: false, notified: false, at: Date.now() });
      S.save();
      toast("মিটিং কাজ যোগ হলো");
      show("chat");
      addMsg("sys", "Organization meeting ক্যালেন্ডারে যোগ হলো (এক ঘণ্টা পরে)।");
    } else if (kind === "learn") {
      D.memories.unshift({ id: S.uid(), text: "শেখার লক্ষ্য: নতুন বিষয় শেখা ও অনুশীলন", tags: ["শেখার"], src: "manual", at: Date.now() });
      S.save();
      show("chat");
      addMsg("sys", "শেখার লক্ষ্য মেমোরিতে সংরক্ষিত হলো। এখন কী শিখতে চান?");
    }
  }

  // ---------- sheet ----------
  function openSheet() {
    $("sheetList").innerHTML = feedLines.length ? feedLines.slice(0, 30).map((f) =>
      '<div class="sheet-row">' + esc(f.msg) + "<small>" + new Date(f.t).toLocaleTimeString("en-GB", { hour: "2-digit", minute: "2-digit" }) + "</small></div>").join("")
      : '<div class="sheet-row">এখনো কোনো কার্যকলাপ নেই।</div>';
    $("sheet").hidden = false;
  }

  // ---------- greeting & avatar ----------
  function renderHome() {
    $("avatarInit").textContent = (D.name || "O").charAt(0).toUpperCase();
    const h = new Date().getHours();
    $("greet").textContent = (h < 12 ? "Good morning" : h < 17 ? "Good afternoon" : "Good evening") + ", " + (D.name || "there");
  }

  // ---------- events ----------
  document.addEventListener("click", (e) => {
    const el = e.target.closest("[data-act]");
    if (!el) { if (!e.target.closest(".menu") && !e.target.closest("[data-act=menu]")) $("chatMenu").hidden = true; return; }
    const act = el.dataset.act;
    switch (act) {
      case "to-chat": show("chat"); break;
      case "to-home": show("home"); renderHome(); break;
      case "to-voice": show("voice"); $("chatMenu").hidden = true; break;
      case "chat-voice": show("voice"); startVoice(); break;
      case "voice-toggle": startVoice(); break;
      case "card": card(el.dataset.card); break;
      case "sheet": openSheet(); break;
      case "sheet-close": $("sheet").hidden = true; break;
      case "menu": $("chatMenu").hidden = !$("chatMenu").hidden; break;
      case "clear-chat":
        D.convos = []; S.save(); $("chatMenu").hidden = true; renderChat(); toast("চ্যাট মুছে ফেলা হলো");
        break;
      case "regen": regen(); break;
      case "copy": {
        const text = el.dataset.text || "";
        const done = () => toast("কপি হলো");
        if (navigator.clipboard && navigator.clipboard.writeText) navigator.clipboard.writeText(text).then(done, done);
        else { const ta = document.createElement("textarea"); ta.value = text; document.body.appendChild(ta); ta.select(); try { document.execCommand("copy"); } catch (x) {} ta.remove(); done(); }
        break;
      }
      case "share": {
        const text = el.dataset.text || "";
        if (navigator.share) navigator.share({ text }).catch(() => {});
        else { navigator.clipboard && navigator.clipboard.writeText(text); toast("শেয়ার সাপোর্ট নেই, কপি হয়েছে"); }
        break;
      }
    }
  });
  $("homeAsk").addEventListener("submit", (e) => {
    e.preventDefault();
    const v = $("homeInput").value.trim();
    if (!v) return;
    $("homeInput").value = "";
    show("chat");
    send(v);
  });
  $("chatForm").addEventListener("submit", (e) => {
    e.preventDefault();
    const v = $("chatInput").value.trim();
    if (!v) return;
    $("chatInput").value = "";
    send(v);
  });
  $("avatarBtn").addEventListener("click", () => toast((D.name || "Operator") + " · AI Agent"));

  // ---------- init ----------
  makeOrb("orbHome");
  makeOrb("orbVoice");
  renderHome();
  renderChat();
  setVoiceUI();
  if (!D.convos.length) {
    addMsg("ai", "স্বাগতম। আমি আপনার এআই এজেন্ট। কথা বলুন, লিখুন, অথবা ফোনে কাজ করতে বলুন।");
  }
  if (AT && AT.addListener) AT.addListener("overlayMessage", (d) => { if (d && d.text) send(d.text); });
  if (AT && AT.overlayStatus) {
    AT.overlayStatus().then((st) => { if (st.granted) AT.showOrb(); }).catch(() => {});
    document.addEventListener("visibilitychange", () => {
      if (AT.setOrbVisible) AT.setOrbVisible({ visible: !document.hidden }).catch(() => {});
    });
  }
  window.MOBILE = { send, show, startVoice, stopVoice };
})();
