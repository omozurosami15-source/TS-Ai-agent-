/* AI Agent holo app: panels, chat, voice, briefing. Real data, real actions. */
(function () {
  const AG = window.AG, S = window.STORE, D = S.data;
  const $ = (id) => document.getElementById(id);
  const ico = (n, c) => AG.icon(n, c || "");
  const esc = (s) => String(s == null ? "" : s).replace(/[&<>"']/g, (c) =>
    ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
  const pad = (n) => String(n).padStart(2, "0");
  const today = () => { const d = new Date(); return d.getFullYear() + "-" + pad(d.getMonth() + 1) + "-" + pad(d.getDate()); };
  const SR = window.SpeechRecognition || window.webkitSpeechRecognition;
  const AT = window.Capacitor && window.Capacitor.Plugins && window.Capacitor.Plugins.AgentAccess;
  const SYSTEM = "তুমি একটি এআই এজেন্ট। বাংলায়, সংক্ষেপে ও স্পষ্টভাবে উত্তর দাও। ফোনে কাজ করতে বললে ধাপগুলো বলো।";

  const defaultChat = async () => { throw new Error("এআই সংযোগ এখনো যুক্ত হয়নি"); };
  AG.provider.chat = defaultChat;
  AG.setChat = (fn) => { AG.provider.chat = fn; };

  const pending = {};
  const feedLines = [];
  let listening = false, rec = null, live = "", thinking = false;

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
    u.onstart = () => window.HOLO && HOLO.activity(1);
    u.onend = () => window.HOLO && HOLO.activity(0);
    speechSynthesis.speak(u);
  }

  // ---------- chat ----------
  function addMsg(role, text) {
    D.convos.push({ role, text, at: Date.now() });
    if (D.convos.length > 300) D.convos.shift();
    S.save();
    renderMsgs();
    if (role === "ai") {
      if (AT && AT.overlayReply) AT.overlayReply({ text }).then((r) => { if (!(r && r.shown)) speak(text); }).catch(() => speak(text));
      else speak(text);
      if ($("voice").hidden === false) $("vText").textContent = text;
    }
  }
  function renderMsgs() {
    const box = $("msgs");
    const near = box.scrollHeight - box.scrollTop - box.clientHeight < 80;
    let html = "";
    if (!D.convos.length) html = '<div class="msg sys">কথা শুরু করুন। লিখুন, বলুন, অথবা: open YouTube, note: আজকের কাজ, remind 5 ...</div>';
    D.convos.forEach((m) => {
      if (m.role === "ai") {
        html += '<div class="msg ai">' + esc(m.text) + '<div class="acts"><button data-act="copy" data-text="' + esc(m.text) + '">Copy</button>' +
          '<button data-act="regen">Regenerate</button></div></div>';
      } else if (m.role === "user") {
        html += '<div class="msg user">' + esc(m.text) + "</div>";
      } else {
        html += '<div class="msg sys">' + esc(m.text) + "</div>";
      }
    });
    if (thinking) html += '<div class="msg ai typing"><span></span><span></span><span></span></div>';
    box.innerHTML = html;
    if (near || thinking) box.scrollTop = box.scrollHeight;
  }
  function runTask(text) {
    const task = AG.parse(text);
    if (task.type === "note") {
      D.memories.unshift({ id: S.uid(), text: task.text, tags: [], src: "note", at: Date.now() });
      S.save();
    }
    AG.enqueue(task);
    pending[task.title] = true;
    addMsg("sys", "কাজ শুরু হলো: " + task.title);
    refreshPanels();
  }
  async function askAI() {
    thinking = true; renderMsgs(); window.HOLO && HOLO.activity(0.6);
    try {
      const hist = D.convos.filter((m) => m.role === "user" || m.role === "ai").slice(-12)
        .map((m) => ({ role: m.role === "user" ? "user" : "assistant", content: m.text }));
      const out = await AG.provider.chat([{ role: "system", content: SYSTEM }].concat(hist));
      thinking = false; addMsg("ai", out);
    } catch (e) {
      thinking = false;
      addMsg("ai", e.message + "। এখনো কমান্ড দিতে পারেন: open, tap, type, note:, remind, agent:");
    }
    window.HOLO && HOLO.activity(0);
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
    for (let i = D.convos.length - 1; i >= 0; i--) {
      if (D.convos[i].role === "ai") { D.convos.splice(i, 1); break; }
    }
    S.save(); askAI();
  }

  // task results return into the chat
  AG.on("log", (e) => {
    const msg = e.msg || "";
    feedLines.unshift({ msg, t: Date.now() });
    if (feedLines.length > 40) feedLines.pop();
    $("lastFeed").textContent = msg.replace(/^[▶✔✖·] ?/, "").slice(0, 60);
    Object.keys(pending).forEach((title) => {
      if (msg.indexOf("✔ " + title) === 0 || msg.indexOf("✖ " + title) === 0) {
        delete pending[title];
        addMsg("sys", (msg.indexOf("✔") === 0 ? "সম্পন্ন: " : "ব্যর্থ: ") + msg.replace(/^[✔✖] /, ""));
      }
    });
    refreshPanels();
  });
  AG.on("notify", (m) => { toast(m); addMsg("sys", m); });

  // ---------- voice ----------
  function setVoice(v) {
    listening = v;
    $("vMic").classList.toggle("on", v);
    $("vState").textContent = v ? "Listening" : "Tap to speak";
    window.HOLO && HOLO.activity(v ? 1 : 0);
  }
  function startVoice() {
    if (!SR) { toast("এই ডিভাইসে ভয়েস ইনপুট নেই"); return; }
    if (listening) { stopVoice(); return; }
    rec = new SR();
    rec.lang = D.settings.lang; rec.interimResults = true; live = "";
    rec.onresult = (e) => {
      live = Array.from(e.results).map((r) => r[0].transcript).join(" ");
      $("vText").textContent = live;
    };
    rec.onend = () => {
      setVoice(false);
      const t = live.trim(); live = "";
      if (t) send(t);
    };
    rec.onerror = () => setVoice(false);
    try { rec.start(); setVoice(true); } catch (e) { toast("ভয়েস শুরু করা যায়নি"); }
  }
  function stopVoice() { try { rec && rec.stop(); } catch (e) {} setVoice(false); }

  // ---------- panels ----------
  function refreshPanels() {
    const open = D.tasks.filter((t) => !t.done).sort((a, b) => (a.due || "9").localeCompare(b.due || "9"));
    $("taskCount").textContent = open.length;
    $("nextTask").textContent = open.length ? open[0].title + (open[0].due ? " · " + open[0].due.slice(11, 16) : "") : "কোনো কাজ নেই";
    $("memCount").textContent = D.memories.length;
    const nb = $("feedBadge");
    nb.textContent = feedLines.length > 99 ? "99+" : feedLines.length;
    nb.hidden = feedLines.length === 0;
    const aiOn = AG.provider.chat !== defaultChat;
    $("sysState").textContent = aiOn ? "AI Online" : "Optimal";
  }
  let lastCpu = 0;
  let frameAcc = 0, frameCnt = 0, lastT = performance.now();
  (function sampleFrames(now) {
    frameAcc += Math.max(0, now - lastT - 16.7); frameCnt++; lastT = now;
    requestAnimationFrame(sampleFrames);
  })(lastT);
  function tickSystem() {
    lastCpu = Math.max(0, Math.min(100, Math.round((frameCnt ? frameAcc / frameCnt : 0) / 16.7 * 100)));
    frameAcc = 0; frameCnt = 0;
    $("cpuTxt").textContent = lastCpu + "%";
    $("cpuBar").style.width = lastCpu + "%";
    if (performance.memory) {
      $("ramTxt").textContent = Math.round(performance.memory.usedJSHeapSize / performance.memory.jsHeapSizeLimit * 100) + "%";
    }
    refreshPanels();
  }
  function tickClock() {
    const d = new Date();
    $("clock").textContent = pad(d.getHours()) + ":" + pad(d.getMinutes());
    $("date").textContent = d.toLocaleDateString("en-US", { weekday: "short", month: "short", day: "numeric" });
    const h = d.getHours();
    $("greet").textContent = (h < 12 ? "Good morning" : h < 17 ? "Good afternoon" : "Good evening") + ", " + (D.name || "there");
  }

  // ---------- briefing ----------
  function briefing() {
    const due = D.tasks.filter((t) => !t.done && (t.due || "").slice(0, 10) === today());
    const open = D.tasks.filter((t) => !t.done).length;
    const txt = "আজকের ব্রিফিং। আজ " + due.length + "টি নির্ধারিত কাজ, মোট খোলা কাজ " + open + "টি, মেমোরি " +
      D.memories.length + "টি।" + (due.length ? " প্রথম কাজ: " + due[0].title + "।" : "");
    openSheet("chat");
    addMsg("ai", txt);
  }

  // ---------- sheets ----------
  function openSheet(name) {
    document.querySelectorAll(".sheet").forEach((s) => { s.hidden = s.id !== name; });
    if (name === "chat") { renderMsgs(); setTimeout(() => $("chatInput").focus(), 300); }
    if (name === "activity") {
      $("actList").innerHTML = feedLines.length ? feedLines.slice(0, 40).map((f) =>
        '<div class="row">' + esc(f.msg) + "<small>" + new Date(f.t).toLocaleTimeString("en-GB", { hour: "2-digit", minute: "2-digit" }) + "</small></div>").join("")
        : '<div class="row">এখনো কোনো কার্যকলাপ নেই।</div>';
    }
  }
  function closeSheets() {
    document.querySelectorAll(".sheet").forEach((s) => { s.hidden = true; });
    if (listening) stopVoice();
  }

  // ---------- events ----------
  document.addEventListener("click", (e) => {
    const el = e.target.closest("[data-act]");
    if (!el) return;
    switch (el.dataset.act) {
      case "chat-open": openSheet("chat"); break;
      case "chat-close": closeSheets(); break;
      case "voice-open": openSheet("voice"); setTimeout(startVoice, 350); break;
      case "voice-close": closeSheets(); break;
      case "voice-toggle": startVoice(); break;
      case "sheet": openSheet("activity"); break;
      case "sheet-close": closeSheets(); break;
      case "sheet-tasks": openSheet("chat"); send("agent: আমার খোলা কাজগুলোর তালিকা দাও"); break;
      case "brief": briefing(); break;
      case "copy": {
        const text = el.dataset.text || "";
        if (navigator.clipboard && navigator.clipboard.writeText) navigator.clipboard.writeText(text).then(() => toast("কপি হলো"), () => toast("কপি হয়নি"));
        else toast("কপি সাপোর্ট নেই");
        break;
      }
      case "regen": regen(); break;
    }
  });
  $("chatForm").addEventListener("submit", (e) => {
    e.preventDefault();
    const v = $("chatInput").value.trim();
    if (!v) return;
    $("chatInput").value = "";
    send(v);
  });

  // ---------- init ----------
  tickClock(); setInterval(tickClock, 15000);
  tickSystem(); setInterval(tickSystem, 1000);
  refreshPanels();
  if (!D.convos.length) addMsg("ai", "স্বাগতম। আমি আপনার এআই এজেন্ট। কথা বলুন, লিখুন, অথবা ফোনে কাজ করতে বলুন।");
  if (AT && AT.addListener) AT.addListener("overlayMessage", (d) => { if (d && d.text) send(d.text); });
  if (AT && AT.overlayStatus) {
    AT.overlayStatus().then((st) => { if (st.granted) AT.showOrb(); }).catch(() => {});
    document.addEventListener("visibilitychange", () => {
      if (AT.setOrbVisible) AT.setOrbVisible({ visible: !document.hidden }).catch(() => {});
    });
  }
  window.HOLO_APP = { send, openSheet };
})();
