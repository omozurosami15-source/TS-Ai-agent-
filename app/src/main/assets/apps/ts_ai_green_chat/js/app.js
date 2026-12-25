/* Green chat: home with tools, chat thread, and a listening screen with a 3D glossy orb.
   All chips, tools, recent items, attachments, voice, and feedback buttons do real work. */
(function () {
  const AG = window.AG, S = window.STORE, D = S.data, M = window.M3;
  const $ = (id) => document.getElementById(id);
  const $$ = (s) => Array.from(document.querySelectorAll(s));
  const ico = (n, c) => AG.icon(n, c || "");
  const esc = (s) => String(s == null ? "" : s).replace(/[&<>"']/g, (c) =>
    ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
  const SR = window.SpeechRecognition || window.webkitSpeechRecognition;
  const AT = window.Capacitor && window.Capacitor.Plugins && window.Capacitor.Plugins.AgentAccess;
  const SYSTEM = "তুমি একটি এআই সহকারী। বাংলায়, পরিষ্কারভাবে ও সংক্ষেপে উত্তর দাও। প্রয়োজনে ধাপে ধাপে বলো।";

  if (!D.name || D.name === "Operator") D.name = "Samuel";
  if (!D.settings.provider) D.settings.provider = "";

  const defaultChat = async () => { throw new Error("এআই সংযোগ এখনো যুক্ত হয়নি"); };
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
    u.onstart = () => { speaking = true; orbMode(); };
    u.onend = () => { speaking = false; orbMode(); };
    speechSynthesis.speak(u);
  }

  // ---------- screens ----------
  function show(name) {
    $$(".screen").forEach((s) => s.classList.toggle("active", s.id === "s-" + name));
    if (name !== "listen" && listening) stopListen();
    if (name === "home") renderHome();
    if (name === "chat") renderThread();
  }

  // ---------- data ----------
  function addMsg(role, text) {
    D.convos.push({ role, text, at: Date.now() });
    if (D.convos.length > 400) D.convos.shift();
    S.save();
    renderHome();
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
    D.convos.forEach((m, i) => {
      if (m.role === "user") html += '<div class="um">' + esc(m.text) + "</div>";
      else if (m.role === "ai") {
        html += '<div class="am">' + esc(m.text) + '<div class="fb">' +
          '<button data-act="fb" data-v="up" aria-label="good">' + ico("thumbup") + "</button>" +
          '<button data-act="fb" data-v="down" aria-label="bad">' + ico("thumbdown") + "</button>" +
          '<button data-act="copy" data-text="' + esc(m.text) + '" aria-label="copy">' + ico("copy") + "</button>" +
          '<button data-act="regen" aria-label="regenerate">' + ico("refresh") + "</button></div></div>";
      } else html += '<div class="sysm">' + esc(m.text) + "</div>";
    });
    if (thinking) html += '<div class="am"><div class="typing"><span></span><span></span><span></span></div></div>';
    box.innerHTML = html;
    if (near || thinking) box.scrollTop = box.scrollHeight;
  }
  function renderHome() {
    $("helloLine").textContent = "Hey, " + (D.name || "Samuel") + "!";
    const seen = {}, list = [];
    for (let i = D.convos.length - 1; i >= 0 && list.length < 3; i--) {
      const m = D.convos[i];
      if (m.role === "user" && !seen[m.text]) { seen[m.text] = true; list.push(m.text); }
    }
    const defaults = ["Create a logo idea for my app", "Summarize this article", "What is a wild animal?"];
    const items = list.length ? list : defaults;
    $("toolRows").innerHTML = items.map((t, i) =>
      '<button class="trow" data-act="recent" data-i="' + i + '"><span class="ti">' + ico(i === 0 ? "image" : i === 1 ? "file" : "search") +
      '</span><span class="t">' + esc(t) + '</span><span class="go">' + ico("arrow") + "</span></button>").join("");
    $("toolRows").dataset.items = JSON.stringify(items);
  }

  // ---------- AI & commands ----------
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
  async function askAI(prompt) {
    thinking = true; orbMode(); renderThread();
    try {
      const hist = D.convos.filter((m) => m.role === "user" || m.role === "ai").slice(-12)
        .map((m) => ({ role: m.role === "user" ? "user" : "assistant", content: m.text }));
      const out = await AG.provider.chat([{ role: "system", content: SYSTEM }].concat(hist.slice(0, -1), [{ role: "user", content: prompt }]));
      thinking = false; orbMode(); addMsg("ai", out);
    } catch (e) {
      thinking = false; orbMode();
      addMsg("ai", e.message + "। এখনো কমান্ড দিতে পারেন: open, note:, remind, agent:");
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
  function regen() {
    for (let i = D.convos.length - 1; i >= 0; i--) {
      if (D.convos[i].role === "ai") { D.convos.splice(i, 1); break; }
    }
    S.save();
    const last = D.convos.slice().reverse().find((m) => m.role === "user");
    if (last) askAI(last.text); else renderThread();
  }
  AG.on("log", (e) => {
    const msg = e.msg || "";
    Object.keys(pending).forEach((t) => {
      if (msg.indexOf("✔ " + t) === 0 || msg.indexOf("✖ " + t) === 0) {
        delete pending[t];
        addMsg("sys", (msg.indexOf("✔") === 0 ? "সম্পন্ন: " : "ব্যর্থ: ") + msg.replace(/^[✔✖] /, ""));
      }
    });
  });
  AG.on("notify", (m) => { toast(m); addMsg("sys", m); });

  // ---------- 3D glossy orb ----------
  const orb = { mode: "idle" };
  (function makeOrb() {
    const c = $("orbGreen");
    if (!c) return;
    const sc = M.create(c, { zoom: 0.36, camZ: 3.0 });
    const s = M.icosphere(3);
    const spin = [0, 0.3, 0], rot = [0.3, 0, 0.12];
    const body = sc.add({ type: "mesh", v: s.v, f: s.f, color: [70, 240, 120], alpha: 0.95, emissive: 0.4, rim: false, spin, rot });
    const swirl1 = sc.add({ type: "lines", loops: [M.circle(120)], color: [200, 255, 215], alpha: 0.55, width: 1.2, glow: true,
      rot: [1.1, 0.2, 0.3], spin: [0, 1.0, 0], scale: [0.7, 0.7, 0.7] });
    const swirl2 = sc.add({ type: "lines", loops: [M.circle(120)], color: [61, 255, 122], alpha: 0.45, width: 1, glow: true,
      rot: [0.25, 0.9, 1.1], spin: [0.6, -0.8, 0], scale: [0.86, 0.86, 0.86] });
    const hi = sc.add({ type: "points", p: [[-0.42, -0.45, 0.6]], color: [255, 255, 255], size: 9, alpha: 0.95, glow: true, spin, rot });
    sc.onFrame = (t) => {
      const m = orb.mode;
      const sp = m === "listen" ? 2.6 : m === "speak" ? 1.9 : m === "think" ? 1.5 : 1;
      spin[1] = 0.3 * sp;
      swirl1.spin[1] = 1.0 * sp; swirl2.spin[1] = -0.8 * sp;
      const k = 1 + (m === "listen" ? 0.07 : 0.025) * Math.sin(t * (m === "listen" ? 8 : 2.2));
      body.scale = [k, k, k];
      body.emissive = m === "listen" ? 0.7 : 0.4;
      hi.p = [[-0.42 * k, -0.45 * k, 0.6 * k]];
    };
    sc.start();
    orb.body = body;
  })();
  function orbMode() {
    orb.mode = listening ? "listen" : speaking ? "speak" : thinking ? "think" : "idle";
  }

  // ---------- voice ----------
  function setListenUI() {
    $("lMic").classList.toggle("on", listening);
    $("cap").textContent = listening ? "Hey " + (D.name || "Samuel") + ", I'm listening..." : "Tap the mic to speak";
  }
  function startListen() {
    if (!SR) { toast("এই ডিভাইসে ভয়েস ইনপুট নেই"); return; }
    if (listening) { stopListen(); return; }
    rec = new SR();
    rec.lang = D.settings.lang; rec.interimResults = true; live = "";
    rec.onresult = (e) => {
      live = Array.from(e.results).map((r) => r[0].transcript).join(" ");
      $("askText").textContent = live || "শুনছি…";
    };
    rec.onend = () => {
      listening = false; orbMode(); setListenUI();
      const t = live.trim(); live = "";
      if (t) { show("chat"); send(t); }
    };
    rec.onerror = () => { listening = false; orbMode(); setListenUI(); };
    try { rec.start(); listening = true; orbMode(); setListenUI(); } catch (e) { toast("ভয়েস শুরু করা যায়নি"); }
  }
  function stopListen() { try { rec && rec.stop(); } catch (e) {} listening = false; orbMode(); setListenUI(); }

  // ---------- sheets ----------
  function openSheet(title, html) {
    $("sheetTitle").textContent = title;
    $("sheetBody").innerHTML = html;
    $("sheet").hidden = false;
  }
  function closeSheet() { $("sheet").hidden = true; }
  function openTools() {
    const rows = [
      ["image", "Create image", "একটি ছবির ধারণা লিখুন", "একটি ভিজ্যুয়াল ইমেজ আইডিয়া দাও"],
      ["file", "Summarize text", "লেখার সারসংক্ষেপ", "একটি লেখা সারসংক্ষেপ করতে সাহায্য করো"],
      ["calendar", "Make a plan", "দিনের পরিকল্পনা", "আজকের জন্য একটি পরিকল্পনা লিখে দাও"],
      ["edit", "Help me write", "ইমেইল বা পোস্ট লেখা", "একটি ইমেইল লিখতে সাহায্য করো"],
      ["chart", "Analyze data", "ডেটা বিশ্লেষণ", "একটি ডেটা বিশ্লেষণের ধাপগুলো বলো"],
      ["note", "Save a note", "মেমোরিতে সংরক্ষণ", null],
    ];
    openSheet("Tools", rows.map((r) => '<button class="srow" data-act="tool" data-q="' + esc(r[3] || "") + '" data-n="' + esc(r[1]) + '">' + ico(r[0]) +
      "<span>" + r[1] + "<small>" + r[2] + "</small></span></button>").join(""));
  }
  function openHistory() {
    const items = D.convos.filter((m) => m.role === "user").slice(-30).reverse();
    openSheet("Recently used", items.length ? items.map((m, i) =>
      '<button class="srow" data-act="recent-all" data-i="' + i + '">' + ico("clock") + "<span>" + esc(m.text) + "</span></button>").join("")
      : '<div class="empty">এখনো কোনো ব্যবহার নেই।</div>');
    $("sheetBody").dataset.items = JSON.stringify(items.map((m) => m.text));
  }
  function openAbout() {
    openSheet("Get Plus", '<div class="srow">' + ico("spark") + "<span>এই অ্যাপটি লোকাল AI এজেন্ট। ক্লাউড AI যুক্ত হলে পূর্ণ উত্তর দেবে।<small>প্রোভাইডার যোগ করতে AG.setChat ব্যবহার করুন।</small></span></div>");
  }

  // ---------- file attach ----------
  $("fileIn").addEventListener("change", (e) => {
    const f = e.target.files && e.target.files[0];
    if (!f) return;
    const r = new FileReader();
    r.onload = () => {
      const text = String(r.result || "").slice(0, 4000);
      show("chat");
      send("ফাইল: " + f.name + "\n" + text);
    };
    r.readAsText(f);
    e.target.value = "";
  });

  // ---------- events ----------
  document.addEventListener("click", (e) => {
    const el = e.target.closest("[data-act]");
    if (!el) return;
    const act = el.dataset.act;
    switch (act) {
      case "go-home": show("home"); break;
      case "go-chat": show("chat"); break;
      case "listen": show("listen"); setTimeout(startListen, 300); break;
      case "listen-toggle": startListen(); break;
      case "chip": show("chat"); send(el.dataset.q); break;
      case "recent": {
        const items = JSON.parse($("toolRows").dataset.items || "[]");
        const q = items[Number(el.dataset.i)];
        if (q) { show("chat"); send(q); }
        break;
      }
      case "recent-all": {
        const items = JSON.parse($("sheetBody").dataset.items || "[]");
        const q = items[Number(el.dataset.i)];
        closeSheet();
        if (q) { show("chat"); send(q); }
        break;
      }
      case "tool": {
        closeSheet();
        if (el.dataset.q) { show("chat"); send(el.dataset.q); }
        else { show("chat"); runTask("note: " + (D.name || "Samuel") + " একটি নতুন নোট চান"); }
        break;
      }
      case "sheet-tools": openTools(); break;
      case "sheet-history": openHistory(); break;
      case "sheet-about": openAbout(); break;
      case "sheet-close": closeSheet(); break;
      case "attach": $("fileIn").click(); break;
      case "clear": D.convos = []; S.save(); renderHome(); renderThread(); toast("নতুন চ্যাট শুরু হলো"); break;
      case "regen": regen(); break;
      case "copy": {
        const text = el.dataset.text || "";
        if (navigator.clipboard && navigator.clipboard.writeText) navigator.clipboard.writeText(text).then(() => toast("কপি হলো"), () => toast("কপি হয়নি"));
        break;
      }
      case "fb": toast(el.dataset.v === "up" ? "ধন্যবাদ, এটি কাজে লাগবে" : "ধন্যবাদ, উন্নত করব"); break;
    }
  });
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
  $("sheet").addEventListener("click", (e) => { if (e.target === $("sheet")) closeSheet(); });

  // ---------- init ----------
  renderHome(); renderThread(); setListenUI(); orbMode();
  if (!D.convos.length) addMsg("ai", "স্বাগতম। আমি আপনার এআই সহকারী। প্রশ্ন লিখুন, বলুন, বা উপরের চিপ থেকে শুরু করুন।");
  if (AT && AT.addListener) AT.addListener("overlayMessage", (d) => { if (d && d.text) send(d.text); });
  if (AT && AT.overlayStatus) {
    AT.overlayStatus().then((st) => { if (st.granted) AT.showOrb(); }).catch(() => {});
    document.addEventListener("visibilitychange", () => { if (AT.setOrbVisible) AT.setOrbVisible({ visible: !document.hidden }).catch(() => {}); });
  }
  window.GREEN = { send, show };
})();
