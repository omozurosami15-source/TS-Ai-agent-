/* TS Subtitle Maker — app.js
   100% free, front-end only. Data is kept in the browser (localStorage). */
(() => {
  'use strict';

  /* ---------- CONFIG ---------- */
  const TEMPLATES = [
    { id: 'intro',    name: 'Intro',    desc: 'Channel opening lines', lines: ['Welcome to my channel!', 'Today we talk about something amazing.', "Let's get started."] },
    { id: 'tutorial', name: 'Tutorial', desc: 'Step-by-step guide',    lines: ['Step 1: Open the app', 'Step 2: Choose your video', 'Step 3: Add your subtitles', 'Step 4: Export your file'] },
    { id: 'vlog',     name: 'Vlog',     desc: 'Daily life captions',   lines: ['Good morning, everyone!', 'Here is what I did today.', 'Thanks for watching, see you soon!'] },
    { id: 'promo',    name: 'Promo',    desc: 'Ad / product lines',    lines: ['Introducing something new', 'Built for creators', 'Try it free today'] }
  ];
  const STYLES = {
    white: '#FFFFFF', yellow: '#FFD400', blue: '#4FC3F7', magenta: '#E040FB'
  };
  const DEFAULT_SETTINGS = { theme: 'dark', style: 'white', format: 'srt', lang: 'en' };
  const TABS = ['home', 'history', 'settings'];
  const MAX_BLOCKS = 2000;

  /* ---------- helpers ---------- */
  const $ = (s, r = document) => r.querySelector(s);
  const $$ = (s, r = document) => Array.from(r.querySelectorAll(s));
  const uid = () => Math.random().toString(36).slice(2, 9) + Date.now().toString(36);
  const pad = (n, l = 2) => String(n).padStart(l, '0');
  const esc = s => String(s).replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  const clock = sec => { sec = sec || 0; return `${pad(Math.floor(sec / 60))}:${pad(Math.floor(sec % 60))}`; };
  const stamp = () => new Date().toISOString().slice(0, 19).replace(/[:T]/g, '-');

  const store = {
    get(k, d) { try { const v = localStorage.getItem('tsm_' + k); return v === null ? d : JSON.parse(v); } catch { return d; } },
    set(k, v) { try { localStorage.setItem('tsm_' + k, JSON.stringify(v)); } catch { /* storage blocked */ } }
  };

  function fmtTime(ms, sep = ',') {
    ms = Math.max(0, Math.round(ms));
    const h = Math.floor(ms / 3600000), m = Math.floor(ms / 60000) % 60;
    const s = Math.floor(ms / 1000) % 60, r = ms % 1000;
    return `${pad(h)}:${pad(m)}:${pad(s)}${sep}${pad(r, 3)}`;
  }
  function parseTime(str) {
    const m = String(str).trim().match(/^(\d{1,2}):(\d{1,2}):(\d{1,2})[,.](\d{1,3})$/);
    if (!m) return null;
    return ((+m[1]) * 3600 + (+m[2]) * 60 + (+m[3])) * 1000 + (+m[4].padEnd(3, '0'));
  }
  function toSubtitleFile(subs, format) {
    const list = subs.filter(s => s.text.trim()).sort((a, b) => a.start - b.start);
    if (format === 'vtt') {
      return 'WEBVTT\n\n' + list.map(s => `${fmtTime(s.start, '.')} --> ${fmtTime(s.end, '.')}\n${s.text}`).join('\n\n') + '\n';
    }
    return list.map((s, i) => `${i + 1}\n${fmtTime(s.start)} --> ${fmtTime(s.end)}\n${s.text}`).join('\n\n') + '\n';
  }
  function parseSubtitleFile(text) {
    const out = [];
    text.replace(/\r/g, '').trim().split(/\n\s*\n/).forEach(block => {
      const lines = block.split('\n');
      const i = lines.findIndex(l => l.includes('-->'));
      if (i < 0) return;
      const [a, b] = lines[i].split('-->').map(x => x.trim().split(/\s+/)[0]);
      const start = parseTime(a), end = parseTime(b);
      if (start == null || end == null || end <= start) return;
      out.push({ id: uid(), start, end, text: lines.slice(i + 1).join('\n').trim(), style: state.settings.style });
    });
    return out;
  }
  function download(name, text, type = 'text/plain') {
    const url = URL.createObjectURL(new Blob([text], { type }));
    const a = Object.assign(document.createElement('a'), { href: url, download: name });
    document.body.appendChild(a); a.click(); a.remove();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  }
  function toast(msg) {
    const el = document.createElement('div');
    el.className = 'toast';
    el.textContent = msg;
    $('#toasts').appendChild(el);
    setTimeout(() => {
      el.style.transition = 'opacity .3s, transform .3s';
      el.style.opacity = '0'; el.style.transform = 'translateY(8px)';
      setTimeout(() => el.remove(), 300);
    }, 2300);
  }
  function loadVideoInto(file, video) {
    if (video._url) URL.revokeObjectURL(video._url);
    video._url = URL.createObjectURL(file);
    video.src = video._url;
    video.hidden = false;
  }

  /* ---------- state ---------- */
  const state = {
    subs: store.get('subs', []),
    history: store.get('history', []),
    settings: Object.assign({}, DEFAULT_SETTINGS, store.get('settings', {})),
    cStyle: null,
    editSort: 'time',
    editSearch: ''
  };
  state.cStyle = state.settings.style;
  let stack = [];
  let modalId = null;
  let voices = [];
  let recog = null, listening = false, base = 0, t0 = 0, lastEndAuto = 0;

  function save() {
    store.set('subs', state.subs);
    store.set('history', state.history);
    store.set('settings', state.settings);
  }
  const lastEnd = () => state.subs.reduce((m, s) => Math.max(m, s.end), 0);
  function appendTimed(items) {
    let t = lastEnd();
    items.forEach(({ text, dur }) => {
      state.subs.push({ id: uid(), start: t, end: t + dur, text, style: state.settings.style });
      t += dur;
    });
    save();
  }
  function applyTheme() {
    document.documentElement.dataset.theme = state.settings.theme === 'light' ? 'light' : 'dark';
  }

  /* ---------- navigation ---------- */
  const current = () => { const s = $('.screen.active'); return s ? s.dataset.screen : null; };

  function navLoad() {
    const bar = $('#navLoader');
    bar.classList.remove('go'); void bar.offsetWidth; bar.classList.add('go');
  }
  function show(name, { push = true } = {}) {
    const cur = current();
    if (cur === name) return;
    navLoad();
    if (cur === 'auto' && listening) stopAuto();
    if (cur === 'tts' && 'speechSynthesis' in window) speechSynthesis.cancel();
    if (push && cur) stack.push(cur);
    $$('.screen').forEach(s => s.classList.toggle('active', s.dataset.screen === name));
    $$('video').forEach(v => v.pause());
    $$('.nav-btn').forEach(b => b.classList.toggle('on', b.dataset.tab === name));
    $('#bottomNav').classList.toggle('hidden', !TABS.includes(name));
    setTop(name);
    render(name);
    $('.content').scrollTop = 0;
  }
  function back() { show(stack.pop() || 'home', { push: false }); }

  function setTop(name) {
    const scr = $(`.screen[data-screen="${name}"]`);
    const titleEl = $('#topTitle');
    titleEl.textContent = scr.dataset.title || 'TS Subtitle Maker';
    const left = $('#topLeft');
    if (name === 'home') {
      left.innerHTML = '<svg viewBox="0 0 24 24"><path d="M4 7h16M4 12h16M4 17h16"/></svg>';
      left.setAttribute('data-act', 'menu');
      left.setAttribute('aria-label', 'Settings');
    } else {
      left.innerHTML = '<svg viewBox="0 0 24 24"><path d="M15 5l-7 7 7 7"/></svg>';
      left.setAttribute('data-act', 'back');
      left.setAttribute('aria-label', 'Back');
    }
    const right = $('#topRight');
    if (scr.dataset.right !== 'save') { right.innerHTML = ''; }
    else if (name === 'create') {
      right.innerHTML = '<button class="bar-btn" data-act="top-save" aria-label="Done"><svg viewBox="0 0 24 24"><path d="M5 12.5l4.5 4.5L19 7.5"/></svg></button>';
    } else {
      right.innerHTML = '<button class="bar-btn" data-act="top-save" aria-label="Save"><svg viewBox="0 0 24 24"><path d="M5 3h11l3 3v13a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z"/><path d="M8 3v5h7V3M7 21v-7h10v7"/></svg></button>';
    }
  }

  function render(name) {
    if (name === 'create') { markStyle(); renderCreateRecent(); }
    if (name === 'edit') renderEdit();
    if (name === 'auto') renderAuto();
    if (name === 'tts') loadVoices();
    if (name === 'templates') renderTemplates();
    if (name === 'history') renderHistory();
    if (name === 'settings') renderSettings();
  }

  /* ---------- global click delegation ---------- */
  document.addEventListener('click', e => {
    const t = e.target;
    const tab = t.closest('[data-tab]');
    if (tab) { stack = []; return show(tab.dataset.tab, { push: false }); }
    const go = t.closest('[data-go]');
    if (go) return show(go.dataset.go);
    const act = t.closest('[data-act]');
    if (act) return onAct(act.dataset.act);
    const choose = t.closest('[data-choose]');
    if (choose) return $('#vFile').click();
    const st = t.closest('[data-style]');
    if (st) { state.cStyle = st.dataset.style; markStyle(); return; }
    const now = t.closest('[data-now]');
    if (now) { $('#' + now.dataset.now).value = fmtTime((cV.currentTime || 0) * 1000); return; }
    const ed = t.closest('[data-edit]');
    if (ed) return openModal(state.subs.find(s => s.id === ed.dataset.edit));
    const dl = t.closest('[data-del]');
    if (dl) {
      state.subs = state.subs.filter(s => s.id !== dl.dataset.del);
      save(); renderEdit(); toast('Subtitle deleted');
      return;
    }
    const tp = t.closest('[data-tpl]');
    if (tp) return applyTemplate(tp.dataset.tpl);
    const ho = t.closest('[data-hopen]');
    if (ho) return openHistory(ho.dataset.hopen);
    const hd = t.closest('[data-hdl]');
    if (hd) {
      const h = state.history.find(x => x.id === hd.dataset.hdl);
      if (h) download(h.name, toSubtitleFile(h.subs, h.format));
      return;
    }
    const hx = t.closest('[data-hdel]');
    if (hx) {
      state.history = state.history.filter(x => x.id !== hx.dataset.hdel);
      save(); renderHistory(); toast('Removed from history');
    }
  });

  function onAct(act) {
    switch (act) {
      case 'menu': return show('settings');
      case 'back': return back();
      case 'top-save': {
        const scr = current();
        if (scr === 'edit') return exportCurrent();
        if (scr === 'video2srt' && state.subs.length) return exportCurrent();
        return show('edit');
      }
      case 'import': return $('#importFile').click();
      case 'add': return openModal(null);
      case 'delete-all':
        if (!state.subs.length) return toast('Nothing to delete');
        if (confirm('Delete all subtitles?')) { state.subs = []; save(); renderEdit(); toast('All subtitles deleted'); }
        return;
      case 'search': {
        const bar = $('#eSearchBar');
        bar.hidden = !bar.hidden;
        if (!bar.hidden) $('#eSearch').focus();
        else { state.editSearch = ''; $('#eSearch').value = ''; renderEdit(); }
        return;
      }
      case 'sort':
        state.editSort = state.editSort === 'time' ? 'text' : 'time';
        renderEdit();
        return toast('Sorted by ' + (state.editSort === 'time' ? 'time' : 'text'));
    }
  }

  /* ---------- CREATE SUBTITLES ---------- */
  const cV = $('#cVideo');

  function markStyle() { $$('.style-chip').forEach(b => b.classList.toggle('on', b.dataset.style === state.cStyle)); }
  function renderCreateRecent() {
    $('#cCount').textContent = state.subs.length;
    $('#cRecent').innerHTML = state.subs.slice(-3).reverse().map(s => `
      <div class="sub-card">
        <div class="sub-body">
          <div class="time">${fmtTime(s.start)} --> ${fmtTime(s.end)}</div>
          <div class="txt" style="color:${STYLES[s.style] || STYLES.white}">${esc(s.text)}</div>
        </div>
      </div>`).join('') || '<p class="hint">No subtitles yet. Add your first one above.</p>';
  }
  function updateOverlay() {
    const t = cV.currentTime * 1000;
    const s = state.subs.find(x => t >= x.start && t <= x.end && x.text.trim());
    const ov = $('#cOverlay');
    if (s) {
      ov.textContent = s.text;
      ov.style.color = STYLES[s.style] || STYLES.white;
      ov.hidden = false;
    } else ov.hidden = true;
  }

  $('#cPlay').addEventListener('click', () => {
    if (!cV.src) return $('#cFile').click();
    cV.paused ? cV.play() : cV.pause();
  });
  $('#cPoster').addEventListener('click', () => $('#cFile').click());
  $('#cFile').addEventListener('change', e => {
    const f = e.target.files[0];
    if (!f) return;
    loadVideoInto(f, cV);
    $('#cPoster').hidden = true;
  });
  cV.addEventListener('play', () => { $('#cPlay').textContent = '❚❚'; });
  cV.addEventListener('pause', () => { $('#cPlay').textContent = '▶'; });
  cV.addEventListener('timeupdate', () => {
    const d = cV.duration || 0;
    $('#cSeek').value = d ? (cV.currentTime / d) * 1000 : 0;
    $('#cCur').textContent = clock(cV.currentTime);
    $('#cDur').textContent = clock(d);
    updateOverlay();
  });
  $('#cSeek').addEventListener('input', e => { if (cV.duration) cV.currentTime = (e.target.value / 1000) * cV.duration; });

  $('#cAdd').addEventListener('click', () => {
    const text = $('#cText').value.trim();
    const start = parseTime($('#cStart').value), end = parseTime($('#cEnd').value);
    if (!text) return toast('Please type subtitle text');
    if (start == null || end == null) return toast('Use format 00:00:03,500');
    if (end <= start) return toast('End time must be after start time');
    state.subs.push({ id: uid(), start, end, text, style: state.cStyle });
    save();
    $('#cStart').value = fmtTime(end);
    $('#cEnd').value = fmtTime(end + 3000);
    $('#cText').value = '';
    renderCreateRecent();
    toast('Subtitle added ✓');
  });

  /* ---------- EDIT SRT ---------- */
  function visibleSubs() {
    const q = state.editSearch.toLowerCase();
    const arr = state.subs.filter(s => !q || s.text.toLowerCase().includes(q));
    return arr.sort(state.editSort === 'text'
      ? (a, b) => a.text.localeCompare(b.text)
      : (a, b) => a.start - b.start);
  }
  function renderEdit() {
    const arr = visibleSubs();
    $('#editEmpty').hidden = state.subs.length > 0;
    const list = $('#editList');
    if (state.subs.length && !arr.length) {
      list.innerHTML = '<div class="empty">No subtitles match your search.</div>';
      return;
    }
    list.innerHTML = arr.map((s, i) => `
      <div class="sub-card" style="animation-delay:${Math.min(i, 12) * 40}ms">
        <span class="num">${i + 1}</span>
        <div class="sub-body">
          <div class="time">${fmtTime(s.start)} --> ${fmtTime(s.end)}</div>
          <div class="txt">${s.text ? esc(s.text) : '<em class="muted">(empty)</em>'}</div>
        </div>
        <div class="sub-actions">
          <button data-edit="${s.id}" aria-label="Edit">✎</button>
          <button data-del="${s.id}" aria-label="Delete"><img src="assets/icons/delete.png" alt=""></button>
        </div>
      </div>`).join('');
  }
  $('#eSearch').addEventListener('input', e => { state.editSearch = e.target.value; renderEdit(); });

  function openModal(sub) {
    modalId = sub ? sub.id : null;
    $('#mTitle').textContent = sub ? 'Edit Subtitle' : 'New Subtitle';
    $('#mStart').value = fmtTime(sub ? sub.start : lastEnd());
    $('#mEnd').value = fmtTime(sub ? sub.end : lastEnd() + 3000);
    $('#mText').value = sub ? sub.text : '';
    $('#modal').hidden = false;
    setTimeout(() => $('#mText').focus(), 60);
  }
  function closeModal() { $('#modal').hidden = true; }
  $('#mCancel').addEventListener('click', closeModal);
  $('#modal').addEventListener('click', e => { if (e.target.id === 'modal') closeModal(); });
  $('#mSave').addEventListener('click', () => {
    const start = parseTime($('#mStart').value), end = parseTime($('#mEnd').value);
    const text = $('#mText').value.trim();
    if (start == null || end == null) return toast('Use format 00:00:03,500');
    if (end <= start) return toast('End time must be after start time');
    if (modalId) {
      const s = state.subs.find(x => x.id === modalId);
      if (s) Object.assign(s, { start, end, text });
    } else {
      state.subs.push({ id: uid(), start, end, text, style: state.settings.style });
    }
    save(); closeModal(); renderEdit(); toast('Saved ✓');
  });

  $('#importFile').addEventListener('change', async e => {
    const f = e.target.files[0];
    e.target.value = '';
    if (!f) return;
    const subs = parseSubtitleFile(await f.text());
    if (!subs.length) return toast('No valid subtitles found in this file');
    if (state.subs.length && !confirm('Replace current subtitles with this file?')) return;
    state.subs = subs; save();
    show('edit'); renderEdit();
    toast(`${subs.length} subtitles imported`);
  });

  function exportCurrent() {
    if (!state.subs.some(s => s.text.trim())) return toast('Add some subtitle text first');
    const fmt = state.settings.format;
    const name = `subtitles-${stamp()}.${fmt}`;
    download(name, toSubtitleFile(state.subs, fmt));
    state.history.unshift({ id: uid(), name, date: Date.now(), format: fmt, subs: JSON.parse(JSON.stringify(state.subs)) });
    state.history = state.history.slice(0, 30);
    save();
    toast('Exported & saved to History ✓');
  }

  /* ---------- VIDEO TO SRT ---------- */
  const vVideo = $('#vVideo');
  function updateVideoInfo() {
    if (!vVideo.src || !isFinite(vVideo.duration)) return;
    const chunk = parseFloat($('#vChunk').value) || 3;
    $('#vInfo').textContent = `Duration ${clock(vVideo.duration)} · about ${Math.ceil(vVideo.duration / chunk)} blocks`;
  }
  $('#vFile').addEventListener('change', e => {
    const f = e.target.files[0];
    if (!f) return;
    loadVideoInto(f, vVideo);
    $('#vDropTitle').textContent = f.name;
    vVideo.onloadedmetadata = updateVideoInfo;
  });
  $('#vChunk').addEventListener('input', updateVideoInfo);
  $('#vGen').addEventListener('click', () => {
    if (!vVideo.src || !isFinite(vVideo.duration)) return toast('Choose a video first');
    const chunk = Math.max(1, Math.min(30, parseFloat($('#vChunk').value) || 3));
    const dur = vVideo.duration;
    if (Math.ceil(dur / chunk) > MAX_BLOCKS) return toast('Too many blocks — increase segment length');
    if (state.subs.length && !confirm('Replace current subtitles with new blocks?')) return;
    const subs = [];
    for (let t = 0; t < dur; t += chunk) {
      subs.push({ id: uid(), start: Math.round(t * 1000), end: Math.round(Math.min(t + chunk, dur) * 1000), text: '', style: state.settings.style });
    }
    state.subs = subs; save();
    show('edit'); renderEdit();
    toast(`${subs.length} blocks created — type your text`);
  });

  /* ---------- AUTO SUBTITLE (microphone) ---------- */
  const SR = window.SpeechRecognition || window.webkitSpeechRecognition;

  function renderAuto() {
    $('#aOpen').textContent = `Open Editor (${state.subs.length})`;
    if (!SR) {
      $('#aStatus').textContent = 'Not supported in this browser — use Chrome';
      $('#aMic').disabled = true;
    }
  }
  $('#aMic').addEventListener('click', () => (listening ? stopAuto() : startAuto()));
  $('#aOpen').addEventListener('click', () => { show('edit'); renderEdit(); });

  function startAuto() {
    if (!SR) return toast('Speech recognition not supported. Use Chrome.');
    recog = new SR();
    recog.continuous = true;
    recog.interimResults = true;
    recog.lang = state.settings.lang === 'bn' ? 'bn-BD' : 'en-US';
    base = lastEnd(); lastEndAuto = base; t0 = Date.now();
    let session = '';
    const rec = recog;
    rec.onresult = e => {
      let interim = '';
      for (let i = e.resultIndex; i < e.results.length; i++) {
        const r = e.results[i];
        const txt = r[0].transcript.trim();
        if (r.isFinal) {
          if (!txt) continue;
          const start = lastEndAuto;
          const end = Math.max(base + (Date.now() - t0), start + 800);
          state.subs.push({ id: uid(), start, end, text: txt, style: state.settings.style });
          lastEndAuto = end;
          session += txt + ' ';
          save();
        } else interim += txt + ' ';
      }
      $('#aLive').textContent = session + interim;
      renderAuto();
    };
    rec.onerror = e => { if (e.error !== 'no-speech') toast('Mic: ' + e.error); };
    rec.onend = () => { if (listening && recog === rec) { try { rec.start(); } catch { /* ignore */ } } };
    try { rec.start(); } catch { recog = null; return toast('Could not start microphone'); }
    listening = true;
    $('#aMic').classList.add('live');
    $('#aStatus').textContent = 'Listening… tap to stop';
  }
  function stopAuto() {
    listening = false;
    const rec = recog; recog = null;
    if (rec) { try { rec.stop(); } catch { /* ignore */ } }
    $('#aMic').classList.remove('live');
    $('#aStatus').textContent = 'Tap to start';
    renderAuto();
  }

  /* ---------- TEXT TO SPEECH ---------- */
  function loadVoices() {
    if (!('speechSynthesis' in window)) return;
    voices = speechSynthesis.getVoices();
    const sel = $('#tVoice');
    const prev = sel.value;
    sel.innerHTML = voices.length
      ? voices.map((v, i) => `<option value="${i}">${esc(v.name)} (${esc(v.lang)})</option>`).join('')
      : '<option value="">Default voice</option>';
    if (prev) sel.value = prev;
  }
  if ('speechSynthesis' in window) speechSynthesis.onvoiceschanged = loadVoices;
  $('#tRate').addEventListener('input', e => { $('#tRateVal').textContent = (+e.target.value).toFixed(1); });
  $('#tSpeak').addEventListener('click', () => {
    const text = $('#tText').value.trim();
    if (!text) return toast('Write a script first');
    if (!('speechSynthesis' in window)) return toast('Speech not supported here');
    speechSynthesis.cancel();
    const u = new SpeechSynthesisUtterance(text);
    const v = voices[$('#tVoice').value];
    if (v) u.voice = v;
    u.lang = state.settings.lang === 'bn' ? 'bn-BD' : 'en-US';
    u.rate = +$('#tRate').value;
    speechSynthesis.speak(u);
  });
  $('#tStop').addEventListener('click', () => { if ('speechSynthesis' in window) speechSynthesis.cancel(); });
  $('#tMake').addEventListener('click', () => {
    const lines = $('#tText').value.split('\n').map(l => l.trim()).filter(Boolean);
    if (!lines.length) return toast('Write a script first');
    appendTimed(lines.map(text => ({ text, dur: Math.max(1800, text.split(/\s+/).length * 420) })));
    show('edit'); renderEdit();
    toast(`${lines.length} subtitle lines created`);
  });

  /* ---------- TEMPLATES ---------- */
  function renderTemplates() {
    $('#tplGrid').innerHTML = TEMPLATES.map((t, i) => `
      <button class="tile" data-tpl="${t.id}" style="animation-delay:${i * 70}ms">
        <img src="assets/ref/ic_templates.png" alt="">
        <span>${esc(t.name)}</span>
        <small>${esc(t.desc)} · ${t.lines.length} lines</small>
      </button>`).join('');
  }
  function applyTemplate(id) {
    const tpl = TEMPLATES.find(x => x.id === id);
    if (!tpl) return;
    appendTimed(tpl.lines.map(text => ({ text, dur: 3000 })));
    show('edit'); renderEdit();
    toast(`${tpl.name} template added`);
  }

  /* ---------- HISTORY ---------- */
  function renderHistory() {
    const el = $('#histList');
    if (!state.history.length) {
      el.innerHTML = '<div class="empty"><img src="assets/icons/recent_clock.png" alt=""><p>No exports yet.<br>Export a file from the editor to see it here.</p></div>';
      return;
    }
    el.innerHTML = state.history.map((h, i) => `
      <div class="sub-card" style="animation-delay:${Math.min(i, 10) * 50}ms">
        <div class="sub-body">
          <div class="txt"><strong>${esc(h.name)}</strong></div>
          <div class="time">${new Date(h.date).toLocaleString()} · ${h.subs.length} lines</div>
        </div>
        <div class="sub-actions">
          <button data-hopen="${h.id}" aria-label="Open in editor">✎</button>
          <button data-hdl="${h.id}" aria-label="Download">⬇</button>
          <button data-hdel="${h.id}" aria-label="Delete"><img src="assets/icons/delete.png" alt=""></button>
        </div>
      </div>`).join('');
  }
  function openHistory(id) {
    const h = state.history.find(x => x.id === id);
    if (!h) return;
    state.subs = JSON.parse(JSON.stringify(h.subs));
    save(); show('edit'); renderEdit();
    toast('Loaded into editor');
  }

  /* ---------- SETTINGS ---------- */
  function renderSettings() {
    $('#setTheme').checked = state.settings.theme === 'dark';
    $('#setStyle').value = state.settings.style;
    $('#setFormat').value = state.settings.format;
    $('#setLang').value = state.settings.lang;
  }
  $('#setTheme').addEventListener('change', e => {
    state.settings.theme = e.target.checked ? 'dark' : 'light';
    applyTheme(); save();
  });
  $('#setStyle').addEventListener('change', e => {
    state.settings.style = e.target.value; state.cStyle = e.target.value;
    save(); toast('Default subtitle style updated');
  });
  $('#setFormat').addEventListener('change', e => { state.settings.format = e.target.value; save(); });
  $('#setLang').addEventListener('change', e => { state.settings.lang = e.target.value; save(); });
  $('#aboutBtn').addEventListener('click', () => { $('#aboutCard').hidden = !$('#aboutCard').hidden; });

  /* ---------- INIT ---------- */
  function init() {
    applyTheme();
    renderEdit();
    show('home', { push: false });
    setTimeout(() => $('#splash').classList.add('hide'), 2300);
  }
  init();
})();
