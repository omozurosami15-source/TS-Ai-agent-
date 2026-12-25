/* AI Design Gallery: a 3D gallery of the AI Agent designs.
   Each card is a rotating 3D preview of its design's own color and motion.
   Search filters the gallery. Collections group designs by color family.
   The assistant answers questions about the designs. */
(function () {
  const AG = window.AG, S = window.STORE, D = S.data, M = window.M3;
  const $ = (id) => document.getElementById(id);
  const $$ = (s) => Array.from(document.querySelectorAll(s));
  const esc = (s) => String(s == null ? "" : s).replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
  const SYSTEM = "তুমি একটি ডিজাইন গ্যালারির সহকারী। ডিজাইন, রং ও অ্যানিমেশন নিয়ে স্পষ্টভাবে উত্তর দাও।";

  // one entry per design built in this project set
  const DESIGNS = [
    { id: "greenchat", name: "Green Chat", fam: "green", rgb: [61, 255, 122], hex: "#3dff7a", desc: "Dark green glass assistant with a 3D glossy orb, home tools, chat, and listening screen.", pkg: "com.ts.greenchat" },
    { id: "command-room", name: "Command Room", fam: "green", rgb: [57, 255, 154], hex: "#39ff9a", desc: "Holographic command room with 3D panels, a green waveform band, agent network, and console.", pkg: "com.ts.commandroom" },
    { id: "olive-alex", name: "Olive Alex", fam: "olive", rgb: [201, 196, 107], hex: "#c9c46b", desc: "Olive glass assistant with a character orb that blinks, plus home, listening, and chat.", pkg: "com.ts.olive" },
    { id: "aios-hud", name: "AI-OS V4.0", fam: "cyan", rgb: [79, 243, 255], hex: "#4ff3ff", desc: "Cyan HUD with a 3D wireframe brain, live status panels, and a command bar.", pkg: "com.ts.aios" },
    { id: "robot-bridge", name: "Robot Bridge", fam: "cyan", rgb: [94, 231, 255], hex: "#5ee7ff", desc: "Curved bridge with three robot agents, a mission flow, and a starfield window.", pkg: "com.ts.robotbridge" },
    { id: "neon-voice", name: "Neon Voice", fam: "neon", rgb: [95, 243, 255], hex: "#5ff3ff", desc: "Night-city board with a 3D waveform that follows the microphone and a rotating core.", pkg: "com.ts.neonvoice" },
    { id: "autointelli", name: "Autointelli", fam: "green", rgb: [125, 255, 194], hex: "#7dffc2", desc: "Green glass dashboard with an area analytics chart, ticket status, and an AI orbit.", pkg: "com.ts.autointelli" },
    { id: "core-v42", name: "AI Core v4.2", fam: "violet", rgb: [138, 109, 255], hex: "#8a6dff", desc: "Violet and blue board with neural pathways, a glowing 3D brain, and live latency.", pkg: "com.ts.coreav42" },
    { id: "control-dash", name: "Control Dashboard", fam: "blue", rgb: [58, 166, 255], hex: "#3aa6ff", desc: "Blue glass control panel with gauges, a voice waveform, tasks, and insights.", pkg: "com.ts.controldash" },
    { id: "ops-room", name: "Operations Room", fam: "teal", rgb: [63, 242, 224], hex: "#3ff2e0", desc: "Teal wall of holographic panels, a 3D world globe, tappable edge nodes, and a presenter.", pkg: "com.ts.opsroom" },
    { id: "robot-desk", name: "Robot Desk", fam: "teal", rgb: [127, 246, 255], hex: "#7ff6ff", desc: "3D robot face that blinks and talks, server modules, a network graph, and four tools.", pkg: "com.ts.robotdesk" },
  ];
  const FAMILIES = [
    { id: "green", name: "Green glass", hex: "#3dff7a" },
    { id: "olive", name: "Olive & beige", hex: "#c9c46b" },
    { id: "cyan", name: "Cyan HUD", hex: "#4ff3ff" },
    { id: "neon", name: "Neon night", hex: "#5ff3ff" },
    { id: "violet", name: "Violet & blue", hex: "#8a6dff" },
    { id: "blue", name: "Blue glass", hex: "#3aa6ff" },
    { id: "teal", name: "Teal operations", hex: "#3ff2e0" },
  ];

  const defaultChat = async () => { throw new Error("AI connection is not set up yet"); };
  AG.provider.chat = defaultChat;
  AG.setChat = (fn) => { AG.provider.chat = fn; };

  let tab = "photos", query = "", thinking = false;

  let toastT;
  function toast(msg) { const t = $("toast"); t.textContent = msg; t.classList.add("show"); clearTimeout(toastT); toastT = setTimeout(() => t.classList.remove("show"), 2400); }

  // ---------- render gallery ----------
  function matches(d) { const q = query.toLowerCase(); return !q || d.name.toLowerCase().includes(q) || d.desc.toLowerCase().includes(q) || d.fam.includes(q); }
  function renderGrid() {
    const list = DESIGNS.filter(matches);
    $("grid").innerHTML = list.length ? list.map((d) => '<button class="thumb" data-act="open" data-id="' + d.id + '" style="color:' + d.hex + '">' +
      '<canvas id="th-' + d.id + '"></canvas><span class="swatch" style="background:' + d.hex + '"></span>' +
      '<span class="meta"><b>' + esc(d.name) + "</b><small>" + esc(d.pkg) + "</small></span></button>").join("")
      : '<div class="empty">No designs match your search.</div>';
    list.forEach((d) => drawThumb(d));
  }
  function renderCollections() {
    const list = DESIGNS.filter(matches);
    $("cols").innerHTML = FAMILIES.map((f) => {
      const n = list.filter((d) => d.fam === f.id).length;
      return n ? '<button class="col" data-act="family" data-id="' + f.id + '" style="color:' + f.hex + '"><span class="dot" style="background:' + f.hex + '"></span>' +
        "<span><b>" + f.name + "</b><small>" + n + " design" + (n > 1 ? "s" : "") + "</small></span><span class=\"n\">" + n + "</span></button>" : "";
    }).join("") || '<div class="empty">No collections match your search.</div>';
  }
  function setTab(t) {
    tab = t;
    $$(".tab").forEach((b) => b.classList.toggle("on", b.dataset.t === t));
    $("grid").hidden = t !== "photos";
    $("cols").hidden = t !== "collections";
    if (t === "photos") renderGrid(); else renderCollections();
  }

  // ---------- 3D thumbnails: each design's color, orb, and motion ----------
  const thumbs = {};
  function drawThumb(d) {
    const c = $("th-" + d.id);
    if (!c) return;
    if (!thumbs[d.id]) {
      const sc = M.create(c, { zoom: 0.38, camZ: 3.0 });
      const s = M.icosphere(2);
      const spin = [0, 0.4, 0], rot = [0.25, 0, 0];
      const body = sc.add({ type: "mesh", v: s.v, f: s.f, color: d.rgb, alpha: 0.5, rim: true, emissive: 0.35, spin, rot });
      sc.add({ type: "points", p: s.v.filter((_, i) => i % 3 === 0), color: [240, 255, 250], size: 1.5, alpha: 0.85, glow: true, spin, rot });
      const ring = sc.add({ type: "lines", loops: [M.circle(140)], color: d.rgb, alpha: 0.7, width: 1.2, glow: true, rot: [1.2, 0, 0], spin: [0, 0.7, 0], scale: [1.35, 1.35, 1.35] });
      sc.onFrame = (t) => { const k = 1 + 0.03 * Math.sin(t * 2); body.scale = [k, k, k]; ring.spin[1] = 0.7 + Math.sin(t * 0.5) * 0.3; };
      sc.start();
      thumbs[d.id] = sc;
    }
  }

  // ---------- design sheet & assistant ----------
  function addMsg(role, text) {
    D.convos.push({ role, text, at: Date.now() });
    if (D.convos.length > 200) D.convos.shift();
    S.save(); renderChat();
  }
  function renderChat() {
    const box = $("shBody");
    if (!$("sheet").hidden && $("shTitle").textContent === "Assistant") {
      box.innerHTML = D.convos.slice(-40).map((m) => m.role === "user" ? '<div class="bu">' + esc(m.text) + "</div>" : m.role === "ai" ? '<div class="ba">' + esc(m.text) + "</div>" : "").join("") + (thinking ? '<div class="ba">…</div>' : "");
      box.scrollTop = box.scrollHeight;
    }
  }
  function openDesign(id) {
    const d = DESIGNS.find((x) => x.id === id); if (!d) return;
    $("shTitle").textContent = d.name;
    $("shBody").innerHTML = '<div class="dcard">' + esc(d.desc) + "<small>Package: " + esc(d.pkg) + "</small><small>Color: " + d.hex + " · family: " + esc((FAMILIES.find((f) => f.id === d.fam) || {}).name || "") + "</small></div>" +
      '<button class="dcard" data-act="ask" data-id="' + d.id + '" style="text-align:left">Ask the assistant about this design</button>';
    $("chatForm").style.display = "none";
    $("sheet").hidden = false;
  }
  function openAssistant() {
    $("shTitle").textContent = "Assistant";
    $("chatForm").style.display = "";
    $("sheet").hidden = false;
    renderChat();
    setTimeout(() => $("chatInput").focus(), 300);
  }
  async function ask(text) {
    addMsg("user", text);
    if (!$("sheet").hidden && $("shTitle").textContent !== "Assistant") openAssistant();
    thinking = true; renderChat();
    try {
      const hist = D.convos.filter((m) => m.role === "user" || m.role === "ai").slice(-10).map((m) => ({ role: m.role === "user" ? "user" : "assistant", content: m.text }));
      const out = await AG.provider.chat([{ role: "system", content: SYSTEM }].concat(hist.slice(0, -1), [{ role: "user", content: text }]));
      thinking = false; addMsg("ai", out);
    } catch (e) { thinking = false; addMsg("ai", e.message + ". You can still browse the designs here."); }
  }

  // ---------- events ----------
  document.addEventListener("click", (e) => {
    const el = e.target.closest("[data-act]"); if (!el) return;
    switch (el.dataset.act) {
      case "tab": setTab(el.dataset.t); break;
      case "open": openDesign(el.dataset.id); break;
      case "family": { query = ""; $("q").value = ""; const f = FAMILIES.find((x) => x.id === el.dataset.id); toast(f.name); setTab("photos"); query = ""; break; }
      case "ask": { const d = DESIGNS.find((x) => x.id === el.dataset.id); openAssistant(); ask("Tell me about the " + d.name + " design."); break; }
      case "sheet-chat": openAssistant(); break;
      case "close": $("sheet").hidden = true; break;
    }
  });
  $("sheet").addEventListener("click", (e) => { if (e.target === $("sheet")) $("sheet").hidden = true; });
  $("searchForm").addEventListener("submit", (e) => e.preventDefault());
  $("q").addEventListener("input", (e) => { query = e.target.value.trim(); if (tab === "photos") renderGrid(); else renderCollections(); });
  $("chatForm").addEventListener("submit", (e) => { e.preventDefault(); const v = $("chatInput").value.trim(); if (!v) return; $("chatInput").value = ""; ask(v); });

  // ---------- init ----------
  setTab("photos");
  window.GALLERY = { designs: DESIGNS, open: openDesign };
})();
