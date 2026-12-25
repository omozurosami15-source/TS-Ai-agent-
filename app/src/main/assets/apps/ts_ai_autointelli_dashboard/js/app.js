/* Autointelli dashboard: analytics, ticket status, AI orbit, activity line, tasks, memory, assistant chat.
   Ticket status, analytics, and activity are computed from real tasks, messages, and memories. */
(function () {
  const AG = window.AG, S = window.STORE, D = S.data, M = window.M3;
  const $ = (id) => document.getElementById(id);
  const $$ = (s) => Array.from(document.querySelectorAll(s));
  const esc = (s) => String(s == null ? "" : s).replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
  const SYSTEM = "তুমি একটি সহায়ক এআই। স্পষ্টভাবে ও সংক্ষেপে উত্তর দাও।";
  const defaultChat = async () => { throw new Error("AI connection is not set up yet"); };
  AG.provider.chat = defaultChat;
  AG.setChat = (fn) => { AG.provider.chat = fn; };
  if (!D.name || D.name === "Operator") D.name = "Autointelli";
  let thinking = false, speaking = false;

  let toastT;
  function toast(msg) { const t = $("toast"); t.textContent = msg; t.classList.add("show"); clearTimeout(toastT); toastT = setTimeout(() => t.classList.remove("show"), 2600); }
  function speak(text) {
    if (!("speechSynthesis" in window) || !D.settings.speak) return;
    speechSynthesis.cancel();
    const u = new SpeechSynthesisUtterance(text); u.lang = D.settings.lang; u.rate = D.settings.rate || 1;
    u.onstart = () => { speaking = true; }; u.onend = () => { speaking = false; };
    speechSynthesis.speak(u);
  }

  function addMsg(role, text) {
    D.convos.push({ role, text, at: Date.now() });
    if (D.convos.length > 300) D.convos.shift();
    S.save(); renderThread(); renderTickets();
    if (role === "ai") speak(text);
  }
  function renderThread() {
    const box = $("thread");
    box.innerHTML = D.convos.slice(-60).map((m) => m.role === "user" ? '<div class="bu">' + esc(m.text) + "</div>"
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

  // ---------- tickets (real): open tasks, done tasks, memories, messages ----------
  function renderTickets() {
    const open = D.tasks.filter((t) => !t.done).length, done = D.tasks.filter((t) => t.done).length;
    const total = Math.max(1, D.tasks.length);
    const rows = [
      { ic: "task", t: "Open tasks", v: open, p: open / total },
      { ic: "check", t: "Completed", v: done, p: done / total },
      { ic: "memory", t: "Memories saved", v: D.memories.length, p: Math.min(1, D.memories.length / 50) },
      { ic: "chat", t: "Messages", v: D.convos.length, p: Math.min(1, D.convos.length / 200) },
    ];
    $("tickets").innerHTML = rows.map((r) => '<div class="trow"><span class="tic">' + AG.icon(r.ic) + '</span><div class="tt"><small>' + r.t + " · " + r.v +
      '</small><div class="bar"><i style="width:' + Math.round(r.p * 100) + '%"></i></div></div></div>').join("");
  }

  // ---------- lists ----------
  function renderTasks() {
    $("taskList").innerHTML = D.tasks.length ? D.tasks.slice().reverse().map((t) => '<div class="li ' + (t.done ? "done" : "") + '">' +
      '<button class="ck" data-act="toggle-task" data-id="' + t.id + '">' + (t.done ? AG.icon("check") : "") + "</button><span>" + esc(t.title) +
      '</span><button class="x" data-act="del-task" data-id="' + t.id + '" aria-label="delete">' + AG.icon("trash") + "</button></div>").join("")
      : '<div class="li"><span>No tasks yet.</span></div>';
  }
  function renderMemory() {
    $("memList").innerHTML = D.memories.length ? D.memories.slice(0, 60).map((m) => '<div class="li"><span>' + esc(m.text) + "</span></div>").join("")
      : '<div class="li"><span>No memories yet. Use note: to save one.</span></div>';
  }

  // ---------- 3D analytics area (messages per day) ----------
  function dayCounts(n) {
    const out = new Array(n).fill(0), now = new Date(), base = new Date(now.getFullYear(), now.getMonth(), now.getDate());
    D.convos.forEach((m) => { const d = new Date(m.at), dd = new Date(d.getFullYear(), d.getMonth(), d.getDate()); const k = Math.round((base - dd) / 86400000); if (k >= 0 && k < n) out[n - 1 - k]++; });
    return out;
  }
  (function analytics() {
    const c = $("anC");
    const sc = M.create(c, { zoom: 0.42, camZ: 3.0 });
    const area = sc.add({ type: "mesh", v: [], f: [], color: [125, 255, 194], alpha: 0.35, emissive: 0.25, rot: [0.55, 0, 0], spin: [0, 0.12, 0] });
    const line = sc.add({ type: "lines", loops: [], closed: false, color: [220, 255, 240], alpha: 0.95, width: 1.6, glow: true, rot: [0.55, 0, 0], spin: [0, 0.12, 0] });
    sc.onFrame = (t) => {
      const n = 7, c7 = dayCounts(n), max = Math.max(1, ...c7);
      const top = [], v = [], f = [];
      for (let i = 0; i < n; i++) {
        const x = (i / (n - 1)) * 1.8 - 0.9, h = (c7[i] / max) * 0.55 + 0.05 * Math.sin(t * 1.5 + i);
        top.push([x, -h, 0]);
        v.push([x, -h, 0.25], [x, 0.4, 0.25], [x, -h, -0.25], [x, 0.4, -0.25]);
      }
      for (let i = 0; i < n - 1; i++) { const a = i * 4, b = (i + 1) * 4; f.push([a, b, b + 1], [a, b + 1, a + 1], [a + 2, a + 3, b + 3], [a + 2, b + 3, b + 2], [a, a + 2, b + 2], [a, b + 2, b], [a + 1, b + 1, b + 3], [a + 1, b + 3, a + 3]); }
      area.v = v; area.f = f;
      line.loops = [top];
    };
    sc.start();
  })();

  // ---------- 3D AI orbit (assistant with orbiting icons) ----------
  (function orbit() {
    const c = $("orbC");
    const sc = M.create(c, { zoom: 0.36, camZ: 3.0 });
    const s = M.icosphere(3);
    const spin = [0, 0.3, 0], rot = [0.2, 0, 0];
    const body = sc.add({ type: "mesh", v: s.v, f: s.f, color: [200, 255, 230], alpha: 0.5, rim: true, emissive: 0.45, spin, rot });
    const ring = sc.add({ type: "lines", loops: [M.circle(150)], color: [220, 255, 240], alpha: 0.7, width: 1.2, glow: true, rot: [1.2, 0, 0], spin: [0, 0.5, 0], scale: [1.35, 1.35, 1.35] });
    const dots = sc.add({ type: "points", p: [], color: [125, 255, 194], size: 4, alpha: 1, glow: true, rot: [1.2, 0, 0], spin: [0, 0.5, 0] });
    sc.onFrame = (t) => {
      spin[1] = 0.3 + (thinking ? 1.2 : 0) + (speaking ? 0.6 : 0);
      ring.spin[1] = 0.5 + (thinking ? 1.5 : 0);
      const k = 1 + (thinking ? 0.06 : 0.02) * Math.sin(t * 3); body.scale = [k, k, k];
      dots.p = [0, 1, 2, 3].map((i) => { const a = t * 0.8 + i * Math.PI / 2; return [Math.cos(a) * 1.35, 0, Math.sin(a) * 1.35]; });
    };
    sc.start();
  })();

  // ---------- 3D activity line (last 24 hours, by hour) ----------
  (function activity() {
    const c = $("lineC");
    const sc = M.create(c, { zoom: 0.42, camZ: 3.0 });
    const trace = sc.add({ type: "lines", loops: [], closed: false, color: [125, 255, 194], alpha: 0.95, width: 1.8, glow: true, rot: [0.45, 0, 0] });
    const pts = sc.add({ type: "points", p: [], color: [230, 255, 245], size: 2.2, alpha: 0.9, glow: true, rot: [0.45, 0, 0] });
    sc.onFrame = (t) => {
      const buckets = new Array(12).fill(0), now = Date.now();
      D.convos.forEach((m) => { const h = Math.floor((now - m.at) / 7200000); if (h >= 0 && h < 12) buckets[11 - h]++; });
      const max = Math.max(1, ...buckets);
      const line = buckets.map((v, i) => [(i / 11) * 1.8 - 0.9, -(v / max) * 0.5 + 0.1 * Math.sin(t + i * 0.5) * 0.2, 0]);
      trace.loops = [line]; pts.p = line;
    };
    sc.start();
  })();

  // ---------- events ----------
  document.addEventListener("click", (e) => {
    const el = e.target.closest("[data-act]");
    if (!el) return;
    const act = el.dataset.act;
    if (act === "view") {
      const v = el.dataset.v;
      $$(".nv").forEach((b) => b.classList.toggle("active", b.dataset.v === v));
      $$(".view").forEach((s) => s.classList.toggle("active", s.id === "v-" + v));
      if (v === "tasks") renderTasks();
      if (v === "memory") renderMemory();
      if (v === "chat") renderThread();
    } else if (act === "toggle-task") {
      const t = D.tasks.find((x) => x.id === el.dataset.id); if (t) { t.done = !t.done; S.save(); renderTasks(); renderTickets(); }
    } else if (act === "del-task") {
      D.tasks = D.tasks.filter((x) => x.id !== el.dataset.id); S.save(); renderTasks(); renderTickets(); toast("Task removed");
    } else if (act === "notify") {
      toast("Open tasks: " + D.tasks.filter((t) => !t.done).length);
    }
  });
  $("taskForm").addEventListener("submit", (e) => {
    e.preventDefault();
    const v = new FormData(e.target).get("t").trim(); if (!v) return;
    D.tasks.push({ id: S.uid(), title: v, due: "", done: false, notified: false, at: Date.now() });
    S.save(); e.target.reset(); renderTasks(); renderTickets(); toast("Task added");
  });
  $("chatForm").addEventListener("submit", (e) => {
    e.preventDefault();
    const v = $("chatInput").value.trim(); if (!v) return;
    $("chatInput").value = ""; send(v);
  });
  $("setForm").addEventListener("submit", (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    D.name = (fd.get("name") || "Autointelli").trim() || "Autointelli";
    D.settings.speak = !!fd.get("speak");
    S.save(); renderHead(); toast("Saved");
  });

  // ---------- init ----------
  function renderHead() {
    $("avInit").textContent = (D.name || "A").charAt(0).toUpperCase();
    $("meName").textContent = D.name;
    $("sName").value = D.name;
    $("sSpeak").checked = !!D.settings.speak;
    const h = new Date().getHours();
    $("greet").textContent = (h < 12 ? "Good morning, " : h < 17 ? "Good afternoon, " : "Good evening, ") + D.name;
  }
  function tickClock() { $("clock").textContent = new Date().toLocaleDateString("en-US", { weekday: "long", month: "short", day: "numeric" }); }
  tickClock(); setInterval(tickClock, 60000);
  renderHead(); renderTickets(); renderTasks(); renderMemory(); renderThread();
  setInterval(renderTickets, 4000);
  if (!D.convos.length) addMsg("ai", "Hello. I'm your assistant. Ask me anything or add a task.");
  window.AUTO = { send };
})();
