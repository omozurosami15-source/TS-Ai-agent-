/*
  AI Agent Engine
  - Sequential task queue with live step timeline
  - Device actions: native Android accessibility layer when running in the app,
    visual simulation in a browser
  - Screen-driven agent loop: reads the screen, asks the AI for the next action,
    performs it, repeats until the AI says done
  - AI hooks (connect later):
      AG.setProvider(async (prompt) => text)              // chat / text tasks
      AG.setDecider(async ({goal, screen, shot, history})  // screen-driven tasks
                    => action | {kind:"done", message})
*/
(function () {
  const AG = (window.AG = window.AG || {});
  const listeners = {};
  AG.on = (ev, fn) => (listeners[ev] = listeners[ev] || []).push(fn);
  AG.emit = (ev, data) => (listeners[ev] || []).forEach((f) => f(data));
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  const rnd = (a, b) => Math.round(a + Math.random() * (b - a));

  const KEY = "ag_notes_v1";
  const state = { queue: [], notes: [], running: false, paused: false, done: 0, failed: 0 };
  AG.state = state;
  try { state.notes = JSON.parse(localStorage.getItem(KEY) || "[]"); } catch (e) { state.notes = []; }
  function saveNotes() {
    try { localStorage.setItem(KEY, JSON.stringify(state.notes.slice(0, 200))); } catch (e) {}
  }

  let uid = 0;
  AG.log = (msg, level) => AG.emit("log", { msg, level: level || "info" });
  AG.notify = (msg) => AG.emit("notify", msg);

  AG.provider = {
    complete: async () => { throw new Error("ক্লাউড AI এখনো যুক্ত হয়নি"); },
    decide: async () => { throw new Error("স্ক্রিন-বিশ্লেষক AI এখনো যুক্ত হয়নি"); },
  };
  AG.setProvider = (fn) => { AG.provider.complete = fn; };
  AG.setDecider = (fn) => { AG.provider.decide = fn; };

  // ---------- device layer ----------
  const DELAY = { open: 1100, scan: 1300, tap: 700, type: 900, swipe: 800, verify: 600 };
  const plugin = () => {
    const c = window.Capacitor;
    return c && c.Plugins && c.Plugins.AgentAccess ? c.Plugins.AgentAccess : null;
  };
  AG.device = {
    native: () => !!plugin(),
    async exec(action) {
      AG.emit("device", action);
      if (action.kind === "wait") { await wait(action.ms || 1000); return { ok: true }; }
      const p = plugin();
      if (p) return p.perform(action);
      await wait(DELAY[action.kind] || 600);
      return { ok: true, simulated: true };
    },
    async screen() {
      const p = plugin();
      return p ? p.screen() : null;
    },
    async shot() {
      const p = plugin();
      if (!p) return null;
      const r = await p.screenshot();
      return r.image || null;
    },
  };

  // ---------- queue ----------
  AG.enqueue = (task) => {
    task.id = ++uid;
    task.status = "queued";
    task.steps = task.steps || [];
    state.queue.push(task);
    AG.emit("queue", state);
    pump();
    return task;
  };
  AG.pause = () => { state.paused = true; AG.emit("queue", state); };
  AG.resume = () => { state.paused = false; AG.emit("queue", state); pump(); };

  async function pump() {
    if (state.running || state.paused) return;
    const task = state.queue.find((t) => t.status === "queued");
    if (!task) return;

    state.running = true;
    task.status = "running";
    AG.emit("queue", state);
    AG.log("▶ " + task.title);

    try {
      task.result = await run(task);
      task.status = "done";
      state.done++;
      AG.log("✔ " + task.title + (task.result ? " — " + task.result : ""), "ok");
      if (task.type === "ai") AG.emit("ai-result", { prompt: task.prompt, text: task.result });
      if (task.type === "agent") AG.emit("ai-result", { prompt: task.goal, text: task.result });
    } catch (e) {
      task.status = "failed";
      task.error = e.message || String(e);
      state.failed++;
      AG.log("✖ " + task.title + ": " + task.error, "err");
      AG.emit("ai-error", task.error);
    }

    state.running = false;
    AG.emit("queue", state);
    pump();
  }

  // ---------- parser ----------
  function device(title, steps) {
    return {
      type: "device",
      title,
      steps: steps.map((s) => ({ label: s.label, action: s.action, state: "pending" })),
    };
  }
  const SCAN = { label: "স্ক্রিন পড়া", action: { kind: "scan" } };
  const VERIFY = { label: "ফলাফল যাচাই", action: { kind: "verify" } };

  AG.parse = function (raw) {
    const s = raw.trim();
    let m;
    if ((m = s.match(/^agent:\s*(.+)/i)))
      return { type: "agent", title: "এজেন্ট: " + m[1].slice(0, 24), goal: m[1], maxSteps: 12, steps: [] };
    if ((m = s.match(/^note:\s*(.+)/i)))
      return { type: "note", title: "নোট সংরক্ষণ", text: m[1] };
    if ((m = s.match(/^remind\s+(\d+)\s+(.+)/i)))
      return { type: "remind", title: "রিমাইন্ডার " + m[1] + " মিনিট", minutes: +m[1], text: m[2] };
    if ((m = s.match(/^csv:\s*(.+)/i)))
      return { type: "csv", title: "CSV বিশ্লেষণ", text: m[1] };
    if ((m = s.match(/^wait\s+(\d+)/i)))
      return { type: "wait", title: "অপেক্ষা " + m[1] + " সেকেন্ড", seconds: +m[1] };
    if ((m = s.match(/^open\s+(.+)/i)))
      return device("অ্যাপ খোলা: " + m[1], [
        { label: "অ্যাপ খোলা: " + m[1], action: { kind: "open", app: m[1] } }, SCAN, VERIFY,
      ]);
    if ((m = s.match(/^tap\s+(.+)/i)))
      return device("ট্যাপ: " + m[1], [
        SCAN,
        { label: "ট্যাপ: " + m[1], action: { kind: "tap", label: m[1], x: rnd(22, 78), y: rnd(30, 70) } },
        VERIFY,
      ]);
    if ((m = s.match(/^type\s+(.+)/i)))
      return device("লেখা: " + m[1], [
        SCAN,
        { label: "ইনপুট ফিল্ডে ট্যাপ", action: { kind: "tap", x: 50, y: 50 } },
        { label: "লেখা: " + m[1], action: { kind: "type", text: m[1] } },
        VERIFY,
      ]);
    if ((m = s.match(/^swipe\s+(up|down)/i)))
      return device("স্ক্রল " + m[1], [
        { label: "স্ক্রল " + m[1], action: { kind: "swipe", dir: m[1].toLowerCase() } }, VERIFY,
      ]);
    m = s.match(/^ai:\s*(.+)/i);
    const prompt = m ? m[1] : s;
    return { type: "ai", title: "AI: " + prompt.slice(0, 30), prompt };
  };

  // ---------- executors ----------
  function describe(a) {
    switch (a.kind) {
      case "open": return "অ্যাপ খোলা: " + a.app;
      case "tap": return "ট্যাপ: " + (a.label || (a.x + "%, " + a.y + "%"));
      case "type": return "লেখা: " + a.text;
      case "swipe": return "স্ক্রল " + a.dir;
      case "back": return "পেছনে যাওয়া";
      case "home": return "হোম স্ক্রিন";
      case "recents": return "সাম্প্রতিক অ্যাপ";
      case "wait": return "অপেক্ষা";
      default: return a.kind;
    }
  }

  async function runActions(steps) {
    for (const st of steps) {
      st.state = "running";
      AG.emit("queue", state);
      AG.log("  · " + st.label);
      try {
        const res = await AG.device.exec(st.action);
        if (res && res.ok === false) throw new Error("ব্যর্থ: " + st.label);
        st.state = "done";
      } catch (e) {
        st.state = "failed";
        AG.emit("queue", state);
        throw e;
      }
      AG.emit("queue", state);
    }
  }

  async function agentLoop(task) {
    const history = [];
    let current = null;
    try {
      for (let n = 1; n <= task.maxSteps; n++) {
        if (current) current.state = "done";
        current = { label: "ধাপ " + n + ": স্ক্রিন বিশ্লেষণ", action: null, state: "running" };
        task.steps.push(current);
        AG.emit("queue", state);

        const screen = await AG.device.screen();
        const shot = await AG.device.shot();
        const plan = await AG.provider.decide({ goal: task.goal, screen, shot, history: history.slice(-8) });

        if (!plan || plan.kind === "done") {
          current.state = "done";
          AG.emit("queue", state);
          return (plan && plan.message) || "কাজ শেষ";
        }
        current.label = "ধাপ " + n + ": " + describe(plan);
        current.action = plan;
        AG.log("  · " + current.label);
        AG.emit("queue", state);

        const res = plan.kind === "wait"
          ? await AG.device.exec(plan)
          : await AG.device.exec(plan);
        if (res && res.ok === false) throw new Error("ধাপ " + n + " ব্যর্থ (" + plan.kind + ")");
        current.state = "done";
        history.push(plan);
        AG.emit("queue", state);
      }
      throw new Error("সর্বোচ্চ ধাপ শেষ, কাজ সম্পূর্ণ হয়নি");
    } catch (e) {
      if (current) current.state = "failed";
      AG.emit("queue", state);
      throw e;
    }
  }

  async function run(task) {
    switch (task.type) {
      case "device":
        await runActions(task.steps);
        return task.steps.length + " টি ধাপ সম্পন্ন";
      case "agent":
        return agentLoop(task);
      case "note":
        state.notes.unshift({ text: task.text, at: Date.now() });
        saveNotes();
        return "সংরক্ষিত (মোট " + state.notes.length + "টি)";
      case "remind":
        setTimeout(() => AG.notify("⏰ " + task.text), task.minutes * 60000);
        return task.minutes + " মিনিট পরে জানানো হবে";
      case "wait":
        await wait(task.seconds * 1000);
        return "শেষ";
      case "csv":
        return analyzeCsv(task.text);
      case "ai": {
        const out = await AG.provider.complete(task.prompt);
        if (!out) throw new Error("খালি উত্তর এসেছে");
        return out;
      }
      default:
        throw new Error("অজানা কাজ: " + task.type);
    }
  }

  function analyzeCsv(text) {
    const rows = text.split(";").map((r) => r.trim()).filter(Boolean).map((r) => r.split(","));
    if (rows.length < 2) throw new Error("হেডার সহ অন্তত ১টি সারি দিন");
    const header = rows[0].map((h) => h.trim());
    const body = rows.slice(1);
    const parts = [];
    header.forEach((name, i) => {
      const vals = body.map((r) => (r[i] || "").trim()).filter((v) => v !== "");
      const nums = vals.map(Number);
      if (vals.length && nums.every((n) => !isNaN(n))) {
        const sum = nums.reduce((a, b) => a + b, 0);
        parts.push(name + ": যোগফল " + sum + ", গড় " + (sum / nums.length).toFixed(2));
      }
    });
    return body.length + " সারি, " + header.length + " কলাম" + (parts.length ? "; " + parts.join("; ") : "");
  }
})();
