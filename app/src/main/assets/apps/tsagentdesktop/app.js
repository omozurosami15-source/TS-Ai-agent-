/* ===================== helpers ===================== */
const $ = s => document.querySelector(s);
const $$ = s => [...document.querySelectorAll(s)];
const sleep = ms => new Promise(r => setTimeout(r, ms));
const esc = s => String(s).replace(/[&<>"']/g, c => ({ '&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;' }[c]));
const ts = () => new Date().toLocaleTimeString('en-GB');

/* ===================== SVG icons (no emoji) ===================== */
const I = {
  folder:  '<path d="M3 6.5A2 2 0 0 1 5 4.5h4l2 2.5h8a2 2 0 0 1 2 2V18a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/>',
  scan:    '<path d="M4 8V6a2 2 0 0 1 2-2h2M16 4h2a2 2 0 0 1 2 2v2M20 16v2a2 2 0 0 1-2 2h-2M8 20H6a2 2 0 0 1-2-2v-2"/><path d="M7 12h10"/>',
  doc:     '<path d="M14 2.5H6.5a2 2 0 0 0-2 2v15a2 2 0 0 0 2 2h11a2 2 0 0 0 2-2V8z"/><path d="M14 2.5V8h5.5M8.5 13h7M8.5 17h5"/>',
  chip:    '<rect x="6" y="6" width="12" height="12" rx="2.5"/><rect x="9.5" y="9.5" width="5" height="5" rx="1"/><path d="M9 2.5v3.5M15 2.5v3.5M9 18v3.5M15 18v3.5M2.5 9h3.5M2.5 15h3.5M18 9h3.5M18 15h3.5"/>',
  file:    '<path d="M14 2.5H6.5a2 2 0 0 0-2 2v15a2 2 0 0 0 2 2h11a2 2 0 0 0 2-2V8z"/><path d="M14 2.5V8h5.5"/>',
  settings:'<circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z"/>',
  play:    '<path d="M7 4.5l12 7.5-12 7.5z"/>',
  shield:  '<path d="M12 21.5s7.5-3.6 7.5-9.5V5.5L12 2.8 4.5 5.5V12c0 5.9 7.5 9.5 7.5 9.5z"/>',
  chevron: '<path d="M9 6l6 6-6 6"/>',
  check:   '<path d="M5 12.5l4.5 4.5L19 7.5"/>',
  alert:   '<path d="M12 3.5 2.8 19.5h18.4z"/><path d="M12 10v4.5M12 17.5h.01"/>',
  x:       '<path d="M18 6 6 18M6 6l12 12"/>',
  trash:   '<path d="M4 7h16M9.5 7V4.5h5V7M6.5 7l1 13h9l1-13"/>'
};
function ic(name, s = 18) {
  return `<svg width="${s}" height="${s}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${I[name] || ''}</svg>`;
}
function paintIcons(root = document) {
  root.querySelectorAll('[data-ic]').forEach(el => {
    const label = el.dataset.label ? `<span>${el.dataset.label}</span>` : '';
    el.innerHTML = ic(el.dataset.ic, +el.dataset.s || 18) + label;
  });
}

/* ===================== state ===================== */
let busy = false;
let cfgState = { hasKey: false, workdir: '', endpoint: '', model: '' };
const stats = { files: 0, runs: 0, ok: 0 };
const cmdHistory = [];
let histIdx = -1;
let energyTarget = 0.25;

const STEP_ICON = { list: 'scan', read: 'doc', ai: 'chip', write: 'file', move: 'folder' };
const SYS = 'তুমি TS, একজন সহায়ক এআই এজেন্ট। বাংলায় সংক্ষিপ্ত ও পরিষ্কার উত্তর দাও।';

const WORKFLOWS = {
  organize: {
    title: 'ফাইল সাজানো',
    steps: [
      { kind: 'list', label: 'ফোল্ডার স্ক্যান' },
      { kind: 'ai', label: 'AI পরিকল্পনা', prompt: 'নিচের ফাইল তালিকা দেখে কোন ফাইল কোন সাবফোল্ডারে যাবে তা JSON-এ দাও। ফরম্যাট: {"moves":[{"file":"ফাইলের নাম","folder":"সাবফোল্ডার"}]}। শুধু JSON দাও, অন্য কিছু নয়।' },
      { kind: 'move', label: 'সাজানো (অনুমতি নিয়ে)' }
    ]
  },
  report: {
    title: 'দৈনিক রিপোর্ট',
    steps: [
      { kind: 'list', label: 'ফাইল স্ক্যান' },
      { kind: 'ai', label: 'AI রিপোর্ট লেখা', prompt: 'এই ফোল্ডারের ফাইল তালিকা থেকে বাংলায় একটি ছোট রিপোর্ট লেখো: মোট ফাইল, ধরন অনুযায়ী ভাগ, আর ২টি পরামর্শ। Markdown ফরম্যাটে।' },
      { kind: 'write', label: 'report.md সেভ', file: 'report.md' }
    ]
  },
  summary: {
    title: 'ফাইল সারাংশ',
    steps: [
      { kind: 'list', label: 'ফাইল স্ক্যান' },
      { kind: 'read', label: 'টেক্সট ফাইল পড়া' },
      { kind: 'ai', label: 'AI সারাংশ', prompt: 'নিচের লেখার বাংলায় সংক্ষিপ্ত সারাংশ দাও, ৫টি পয়েন্টে।' },
      { kind: 'write', label: 'summary.md সেভ', file: 'summary.md' }
    ]
  }
};

/* ===================== toasts ===================== */
function toast(text, cls = '') {
  const el = document.createElement('div');
  el.className = 'toast-item ' + cls;
  el.innerHTML = `${ic(cls === 'err' ? 'alert' : 'check', 16)}<span>${esc(text)}</span>`;
  $('#toasts').appendChild(el);
  setTimeout(() => el.classList.add('out'), 2400);
  setTimeout(() => el.remove(), 2800);
}

/* ===================== log, output, metrics ===================== */
function log(msg, cls = '') {
  const d = document.createElement('div');
  d.className = 'log-line ' + cls;
  d.innerHTML = `<span class="t">${ts()}</span>${esc(msg)}`;
  $('#log').appendChild(d);
  $('#log').scrollTop = 1e9;
}

let typeTimer = null;
function typeOut(text) {
  const box = $('#out');
  clearInterval(typeTimer);
  box.classList.add('show', 'typing');
  box.textContent = '';
  let i = 0;
  const step = Math.max(2, Math.ceil(text.length / 260));
  typeTimer = setInterval(() => {
    i += step;
    box.textContent = text.slice(0, i);
    box.scrollTop = box.scrollHeight;
    if (i >= text.length) { clearInterval(typeTimer); box.classList.remove('typing'); }
  }, 16);
}
function hideOut() {
  clearInterval(typeTimer);
  $('#out').classList.remove('show', 'typing');
  $('#out').textContent = '';
}

function countTo(el, to) {
  const from = +(el.dataset.v || 0);
  el.dataset.v = to;
  const t0 = performance.now(), d = 600;
  const step = now => {
    const k = Math.min(1, (now - t0) / d), e = 1 - Math.pow(1 - k, 3);
    el.textContent = Math.round(from + (to - from) * e);
    if (k < 1) requestAnimationFrame(step);
  };
  requestAnimationFrame(step);
}
function updateMetrics() {
  countTo($('#mFiles'), stats.files);
  countTo($('#mRuns'), stats.runs);
  countTo($('#mOk'), stats.ok);
  ['#mFiles', '#mRuns', '#mOk'].forEach(s => {
    const el = $(s).parentElement;
    el.classList.remove('bump'); void el.offsetWidth; el.classList.add('bump');
  });
}
function setState(cls, text) {
  const s = $('#wfState');
  s.className = 'state' + (cls ? ' ' + cls : '');
  s.textContent = text;
}
function setProgress(pct) { $('#prog').style.width = pct + '%'; }
function setBrainMode(m) {
  $('#brainState').textContent = { idle: 'IDLE', thinking: 'THINKING', working: 'WORKING', error: 'ERROR' }[m];
  $('#brainState').className = 'brain-state ' + m;
  energyTarget = { idle: 0.25, thinking: 0.7, working: 1, error: 0.5 }[m];
}
function requireKey() {
  if (!cfgState.hasKey) throw new Error('API key নেই। Settings থেকে যোগ করুন');
}

/* ===================== flow rendering ===================== */
function renderFlow(wf) {
  const f = $('#flow');
  f.innerHTML = '';
  wf.steps.forEach((s, i) => {
    if (i > 0) {
      const l = document.createElement('div');
      l.className = 'link';
      l.id = 'link' + i;
      f.appendChild(l);
    }
    const n = document.createElement('div');
    n.className = 'node';
    n.id = 'node' + i;
    n.style.animationDelay = (i * 0.12) + 's';
    n.innerHTML = `<span class="tick">${ic('check', 14)}</span>
      <div class="n-ico">${ic(STEP_ICON[s.kind], 22)}</div>
      <b>${esc(s.label)}</b><small id="nsub${i}"></small>`;
    f.appendChild(n);
  });
}
function activateNode(i) {
  $('#node' + i).classList.add('active');
  if (i > 0) $('#link' + i)?.classList.add('lit');
  brain.burst(1);
}
function finishNode(i, sub) {
  const n = $('#node' + i);
  n.classList.remove('active');
  n.classList.add('done');
  $('#nsub' + i).textContent = sub || '';
  if (i > 0) {
    const l = $('#link' + i);
    l?.classList.remove('lit');
    l?.classList.add('done');
  }
}
function failNode(i, msg) {
  const n = $('#node' + i);
  n.classList.remove('active');
  n.classList.add('error');
  $('#nsub' + i).textContent = msg;
}

/* ===================== step executor ===================== */
async function exec(step, ctx) {
  switch (step.kind) {
    case 'list': {
      ctx.files = await window.ts.list();
      ctx.data = ctx.files.map(f => `${f.name} (${f.ext})`).join('\n') || '(ফোল্ডার খালি)';
      stats.files = ctx.files.length;
      updateMetrics();
      log(`${ctx.files.length} টি ফাইল পাওয়া গেছে`, 'ok');
      return `${ctx.files.length} টি ফাইল`;
    }
    case 'read': {
      const t = ctx.files.find(f => /\.(txt|md|json|csv|js|html|css|log)$/i.test(f.name));
      if (!t) throw new Error('পড়ার মতো টেক্সট ফাইল নেই');
      ctx.data = await window.ts.read(t.name);
      log(`পড়া হয়েছে: ${t.name}`, 'ok');
      return t.name;
    }
    case 'ai': {
      requireKey();
      setBrainMode('thinking');
      ctx.out = await window.ts.ai([
        { role: 'system', content: SYS },
        { role: 'user', content: step.prompt + '\n\n' + ctx.data }
      ]);
      typeOut(ctx.out);
      log('AI উত্তর তৈরি হয়েছে', 'ok');
      return 'উত্তর তৈরি';
    }
    case 'write': {
      if (!confirm(`"${step.file}" ফাইলটি ওয়ার্ক ফোল্ডারে লেখা হবে। অনুমতি দেবেন?`)) {
        throw new Error('আপনি বাতিল করেছেন');
      }
      const clean = ctx.out.replace(/```[a-z]*\n?|```/gi, '');
      await window.ts.write(step.file, clean);
      log(`সেভ হয়েছে: ${step.file}`, 'ok');
      return step.file;
    }
    case 'move': {
      const m = ctx.out.match(/\{[\s\S]*\}/);
      if (!m) throw new Error('AI পরিকল্পনা JSON আকারে আসেনি');
      let plan;
      try { plan = JSON.parse(m[0]).moves || []; }
      catch { throw new Error('পরিকল্পনা পড়া যায়নি'); }
      const names = new Set(ctx.files.map(f => f.name));
      plan = plan.filter(p => names.has(p.file) && p.folder && !/\.\./.test(p.folder));
      if (!plan.length) {
        log('সাজানোর মতো কিছু পাওয়া যায়নি', 'warn');
        return 'কোনো পরিবর্তন নেই';
      }
      const preview = plan.slice(0, 12).map(p => `${p.file}  →  ${p.folder}`).join('\n');
      if (!confirm(`${plan.length} টি ফাইল সরানো হবে:\n\n${preview}\n\nঅনুমতি দেবেন?`)) {
        throw new Error('আপনি বাতিল করেছেন');
      }
      for (const p of plan) {
        await window.ts.move(p.file, p.folder);
        log(`সরানো হলো: ${p.file} → ${p.folder}`, 'ok');
      }
      return `${plan.length} টি সাজানো`;
    }
  }
  throw new Error('অজানা ধাপ: ' + step.kind);
}

/* ===================== workflow runner: one step after another ===================== */
async function runWorkflow(key) {
  if (busy) { toast('আগের কাজ এখনো চলছে', 'warn'); return; }
  const wf = WORKFLOWS[key];
  if (!wf) return;
  busy = true;
  stats.runs++;
  updateMetrics();
  $('#wfTitle').textContent = wf.title;
  renderFlow(wf);
  hideOut();
  setProgress(0);
  setState('run', 'RUNNING');
  setBrainMode('working');
  $$('.wf-card').forEach(c => c.classList.toggle('running', c.dataset.wf === key));
  log(`${wf.title} শুরু হলো`, 'ok');

  const ctx = { files: [], data: '', out: '' };
  let ok = true;

  for (let i = 0; i < wf.steps.length; i++) {
    const step = wf.steps[i];
    activateNode(i);
    await sleep(500);
    try {
      const sub = await exec(step, ctx);
      finishNode(i, sub);
      setProgress(Math.round(((i + 1) / wf.steps.length) * 100));
      await sleep(350);
    } catch (e) {
      ok = false;
      failNode(i, e.message);
      log('সমস্যা: ' + e.message, 'err');
      toast(e.message, 'err');
      break;
    }
  }

  busy = false;
  $$('.wf-card').forEach(c => c.classList.remove('running'));
  if (ok) {
    stats.ok++;
    setState('ok', 'DONE');
    setBrainMode('idle');
    log(`${wf.title} সম্পন্ন`, 'ok');
    toast(`${wf.title} সম্পন্ন`, 'ok');
  } else {
    setState('err', 'ERROR');
    setBrainMode('error');
    setTimeout(() => setBrainMode('idle'), 2500);
  }
  updateMetrics();
}

/* ===================== AI command bar + history ===================== */
async function handleCommand(raw) {
  const t = raw.trim();
  if (!t) return;
  $('#cmd').value = '';
  cmdHistory.unshift(t);
  histIdx = -1;
  log('> ' + t);
  const low = t.toLowerCase();
  if (/সাজা|organi[sz]e|sort/.test(low)) return runWorkflow('organize');
  if (/রিপোর্ট|report/.test(low)) return runWorkflow('report');
  if (/সারাংশ|summar/.test(low)) return runWorkflow('summary');
  if (busy) { toast('আগের কাজ এখনো চলছে', 'warn'); return; }
  try {
    requireKey();
    setBrainMode('thinking');
    const answer = await window.ts.ai([
      { role: 'system', content: SYS },
      { role: 'user', content: t }
    ]);
    typeOut(answer);
    log('উত্তর এসেছে', 'ok');
  } catch (e) {
    log(e.message, 'err');
    toast(e.message, 'err');
  } finally {
    if (!busy) setBrainMode('idle');
  }
}

/* ===================== brain: 3D neural cloud with ripples ===================== */
const bc = $('#brain');
const bx = bc.getContext('2d');
const brain = (() => {
  let W = 0, H = 0, D = 1;
  let nodes = [], edges = [], signals = [], bursts = [];
  let energy = 0.25, t = 0;

  function resize() {
    D = Math.min(window.devicePixelRatio || 1, 2);
    const r = bc.getBoundingClientRect();
    W = r.width; H = r.height;
    bc.width = W * D; bc.height = H * D;
    bx.setTransform(D, 0, 0, D, 0, 0);
  }

  function build() {
    nodes = [];
    let seed = 42;
    const rnd = () => (seed = (seed * 16807) % 2147483647) / 2147483647;
    while (nodes.length < 130) {
      const x = rnd() * 2 - 1, y = rnd() * 2 - 1, z = rnd() * 2 - 1;
      const inside = (x * x) / 0.85 + (y * y) / 0.6 + (z * z) / 0.7 <= 1;
      const cleft = Math.abs(x) < 0.07 && y < 0.15;
      if (inside && !cleft) nodes.push({ x, y, z, p: rnd() * Math.PI * 2 });
    }
    edges = [];
    const seen = new Set();
    nodes.forEach((a, i) => {
      nodes.map((b, j) => ({ j, d: (a.x - b.x) ** 2 + (a.y - b.y) ** 2 + (a.z - b.z) ** 2 }))
        .filter(o => o.j !== i).sort((p, q) => p.d - q.d).slice(0, 3)
        .forEach(o => {
          const k = Math.min(i, o.j) + '-' + Math.max(i, o.j);
          if (!seen.has(k)) { seen.add(k); edges.push([i, o.j]); }
        });
    });
  }

  function project(n, ry, rx, s, cx, cy) {
    let x = n.x * Math.cos(ry) + n.z * Math.sin(ry);
    let z = -n.x * Math.sin(ry) + n.z * Math.cos(ry);
    let y = n.y * Math.cos(rx) - z * Math.sin(rx);
    z = n.y * Math.sin(rx) + z * Math.cos(rx);
    const k = 1 / (1 - z * 0.22);
    return { x: cx + x * s * k, y: cy + y * s * k, z, k };
  }

  function frame() {
    t += 0.008 + energy * 0.01;
    energy += (energyTarget - energy) * 0.05;
    bx.clearRect(0, 0, W, H);
    const cx = W / 2, cy = H / 2 - 4;
    const s = Math.min(W, H) * 0.36;
    const ry = t * 0.9, rx = 0.25 + Math.sin(t * 0.5) * 0.08;
    const beat = 1 + 0.03 * Math.sin(t * 3) + 0.035 * energy * Math.sin(t * 9);

    const halo = bx.createRadialGradient(cx, cy, s * 0.2, cx, cy, s * 1.35);
    halo.addColorStop(0, `rgba(41,227,255,${0.10 + 0.12 * energy})`);
    halo.addColorStop(1, 'rgba(41,227,255,0)');
    bx.fillStyle = halo;
    bx.fillRect(0, 0, W, H);

    bx.save();
    bx.translate(cx, cy);
    bx.rotate(-0.35);
    bx.scale(1, 0.32);
    bx.beginPath();
    bx.arc(0, 0, s * 1.5, 0, Math.PI * 2);
    bx.strokeStyle = `rgba(41,227,255,${0.15 + 0.2 * energy})`;
    bx.lineWidth = 1.2 / 0.32;
    bx.setLineDash([6, 10]);
    bx.lineDashOffset = -t * 60;
    bx.stroke();
    bx.setLineDash([]);
    for (let i = 0; i < 3; i++) {
      const a = t * (1.2 + i * 0.3) + i * 2.1;
      bx.beginPath();
      bx.arc(Math.cos(a) * s * 1.5, Math.sin(a) * s * 1.5, 3.2 / 0.32 * 0.32, 0, Math.PI * 2);
      bx.fillStyle = i === 1 ? '#3DFFA0' : '#29E3FF';
      bx.fill();
    }
    bx.restore();

    const P = nodes.map(n => project(n, ry, rx, s * beat, cx, cy));

    bx.lineWidth = 0.8;
    edges.forEach(([a, b]) => {
      const A = P[a], B = P[b];
      const depth = (A.z + B.z + 2) / 4;
      bx.strokeStyle = `rgba(41,227,255,${(0.06 + 0.22 * energy) * (0.4 + depth * 0.6)})`;
      bx.beginPath(); bx.moveTo(A.x, A.y); bx.lineTo(B.x, B.y); bx.stroke();
    });

    P.forEach((p, i) => {
      const flick = 0.5 + 0.5 * Math.sin(t * 3 + nodes[i].p);
      const front = (p.z + 1) / 2;
      const a = (0.25 + 0.55 * front) * (0.6 + 0.4 * flick * energy + 0.2 * energy);
      bx.beginPath();
      bx.fillStyle = `rgba(200,250,255,${Math.min(1, a)})`;
      bx.shadowColor = '#29E3FF';
      bx.shadowBlur = front > 0.6 ? 10 * energy : 0;
      bx.arc(p.x, p.y, (1.2 + 1.1 * front) * p.k * 0.9, 0, Math.PI * 2);
      bx.fill();
      bx.shadowBlur = 0;
    });

    if (Math.random() < energy * 0.4 && edges.length) {
      signals.push({ e: Math.floor(Math.random() * edges.length), p: 0, v: 0.01 + Math.random() * 0.02 });
    }
    signals = signals.filter(sg => {
      sg.p += sg.v;
      if (sg.p >= 1) return false;
      const [a, b] = edges[sg.e];
      const A = P[a], B = P[b];
      const x = A.x + (B.x - A.x) * sg.p, y = A.y + (B.y - A.y) * sg.p;
      bx.beginPath();
      bx.fillStyle = '#3DFFA0';
      bx.shadowColor = '#3DFFA0'; bx.shadowBlur = 14;
      bx.arc(x, y, 2.6, 0, Math.PI * 2);
      bx.fill();
      bx.shadowBlur = 0;
      return true;
    });

    bursts = bursts.filter(b => {
      b.r += 2.2; b.a -= 0.018;
      if (b.a <= 0) return false;
      const p = P[b.i];
      bx.beginPath();
      bx.strokeStyle = `rgba(61,255,160,${b.a})`;
      bx.lineWidth = 1.5;
      bx.arc(p.x, p.y, b.r, 0, Math.PI * 2);
      bx.stroke();
      return true;
    });

    requestAnimationFrame(frame);
  }

  return {
    init() { resize(); build(); requestAnimationFrame(frame); },
    resize,
    burst(strength = 1) {
      for (let k = 0; k < Math.ceil(strength * 3); k++) {
        bursts.push({ i: Math.floor(Math.random() * nodes.length), r: 2, a: 0.9 });
      }
    }
  };
})();

/* ===================== settings + folder ===================== */
async function loadCfg() {
  const c = await window.ts.getCfg();
  cfgState = c;
  $('#aiDot').className = 'dot' + (c.hasKey ? '' : ' off');
  $('#aiText').textContent = c.hasKey ? 'AI online' : 'AI offline (API key দিন)';
  $('#workdirText').textContent = c.workdir ? 'ফোল্ডার: ' + c.workdir : 'ফোল্ডার বাছা হয়নি';
}
function openSettings() {
  $('#sEp').value = cfgState.endpoint || 'https://api.openai.com/v1/chat/completions';
  $('#sModel').value = cfgState.model || 'gpt-4o-mini';
  $('#sKey').value = '';
  $('#sKeyHint').textContent = cfgState.hasKey ? '(সেভ আছে: ' + cfgState.key + ')' : '(সেভ নেই)';
  $('#setOverlay').classList.remove('hidden');
  setTimeout(() => $('#sKey').focus(), 50);
}
function closeSettings() { $('#setOverlay').classList.add('hidden'); }
async function saveSettings() {
  await window.ts.setCfg({
    endpoint: $('#sEp').value.trim(),
    model: $('#sModel').value.trim() || 'gpt-4o-mini',
    key: $('#sKey').value.trim()
  });
  closeSettings();
  await loadCfg();
  toast('Settings সেভ হয়েছে', 'ok');
  log('Settings সেভ হয়েছে', 'ok');
}

/* ===================== wiring ===================== */
$$('.wf-card').forEach((b, i) => {
  b.style.animationDelay = (0.15 + i * 0.08) + 's';
  b.addEventListener('click', e => {
    const r = document.createElement('span');
    const rect = b.getBoundingClientRect();
    r.className = 'ripple';
    r.style.left = (e.clientX - rect.left) + 'px';
    r.style.top = (e.clientY - rect.top) + 'px';
    b.appendChild(r);
    setTimeout(() => r.remove(), 600);
    runWorkflow(b.dataset.wf);
  });
});
$('#cmdGo').addEventListener('click', () => handleCommand($('#cmd').value));
$('#cmd').addEventListener('keydown', e => {
  if (e.key === 'Enter') handleCommand($('#cmd').value);
  if (e.key === 'ArrowUp' && cmdHistory.length) {
    histIdx = Math.min(histIdx + 1, cmdHistory.length - 1);
    $('#cmd').value = cmdHistory[histIdx];
    e.preventDefault();
  }
  if (e.key === 'ArrowDown') {
    histIdx = Math.max(histIdx - 1, -1);
    $('#cmd').value = histIdx >= 0 ? cmdHistory[histIdx] : '';
    e.preventDefault();
  }
});
$('#clearLog').addEventListener('click', () => { $('#log').innerHTML = ''; });
$('#clearOut').addEventListener('click', hideOut);
$('#pickDir').addEventListener('click', async () => {
  const p = await window.ts.pickFolder();
  if (p) { await loadCfg(); log('ওয়ার্ক ফোল্ডার: ' + p, 'ok'); toast('ফোল্ডার বাছা হয়েছে', 'ok'); }
});
$('#btnSettings').addEventListener('click', openSettings);
$('#sCancel').addEventListener('click', closeSettings);
$('#sSave').addEventListener('click', saveSettings);
$('#setOverlay').addEventListener('click', e => { if (e.target.id === 'setOverlay') closeSettings(); });
$('#sKey').addEventListener('keydown', e => { if (e.key === 'Enter') saveSettings(); });

document.addEventListener('keydown', e => {
  if (e.key === 'Escape') closeSettings();
  if (!e.ctrlKey) return;
  if (e.key === '1') { e.preventDefault(); runWorkflow('organize'); }
  if (e.key === '2') { e.preventDefault(); runWorkflow('report'); }
  if (e.key === '3') { e.preventDefault(); runWorkflow('summary'); }
  if (e.key.toLowerCase() === 'l') { e.preventDefault(); $('#log').innerHTML = ''; }
  if (e.key === ',') { e.preventDefault(); openSettings(); }
});
new ResizeObserver(() => brain.resize()).observe(bc.parentElement);
window.addEventListener('resize', () => brain.resize());

/* ===================== init ===================== */
paintIcons();
brain.init();
setBrainMode('idle');
loadCfg().then(() => {
  log('TS Agent প্রস্তুত। ওয়ার্ক ফোল্ডার বাছুন, তারপর workflow চালান।', 'ok');
});

/* ===== AI service presets + voice settings ===== */
const PROVIDERS = {
  chatgpt: { name: 'ChatGPT (OpenAI)', endpoint: 'https://api.openai.com/v1/chat/completions', model: 'gpt-4o-mini' },
  gemini:  { name: 'Gemini (Google)', endpoint: 'https://generativelanguage.googleapis.com/v1beta/openai/chat/completions', model: 'gemini-2.0-flash' },
  groq:    { name: 'Groq', endpoint: 'https://api.groq.com/openai/v1/chat/completions', model: 'llama-3.3-70b-versatile' },
  custom:  { name: 'Custom (OpenAI-compatible)', endpoint: '', model: '' }
};
function detectProvider(ep) {
  for (const [k, p] of Object.entries(PROVIDERS)) if (p.endpoint && p.endpoint === ep) return k;
  return 'custom';
}
function fillProviderSelect(sel) {
  sel.innerHTML = Object.entries(PROVIDERS).map(([k, p]) => `<option value="${k}">${p.name}</option>`).join('');
}
function fillVoiceSelect(sel, current) {
  const vs = ('speechSynthesis' in window) ? speechSynthesis.getVoices() : [];
  sel.innerHTML = '<option value="">ডিফল্ট ভয়েস</option>' + vs.map(v => `<option value="${String(v.name).replace(/"/g, '&quot;')}">${v.name} (${v.lang})</option>`).join('');
  sel.value = current || '';
}
function speakText(text, c) {
  if (!c || !c.speak || !('speechSynthesis' in window)) return;
  const u = new SpeechSynthesisUtterance(String(text).slice(0, 400));
  u.lang = c.lang || (/[\u0980-\u09FF]/.test(text) ? 'bn-BD' : 'en-US');
  u.rate = c.rate || 1;
  const v = speechSynthesis.getVoices().find(x => x.name === c.voice);
  if (v) u.voice = v;
  speechSynthesis.cancel();
  speechSynthesis.speak(u);
}

/* ----- settings overrides (latest definitions win) ----- */
function openSettings() {
  fillProviderSelect($('#sProv'));
  $('#sProv').value = detectProvider(cfgState.endpoint || '');
  $('#sEp').value = cfgState.endpoint || 'https://api.openai.com/v1/chat/completions';
  $('#sModel').value = cfgState.model || 'gpt-4o-mini';
  $('#sKey').value = '';
  $('#sKeyHint').textContent = cfgState.hasKey ? '(সেভ আছে: ' + cfgState.key + ')' : '(সেভ নেই)';
  $('#setOverlay').classList.remove('hidden');
  setTimeout(() => $('#sKey').focus(), 50);
}
$('#sProv').addEventListener('change', () => {
  const p = PROVIDERS[$('#sProv').value];
  if (p && p.endpoint) { $('#sEp').value = p.endpoint; $('#sModel').value = p.model; }
});
