/* ===================== helpers ===================== */
const $ = s => document.querySelector(s);
const $$ = s => [...document.querySelectorAll(s)];
const sleep = ms => new Promise(r => setTimeout(r, ms));
const esc = s => String(s).replace(/[&<>"']/g, c => ({ '&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;' }[c]));
const ts = () => new Date().toLocaleTimeString('en-GB');
const LS = {
  get(k, d) { try { const v = JSON.parse(localStorage.getItem(k)); return v ?? d; } catch { return d; } },
  set(k, v) { localStorage.setItem(k, JSON.stringify(v)); }
};

/* ===================== platform: PC (Electron bridge) or mobile/web ===================== */
const NATIVE = !!window.ts;           // true inside the Electron app
if (NATIVE) document.body.classList.add('native');
$('#platText').textContent = NATIVE ? 'PC' : 'Mobile';

/* ===================== icons (SVG, no emoji) ===================== */
const I = {
  chip:'<rect x="6" y="6" width="12" height="12" rx="2.5"/><rect x="9.5" y="9.5" width="5" height="5" rx="1"/><path d="M9 2.5v3.5M15 2.5v3.5M9 18v3.5M15 18v3.5M2.5 9h3.5M2.5 15h3.5M18 9h3.5M18 15h3.5"/>',
  brain:'<path d="M9 3.5a3 3 0 0 0-3 3v.4A3 3 0 0 0 4.5 12 3 3 0 0 0 6 17.5a3 3 0 0 0 3 3V3.5zM15 3.5a3 3 0 0 1 3 3v.4a3 3 0 0 1 1.5 5.1A3 3 0 0 1 18 17.5a3 3 0 0 1-3 3V3.5z"/>',
  scan:'<path d="M4 8V6a2 2 0 0 1 2-2h2M16 4h2a2 2 0 0 1 2 2v2M20 16v2a2 2 0 0 1-2 2h-2M8 20H6a2 2 0 0 1-2-2v-2"/><path d="M7 12h10"/>',
  filter:'<path d="M4 6h16M7 12h10M10 18h4"/>',
  folder:'<path d="M3 6.5A2 2 0 0 1 5 4.5h4l2 2.5h8a2 2 0 0 1 2 2V18a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/>',
  mic:'<rect x="9" y="2.5" width="6" height="12" rx="3"/><path d="M5.5 11a6.5 6.5 0 0 0 13 0M12 17.5v4"/>',
  send:'<path d="M21 3 10.5 13.5M21 3l-6.5 18-3.5-7.5L3 10.5z"/>',
  settings:'<circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z"/>',
  chevron:'<path d="M9 6l6 6-6 6"/>',
  check:'<path d="M5 12.5l4.5 4.5L19 7.5"/>',
  alert:'<path d="M12 3.5 2.8 19.5h18.4z"/><path d="M12 10v4.5M12 17.5h.01"/>',
  play:'<path d="M7 4.5l12 7.5-12 7.5z"/>',
  file:'<path d="M14 2.5H6.5a2 2 0 0 0-2 2v15a2 2 0 0 0 2 2h11a2 2 0 0 0 2-2V8z"/><path d="M14 2.5V8h5.5M8.5 13h7M8.5 17h5"/>',
  doc:'<path d="M14 2.5H6.5a2 2 0 0 0-2 2v15a2 2 0 0 0 2 2h11a2 2 0 0 0 2-2V8z"/><path d="M14 2.5V8h5.5"/>'
};
function ic(name, s = 18) {
  return `<svg width="${s}" height="${s}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${I[name] || ''}</svg>`;
}
function paintIcons() {
  document.querySelectorAll('[data-ic]').forEach(el => {
    const label = el.dataset.label ? `<span>${el.dataset.label}</span>` : '';
    el.innerHTML = ic(el.dataset.ic, +el.dataset.s || 18) + label;
  });
}

/* ===================== state ===================== */
const stats = { runs: 0, ok: 0 };
let busy = false, listening = false, voiceMode = false;
let energyTarget = 0.25;
let cfg = { endpoint: 'https://api.openai.com/v1/chat/completions', model: 'gpt-4o-mini', hasKey: false, key: '', speak: true, workdir: '', lang: 'bn-BD', rate: 1, voice: '' };
let notes = LS.get('tc_notes', []);
const cmdHistory = [];
let histIdx = -1;
const SYS = 'তুমি TS, একজন সহায়ক এআই এজেন্ট। বাংলায় সংক্ষিপ্ত ও পরিষ্কার উত্তর দাও।';

/* ===================== flows (each names the module it lights up) ===================== */
const FLOWS = [
  { id: 'digest', mod: 'notes', icon: 'doc', title: 'নোট সারাংশ', desc: 'সব নোট পড়ে AI সারাংশ',
    steps: [{ k: 'collect', l: 'নোট সংগ্রহ' }, { k: 'ai', l: 'AI সারাংশ', p: 'নিচের নোটগুলোর বাংলায় সংক্ষিপ্ত সারাংশ দাও, ৫টি পয়েন্টে।' }, { k: 'save', l: 'Memory-তে সেভ' }] },
  { id: 'plan', mod: 'plan', icon: 'scan', title: 'দিনের পরিকল্পনা', desc: 'নোট দেখে আজকের কাজের তালিকা',
    steps: [{ k: 'collect', l: 'নোট পড়া' }, { k: 'ai', l: 'AI পরিকল্পনা', p: 'নিচের নোট দেখে আজকের জন্য একটি বাস্তবসম্মত কাজের তালিকা দাও, সময়সহ। বাংলায়।' }, { k: 'show', l: 'দেখানো' }] },
  { id: 'clean', mod: 'clean', icon: 'filter', title: 'নোট পরিষ্কার', desc: 'ডুপ্লিকেট খুঁজে মুছা',
    steps: [{ k: 'collect', l: 'নোট পড়া' }, { k: 'dedupe', l: 'ডুপ্লিকেট খোঁজা' }, { k: 'apply', l: 'অনুমতি নিয়ে মুছা' }] },
  { id: 'organize', mod: 'files', native: true, icon: 'folder', title: 'ফাইল সাজানো', desc: 'ফাইল ধরন অনুযায়ী ফোল্ডারে',
    steps: [{ k: 'list', l: 'ফোল্ডার স্ক্যান' }, { k: 'ai', l: 'AI পরিকল্পনা', p: 'নিচের ফাইল তালিকা দেখে কোন ফাইল কোন সাবফোল্ডারে যাবে তা JSON-এ দাও। ফরম্যাট: {"moves":[{"file":"ফাইলের নাম","folder":"সাবফোল্ডার"}]}। শুধু JSON দাও।' }, { k: 'move', l: 'সাজানো (অনুমতি নিয়ে)' }] },
  { id: 'fsummary', mod: 'files', native: true, icon: 'doc', title: 'ফাইল সারাংশ', desc: 'টেক্সট ফাইল পড়ে সারাংশ',
    steps: [{ k: 'list', l: 'ফাইল স্ক্যান' }, { k: 'read', l: 'টেক্সট ফাইল পড়া' }, { k: 'ai', l: 'AI সারাংশ', p: 'নিচের লেখার বাংলায় সংক্ষিপ্ত সারাংশ দাও, ৫টি পয়েন্টে।' }, { k: 'write', l: 'summary.md সেভ', f: 'summary.md' }] }
];
const STEP_ICON = { collect: 'folder', ai: 'chip', save: 'file', show: 'doc', dedupe: 'filter', apply: 'filter', list: 'folder', read: 'doc', move: 'folder', write: 'file' };

/* ===================== toast + log + output ===================== */
function toast(text, cls = '') {
  const el = document.createElement('div');
  el.className = 'toast-item ' + cls;
  el.innerHTML = ic(cls === 'err' ? 'alert' : 'check', 15) + `<span>${esc(text)}</span>`;
  $('#toasts').appendChild(el);
  setTimeout(() => el.classList.add('out'), 2300);
  setTimeout(() => el.remove(), 2700);
}
function log(msg, cls = '') {
  const d = document.createElement('div');
  d.className = 'log-line ' + cls;
  d.innerHTML = `<span class="t">${ts()}</span>${esc(msg)}`;
  $('#log').appendChild(d);
  $('#log').scrollTop = 1e9;
}
let typeTimer = null;
function typeOut(text) {
  if (voiceMode) speakText(text, cfg);
  const box = $('#out');
  clearInterval(typeTimer);
  box.classList.add('show', 'typing');
  box.textContent = '';
  let i = 0;
  const step = Math.max(2, Math.ceil(text.length / 240));
  typeTimer = setInterval(() => {
    i += step;
    box.textContent = text.slice(0, i);
    box.scrollTop = box.scrollHeight;
    if (i >= text.length) { clearInterval(typeTimer); box.classList.remove('typing'); }
  }, 16);
}

/* ===================== metrics + states ===================== */
function countTo(el, to) {
  const from = +(el.dataset.v || 0);
  el.dataset.v = to;
  const t0 = performance.now();
  const step = now => {
    const k = Math.min(1, (now - t0) / 600), e = 1 - Math.pow(1 - k, 3);
    el.textContent = Math.round(from + (to - from) * e);
    if (k < 1) requestAnimationFrame(step);
  };
  requestAnimationFrame(step);
}
function bump(el) { const m = el.parentElement; m.classList.remove('bump'); void m.offsetWidth; m.classList.add('bump'); }
function updateMetrics() {
  countTo($('#mRuns'), stats.runs); bump($('#mRuns'));
  countTo($('#mOk'), stats.ok); bump($('#mOk'));
}
function setCore(mode) {
  const label = { idle: 'STANDBY', thinking: 'THINKING', working: 'WORKING', error: 'ERROR' }[mode];
  $('#coreState').textContent = label;
  $('#coreState').className = 'core-label ' + (mode === 'idle' ? '' : mode);
  $('#mState').textContent = { idle: 'Ready', thinking: 'Thinking', working: 'Running', error: 'Error' }[mode];
  energyTarget = { idle: 0.25, thinking: 0.7, working: 1, error: 0.5 }[mode];
}
function setModLive(mod, on) {
  const el = document.querySelector(`.mod[data-mod="${mod}"]`);
  if (el) el.classList.toggle('live', on);
  const w = document.querySelector(`.wire-flow[data-mod="${mod}"]`);
  const wb = document.querySelector(`.wire[data-mod="${mod}"]`);
  if (w) w.classList.toggle('live', on);
  if (wb) wb.classList.toggle('live', on);
}
function refreshModStats() {
  $('#mNotes').textContent = notes.length + ' নোট';
  $('#mAi').textContent = cfg.hasKey ? 'অনলাইন' : 'অফলাইন';
}

/* ===================== flow list + stepper ===================== */
function renderFlowList() {
  $('#flowList').innerHTML = FLOWS.filter(f => !f.native || NATIVE).map((f, i) => `
    <button class="flow-card" data-flow="${f.id}" style="animation-delay:${i * 70}ms">
      <span class="fi">${ic(f.icon, 20)}</span>
      <span class="tx"><b>${esc(f.title)}</b><small>${esc(f.desc)}</small></span>
    </button>`).join('');
}
function renderStepper(f) {
  $('#runTitle').textContent = f.title;
  $('#stepper').innerHTML = f.steps.map((s, i) => `
    <div class="step pending" id="st${i}">
      <div class="node">${ic(STEP_ICON[s.k] || 'chip', 16)}</div>
      <div class="sx"><b>${esc(s.l)}</b><small id="ss${i}"></small></div>
    </div>`).join('');
}
function setStep(i, cls) { $('#st' + i).className = 'step ' + cls; }

/* ===================== flow runner ===================== */
async function runFlow(id) {
  const f = FLOWS.find(x => x.id === id);
  if (!f) return;
  if (f.native && !NATIVE) { toast('এই ফ্লো শুধু PC-তে চলে', 'err'); return; }
  if (busy) { toast('আগের কাজ এখনো চলছে', 'err'); return; }
  busy = true;
  stats.runs++;
  updateMetrics();
  $$('.flow-card').forEach(c => c.classList.toggle('running', c.dataset.flow === id));
  $('#runBox').classList.remove('hidden');
  $('#runState').className = 'state run';
  $('#runState').textContent = 'RUNNING';
  $('#prog').style.width = '0%';
  $('#out').classList.remove('show', 'typing');
  renderStepper(f);
  setModLive(f.mod, true);
  setCore('working');
  log(`${f.title} শুরু`, 'ok');

  const ctx = { data: '', out: '', files: [], toRemove: [] };
  let ok = true;
  for (let i = 0; i < f.steps.length; i++) {
    const s = f.steps[i];
    setStep(i, 'active');
    await sleep(450);
    try {
      const sub = await execStep(s, ctx, f);
      $('#ss' + i).textContent = sub || '';
      setStep(i, 'done');
      $('#prog').style.width = Math.round(((i + 1) / f.steps.length) * 100) + '%';
      await sleep(280);
    } catch (e) {
      ok = false;
      setStep(i, 'error');
      $('#ss' + i).textContent = e.message;
      log('সমস্যা: ' + e.message, 'err');
      toast(e.message, 'err');
      break;
    }
  }

  busy = false;
  $$('.flow-card').forEach(c => c.classList.remove('running'));
  setModLive(f.mod, false);
  $('#runState').className = 'state ' + (ok ? 'ok' : 'err');
  $('#runState').textContent = ok ? 'DONE' : 'ERROR';
  if (ok) { stats.ok++; setCore('idle'); log(`${f.title} সম্পন্ন`, 'ok'); toast(f.title + ' সম্পন্ন'); }
  else { setCore('error'); setTimeout(() => setCore('idle'), 2400); }
  updateMetrics();
}

async function execStep(s, ctx, f) {
  switch (s.k) {
    case 'collect': {
      ctx.notes = notes.slice(0, 60);
      if (!ctx.notes.length) throw new Error('কোনো নোট নেই। Memory-তে আগে নোট যোগ করুন');
      ctx.data = ctx.notes.map((n, i) => `${i + 1}. ${n.text}`).join('\n');
      return `${ctx.notes.length} টি নোট`;
    }
    case 'ai': {
      requireKey();
      setCore('thinking');
      ctx.out = await callAI([{ role: 'system', content: SYS }, { role: 'user', content: s.p + '\n\n' + ctx.data }]);
      setCore('working');
      typeOut(ctx.out);
      return 'উত্তর তৈরি';
    }
    case 'save': {
      notes.unshift({ t: Date.now(), text: 'সারাংশ: ' + ctx.out });
      LS.set('tc_notes', notes);
      refreshModStats();
      return 'Memory-তে যোগ হয়েছে';
    }
    case 'show': { typeOut(ctx.out); return 'দেখানো হলো'; }
    case 'dedupe': {
      const seen = new Set();
      ctx.toRemove = [];
      notes.forEach(n => {
        const k = n.text.trim().toLowerCase();
        if (seen.has(k)) ctx.toRemove.push(n); else seen.add(k);
      });
      return ctx.toRemove.length ? `${ctx.toRemove.length} টি ডুপ্লিকেট` : 'কোনো ডুপ্লিকেট নেই';
    }
    case 'apply': {
      if (!ctx.toRemove.length) return 'কিছু বদলাতে হবে না';
      if (!confirm(`${ctx.toRemove.length} টি ডুপ্লিকেট নোট মুছে ফেলা হবে। অনুমতি দেবেন?`)) throw new Error('আপনি বাতিল করেছেন');
      notes = notes.filter(n => !ctx.toRemove.includes(n));
      LS.set('tc_notes', notes);
      refreshModStats();
      return `${ctx.toRemove.length} টি মুছা হলো`;
    }
    /* ---- PC file steps (Electron bridge) ---- */
    case 'list': {
      ctx.files = await window.ts.list();
      ctx.data = ctx.files.map(x => `${x.name} (${x.ext})`).join('\n') || '(ফোল্ডার খালি)';
      $('#mFiles').textContent = ctx.files.length + ' ফাইল';
      return `${ctx.files.length} টি ফাইল`;
    }
    case 'read': {
      const t = ctx.files.find(x => /\.(txt|md|json|csv|js|html|css|log)$/i.test(x.name));
      if (!t) throw new Error('পড়ার মতো টেক্সট ফাইল নেই');
      ctx.data = await window.ts.read(t.name);
      return t.name;
    }
    case 'move': {
      const m = ctx.out.match(/\{[\s\S]*\}/);
      if (!m) throw new Error('AI পরিকল্পনা JSON আকারে আসেনি');
      let plan;
      try { plan = JSON.parse(m[0]).moves || []; } catch { throw new Error('পরিকল্পনা পড়া যায়নি'); }
      const names = new Set(ctx.files.map(x => x.name));
      plan = plan.filter(p => names.has(p.file) && p.folder && !/\.\./.test(p.folder));
      if (!plan.length) return 'কোনো পরিবর্তন নেই';
      const preview = plan.slice(0, 12).map(p => `${p.file} → ${p.folder}`).join('\n');
      if (!confirm(`${plan.length} টি ফাইল সরানো হবে:\n\n${preview}\n\nঅনুমতি দেবেন?`)) throw new Error('আপনি বাতিল করেছেন');
      for (const p of plan) { await window.ts.move(p.file, p.folder); log(`সরানো হলো: ${p.file} → ${p.folder}`, 'ok'); }
      return `${plan.length} টি সাজানো`;
    }
    case 'write': {
      if (!confirm(`"${s.f}" ফাইলটি ওয়ার্ক ফোল্ডারে লেখা হবে। অনুমতি দেবেন?`)) throw new Error('আপনি বাতিল করেছেন');
      await window.ts.write(s.f, ctx.out.replace(/```[a-z]*\n?|```/gi, ''));
      return s.f;
    }
  }
  throw new Error('অজানা ধাপ');
}

/* ===================== AI ===================== */
function requireKey() { if (!cfg.hasKey) throw new Error('API key নেই। Settings থেকে যোগ করুন'); }
async function callAI(messages) {
  if (NATIVE) return window.ts.ai(messages);
  const res = await fetch(cfg.endpoint, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'Authorization': 'Bearer ' + cfg.key },
    body: JSON.stringify({ model: cfg.model, messages })
  });
  if (!res.ok) throw new Error('AI সার্ভার: HTTP ' + res.status);
  const d = await res.json();
  return d.choices[0].message.content.trim();
}

/* ===================== command bar ===================== */
async function handleCommand(raw) {
  const t = raw.trim();
  if (!t) return;
  $('#cmd').value = '';
  cmdHistory.unshift(t);
  histIdx = -1;
  log('> ' + t);
  const low = t.toLowerCase();
  if (/নোট.*সারাংশ|সারাংশ|summar/.test(low) && !/ফাইল/.test(low)) return runFlow('digest');
  if (/পরিকল্পনা|plan/.test(low)) return runFlow('plan');
  if (/পরিষ্কার|ডুপ্লিকেট|clean/.test(low)) return runFlow('clean');
  if (/সাজা|organi[sz]e/.test(low) && NATIVE) return runFlow('organize');
  if (/ফাইল.*সারাংশ/.test(low) && NATIVE) return runFlow('fsummary');
  if (low === 'help' || low === 'সাহায্য') { typeOut('কমান্ড:\n• নোট সারাংশ\n• দিনের পরিকল্পনা\n• নোট পরিষ্কার\n• note: আপনার কথা  (নোট সেভ)\n• যেকোনো প্রশ্ন (API key লাগবে)'); return; }
  if (/^note[:\s]/i.test(t)) {
    const body = t.replace(/^note[:\s]+/i, '').trim();
    if (!body) { toast('নোটের লেখা লিখুন', 'err'); return; }
    notes.unshift({ t: Date.now(), text: body });
    LS.set('tc_notes', notes);
    refreshModStats();
    log('নোট সেভ হলো', 'ok');
    toast('নোট সেভ হয়েছে');
    return;
  }
  if (busy) { toast('আগের কাজ এখনো চলছে', 'err'); return; }
  try {
    requireKey();
    setCore('thinking');
    const answer = await callAI([{ role: 'system', content: SYS }, { role: 'user', content: t }]);
    typeOut(answer);
    log('উত্তর এসেছে', 'ok');
  } catch (e) {
    log(e.message, 'err');
    toast(e.message, 'err');
  } finally {
    if (!busy) setCore('idle');
  }
}

/* ===================== voice (native bridge via polyfill, or browser API) ===================== */
const SR = window.SpeechRecognition || window.webkitSpeechRecognition;
let rec = null;
function toggleMic() {
  if (!SR) { toast('এই ডিভাইসে voice সাপোর্ট নেই', 'err'); return; }
  if (listening) { rec && rec.stop(); return; }
  rec = new SR();
  rec.lang = cfg.lang || 'bn-BD';
  rec.interimResults = true;
  rec.continuous = false;
  let finalText = '';
  rec.onstart = () => { listening = true; voiceMode = true; $('#mic').classList.add('on'); setCore('working'); toast('শুনছি... বলুন'); };
  rec.onresult = e => { let t = ''; for (const r of e.results) t += r[0].transcript; finalText = t; $('#cmd').value = t; };
  rec.onerror = e => toast('Mic সমস্যা: ' + (e.error || 'আবার চেষ্টা করুন'), 'err');
  rec.onend = () => {
    listening = false;
    $('#mic').classList.remove('on');
    setCore('idle');
    if (finalText.trim()) handleCommand(finalText);
    finalText = '';
  };
  try { rec.start(); } catch { listening = false; setCore('idle'); }
}

/* ===================== brain (3D cloud, green) ===================== */
const bc = $('#brain');
const bx = bc.getContext('2d');
const brain = (() => {
  let W = 0, H = 0, D = 1, nodes = [], edges = [], signals = [], bursts = [];
  let energy = 0.25, t = 0;
  function resize() {
    D = Math.min(window.devicePixelRatio || 1, 2);
    const r = bc.getBoundingClientRect();
    W = r.width; H = r.height;
    bc.width = Math.max(1, W * D); bc.height = Math.max(1, H * D);
    bx.setTransform(D, 0, 0, D, 0, 0);
  }
  function build() {
    nodes = [];
    let seed = 42;
    const rnd = () => (seed = (seed * 16807) % 2147483647) / 2147483647;
    while (nodes.length < 120) {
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
        .forEach(o => { const k = Math.min(i, o.j) + '-' + Math.max(i, o.j); if (!seen.has(k)) { seen.add(k); edges.push([i, o.j]); } });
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
    const cx = W / 2, cy = H / 2;
    const s = Math.min(W, H) * 0.37;
    const ry = t * 0.9, rx = 0.25 + Math.sin(t * 0.5) * 0.08;
    const beat = 1 + 0.03 * Math.sin(t * 3) + 0.035 * energy * Math.sin(t * 9);

    const halo = bx.createRadialGradient(cx, cy, s * 0.2, cx, cy, s * 1.4);
    halo.addColorStop(0, `rgba(61,255,160,${0.12 + 0.14 * energy})`);
    halo.addColorStop(1, 'rgba(61,255,160,0)');
    bx.fillStyle = halo; bx.fillRect(0, 0, W, H);

    const P = nodes.map(n => project(n, ry, rx, s * beat, cx, cy));
    bx.lineWidth = 0.8;
    edges.forEach(([a, b]) => {
      const A = P[a], B = P[b], depth = (A.z + B.z + 2) / 4;
      bx.strokeStyle = `rgba(61,255,160,${(0.07 + 0.24 * energy) * (0.4 + depth * 0.6)})`;
      bx.beginPath(); bx.moveTo(A.x, A.y); bx.lineTo(B.x, B.y); bx.stroke();
    });
    P.forEach((p, i) => {
      const flick = 0.5 + 0.5 * Math.sin(t * 3 + nodes[i].p);
      const front = (p.z + 1) / 2;
      const a = (0.25 + 0.55 * front) * (0.6 + 0.4 * flick * energy + 0.2 * energy);
      bx.beginPath();
      bx.fillStyle = `rgba(220,255,238,${Math.min(1, a)})`;
      bx.shadowColor = '#3DFFA0'; bx.shadowBlur = front > 0.6 ? 10 * energy : 0;
      bx.arc(p.x, p.y, (1.2 + 1.1 * front) * p.k * 0.9, 0, Math.PI * 2);
      bx.fill(); bx.shadowBlur = 0;
    });
    if (Math.random() < energy * 0.4 && edges.length) signals.push({ e: Math.floor(Math.random() * edges.length), p: 0, v: 0.01 + Math.random() * 0.02 });
    signals = signals.filter(sg => {
      sg.p += sg.v;
      if (sg.p >= 1) return false;
      const [a, b] = edges[sg.e], A = P[a], B = P[b];
      bx.beginPath(); bx.fillStyle = '#A8FFD8'; bx.shadowColor = '#3DFFA0'; bx.shadowBlur = 14;
      bx.arc(A.x + (B.x - A.x) * sg.p, A.y + (B.y - A.y) * sg.p, 2.6, 0, Math.PI * 2);
      bx.fill(); bx.shadowBlur = 0;
      return true;
    });
    bursts = bursts.filter(b => {
      b.r += 2.2; b.a -= 0.018;
      if (b.a <= 0) return false;
      const p = P[b.i];
      bx.beginPath(); bx.strokeStyle = `rgba(61,255,160,${b.a})`; bx.lineWidth = 1.5;
      bx.arc(p.x, p.y, b.r, 0, Math.PI * 2); bx.stroke();
      return true;
    });
    requestAnimationFrame(frame);
  }
  return {
    init() { resize(); build(); requestAnimationFrame(frame); },
    resize,
    burst() { bursts.push({ i: Math.floor(Math.random() * nodes.length), r: 2, a: 0.9 }); }
  };
})();

/* ===================== wires: curves from the brain to each module ===================== */
const wireSvg = $('#wires');
const NS = 'http://www.w3.org/2000/svg';
function drawWires() {
  const stage = $('#stage');
  const sr = stage.getBoundingClientRect();
  if (!sr.width || !sr.height) return;
  wireSvg.setAttribute('viewBox', `0 0 ${sr.width} ${sr.height}`);
  const core = $('.core').getBoundingClientRect();
  const cx = core.left - sr.left + core.width / 2, cy = core.top - sr.top + core.height / 2;
  wireSvg.innerHTML = '';
  $$('.mod').forEach(m => {
    const r = m.getBoundingClientRect();
    const mx = r.left - sr.left + r.width / 2, my = r.top - sr.top + r.height / 2;
    const mod = m.dataset.mod;
    const d = `M${cx},${cy} C${cx + (mx - cx) * 0.5},${cy} ${mx},${cy + (my - cy) * 0.35} ${mx},${my}`;
    const base = document.createElementNS(NS, 'path');
    base.setAttribute('d', d); base.setAttribute('class', 'wire'); base.dataset.mod = mod;
    const flow = document.createElementNS(NS, 'path');
    flow.setAttribute('d', d); flow.setAttribute('class', 'wire-flow'); flow.dataset.mod = mod;
    wireSvg.appendChild(base);
    wireSvg.appendChild(flow);
  });
}

/* ===================== settings + workdir ===================== */
async function loadCfg() {
  if (NATIVE) {
    const c = await window.ts.getCfg();
    cfg = { ...cfg, ...c, hasKey: !!c.hasKey, key: c.key || '' };
  } else {
    const c = LS.get('tc_cfg', null);
    if (c) cfg = { ...cfg, ...c, hasKey: !!c.key };
  }
  $('#aiDot').className = 'dot' + (cfg.hasKey ? '' : ' off');
  $('#aiText').textContent = cfg.hasKey ? 'AI online' : 'AI offline';
  refreshModStats();
}
function openSettings() {
  $('#sEp').value = cfg.endpoint || '';
  $('#sModel').value = cfg.model || 'gpt-4o-mini';
  $('#sKey').value = '';
  $('#sSpeak').checked = !!cfg.speak;
  $('#sKeyHint').textContent = cfg.hasKey ? '(সেভ আছে)' : '(সেভ নেই)';
  $('#setOverlay').classList.remove('hidden');
}
function closeSettings() { $('#setOverlay').classList.add('hidden'); }
async function saveSettings() {
  const patch = { endpoint: $('#sEp').value.trim(), model: $('#sModel').value.trim() || 'gpt-4o-mini', speak: $('#sSpeak').checked, key: $('#sKey').value.trim() };
  if (NATIVE) await window.ts.setCfg(patch);
  else {
    const keep = patch.key || (LS.get('tc_cfg', {}) || {}).key || '';
    LS.set('tc_cfg', { ...patch, key: keep });
  }
  closeSettings();
  await loadCfg();
  toast('Settings সেভ হয়েছে');
}

/* ===================== wiring ===================== */
$('#flowList').addEventListener('click', e => {
  const c = e.target.closest('[data-flow]');
  if (c) runFlow(c.dataset.flow);
});
$$('.mod').forEach(m => m.addEventListener('click', () => {
  const act = m.dataset.act;
  if (act === 'focus') { $('#cmd').focus(); return; }
  if (act === 'voice') { toggleMic(); return; }
  if (act === 'files') { runFlow(NATIVE ? 'organize' : ''); if (!NATIVE) toast('ফাইল ফ্লো শুধু PC-তে', 'err'); return; }
  if (act && act.startsWith('flow:')) runFlow(act.slice(5));
}));
$('#cmdGo').addEventListener('click', () => handleCommand($('#cmd').value));
$('#cmd').addEventListener('keydown', e => {
  if (e.key === 'Enter') handleCommand($('#cmd').value);
  if (e.key === 'ArrowUp' && cmdHistory.length) { histIdx = Math.min(histIdx + 1, cmdHistory.length - 1); $('#cmd').value = cmdHistory[histIdx]; e.preventDefault(); }
  if (e.key === 'ArrowDown') { histIdx = Math.max(histIdx - 1, -1); $('#cmd').value = histIdx >= 0 ? cmdHistory[histIdx] : ''; e.preventDefault(); }
});
$('#mic').addEventListener('click', toggleMic);
$('#clearLog').addEventListener('click', () => { $('#log').innerHTML = ''; });
$('#btnSettings').addEventListener('click', openSettings);
$('#sCancel').addEventListener('click', closeSettings);
$('#sSave').addEventListener('click', saveSettings);
$('#setOverlay').addEventListener('click', e => { if (e.target.id === 'setOverlay') closeSettings(); });
if (NATIVE) {
  $('#pickDir').addEventListener('click', async () => {
    const p = await window.ts.pickFolder();
    if (p) { cfg.workdir = p; log('ওয়ার্ক ফোল্ডার: ' + p, 'ok'); toast('ফোল্ডার বাছা হয়েছে'); }
  });
}
document.addEventListener('keydown', e => {
  if (e.key === 'Escape') closeSettings();
  if (e.ctrlKey && e.key === ',') { e.preventDefault(); openSettings(); }
  if (e.ctrlKey && e.key.toLowerCase() === 'l') { e.preventDefault(); $('#log').innerHTML = ''; }
});
new ResizeObserver(() => { brain.resize(); drawWires(); }).observe($('#stage'));
window.addEventListener('resize', () => { drawWires(); });

/* ===================== holographic screens: live visualisations ===================== */
const VNS = 'http://www.w3.org/2000/svg';
function svgEl(tag, attrs, parent) {
  const el = document.createElementNS(VNS, tag);
  for (const k in attrs) el.setAttribute(k, attrs[k]);
  if (parent) parent.appendChild(el);
  return el;
}
const vizItems = [];
let vt = 0, vizEnergy = 0.25;
let topHist = Array(40).fill(40), topLine = null, topArea = null, coreVal = null;
function buildViz() {
  document.querySelectorAll('.viz').forEach(svg => {
    const kind = svg.dataset.viz;
    svg.setAttribute('viewBox', '0 0 100 36');
    svg.setAttribute('preserveAspectRatio', 'none');
    const it = { kind, els: [] };
    if (kind === 'bars' || kind === 'wave') {
      for (let i = 0; i < 12; i++) it.els.push(svgEl('rect', { x: i * 8.2 + 1, y: 30, width: 5, height: 4, rx: 1.2, class: kind === 'wave' ? 'wv' : 'bar' }, svg));
    }
    if (kind === 'donut') {
      svg.setAttribute('viewBox', '0 0 100 36');
      svg.setAttribute('preserveAspectRatio', 'xMidYMid meet');
      svgEl('circle', { cx: 50, cy: 18, r: 14, class: 'dn' }, svg);
      it.arc = svgEl('circle', { cx: 50, cy: 18, r: 14, class: 'dv', transform: 'rotate(-90 50 18)' }, svg);
      it.C = 2 * Math.PI * 14;
    }
    if (kind === 'line') {
      it.path = svgEl('path', { class: 'ln' }, svg);
      it.pts = Array(24).fill(18);
    }
    if (kind === 'net') {
      const pos = [[10, 8], [30, 22], [50, 6], [70, 24], [88, 10], [62, 32], [24, 32], [84, 30]];
      pos.forEach((q, i) => { if (i > 0) svgEl('line', { x1: pos[i - 1][0], y1: pos[i - 1][1], x2: q[0], y2: q[1], class: 'nl' }, svg); });
      it.nodes = pos.map(q => svgEl('circle', { cx: q[0], cy: q[1], r: 2.2, class: 'nd' }, svg));
    }
    vizItems.push(it);
  });
  // top core chart
  const cs = $('#coreChart');
  const defs = svgEl('defs', {}, cs);
  const lg = svgEl('linearGradient', { id: 'gArea', x1: 0, y1: 0, x2: 0, y2: 1 }, defs);
  svgEl('stop', { offset: '0%', 'stop-color': '#3DFFA0', 'stop-opacity': '.45' }, lg);
  svgEl('stop', { offset: '100%', 'stop-color': '#3DFFA0', 'stop-opacity': '0' }, lg);
  [20, 40, 60].forEach(y => svgEl('line', { x1: 0, y1: y, x2: 300, y2: y, class: 'grid-l' }, cs));
  topArea = svgEl('path', { class: 'area' }, cs);
  topLine = svgEl('path', { class: 'line' }, cs);
  coreVal = $('#coreVal');
}
function vizFrame() {
  vt += 0.035;
  vizEnergy += (energyTarget - vizEnergy) * 0.05;
  vizItems.forEach(it => {
    if (it.kind === 'bars' || it.kind === 'wave') {
      it.els.forEach((r, i) => {
        const v = it.kind === 'wave'
          ? Math.abs(Math.sin(vt * 5 + i * 0.9)) * (0.4 + 0.6 * vizEnergy)
          : Math.sin(vt * 2.2 + i * 0.7) * 0.5 + 0.5;
        const h = 5 + v * 27 * (0.35 + 0.65 * vizEnergy);
        r.setAttribute('y', (36 - h).toFixed(2));
        r.setAttribute('height', h.toFixed(2));
      });
    }
    if (it.kind === 'donut') {
      const v = 0.55 + 0.28 * Math.sin(vt * 0.6) * (0.5 + vizEnergy);
      it.arc.setAttribute('stroke-dasharray', `${(v * it.C).toFixed(2)} ${it.C.toFixed(2)}`);
    }
    if (it.kind === 'line') {
      it.pts.shift();
      it.pts.push(18 + Math.sin(vt * 3) * 9 * (0.5 + vizEnergy) + (Math.random() - 0.5) * 4 * vizEnergy);
      const n = it.pts.length;
      it.path.setAttribute('d', it.pts.map((y, i) => `${i ? 'L' : 'M'}${((i / (n - 1)) * 100).toFixed(2)},${y.toFixed(2)}`).join(''));
    }
    if (it.kind === 'net') {
      it.nodes.forEach((c, i) => c.setAttribute('r', (2 + 0.7 * Math.sin(vt * 3 + i) * vizEnergy + 0.3).toFixed(2)));
    }
  });
  // top chart history
  topHist.shift();
  topHist.push(50 + 30 * Math.sin(vt * 0.8) * (0.6 + 0.4 * vizEnergy) + 8 * vizEnergy * Math.sin(vt * 3.1));
  const n = topHist.length;
  const pts = topHist.map((v, i) => `${((i / (n - 1)) * 300).toFixed(1)},${(78 - v * 0.9).toFixed(1)}`);
  topLine.setAttribute('d', 'M' + pts.join(' L'));
  topArea.setAttribute('d', 'M' + pts.join(' L') + ' L300,80 L0,80 Z');
  coreVal.textContent = Math.round(vizEnergy * 100) + '%';
  requestAnimationFrame(vizFrame);
}

/* ===================== init ===================== */
paintIcons();
$('#logo').innerHTML = '<img src="brand/control_mark.png" alt="TS Control Room" style="width:100%;height:100%;border-radius:inherit">';
brain.init();
renderFlowList();
buildViz();
requestAnimationFrame(vizFrame);
setCore('idle');
requestAnimationFrame(() => drawWires());
loadCfg().then(() => log('TS Control Room প্রস্তুত। একটি ফ্লো বাছুন বা মডিউলে ট্যাপ করুন।', 'ok'));

/* ===== AI service presets + voice settings (shared) ===== */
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

/* ----- settings (overrides the earlier version) ----- */
function openSettings() {
  fillProviderSelect($('#sProv'));
  fillVoiceSelect($('#sVoice'), cfg.voice);
  $('#sProv').value = detectProvider(cfg.endpoint || '');
  $('#sEp').value = cfg.endpoint || '';
  $('#sModel').value = cfg.model || 'gpt-4o-mini';
  $('#sKey').value = '';
  $('#sKeyHint').textContent = cfg.hasKey ? '(সেভ আছে)' : '(সেভ নেই)';
  $('#sSpeak').checked = !!cfg.speak;
  $('#sLang').value = cfg.lang || 'bn-BD';
  $('#sRate').value = cfg.rate || 1;
  $('#sRateVal').textContent = (+(cfg.rate || 1)).toFixed(2) + 'x';
  $('#setOverlay').classList.remove('hidden');
}
async function saveSettings() {
  const patch = {
    endpoint: $('#sEp').value.trim(), model: $('#sModel').value.trim() || 'gpt-4o-mini',
    speak: $('#sSpeak').checked, key: $('#sKey').value.trim(),
    lang: $('#sLang').value, rate: +$('#sRate').value, voice: $('#sVoice').value
  };
  if (NATIVE) await window.ts.setCfg(patch);
  else {
    const keep = patch.key || (LS.get('tc_cfg', {}) || {}).key || '';
    LS.set('tc_cfg', { ...patch, key: keep });
  }
  closeSettings();
  await loadCfg();
  toast('Settings সেভ হয়েছে');
}
$('#sProv').addEventListener('change', () => {
  const p = PROVIDERS[$('#sProv').value];
  if (p && p.endpoint) { $('#sEp').value = p.endpoint; $('#sModel').value = p.model; }
});
$('#sRate').addEventListener('input', () => { $('#sRateVal').textContent = (+$('#sRate').value).toFixed(2) + 'x'; });
