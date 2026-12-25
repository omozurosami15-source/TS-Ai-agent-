/* Dashboard logic: every panel, view and control is wired to real data and real actions. */
(function () {
  const AG = window.AG, S = window.STORE, D = S.data, FX = window.FX;
  const $ = (id) => document.getElementById(id);
  const $$ = (s) => Array.from(document.querySelectorAll(s));
  const ico = (n, c) => AG.icon(n, c || "");
  const esc = (s) => String(s == null ? "" : s).replace(/[&<>"']/g, (c) =>
    ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
  const pad = (n) => String(n).padStart(2, "0");
  const today = () => { const d = new Date(); return d.getFullYear() + "-" + pad(d.getMonth() + 1) + "-" + pad(d.getDate()); };
  const dayOf = (iso) => (iso || "").slice(0, 10);
  const fmtT = (ms) => { const d = new Date(ms); return pad(d.getHours()) + ":" + pad(d.getMinutes()); };
  const localInput = (plusMin) => {
    const d = new Date(Date.now() + (plusMin || 0) * 60000);
    return d.getFullYear() + "-" + pad(d.getMonth() + 1) + "-" + pad(d.getDate()) + "T" + pad(d.getHours()) + ":" + pad(d.getMinutes());
  };
  const SR = window.SpeechRecognition || window.webkitSpeechRecognition;
  const AT = window.Capacitor && window.Capacitor.Plugins && window.Capacitor.Plugins.AgentAccess;

  const TOOLS = [
    { id: "device", name: "Device Control", desc: "open · tap · type · swipe: ফোনের স্ক্রিনে কাজ", ico: "tap" },
    { id: "agent", name: "Screen Agent", desc: "agent: স্ক্রিন দেখে ধাপে ধাপে কাজ", ico: "eye" },
    { id: "chat", name: "AI Chat", desc: "মুক্ত কথোপকথন (AI যুক্ত হলে)", ico: "chat" },
    { id: "note", name: "Notes & Memory", desc: "note: মেমোরিতে সংরক্ষণ", ico: "note" },
    { id: "remind", name: "Reminders", desc: "remind: সময়মতো মনে করিয়ে দেওয়া", ico: "clock" },
    { id: "csv", name: "CSV Analyzer", desc: "csv: সারি, যোগফল, গড়", ico: "table" },
    { id: "wait", name: "Wait Step", desc: "wait: ধাপের মাঝে অপেক্ষা", ico: "clock" },
  ];
  const AGENTS = [
    { id: "coding", name: "Coding Agent", role: "কোড লেখা ও ঠিক করা", ico: "note" },
    { id: "research", name: "Research Agent", role: "তথ্য খোঁজা ও সারসংক্ষেপ", ico: "eye" },
    { id: "memory", name: "Memory Agent", role: "মেমোরিতে খোঁজা", ico: "memory" },
    { id: "browser", name: "Browser Agent", role: "অ্যাপ বা ব্রাউজার খোলা", ico: "open" },
    { id: "task", name: "Task Agent", role: "নতুন কাজ যোগ করা", ico: "task" },
    { id: "system", name: "System Agent", role: "সিস্টেম রিপোর্ট", ico: "activity" },
  ];
  const PROVIDERS = [
    { id: "claude", name: "Claude", ico: "spark" },
    { id: "openai", name: "OpenAI", ico: "cpu" },
    { id: "gemini", name: "Gemini", ico: "globe" },
    { id: "openrouter", name: "OpenRouter", ico: "layers" },
    { id: "ollama", name: "Ollama (local)", ico: "memory" },
    { id: "copilot", name: "Copilot", ico: "zap" },
  ];
  const TOOL_OF = { device: "device", agent: "agent", ai: "chat", note: "note", remind: "remind", csv: "csv", wait: "wait" };
  const SYSTEM = "তুমি একটি এআই এজেন্ট। ব্যবহারকারীর সাথে সংক্ষেপে ও বন্ধুত্বপূর্ণভাবে বাংলায় কথা বলো। " +
    "ফোনে কাজ করতে বললে কী কী ধাপ নেবে তা বলো।";

  // ---------- AI provider state ----------
  const defaultChat = async () => { throw new Error("এআই সংযোগ এখনো যুক্ত হয়নি"); };
  AG.provider.chat = defaultChat;
  AG.setChat = (fn) => { AG.provider.chat = fn; renderAll(); };
  const llmConnected = () => AG.provider.chat !== defaultChat;

  // ---------- state ----------
  const feedItems = [];
  let taskFilter = "all", calMonth = new Date(), calSel = today();
  let listening = false, rec = null, typingFlag = false, lastCpu = 0, diskPct = 0;
  const agentLast = {};

  // ---------- toast & speech ----------
  let toastT;
  function toast(msg) {
    const t = $("toast");
    t.innerHTML = ico("bell") + "<span></span>";
    t.querySelector("span").textContent = msg;
    t.classList.add("show");
    clearTimeout(toastT);
    toastT = setTimeout(() => t.classList.remove("show"), 3200);
  }
  function speakIf(text) {
    if (!D.settings.speak || !("speechSynthesis" in window)) return;
    speechSynthesis.cancel();
    const u = new SpeechSynthesisUtterance(text);
    u.lang = D.settings.lang;
    u.rate = D.settings.rate || 1;
    speechSynthesis.speak(u);
  }

  // ---------- feed (live intelligence) ----------
  function feed(msg, level) {
    feedItems.unshift({ msg: String(msg), level: level || "info", t: Date.now() });
    if (feedItems.length > 80) feedItems.pop();
    renderFeed();
  }
  AG.on("log", (e) => feed(e.msg, e.level));
  AG.on("notify", (m) => { toast(m); feed(m, "info"); });
  AG.on("queue", () => { renderOverview(); renderTimeline(); renderAgentsCmd(); renderCoreStats(); renderSys(); });

  // ---------- data actions ----------
  function tagsOf(text) {
    const words = text.toLowerCase().match(/[\p{L}\p{N}]{4,}/gu) || [];
    const f = {};
    words.forEach((w) => (f[w] = (f[w] || 0) + 1));
    return Object.keys(f).sort((a, b) => f[b] - f[a]).slice(0, 3);
  }
  function addMemory(text, src) {
    D.memories.unshift({ id: S.uid(), text, tags: tagsOf(text), src: src || "manual", at: Date.now() });
    S.save(); renderAll();
  }
  function addTask(title, due) {
    D.tasks.push({ id: S.uid(), title, due: due || "", done: false, notified: false, at: Date.now() });
    S.save(); renderAll();
  }
  function addDoc(title, text) {
    D.docs.unshift({ id: S.uid(), title, text, at: Date.now() });
    S.save(); renderAll();
  }
  function convoAdd(role, text) {
    D.convos.push({ role, text, at: Date.now() });
    if (D.convos.length > 300) D.convos.shift();
    S.save();
    renderConvos(); renderDrawer();
  }

  function toolOn(id) { return D.tools[id] !== false; }
  function runCommand(text) {
    const task = AG.parse(text);
    const tool = TOOL_OF[task.type];
    if (tool && !toolOn(tool)) {
      feed("টুল বন্ধ আছে: " + tool, "err");
      toast("এই টুলটি Tools & Skills-এ বন্ধ আছে");
      return null;
    }
    if (task.type === "note") addMemory(task.text, "note");
    AG.enqueue(task);
    return task;
  }

  // ---------- talk ----------
  function reply(text) {
    convoAdd("ai", text);
    if (AT && AT.overlayReply) {
      AT.overlayReply({ text }).then((r) => { if (!(r && r.shown)) speakIf(text); }).catch(() => speakIf(text));
    } else {
      speakIf(text);
    }
  }
  async function talk(raw) {
    const text = (raw || "").trim();
    if (!text) return;
    openDrawer();
    convoAdd("user", text);
    const task = AG.parse(text);
    if (task.type !== "ai") {
      runCommand(text);
      reply("কাজ শুরু হলো: " + task.title + ". টাইমলাইনে ধাপগুলো দেখুন।");
      return;
    }
    if (!toolOn("chat")) { reply("AI Chat টুলটি বন্ধ আছে।"); return; }
    typingFlag = true; renderDrawer();
    try {
      const hist = D.convos.slice(-12).map((m) => ({ role: m.role === "user" ? "user" : "assistant", content: m.text }));
      const out = await AG.provider.chat([{ role: "system", content: SYSTEM }].concat(hist));
      typingFlag = false;
      reply(out);
    } catch (e) {
      typingFlag = false;
      reply(e.message + "। এখনো কমান্ড দিতে পারেন: open, tap, type, agent:, note:, remind");
    }
    renderDrawer();
  }
  function openDrawer() { $("drawer").classList.add("open"); renderDrawer(); }
  function closeDrawer() { $("drawer").classList.remove("open"); }
  function renderDrawer() {
    const box = $("drawerMsgs");
    box.innerHTML = D.convos.slice(-30).map((m) =>
      '<div class="msg ' + m.role + '">' + esc(m.text) + "</div>").join("") +
      (typingFlag ? '<div class="msg ai typing"><span></span><span></span><span></span></div>' : "");
    box.scrollTop = box.scrollHeight;
  }

  // ---------- voice ----------
  function setListening(v) {
    listening = v;
    $("voiceBtn").classList.toggle("on", v);
    $("voiceState").textContent = v ? "শুনছি…" : "Tap to Speak";
    syncWave();
  }
  function toggleVoice() {
    if (!SR) { toast("এই ডিভাইসে ভয়েস ইনপুট নেই"); return; }
    if (listening) { try { rec && rec.stop(); } catch (e) {} setListening(false); return; }
    rec = new SR();
    rec.lang = D.settings.lang;
    rec.interimResults = true;
    rec.onresult = (e) => { $("talkInput").value = Array.from(e.results).map((r) => r[0].transcript).join(" "); };
    rec.onend = () => {
      const t = $("talkInput").value.trim();
      $("talkInput").value = "";
      setListening(false);
      if (t) talk(t);
    };
    rec.onerror = () => setListening(false);
    try { rec.start(); setListening(true); } catch (e) { toast("ভয়েস শুরু করা যায়নি"); }
  }

  // ---------- agents ----------
  function runAgent(id, input) {
    if (D.agents[id] === false) { toast("এজেন্টটি বন্ধ আছে"); return "এজেন্টটি বন্ধ আছে"; }
    switch (id) {
      case "coding": talk("কোডিং: " + (input || "সাহায্য করো")); return "কোডিং অনুরোধ পাঠানো হলো";
      case "research": talk("রিসার্চ: " + (input || "আজকের গুরুত্বপূর্ণ বিষয়")); return "রিসার্চ অনুরোধ পাঠানো হলো";
      case "memory": {
        const q = (input || "").toLowerCase();
        const hits = D.memories.filter((m) => !q || m.text.toLowerCase().includes(q));
        return hits.length + " টি মিল পাওয়া গেছে" + (hits[0] ? ": " + hits[0].text.slice(0, 90) : "");
      }
      case "browser": runCommand("open " + (input || "Chrome")); return "অ্যাপ খোলার কাজ পাঠানো হলো";
      case "task":
        if (!input) return "কাজের নাম লিখুন";
        addTask(input, localInput(60));
        return "কাজ যোগ হলো: " + input;
      case "system": return sysReport();
    }
    return "";
  }
  function sysReport() {
    return "UI load " + lastCpu + "%, খোলা কাজ " + D.tasks.filter((t) => !t.done).length +
      ", মেমোরি " + D.memories.length + ", ডকুমেন্ট " + D.docs.length;
  }

  // ---------- workflows ----------
  function runWorkflow(id) {
    const wf = D.workflows.find((w) => w.id === id);
    if (!wf) return;
    feed("ওয়ার্কফ্লো শুরু: " + wf.name, "ok");
    wf.steps.forEach((s) => runCommand(s));
    toast("ওয়ার্কফ্লো চালু: " + wf.name);
  }

  // ---------- rendering ----------
  function sysOk() { return AG.state.failed === 0 && lastCpu < 85; }
  function renderSys() {
    const el = $("sysStatus"), ok = sysOk();
    el.textContent = ok ? "OPTIMAL" : "WARNING";
    el.className = ok ? "ok" : "warn";
    const c2 = $("sysChip2");
    c2.querySelector("b").textContent = ok ? "Optimal" : "Warning";
    c2.querySelector("b").className = ok ? "ok" : "warn";
  }
  function renderNav() {
    const counts = {
      tasks: D.tasks.filter((t) => !t.done).length,
      convos: D.convos.length,
      memory: D.memories.length,
      knowledge: D.docs.length,
      tools: TOOLS.filter((t) => toolOn(t.id)).length,
      workflows: D.workflows.length,
      agents: AGENTS.filter((a) => D.agents[a.id] !== false).length,
    };
    Object.keys(counts).forEach((k) => {
      const el = $("nb-" + k);
      if (!el) return;
      el.textContent = counts[k];
      el.hidden = counts[k] === 0;
    });
  }
  function syncWave() { FX.waveActive(listening || typingFlag); }
  function renderOverview() {
    const on = AGENTS.filter((a) => D.agents[a.id] !== false).length;
    const rows = [
      ["AI Core", AG.state.running ? "Working" : "Active", "spark"],
      ["Memory", D.memories.length + " items", "memory"],
      ["Voice", SR ? (listening ? "Listening" : "Online") : "Unavailable", "mic"],
      ["Agents", on + " active", "layers"],
      ["LLMs", llmConnected() ? "Connected" : "Not connected", "cpu"],
      ["System", sysOk() ? "Optimal" : "Warning", "activity"],
    ];
    $("ovList").innerHTML = rows.map((r) =>
      '<div class="ov-row"><span class="ov-ico">' + ico(r[2]) + '</span><span class="ov-name">' + r[0] +
      '</span><span class="ov-val">' + esc(r[1]) + "</span></div>").join("");
  }
  function renderFeed() {
    $("feedList").innerHTML = feedItems.slice(0, 30).map((f) =>
      '<div class="feed-row ' + f.level + '"><span class="fdot"></span><span class="ftxt">' + esc(f.msg) +
      "</span><time>" + fmtT(f.t) + "</time></div>").join("") || '<div class="empty">কোনো ইভেন্ট নেই</div>';
    $("feedCount").textContent = feedItems.length;
  }
  function renderAgentsCmd() {
    $("agentGrid").innerHTML = AGENTS.map((a) => {
      const on = D.agents[a.id] !== false;
      return '<button class="agent-card ' + (on ? "on" : "") + '" data-act="agent-toggle" data-id="' + a.id + '">' +
        '<span class="ac-ico">' + ico(a.ico) + "</span><b>" + a.name + "</b><small>" + a.role +
        '</small><span class="ac-st">' + (on ? "Active" : "Standby") + "</span></button>";
    }).join("");
  }
  function renderTimeline() {
    const now = Date.now();
    const arr = D.tasks.filter((t) => !t.done)
      .sort((a, b) => (a.due || "9999").localeCompare(b.due || "9999")).slice(0, 6);
    $("timelineList").innerHTML = arr.length ? arr.map((t) => {
      const late = t.due && new Date(t.due).getTime() < now;
      const soon = t.due && !late && new Date(t.due).getTime() - now < 3600000;
      return '<button class="tl ' + (late ? "late" : soon ? "soon" : "") + '" data-act="task-toggle" data-id="' + t.id + '">' +
        '<span class="tl-dot"></span><span class="tl-t">' + (t.due ? t.due.slice(11, 16) : "--:--") +
        '</span><span class="tl-n">' + esc(t.title) + '</span><span class="tl-s">' +
        (late ? "Overdue" : t.due ? "Scheduled" : "Open") + "</span></button>";
    }).join("") : '<div class="empty">কোনো নির্ধারিত কাজ নেই</div>';
  }
  function renderMemoryPanel() {
    $("memCount").textContent = D.memories.length.toLocaleString("en-US");
    const counts = {};
    D.memories.forEach((m) => (m.tags || []).forEach((t) => (counts[t] = (counts[t] || 0) + 1)));
    const top = Object.keys(counts).sort((a, b) => counts[b] - counts[a]).slice(0, 5);
    $("memTags").innerHTML = top.map((t) => '<span class="tag">' + esc(t) + "</span>").join("") || '<span class="muted">ট্যাগ নেই</span>';
    $("memTagCount").textContent = Object.keys(counts).length;
    $("memDocs").textContent = D.docs.length;
    FX.memUpdate(D.memories);
  }
  function renderLLM() {
    const cur = D.settings.provider || "", conn = llmConnected();
    const html = PROVIDERS.map((p) => {
      const active = p.id === cur;
      const st = active && conn ? "Connected" : "Not connected";
      return '<button class="llm ' + (active ? "active" : "") + '" data-act="prov-set" data-id="' + p.id + '">' +
        '<span class="llm-ico">' + ico(p.ico) + '</span><span class="llm-n">' + p.name +
        '</span><span class="llm-s ' + (active && conn ? "ok" : "") + '">' + st + "</span></button>";
    }).join("");
    $("llmList").innerHTML = html;
    $("provList").innerHTML = html;
    $("llmHead").textContent = conn ? "Connected" : "Not connected";
  }
  function renderCoreStats() {
    const s = AG.state;
    $("engStats").innerHTML =
      "<div><b>" + s.queue.length + "</b><span>Tasks</span></div>" +
      "<div><b>" + s.done + "</b><span>Done</span></div>" +
      "<div><b>" + s.failed + "</b><span>Failed</span></div>" +
      "<div><b>" + (llmConnected() ? "Yes" : "No") + "</b><span>LLM</span></div>";
  }
  function renderTasks() {
    let arr = D.tasks.slice().sort((a, b) => (a.due || "9").localeCompare(b.due || "9"));
    if (taskFilter === "open") arr = arr.filter((t) => !t.done);
    if (taskFilter === "done") arr = arr.filter((t) => t.done);
    $("tasksList").innerHTML = arr.length ? arr.map((t) =>
      '<div class="row ' + (t.done ? "done" : "") + '"><button class="chk" data-act="task-toggle" data-id="' + t.id + '">' +
      (t.done ? ico("check") : "") + '</button><div class="row-main"><b>' + esc(t.title) + "</b><small>" +
      (t.due ? dayOf(t.due) + " · " + t.due.slice(11, 16) : "সময় নেই") + '</small></div><button class="ghost" data-act="task-del" data-id="' +
      t.id + '">' + ico("trash") + "</button></div>").join("") : '<div class="empty">কোনো কাজ নেই</div>';
    $$(".filters button").forEach((b) => b.classList.toggle("on", b.dataset.f === taskFilter));
  }
  function renderCalendar() {
    const y = calMonth.getFullYear(), m = calMonth.getMonth();
    $("calTitle").textContent = calMonth.toLocaleString("en-US", { month: "long", year: "numeric" });
    let html = ["Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"].map((d) => '<div class="dow">' + d + "</div>").join("");
    for (let i = 0; i < new Date(y, m, 1).getDay(); i++) html += '<div class="day blank"></div>';
    const days = new Date(y, m + 1, 0).getDate();
    for (let d = 1; d <= days; d++) {
      const key = y + "-" + pad(m + 1) + "-" + pad(d);
      const n = D.tasks.filter((t) => dayOf(t.due) === key).length;
      html += '<button class="day ' + (key === today() ? "today " : "") + (key === calSel ? "sel" : "") +
        '" data-act="cal-day" data-day="' + key + '">' + d + (n ? '<i class="dot"></i>' : "") + "</button>";
    }
    $("calGrid").innerHTML = html;
    const list = D.tasks.filter((t) => dayOf(t.due) === calSel);
    $("calDay").innerHTML = "<h5>" + calSel + "</h5>" + (list.length ? list.map((t) =>
      '<div class="row ' + (t.done ? "done" : "") + '"><button class="chk" data-act="task-toggle" data-id="' + t.id + '">' +
      (t.done ? ico("check") : "") + '</button><div class="row-main"><b>' + esc(t.title) + "</b><small>" +
      (t.due ? t.due.slice(11, 16) : "সময় নেই") + "</small></div></div>").join("") : '<div class="empty">এই দিনে কোনো কাজ নেই</div>');
    if (!$("cDue").value) $("cDue").value = calSel + "T09:00";
  }
  function renderMemoryView() {
    const q = ($("memSearch").value || "").toLowerCase();
    const arr = D.memories.filter((m) => !q || m.text.toLowerCase().includes(q));
    $("memList").innerHTML = arr.length ? arr.map((m) =>
      '<div class="row"><div class="row-main"><b>' + esc(m.text) + "</b><small>" +
      (m.tags || []).map((t) => '<span class="tag">' + esc(t) + "</span>").join(" ") + " · " + fmtT(m.at) +
      '</small></div><button class="ghost" data-act="mem-del" data-id="' + m.id + '">' + ico("trash") + "</button></div>").join("")
      : '<div class="empty">কোনো মেমোরি নেই</div>';
  }
  function renderConvos() {
    $("convoList").innerHTML = D.convos.length ? D.convos.slice().reverse().slice(0, 150).map((m) =>
      '<div class="msg ' + m.role + '"><small>' + (m.role === "user" ? "আপনি" : "এজেন্ট") + " · " + fmtT(m.at) +
      "</small>" + esc(m.text) + "</div>").join("") : '<div class="empty">এখনো কোনো কথোপকথন নেই</div>';
  }
  function renderDocs() {
    const q = ($("docSearch").value || "").toLowerCase();
    const arr = D.docs.filter((d) => !q || (d.title + " " + d.text).toLowerCase().includes(q));
    $("docList").innerHTML = arr.length ? arr.map((d) =>
      '<div class="row"><div class="row-main"><b>' + esc(d.title) + "</b><small>" + d.text.length + " অক্ষর · " +
      fmtT(d.at) + '</small></div><button class="ghost" data-act="doc-view" data-id="' + d.id + '">' + ico("eye") +
      '</button><button class="ghost" data-act="doc-del" data-id="' + d.id + '">' + ico("trash") + "</button></div>").join("")
      : '<div class="empty">কোনো ডকুমেন্ট নেই</div>';
  }
  function renderTools() {
    $("toolList").innerHTML = TOOLS.map((t) => {
      const on = toolOn(t.id);
      return '<div class="row"><span class="ov-ico">' + ico(t.ico) + '</span><div class="row-main"><b>' + t.name +
        "</b><small>" + t.desc + '</small></div><button class="switch ' + (on ? "on" : "") +
        '" data-act="tool-toggle" data-id="' + t.id + '"><i></i></button></div>';
    }).join("");
  }
  function renderWorkflows() {
    $("wfList").innerHTML = D.workflows.length ? D.workflows.map((w) =>
      '<div class="row"><div class="row-main"><b>' + esc(w.name) + "</b><small>" + w.steps.length + " টি ধাপ: " +
      esc(w.steps.slice(0, 3).join(" → ")) + '</small></div><button class="btn small" data-act="wf-run" data-id="' + w.id +
      '">' + ico("play") + " Run</button><button class=\"ghost\" data-act=\"wf-del\" data-id=\"" + w.id + "\">" + ico("trash") + "</button></div>").join("")
      : '<div class="empty">কোনো ওয়ার্কফ্লো নেই</div>';
  }
  function renderAgentsView() {
    $("agentList").innerHTML = AGENTS.map((a) => {
      const on = D.agents[a.id] !== false;
      return '<div class="row"><span class="ov-ico">' + ico(a.ico) + '</span><div class="row-main"><b>' + a.name +
        "</b><small>" + a.role + (agentLast[a.id] ? " · শেষ ফল: " + esc(agentLast[a.id]) : "") +
        '</small></div><button class="switch ' + (on ? "on" : "") + '" data-act="agent-toggle" data-id="' + a.id + '"><i></i></button></div>';
    }).join("");
  }
  function renderCore() {
    $("profileName").textContent = D.name;
    $("avatarInit").textContent = (D.name || "O").charAt(0).toUpperCase();
    renderLLM(); renderCoreStats();
  }
  function renderNet() {
    const c = navigator.connection;
    const et = c && c.effectiveType;
    const q = !navigator.onLine ? "Offline" : et === "4g" ? "Excellent" : et === "3g" ? "Good" : et ? "Limited" : "Online";
    $("netChip").querySelector("b").textContent = q;
  }
  function renderAll() {
    renderOverview(); renderFeed(); renderAgentsCmd(); renderTimeline(); renderMemoryPanel(); renderLLM();
    renderTasks(); renderCalendar(); renderMemoryView(); renderConvos(); renderDocs(); renderTools();
    renderWorkflows(); renderAgentsView(); renderCore(); renderCoreStats(); renderSys(); renderDrawer();
    renderNav(); syncWave();
  }

  // ---------- monitors ----------
  function setRing(id, pct, label) {
    const el = $(id), C = 2 * Math.PI * 40;
    el.style.strokeDasharray = String(C);
    el.style.strokeDashoffset = String(C * (1 - Math.max(0, Math.min(100, pct)) / 100));
    $(id + "Txt").textContent = label;
  }
  function tickMonitor() {
    lastCpu = FX.cpu();
    const ram = performance.memory ? Math.round(performance.memory.usedJSHeapSize / performance.memory.jsHeapSizeLimit * 100) : null;
    setRing("mCpu", lastCpu, lastCpu + "%");
    setRing("mRam", ram || 0, ram == null ? "N/A" : ram + "%");
    setRing("mDisk", diskPct, diskPct + "%");
    renderSys();
  }
  function tickClock() {
    const d = new Date();
    $("clock").textContent = pad(d.getHours()) + ":" + pad(d.getMinutes()) + ":" + pad(d.getSeconds());
    $("date").textContent = d.toLocaleDateString("en-US", { weekday: "long", month: "short", day: "numeric", year: "numeric" });
  }
  function refreshDisk() {
    if (navigator.storage && navigator.storage.estimate) {
      navigator.storage.estimate().then((e) => { if (e.quota) diskPct = Math.round(e.usage / e.quota * 100); }).catch(() => {});
    }
  }
  function locate() {
    if (!navigator.geolocation) { toast("লোকেশন সাপোর্ট নেই"); return; }
    navigator.geolocation.getCurrentPosition(
      (p) => { $("locChip").querySelector("b").textContent = p.coords.latitude.toFixed(2) + "°, " + p.coords.longitude.toFixed(2) + "°"; },
      () => toast("লোকেশন অনুমতি দেওয়া হয়নি"),
      { enableHighAccuracy: false, timeout: 8000 }
    );
  }

  // ---------- briefing & search ----------
  function briefing() {
    const due = D.tasks.filter((t) => !t.done && dayOf(t.due) === today());
    const open = D.tasks.filter((t) => !t.done).length;
    const txt = "আজকের ব্রিফিং। আজ " + due.length + "টি নির্ধারিত কাজ, মোট খোলা কাজ " + open + "টি, মেমোরি " +
      D.memories.length + "টি, ডকুমেন্ট " + D.docs.length + "টি।" + (due.length ? " প্রথম কাজ: " + due[0].title + "।" : "");
    openDrawer();
    reply(txt);
  }
  function searchAll(q) {
    q = q.trim().toLowerCase();
    if (!q) { $("sresults").hidden = true; return; }
    const out = [];
    D.memories.filter((m) => m.text.toLowerCase().includes(q)).slice(0, 4).forEach((m) => out.push({ v: "memory", l: "মেমোরি", t: m.text }));
    D.tasks.filter((t) => t.title.toLowerCase().includes(q)).slice(0, 4).forEach((t) => out.push({ v: "tasks", l: "কাজ", t: t.title }));
    D.docs.filter((d) => (d.title + " " + d.text).toLowerCase().includes(q)).slice(0, 4).forEach((d) => out.push({ v: "knowledge", l: "নলেজ", t: d.title }));
    D.workflows.filter((w) => w.name.toLowerCase().includes(q)).slice(0, 3).forEach((w) => out.push({ v: "workflows", l: "ওয়ার্কফ্লো", t: w.name }));
    $("sresults").innerHTML = out.length ? out.map((o) =>
      '<button class="sres" data-act="view" data-view="' + o.v + '"><small>' + o.l + "</small>" + esc(o.t) + "</button>").join("")
      : '<div class="empty">কিছু পাওয়া যায়নি</div>';
    $("sresults").hidden = false;
  }

  // ---------- views & modal ----------
  function showView(name) {
    $$(".view").forEach((v) => v.classList.toggle("active", v.id === "v-" + name));
    $$(".nav-item").forEach((b) => b.classList.toggle("active", b.dataset.view === name));
    $("sresults").hidden = true;
    $("views").scrollTop = 0;
    renderAll();
  }
  function openModal(title, html) {
    $("modalTitle").textContent = title;
    $("modalBody").innerHTML = html;
    $("modal").hidden = false;
  }
  function closeModal() { $("modal").hidden = true; }

  // ---------- event delegation ----------
  document.addEventListener("click", (e) => {
    const el = e.target.closest("[data-act]");
    if (!el) {
      if (!e.target.closest(".search")) $("sresults").hidden = true;
      return;
    }
    const act = el.dataset.act, id = el.dataset.id;
    switch (act) {
      case "view": showView(el.dataset.view); break;
      case "feed": showView("command"); $("feedList").scrollIntoView({ behavior: "smooth", block: "start" }); break;
      case "task-toggle": { const t = D.tasks.find((x) => x.id === id); if (t) { t.done = !t.done; S.save(); renderAll(); } break; }
      case "task-del": D.tasks = D.tasks.filter((x) => x.id !== id); S.save(); renderAll(); break;
      case "task-filter": taskFilter = el.dataset.f; renderTasks(); break;
      case "mem-del": D.memories = D.memories.filter((x) => x.id !== id); S.save(); renderAll(); break;
      case "doc-view": { const d = D.docs.find((x) => x.id === id); if (d) openModal(d.title, "<pre class=\"docpre\">" + esc(d.text) + "</pre>"); break; }
      case "doc-del": D.docs = D.docs.filter((x) => x.id !== id); S.save(); renderAll(); break;
      case "wf-run": runWorkflow(id); break;
      case "wf-del": D.workflows = D.workflows.filter((x) => x.id !== id); S.save(); renderAll(); break;
      case "agent-toggle": D.agents[id] = D.agents[id] === false; S.save(); renderAll(); break;
      case "tool-toggle": D.tools[id] = D.tools[id] === false; S.save(); renderAll(); toast("টুল আপডেট হলো"); break;
      case "prov-set": D.settings.provider = id; S.save(); renderAll(); toast("সক্রিয় প্রোভাইডার: " + id); break;
      case "cal-day": calSel = el.dataset.day; $("cDue").value = calSel + "T09:00"; renderCalendar(); break;
      case "cal-prev": calMonth = new Date(calMonth.getFullYear(), calMonth.getMonth() - 1, 1); renderCalendar(); break;
      case "cal-next": calMonth = new Date(calMonth.getFullYear(), calMonth.getMonth() + 1, 1); renderCalendar(); break;
      case "quick-task":
        openModal("নতুন কাজ", '<form id="qtForm" class="form"><input name="title" placeholder="কাজের নাম" required>' +
          '<input name="due" type="datetime-local" value="' + localInput(60) + '"><button class="btn primary" type="submit">' + ico("plus") + " যোগ করুন</button></form>");
        break;
      case "quick-cal": showView("calendar"); break;
      case "quick-voice": toggleVoice(); break;
      case "quick-wf": {
        if (!D.workflows.length) { toast("আগে Workflows-এ একটি ওয়ার্কফ্লো বানান"); showView("workflows"); break; }
        openModal("ওয়ার্কফ্লো চালান", D.workflows.map((w) =>
          '<button class="row modalrow" data-act="wf-run" data-id="' + w.id + '"><div class="row-main"><b>' + esc(w.name) +
          "</b><small>" + w.steps.length + " টি ধাপ</small></div>" + ico("play") + "</button>").join(""));
        break;
      }
      case "brief": briefing(); break;
      case "voice": toggleVoice(); break;
      case "locate": locate(); break;
      case "talk-open": openDrawer(); break;
      case "talk-close": closeDrawer(); break;
      case "modal-close": closeModal(); break;
      case "convo-clear": D.convos = []; S.save(); renderAll(); break;
      case "nav-result": showView(el.dataset.view); break;
      case "data-clear":
        if (el.dataset.armed !== "1") {
          el.dataset.armed = "1"; el.textContent = "আবার চাপুন, নিশ্চিত করতে";
          setTimeout(() => { el.dataset.armed = ""; el.textContent = "সব ডেটা মুছুন"; }, 4000);
          break;
        }
        S.clear(); location.reload();
        break;
      case "agent-run": {
        const out = runAgent(id, ($("agentInput").value || "").trim());
        agentLast[id] = out; $("agentOut").textContent = out; renderAgentsView();
        break;
      }
    }
  });

  document.addEventListener("submit", (e) => {
    const f = e.target;
    e.preventDefault();
    const fd = new FormData(f);
    const v = (k) => String(fd.get(k) || "").trim();
    switch (f.id) {
      case "taskForm": if (v("title")) { addTask(v("title"), v("due")); f.reset(); $("tDue").value = localInput(60); toast("কাজ যোগ হলো"); } break;
      case "qtForm": if (v("title")) { addTask(v("title"), v("due")); closeModal(); toast("কাজ যোগ হলো"); } break;
      case "calForm": if (v("cTitle")) { addTask(v("cTitle"), v("cDue")); f.reset(); $("cDue").value = calSel + "T09:00"; toast("ক্যালেন্ডারে যোগ হলো"); } break;
      case "memForm": if (v("mText")) { addMemory(v("mText"), "manual"); f.reset(); toast("মেমোরিতে সংরক্ষিত"); } break;
      case "docForm": if (v("dText")) { addDoc(v("dTitle") || "Untitled", v("dText")); f.reset(); toast("ডকুমেন্ট যোগ হলো"); } break;
      case "wfForm": {
        const steps = v("wSteps").split("\n").map((s) => s.trim()).filter(Boolean);
        if (v("wName") && steps.length) {
          D.workflows.unshift({ id: S.uid(), name: v("wName"), steps });
          S.save(); f.reset(); renderAll(); toast("ওয়ার্কফ্লো সংরক্ষিত");
        } else toast("নাম ও অন্তত একটি ধাপ দিন");
        break;
      }
      case "agentForm": {
        const id = v("agent"), input = v("input");
        const out = runAgent(id, input);
        agentLast[id] = out; $("agentOut").textContent = out; renderAgentsView();
        break;
      }
      case "coreForm":
        D.name = v("name") || "Operator";
        D.settings.lang = v("lang") || "bn-BD";
        D.settings.rate = Number(fd.get("rate")) || 1;
        D.settings.speak = !!fd.get("speak");
        S.save(); renderAll(); toast("সেটিংস সংরক্ষিত");
        break;
      case "talkForm": { const t = $("talkInput").value; $("talkInput").value = ""; talk(t); break; }
      case "searchForm": break;
    }
  });

  // ---------- inputs ----------
  $("gsearch").addEventListener("input", (e) => searchAll(e.target.value));
  $("memSearch").addEventListener("input", renderMemoryView);
  $("docSearch").addEventListener("input", renderDocs);
  $("dFile").addEventListener("change", (e) => {
    const f = e.target.files && e.target.files[0];
    if (!f) return;
    const r = new FileReader();
    r.onload = () => {
      $("dText").value = String(r.result || "");
      if (!$("dTitle").value) $("dTitle").value = f.name;
      toast("ফাইল লোড হলো: " + f.name);
    };
    r.readAsText(f);
  });
  $("voiceBtn").addEventListener("click", toggleVoice);
  $("wave").addEventListener("click", toggleVoice);
  $("globeCanvas").addEventListener("click", () => openDrawer());

  // ---------- init ----------
  function initCoreFields() {
    $("cName").value = D.name;
    $("cLang").value = D.settings.lang;
    $("cRate").value = D.settings.rate;
    $("cSpeak").checked = !!D.settings.speak;
  }
  function init() {
    FX.globe("globeCanvas");
    FX.wave("wave");
    FX.wave("twL");
    FX.wave("twR");
    FX.memGraph("memCanvas");
    initCoreFields();
    $("tDue").value = localInput(60);
    $("cDue").value = calSel + "T09:00";
    $("agentSel") && ($("agentSel").innerHTML = AGENTS.map((a) => '<option value="' + a.id + '">' + a.name + "</option>").join(""));
    $("toolList") && renderTools();
    renderNet();
    window.addEventListener("online", renderNet);
    window.addEventListener("offline", renderNet);
    tickClock(); setInterval(tickClock, 1000);
    tickMonitor(); setInterval(tickMonitor, 1000);
    refreshDisk(); setInterval(refreshDisk, 20000);
    setInterval(checkDue, 15000);
    if (AT && AT.addListener) AT.addListener("overlayMessage", (d) => { if (d && d.text) talk(d.text); });
    if (AT && AT.overlayStatus) {
      AT.overlayStatus().then((st) => { if (st.granted) AT.showOrb(); }).catch(() => {});
      document.addEventListener("visibilitychange", () => {
        if (AT.setOrbVisible) AT.setOrbVisible({ visible: !document.hidden }).catch(() => {});
      });
    }
    feed("Engine online", "ok");
    renderAll();
  }
  function checkDue() {
    const now = Date.now();
    D.tasks.forEach((t) => {
      if (!t.done && t.due && !t.notified && new Date(t.due).getTime() <= now) {
        t.notified = true; S.save();
        AG.notify("কাজের সময় হয়েছে: " + t.title);
        speakIf("কাজের সময় হয়েছে: " + t.title);
        renderAll();
      }
    });
  }

  window.UI = { talk, runCommand, showView, toast, renderAll };
  init();
})();
