/* Lumi: home, chat, and voice screens. Every control is wired to real data and the shared engine. */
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
  const SYSTEM = "তুমি Lumi, একটি এআই সহকারী। বাংলায়, সংক্ষেপে ও বন্ধুত্বপূর্ণভাবে উত্তর দাও। ফোনে কাজ করতে বললে ধাপগুলো বলো।";

  const defaultChat = async () => { throw new Error("এআই সংযোগ এখনো যুক্ত হয়নি"); };
  AG.provider.chat = defaultChat;
  AG.setChat = (fn) => { AG.provider.chat = fn; };

  const pending = {};
  let listening = false, rec = null, live = "", thinking = false, speaking = false;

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
    u.onstart = () => { speaking = true; syncOrb(); };
    u.onend = () => { speaking = false; syncOrb(); };
    speechSynthesis.speak(u);
  }

  // ---------- 3D ambient field ----------
  (function ambient() {
    const c = $("bgLumi");
    if (!c) return;
    const M = window.M3;
    const sc = M.create(c, { zoom: 1, camZ: 1.6 });
    const seeds = [], p = [];
    for (let i = 0; i < 180; i++) {
      seeds.push({ x: (Math.random() * 2 - 1) * 2.4, y: (Math.random() * 2 - 1) * 2.2, z: Math.random() * 2.2, g: Math.random() });
      p.push([0, 0, 0]);
    }
    sc.add({ type: "points", p, color: [150, 255, 215], size: 1.5, alpha: 0.7, glow: true });
    sc.onFrame = (t) => {
      seeds.forEach((s, i) => {
        const z = ((s.z - t * (0.06 + 0.05 * s.g)) % 2.2 + 2.2) % 2.2 - 0.9;
        p[i] = [s.x, s.y + Math.sin(t * 0.4 + i) * 0.03, z];
      });
    };
    sc.start();
  })();

  // ---------- 3D glass orb ----------
  const orb = { mode: "idle" };
  (function makeOrb() {
    const c = $("orbVoice");
    if (!c) return;
    const M = window.M3;
    const sc = M.create(c, { zoom: 0.36, camZ: 3.0 });
    const s = M.icosphere(3);
    const spin = [0, 0.25, 0], rot = [0.25, 0, 0.1];
    const shell = sc.add({ type: "mesh", v: s.v, f: s.f, color: [160, 255, 225], alpha: 0.26, rim: true, emissive: 0.25, spin, rot });
    const inner = sc.add({ type: "lines", loops: [M.circle(120)], color: [210, 255, 238], alpha: 0.55, width: 1, glow: true,
      rot: [1.1, 0, 0.3], spin: [0, 0.9, 0], scale: [0.62, 0.62, 0.62] });
    const inner2 = sc.add({ type: "lines", loops: [M.circle(120)], color: [92, 242, 211], alpha: 0.45, width: 1, glow: true,
      rot: [0.2, 0.5, 1.2], spin: [0.6, -0.7, 0], scale: [0.8, 0.8, 0.8] });
    const core = sc.add({ type: "points", p: s.v.filter((_, i) => i % 4 === 0).map((p) => [p[0] * 0.45, p[1] * 0.45, p[2] * 0.45]),
      color: [255, 255, 255], size: 1.6, alpha: 0.9, glow: true, spin, rot });
    sc.onFrame = (t) => {
      const m = orb.mode;
      const sp = m === "listen" ? 2.6 : m === "speak" ? 1.9 : m === "think" ? 1.4 : 1;
      spin[1] = 0.25 * sp;
      inner.spin[1] = 0.9 * sp; inner2.spin[1] = -0.7 * sp;
      const a = 1 + (m === "listen" ? 0.06 : 0.02) * Math.sin(t * (m === "listen" ? 8 : 2.2));
      shell.scale = [a, a, a];
      shell.alpha = m === "idle" ? 0.26 : 0.36;
      core.alpha = m === "listen" ? 1 : 0.85;
    };
    sc.start();
  })();
  function orbMode() { return listening ? "listen" : speaking ? "speak" : thinking ? "think" : "idle"; }
  function syncOrb() { orb.mode = orbMode(); setVoiceUI(); }

  // ---------- screens ----------
  function show(name) {
    $$(".screen").forEach((s) => s.classList.toggle("active", s.id === "s-" + name));
    if (name !== "voice" && listening) stopVoice();
    if (name === "chat") renderChat();
    if (name === "home") renderHome();
  }

  // ---------- data ----------
  function addMsg(role, text) {
    D.convos.push({ role, text, at: Date.now() });
    if (D.convos.length > 300) D.convos.shift();
    S.save();
    if ($("s-chat").classList.contains("active")) renderChat();
    renderHome();
    if (role === "ai") {
      $("vText").textContent = text;
      if (AT && AT.overlayReply) AT.overlayReply({ text }).then((r) => { if (!(r && r.shown)) speak(text); }).catch(() => speak(text));
      else speak(text);
    }
  }
  function renderChat() {
    const box = $("chatList");
    const near = box.scrollHeight - box.scrollTop - box.clientHeight < 80;
    let html = "";
    if (!D.convos.length) {
      html = '<div class="hi"><b>Hi I\'m Lumi</b><small>Let\'s talk, imagine, and grow together</small></div>';
    }
    D.convos.forEach((m) => {
      if (m.role === "ai") {
        html += '<div class="bubble ai">' + esc(m.text) + '<div class="acts"><button data-act="copy" data-text="' + esc(m.text) +
          '">Copy</button><button data-act="regen">Regenerate</button></div></div>';
      } else if (m.role === "user") {
        html += '<div class="bubble user">' + esc(m.text) + "</div>";
      } else {
        html += '<div class="bubble sys">' + esc(m.text) + "</div>";
      }
    });
    if (thinking) html += '<div class="bubble ai typing"><span></span><span></span><span></span></div>';
    box.innerHTML = html;
    if (near || thinking) box.scrollTop = box.scrollHeight;
  }
  function renderHome() {
    const name = D.name || "Alexa";
    $("avatarInit").textContent = name.charAt(0).toUpperCase();
    $("nameLine").textContent = name;
    const h = new Date().getHours();
    $("greet").textContent = h < 12 ? "Good morning," : h < 17 ? "Good afternoon," : "Good evening,";
    const seen = {}, list = [];
    for (let i = D.convos.length - 1; i >= 0 && list.length < 4; i--) {
      const m = D.convos[i];
      if (m.role === "user" && !seen[m.text]) { seen[m.text] = true; list.push(m.text); }
    }
    $("recentList").innerHTML = list.length ? list.map((t, i) =>
      '<button class="rrow" data-act="recent" data-i="' + i + '">' + ico("search") + "<span>" + esc(t) + "</span>" + ico("arrow") + "</button>").join("")
      : '<div class="empty">এখনো কোনো অনুসন্ধান নেই। উপরে প্রশ্ন লিখুন।</div>';
    $("recentList").dataset.items = JSON.stringify(list);
    const unread = D.memories.length;
    $("badge").textContent = unread;
    $("badge").hidden = unread === 0;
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
    thinking = true; syncOrb(); renderChat();
    try {
      const hist = D.convos.filter((m) => m.role === "user" || m.role === "ai").slice(-12)
        .map((m) => ({ role: m.role === "user" ? "user" : "assistant", content: m.text }));
      const out = await AG.provider.chat([{ role: "system", content: SYSTEM }].concat(hist));
      thinking = false; syncOrb(); addMsg("ai", out);
    } catch (e) {
      thinking = false; syncOrb();
      addMsg("ai", e.message + "। এখনো কমান্ড দিতে পারেন: open, tap, note:, remind, agent:");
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
    for (let i = D.convos.length - 1; i >= 0; i--) if (D.convos[i].role === "ai") { D.convos.splice(i, 1); break; }
    S.save(); askAI();
  }

  AG.on("log", (e) => {
    const msg = e.msg || "";
    Object.keys(pending).forEach((title) => {
      if (msg.indexOf("✔ " + title) === 0 || msg.indexOf("✖ " + title) === 0) {
        delete pending[title];
        addMsg("sys", (msg.indexOf("✔") === 0 ? "সম্পন্ন: " : "ব্যর্থ: ") + msg.replace(/^[✔✖] /, ""));
      }
    });
  });
  AG.on("notify", (m) => { toast(m); addMsg("sys", m); });

  // ---------- voice ----------
  function setVoiceUI() {
    $("vMic").classList.toggle("on", listening);
    $("vCaption").textContent = listening ? "Go ahead, I'm listening..." : speaking ? "Lumi is speaking..." : thinking ? "Lumi is thinking..." : "Tap the mic to talk";
  }
  function startVoice() {
    if (!SR) { toast("এই ডিভাইসে ভয়েস ইনপুট নেই"); return; }
    if (listening) { stopVoice(); return; }
    rec = new SR();
    rec.lang = D.settings.lang; rec.interimResults = true; live = "";
    rec.onresult = (e) => {
      live = Array.from(e.results).map((r) => r[0].transcript).join(" ");
      $("vText").textContent = live || "শুনছি…";
    };
    rec.onend = () => {
      listening = false; syncOrb();
      const t = live.trim(); live = "";
      if (t) send(t);
    };
    rec.onerror = () => { listening = false; syncOrb(); };
    try { rec.start(); listening = true; syncOrb(); } catch (e) { toast("ভয়েস শুরু করা যায়নি"); }
  }
  function stopVoice() { try { rec && rec.stop(); } catch (e) {} listening = false; syncOrb(); }

  // ---------- sheet ----------
  function openSheet() {
    $("sheetList").innerHTML = D.convos.length ? D.convos.slice(-12).reverse().map((m) =>
      '<div class="srow">' + esc(m.text) + "</div>").join("") : '<div class="srow">এখনো কোনো কার্যকলাপ নেই।</div>';
    $("sheet").hidden = false;
  }

  // ---------- events ----------
  document.addEventListener("click", (e) => {
    const el = e.target.closest("[data-act]");
    if (!el) return;
    switch (el.dataset.act) {
      case "go-home": show("home"); break;
      case "go-chat": show("chat"); break;
      case "voice-open": show("voice"); setTimeout(startVoice, 350); break;
      case "voice-toggle": startVoice(); break;
      case "chip": { show("chat"); send(el.dataset.q); break; }
      case "recent": {
        const list = JSON.parse($("recentList").dataset.items || "[]");
        const q = list[Number(el.dataset.i)];
        if (q) { show("chat"); send(q); }
        break;
      }
      case "notify": openSheet(); break;
      case "sheet-close": $("sheet").hidden = true; break;
      case "clear-chat": D.convos = []; S.save(); renderChat(); renderHome(); toast("চ্যাট মুছে ফেলা হলো"); break;
      case "regen": regen(); break;
      case "copy": {
        const text = el.dataset.text || "";
        if (navigator.clipboard && navigator.clipboard.writeText) navigator.clipboard.writeText(text).then(() => toast("কপি হলো"), () => toast("কপি হয়নি"));
        break;
      }
    }
  });
  $("homeAsk").addEventListener("submit", (e) => {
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
  renderHome(); renderChat(); setVoiceUI();
  if (!D.convos.length) addMsg("ai", "স্বাগতম। আমি Lumi। কথা বলুন, লিখুন, অথবা ফোনে কাজ করতে বলুন।");
  if (AT && AT.addListener) AT.addListener("overlayMessage", (d) => { if (d && d.text) send(d.text); });
  if (AT && AT.overlayStatus) {
    AT.overlayStatus().then((st) => { if (st.granted) AT.showOrb(); }).catch(() => {});
    document.addEventListener("visibilitychange", () => { if (AT.setOrbVisible) AT.setOrbVisible({ visible: !document.hidden }).catch(() => {}); });
  }
  window.LUMI = { send, show };
})();
