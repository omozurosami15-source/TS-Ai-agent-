/* TS Web Studio — app.js  (100% free, front-end only, data stored on device) */
(() => {
  'use strict';

  /* ================= CONFIG — edit these ================= */
  const SUPPORT_TELEGRAM = 'https://t.me/your_telegram_username';   // your Telegram
  const SUPPORT_EMAIL    = 'mailto:support@example.com';             // your email
  const SUPPORT_CHAT     = 'https://wa.me/8801XXXXXXXXX';             // live chat / WhatsApp
  const SCRIPTS = [
    { id: 'autopay',  cat: 'web',    name: 'Auto Payment Script', desc: 'bKash, Nagad, Rocket, Upay', badge: 'free',    icon: 'payment',  url: '' },
    { id: 'userpnl',  cat: 'panel',  name: 'User Panel Script',   desc: 'Login, Register, Dashboard', badge: 'popular', icon: 'user',     url: '' },
    { id: 'tgbot',    cat: 'bot',    name: 'Telegram Bot Script', desc: 'Auto, API, Bot System',      badge: 'new',     icon: 'layers',   url: '' },
    { id: 'toolsite', cat: 'others', name: 'Tool Website Script', desc: 'Multi Tools, SEO, Utility',  badge: 'hot',     icon: 'webapp',   url: '' }
  ];
  const SERVICES = [
    { icon: 'webapp',  en: ['Web Development', 'Custom websites and web applications'], bn: ['ওয়েব ডেভেলপমেন্ট', 'কাস্টম ওয়েবসাইট ও ওয়েব অ্যাপ'] },
    { icon: 'android', en: ['Android App', 'Android apps built for your business'],     bn: ['অ্যান্ড্রয়েড অ্যাপ', 'আপনার ব্যবসার জন্য অ্যাপ'] },
    { icon: 'layers',  en: ['Telegram Bot', 'Auto bots, API and bot systems'],           bn: ['টেলিগ্রাম বট', 'অটো বট ও API সিস্টেম'] },
    { icon: 'uidesign', en: ['Script Customization', 'Change or extend any script'],       bn: ['স্ক্রিপ্ট কাস্টমাইজ', 'যেকোনো স্ক্রিপ্ট বদলে বা বাড়িয়ে নিন'] },
    { icon: 'grid',    en: ['Hosting & Setup', 'cPanel and PHP/MySQL hosting setup'],     bn: ['হোস্টিং ও সেটআপ', 'cPanel ও PHP/MySQL সেটআপ'] }
  ];
  const NOTIFS = [
    { en: ['New script added', 'Telegram Bot Script is now in Scripts Collection.'], bn: ['নতুন স্ক্রিপ্ট যোগ হয়েছে', 'Telegram Bot Script এখন Scripts Collection-এ আছে।'] },
    { en: ['Everything is free', 'All scripts and web tools are free to use.'],    bn: ['সবকিছু ফ্রি', 'সব স্ক্রিপ্ট ও ওয়েব টুল ফ্রিতে ব্যবহার করুন।'] }
  ];
  const FAQS = [
    { q: { en: 'Is this app free?', bn: 'এই অ্যাপ কি ফ্রি?' }, a: { en: 'Yes. All features are free.', bn: 'হ্যাঁ। সব ফিচার ফ্রি।' } },
    { q: { en: 'How do I download a script?', bn: 'স্ক্রিপ্ট ডাউনলোড করবো কীভাবে?' }, a: { en: 'Open Scripts Collection and tap the download button.', bn: 'Scripts Collection খুলে ডাউনলোড বাটনে ট্যাপ করুন।' } },
    { q: { en: 'How can I get help?', bn: 'সাহায্য পাবো কীভাবে?' }, a: { en: 'Use the Support section to reach us on Telegram or chat.', bn: 'Support থেকে Telegram বা Chat-এ যোগাযোগ করুন।' } }
  ];

  /* ================= i18n ================= */
  const I18N = {
    en: {
      loading: 'Loading...', heroTitle: 'Premium Scripts & Web Tools', heroSub: 'Ready Script, Tools, and More in One Place',
      scriptsCollection: 'Scripts Collection', webTools: 'Web Tools', ourServices: 'Our Services', downloads: 'Downloads',
      premium: 'Premium', support: 'Support', freeTitle: '100% Free Access', freeSub: 'All scripts & tools • Start Now',
      all: 'All', web: 'Web', bot: 'Bot', panel: 'Panel', others: 'Others',
      freeHeroTitle: 'Everything is Free', freeHeroSub: 'No payment. No lock. Use all features.',
      f1: 'Scripts Collection', f2: 'Web Tools (Utility Tools)', f3: 'User Panel / Account', f4: 'Download System', f5: 'Support (Telegram / Live Chat)',
      browse: 'Browse Scripts', faq: 'FAQ', pfHint: 'Saved on this device', theme: 'Theme', language: 'Language',
      favorites: 'Favorites', about: 'About App', navHome: 'Home', navTools: 'Tools', navScripts: 'Scripts', navFav: 'Favorites', navProfile: 'Profile',
      notifications: 'Notifications', dark: 'Dark', light: 'Light', english: 'English', bangla: 'বাংলা',
      new: 'New', popular: 'Popular', hot: 'Hot', free: 'Free', download: 'Download', openTool: 'Open', noItems: 'Nothing here yet.',
      noDownloads: 'No downloads yet. Download a script to see it here.', noFav: 'No favorites yet. Tap the heart on a script.',
      linkMissing: 'Download link is not set yet.', copied: 'Copied!', run: 'Run', generate: 'Generate', copy: 'Copy',
      telegram: 'Telegram', email: 'Email', liveChat: 'Live Chat', telegramSub: 'Chat with us on Telegram', emailSub: 'Send us an email', liveChatSub: 'Quick help on WhatsApp',
      pwLen: 'Length', pwUpper: 'Uppercase', pwNum: 'Numbers', pwSym: 'Symbols', pwOut: 'Password',
      input: 'Input', output: 'Output', encode: 'Encode', decode: 'Decode', format: 'Format', minify: 'Minify',
      words: 'Words', chars: 'Characters', lines: 'Lines', hexColor: 'Hex color', rgb: 'RGB', hsl: 'HSL',
      inputName: 'Your name', pfNamePh: 'Your name', profileSaved: 'Saved',
      notifCount: 'notifications', selectLang: 'Language changed'
    },
    bn: {
      loading: 'লোড হচ্ছে...', heroTitle: 'প্রিমিয়াম স্ক্রিপ্ট ও ওয়েব টুলস', heroSub: 'রেডি স্ক্রিপ্ট, টুলস এবং আরও অনেক কিছু এক জায়গায়',
      scriptsCollection: 'স্ক্রিপ্ট কালেকশন', webTools: 'ওয়েব টুলস', ourServices: 'আমাদের সার্ভিস', downloads: 'ডাউনলোড',
      premium: 'প্রিমিয়াম', support: 'সাপোর্ট', freeTitle: '১০০% ফ্রি অ্যাক্সেস', freeSub: 'সব স্ক্রিপ্ট ও টুলস • এখনই শুরু করুন',
      all: 'সব', web: 'ওয়েব', bot: 'বট', panel: 'প্যানেল', others: 'অন্যান্য',
      freeHeroTitle: 'সবকিছু ফ্রি', freeHeroSub: 'কোনো পেমেন্ট নেই। কোনো লক নেই। সব ফিচার ব্যবহার করুন।',
      f1: 'স্ক্রিপ্ট কালেকশন', f2: 'ওয়েব টুলস (ইউটিলিটি টুলস)', f3: 'ইউজার প্যানেল / অ্যাকাউন্ট', f4: 'ডাউনলোড সিস্টেম', f5: 'সাপোর্ট (Telegram / লাইভ চ্যাট)',
      browse: 'স্ক্রিপ্ট দেখুন', faq: 'সাধারণ প্রশ্ন', pfHint: 'এই ডিভাইসে সংরক্ষিত', theme: 'থিম', language: 'ভাষা',
      favorites: 'পছন্দের তালিকা', about: 'অ্যাপ সম্পর্কে', navHome: 'হোম', navTools: 'টুলস', navScripts: 'স্ক্রিপ্ট', navFav: 'পছন্দ', navProfile: 'প্রোফাইল',
      notifications: 'নোটিফিকেশন', dark: 'ডার্ক', light: 'লাইট', english: 'English', bangla: 'বাংলা',
      new: 'নতুন', popular: 'জনপ্রিয়', hot: 'হট', free: 'ফ্রি', download: 'ডাউনলোড', openTool: 'খুলুন', noItems: 'এখানে এখনো কিছু নেই।',
      noDownloads: 'এখনো কিছু ডাউনলোড হয়নি। কোনো স্ক্রিপ্ট ডাউনলোড করলে এখানে দেখাবে।', noFav: 'এখনো পছন্দের কিছু নেই। স্ক্রিপ্টে হার্ট চিহ্নে ট্যাপ করুন।',
      linkMissing: 'ডাউনলোড লিংক এখনো সেট করা হয়নি।', copied: 'কপি হয়েছে!', run: 'চালান', generate: 'তৈরি করুন', copy: 'কপি',
      telegram: 'Telegram', email: 'ইমেইল', liveChat: 'লাইভ চ্যাট', telegramSub: 'Telegram-এ আমাদের সাথে কথা বলুন', emailSub: 'ইমেইল পাঠান', liveChatSub: 'WhatsApp-এ দ্রুত সাহায্য',
      pwLen: 'দৈর্ঘ্য', pwUpper: 'বড় অক্ষর', pwNum: 'সংখ্যা', pwSym: 'চিহ্ন', pwOut: 'পাসওয়ার্ড',
      input: 'ইনপুট', output: 'আউটপুট', encode: 'এনকোড', decode: 'ডিকোড', format: 'ফরম্যাট', minify: 'ছোট করুন',
      words: 'শব্দ', chars: 'অক্ষর', lines: 'লাইন', hexColor: 'Hex কালার', rgb: 'RGB', hsl: 'HSL',
      inputName: 'আপনার নাম', pfNamePh: 'আপনার নাম', profileSaved: 'সংরক্ষিত',
      notifCount: 'নোটিফিকেশন', selectLang: 'ভাষা পরিবর্তন হয়েছে'
    }
  };
  const TITLES = {
    home: ['TS Web Studio', 'TS Web Studio'], scripts: ['Scripts Collection', 'স্ক্রিপ্ট কালেকশন'], tools: ['Web Tools', 'ওয়েব টুলস'],
    tool: ['Tool', 'টুল'], services: ['Our Services', 'আমাদের সার্ভিস'], downloads: ['Downloads', 'ডাউনলোড'],
    favorites: ['Favorites', 'পছন্দের তালিকা'], free: ['Premium Service', 'প্রিমিয়াম সার্ভিস'], support: ['Support', 'সাপোর্ট'], profile: ['Profile', 'প্রোফাইল']
  };
  const TOOLS = [
    { key: 'password', icon: 'cog',   en: 'Password Generator', bn: 'পাসওয়ার্ড জেনারেটর' },
    { key: 'json',     icon: 'layers', en: 'JSON Formatter',    bn: 'JSON ফরম্যাটার' },
    { key: 'base64',   icon: 'products', en: 'Base64 Encode/Decode', bn: 'Base64 এনকোড/ডিকোড' },
    { key: 'counter',  icon: 'grid',  en: 'Word Counter',       bn: 'শব্দ গণনা' },
    { key: 'color',    icon: 'uidesign', en: 'Color Converter',  bn: 'কালার কনভার্টার' }
  ];

  /* ================= icons (Lucide-style paths) ================= */
  const P = {
    home: '<path d="M3 11l9-8 9 8v9a2 2 0 0 1-2 2h-4v-6h-6v6H5a2 2 0 0 1-2-2z"/>',
    box: '<path d="M21 16V8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73l7 4a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16z"/><path d="M3.3 7l8.7 5 8.7-5M12 22V12"/>',
    code: '<polyline points="16 18 22 12 16 6"/><polyline points="8 6 2 12 8 18"/>',
    grid: '<rect x="3" y="3" width="7" height="7" rx="1.5"/><rect x="14" y="3" width="7" height="7" rx="1.5"/><rect x="3" y="14" width="7" height="7" rx="1.5"/><rect x="14" y="14" width="7" height="7" rx="1.5"/>',
    download: '<path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="7 10 12 15 17 10"/><line x1="12" y1="15" x2="12" y2="3"/>',
    crown: '<path d="M2 18h20l-2-10-5 4-3-6-3 6-5-4z"/><line x1="2" y1="21" x2="22" y2="21"/>',
    headset: '<path d="M3 14v-2a9 9 0 0 1 18 0v2"/><path d="M21 19a2 2 0 0 1-2 2h-1v-7h3z"/><path d="M3 19a2 2 0 0 0 2 2h1v-7H3z"/>',
    heart: '<path d="M19 14c1.5-1.5 3-3.2 3-5.5A5.5 5.5 0 0 0 16.5 3c-1.8 0-3 .5-4.5 2-1.5-1.5-2.7-2-4.5-2A5.5 5.5 0 0 0 2 8.5c0 2.3 1.5 4 3 5.5l7 7z"/>',
    user: '<circle cx="12" cy="8" r="4"/><path d="M4 21a8 8 0 0 1 16 0"/>',
    moon: '<path d="M21 12.8A9 9 0 1 1 11.2 3a7 7 0 0 0 9.8 9.8z"/>',
    globe: '<circle cx="12" cy="12" r="9"/><path d="M3 12h18M12 3a14 14 0 0 1 0 18M12 3a14 14 0 0 0 0 18"/>',
    info: '<circle cx="12" cy="12" r="9"/><path d="M12 11v5M12 8h.01"/>',
    search: '<circle cx="11" cy="11" r="7"/><line x1="21" y1="21" x2="16.5" y2="16.5"/>',
    x: '<line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/>',
    chevronRight: '<polyline points="9 18 15 12 9 6"/>',
    chevronLeft: '<polyline points="15 18 9 12 15 6"/>',
    menu: '<line x1="4" y1="7" x2="20" y2="7"/><line x1="4" y1="12" x2="20" y2="12"/><line x1="4" y1="17" x2="20" y2="17"/>',
    bell: '<path d="M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9"/><path d="M13.7 21a2 2 0 0 1-3.4 0"/>',
    layers: '<polygon points="12 2 2 7 12 12 22 7 12 2"/><polyline points="2 17 12 22 22 17"/><polyline points="2 12 12 17 22 12"/>',
    android: '<path d="M5 16a7 7 0 0 1 14 0v3H5z"/><path d="M8 6l-1.5-2.5M16 6l1.5-2.5"/><circle cx="9.5" cy="12" r=".8"/><circle cx="14.5" cy="12" r=".8"/>',
    send: '<line x1="22" y1="2" x2="11" y2="13"/><polygon points="22 2 15 22 11 13 2 9 22 2"/>',
    database: '<ellipse cx="12" cy="5" rx="8" ry="3"/><path d="M4 5v6c0 1.7 3.6 3 8 3s8-1.3 8-3V5"/><path d="M4 11v6c0 1.7 3.6 3 8 3s8-1.3 8-3v-6"/>',
    cog: '<circle cx="12" cy="12" r="3"/><path d="M12 2v3M12 19v3M2 12h3M19 12h3M4.9 4.9l2.1 2.1M17 17l2.1 2.1M4.9 19.1L7 17M17 7l2.1-2.1"/>',
    server: '<rect x="3" y="3" width="18" height="7" rx="2"/><rect x="3" y="14" width="18" height="7" rx="2"/><line x1="7" y1="6.5" x2="7.01" y2="6.5"/><line x1="7" y1="17.5" x2="7.01" y2="17.5"/>',
    lock: '<rect x="4" y="11" width="16" height="10" rx="2"/><path d="M8 11V7a4 4 0 0 1 8 0v4"/>',
    braces: '<path d="M8 3H7a2 2 0 0 0-2 2v4a2 2 0 0 1-2 2 2 2 0 0 1 2 2v4a2 2 0 0 0 2 2h1M16 3h1a2 2 0 0 1 2 2v4a2 2 0 0 0 2 2 2 2 0 0 0-2 2v4a2 2 0 0 1-2 2h-1"/>',
    hash: '<line x1="4" y1="9" x2="20" y2="9"/><line x1="4" y1="15" x2="20" y2="15"/><line x1="10" y1="3" x2="8" y2="21"/><line x1="16" y1="3" x2="14" y2="21"/>',
    type: '<polyline points="4 7 4 4 20 4 20 7"/><line x1="9" y1="20" x2="15" y2="20"/><line x1="12" y1="4" x2="12" y2="20"/>',
    palette: '<circle cx="12" cy="12" r="9"/><circle cx="8" cy="10" r="1.2"/><circle cx="12" cy="7.5" r="1.2"/><circle cx="16" cy="10" r="1.2"/>',
    check: '<polyline points="20 6 9 17 4 12"/>',
    copy: '<rect x="9" y="9" width="13" height="13" rx="2"/><path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"/>',
    external: '<path d="M18 13v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h6"/><polyline points="15 3 21 3 21 9"/><line x1="10" y1="14" x2="21" y2="3"/>',
    star: '<polygon points="12 2 15 9 22 9.5 17 14 18.5 21 12 17.5 5.5 21 7 14 2 9.5 9 9"/>',
    sun: '<circle cx="12" cy="12" r="4"/><path d="M12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4"/>',
    phone: '<rect x="6" y="2" width="12" height="20" rx="2"/><line x1="12" y1="18" x2="12" y2="18"/>',
    mail: '<rect x="3" y="5" width="18" height="14" rx="2"/><polyline points="3 7 12 13 21 7"/>',
    message: '<path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/>'
  };
  /* Supplied icon pack (assets/ic). Keys on the right are the pack file names. */
  const PACK = {
    home: 'home', code: 'scripts', box: 'tools', grid: 'services', download: 'download', crown: 'premium',
    headset: 'support', user: 'profile', cog: 'settings', layers: 'srccode', android: 'android', webapp: 'webapp',
    payment: 'payment', orders: 'orders', products: 'products', uidesign: 'uidesign', settings: 'settings',
    lock: 'settings', braces: 'srccode', hash: 'products', type: 'services', palette: 'uidesign',
    globe: 'settings', server: 'services', send: 'support', mail: 'products', message: 'orders', info: 'products', moon: 'uidesign'
  };
  const svg = k => PACK[k]
    ? `<img class="pk" src="assets/ic/${PACK[k]}.png" alt="">`
    : `<svg viewBox="0 0 24 24" aria-hidden="true">${P[k] || ''}</svg>`;
  function paintIcons(root = document) {
    root.querySelectorAll('[data-icon]').forEach(el => { el.innerHTML = svg(el.dataset.icon); });
  }

  /* ================= helpers ================= */
  const $ = (s, r = document) => r.querySelector(s);
  const $$ = (s, r = document) => Array.from(r.querySelectorAll(s));
  const esc = s => String(s).replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  const store = {
    get(k, d) { try { const v = localStorage.getItem('tws_' + k); return v === null ? d : JSON.parse(v); } catch { return d; } },
    set(k, v) { try { localStorage.setItem('tws_' + k, JSON.stringify(v)); } catch { /* blocked */ } }
  };
  function toast(msg) {
    const el = document.createElement('div');
    el.className = 'toast'; el.textContent = msg;
    $('#toasts').appendChild(el);
    setTimeout(() => { el.style.transition = 'opacity .3s'; el.style.opacity = '0'; setTimeout(() => el.remove(), 300); }, 2200);
  }

  /* ================= state ================= */
  const state = {
    lang: store.get('lang', 'en'),
    theme: store.get('theme', 'dark'),
    name: store.get('name', ''),
    fav: store.get('fav', []),
    downloads: store.get('downloads', []),
    cat: 'all', scriptQuery: '', tool: null
  };
  const t = k => (I18N[state.lang] && I18N[state.lang][k]) || I18N.en[k] || k;
  const pick = o => (o && (o[state.lang] || o.en)) || '';
  const saveAll = () => { store.set('lang', state.lang); store.set('theme', state.theme); store.set('name', state.name); store.set('fav', state.fav); store.set('downloads', state.downloads); };

  /* ================= theme / language ================= */
  function applyTheme() { document.documentElement.dataset.theme = state.theme; }
  function applyLang() {
    document.documentElement.lang = state.lang === 'bn' ? 'bn' : 'en';
    document.body.classList.toggle('bn', state.lang === 'bn');
    $$('[data-i18n]').forEach(el => { el.textContent = t(el.dataset.i18n); });
    $('#valLang').textContent = state.lang === 'bn' ? t('bangla') : t('english');
    $('#valTheme').textContent = state.theme === 'light' ? t('light') : t('dark');
    $('#valFav').textContent = state.fav.length;
    $('#pfName').placeholder = t('pfNamePh');
    $('#avatar').textContent = (state.name.trim()[0] || 'T').toUpperCase();
    $('#pfName').value = state.name;
  }

  /* ================= navigation ================= */
  let stack = [];
  const current = () => { const s = $('.screen.active'); return s ? s.dataset.screen : null; };
  const TABS = ['home', 'tools', 'scripts', 'favorites', 'profile'];

  function show(name, { push = true } = {}) {
    if (current() === name) return;
    const bar = $('#navLoader'); bar.classList.remove('go'); void bar.offsetWidth; bar.classList.add('go');
    const cur = current();
    if (push && cur) stack.push(cur);
    $$('.screen').forEach(s => s.classList.toggle('active', s.dataset.screen === name));
    const tab = TABS.includes(name) ? name : (name === 'tool' ? 'tools' : null);
    $$('.nav-btn').forEach(b => b.classList.toggle('on', b.dataset.tab === tab));
    setTop(name);
    render(name);
    $('.content').scrollTop = 0;
  }
  function back() { show(stack.pop() || 'home', { push: false }); }

  function setTop(name) {
    const titles = TITLES[name] || TITLES.home;
    $('#topTitle').innerHTML = name === 'home' ? 'TS Web <span>Studio</span>' : esc(pick({ en: titles[0], bn: titles[1] }));
    const left = $('#topLeft');
    const home = name === 'home';
    left.innerHTML = svg(home ? 'menu' : 'chevronLeft');
    left.setAttribute('data-act', home ? 'profile' : 'back');
    const right = $('#topRight');
    if (home) right.innerHTML = `<button class="bar-btn" data-act="notif" aria-label="${t('notifications')}" style="position:relative">${svg('bell')}<span class="dot"></span></button>`;
    else if (name === 'scripts') right.innerHTML = `<button class="bar-btn" data-act="search" aria-label="Search">${svg('search')}</button>`;
    else right.innerHTML = '';
    paintIcons(document);
  }

  function render(name) {
    if (name === 'scripts') renderScripts();
    if (name === 'tools') renderTools();
    if (name === 'tool') renderTool(state.tool);
    if (name === 'services') renderServices();
    if (name === 'downloads') renderDownloads();
    if (name === 'favorites') renderFavorites();
    if (name === 'support') renderSupport();
    if (name === 'profile') applyLang();
  }

  /* ================= scripts ================= */
  function scriptCard(s, i) {
    const fav = state.fav.includes(s.id);
    return `<div class="item" style="animation-delay:${i * 60}ms">
      <div class="item-ic">${svg(s.icon)}</div>
      <div class="item-body">
        <div class="item-title">${esc(s.name)}</div>
        <div class="item-desc">${esc(s.desc)}</div>
        <span class="badge ${s.badge}">${esc(t(s.badge))}</span>
      </div>
      <div class="act">
        <button class="ghost ${fav ? 'on' : ''}" data-fav="${s.id}" aria-label="Favorite">${svg('heart')}</button>
        <button data-dl="${s.id}" aria-label="${t('download')}">${svg('download')}</button>
      </div>
    </div>`;
  }
  function renderScripts() {
    const q = state.scriptQuery.toLowerCase();
    const list = SCRIPTS.filter(s => (state.cat === 'all' || s.cat === state.cat) &&
      (!q || (s.name + ' ' + s.desc).toLowerCase().includes(q)));
    $('#scriptList').innerHTML = list.length ? list.map(scriptCard).join('') : `<div class="empty">${svg('search')}<p>${t('noItems')}</p></div>`;
    $$('#catChips .chip').forEach(c => c.classList.toggle('on', c.dataset.cat === state.cat));
  }
  function downloadScript(id) {
    const s = SCRIPTS.find(x => x.id === id); if (!s) return;
    state.downloads = [{ id: s.id, name: s.name, date: Date.now() }, ...state.downloads.filter(d => d.id !== s.id)].slice(0, 50);
    saveAll();
    if (s.url) window.open(s.url, '_blank', 'noopener'); else toast(t('linkMissing'));
  }
  function toggleFav(id) {
    state.fav = state.fav.includes(id) ? state.fav.filter(x => x !== id) : [...state.fav, id];
    saveAll(); applyLang();
    if (current() === 'scripts') renderScripts();
    if (current() === 'favorites') renderFavorites();
  }

  function renderFavorites() {
    const list = SCRIPTS.filter(s => state.fav.includes(s.id));
    $('#favList').innerHTML = list.length ? list.map(scriptCard).join('') : `<div class="empty">${svg('heart')}<p>${t('noFav')}</p></div>`;
  }
  function renderDownloads() {
    $('#dlList').innerHTML = state.downloads.length
      ? state.downloads.map((d, i) => `<div class="item" style="animation-delay:${i * 60}ms">
          <div class="item-ic">${svg('download')}</div>
          <div class="item-body"><div class="item-title">${esc(d.name)}</div>
          <div class="item-desc">${new Date(d.date).toLocaleDateString()}</div></div></div>`).join('')
      : `<div class="empty">${svg('download')}<p>${t('noDownloads')}</p></div>`;
  }

  /* ================= services / support ================= */
  function renderServices() {
    $('#serviceList').innerHTML = SERVICES.map((s, i) => `<button class="item" data-go="support" style="animation-delay:${i * 60}ms;width:100%;text-align:left;font:inherit;color:inherit;cursor:pointer">
      <div class="item-ic">${svg(s.icon)}</div>
      <div class="item-body"><div class="item-title">${esc(pick({ en: s.en[0], bn: s.bn[0] }))}</div>
      <div class="item-desc">${esc(pick({ en: s.en[1], bn: s.bn[1] }))}</div></div>
      <span class="chev">${svg('chevronRight')}</span></button>`).join('');
  }
  function renderSupport() {
    const items = [
      { icon: 'headset', title: t('telegram'), sub: t('telegramSub'), url: SUPPORT_TELEGRAM },
      { icon: 'products', title: t('email'), sub: t('emailSub'), url: SUPPORT_EMAIL },
      { icon: 'user', title: t('liveChat'), sub: t('liveChatSub'), url: SUPPORT_CHAT }
    ];
    $('#supportList').innerHTML = items.map((s, i) => `<button class="item" data-link="${esc(s.url)}" style="animation-delay:${i * 60}ms;width:100%;text-align:left;font:inherit;color:inherit;cursor:pointer">
      <div class="item-ic">${svg(s.icon)}</div>
      <div class="item-body"><div class="item-title">${esc(s.title)}</div><div class="item-desc">${esc(s.sub)}</div></div>
      <span class="chev">${svg('external')}</span></button>`).join('');
    $('#faqList').innerHTML = FAQS.map(f => `<details class="faq"><summary>${esc(pick(f.q))}</summary><p>${esc(pick(f.a))}</p></details>`).join('');
  }

  /* ================= web tools ================= */
  function renderTools() {
    $('#toolGrid').innerHTML = TOOLS.map((tl, i) => `<button class="tile" data-tool="${tl.key}" style="animation-delay:${i * 60}ms;min-height:118px">
      <span class="ti" data-icon="${tl.icon}"></span><span>${esc(pick({ en: tl.en, bn: tl.bn }))}</span></button>`).join('');
    paintIcons($('#toolGrid'));
  }
  function renderTool(key) {
    const body = $('#toolBody');
    const tl = TOOLS.find(x => x.key === key);
    const head = `<button class="tool-back" data-go="tools">${svg('chevronLeft')} ${esc(pick({ en: 'Back', bn: 'ফিরে যান' }))}</button>
      <h3>${esc(pick({ en: tl.en, bn: tl.bn }))}</h3>`;
    const views = {
      password: `${head}
        <label>${t('pwLen')}: <span id="pwLenVal">16</span></label>
        <input type="range" id="pwLen" min="6" max="48" value="16">
        <div class="row2" style="margin-top:10px">
          <label class="chk"><input type="checkbox" id="pwUp" checked><span>${t('pwUpper')}</span></label>
          <label class="chk"><input type="checkbox" id="pwNum" checked><span>${t('pwNum')}</span></label>
          <label class="chk"><input type="checkbox" id="pwSym"><span>${t('pwSym')}</span></label>
        </div>
        <button class="btn-glow wide" id="pwGen">${t('generate')}</button>
        <div class="out" id="pwOut">—</div>
        <button class="btn-ghost wide" id="pwCopy">${t('copy')}</button>`,
      json: `${head}
        <label>${t('input')}</label>
        <textarea id="jsIn" placeholder='{"name":"TS"}'></textarea>
        <div class="row2" style="margin-top:12px">
          <button class="btn-glow" id="jsFmt">${t('format')}</button>
          <button class="btn-ghost" id="jsMin">${t('minify')}</button>
        </div>
        <div class="out" id="jsOut">—</div>`,
      base64: `${head}
        <label>${t('input')}</label>
        <textarea id="b64In"></textarea>
        <div class="row2" style="margin-top:12px">
          <button class="btn-glow" id="b64Enc">${t('encode')}</button>
          <button class="btn-ghost" id="b64Dec">${t('decode')}</button>
        </div>
        <div class="out" id="b64Out">—</div>`,
      counter: `${head}
        <label>${t('input')}</label>
        <textarea id="cnIn" placeholder="..."></textarea>
        <div class="out" id="cnOut">${t('words')}: 0 · ${t('chars')}: 0 · ${t('lines')}: 0</div>`,
      color: `${head}
        <label>${t('hexColor')}</label>
        <div class="row2"><input id="clHex" value="#7B2CFF" maxlength="7"><input type="color" id="clPick" value="#7b2cff" style="padding:4px;height:46px"></div>
        <div class="out" id="clOut">—</div>`
    };
    body.innerHTML = views[key] || head;
    body.classList.add('tool-card');
    wireTool(key);
  }
  function wireTool(key) {
    if (key === 'password') {
      const gen = () => {
        const len = +$('#pwLen').value; $('#pwLenVal').textContent = len;
        let chars = 'abcdefghijklmnopqrstuvwxyz';
        if ($('#pwUp').checked) chars += 'ABCDEFGHIJKLMNOPQRSTUVWXYZ';
        if ($('#pwNum').checked) chars += '0123456789';
        if ($('#pwSym').checked) chars += '!@#$%^&*()-_=+[]{};:,.?';
        const rnd = new Uint32Array(len); crypto.getRandomValues(rnd);
        $('#pwOut').textContent = Array.from(rnd, n => chars[n % chars.length]).join('');
      };
      $('#pwLen').addEventListener('input', gen); $$('#toolBody input[type=checkbox]').forEach(c => c.addEventListener('change', gen));
      $('#pwGen').addEventListener('click', gen);
      $('#pwCopy').addEventListener('click', () => copyText($('#pwOut').textContent));
      gen();
    }
    if (key === 'json') {
      const run = min => {
        const out = $('#jsOut');
        try { const o = JSON.parse($('#jsIn').value); out.className = 'out ok'; out.textContent = JSON.stringify(o, null, min ? 0 : 2); }
        catch (e) { out.className = 'out err'; out.textContent = e.message; }
      };
      $('#jsFmt').addEventListener('click', () => run(false)); $('#jsMin').addEventListener('click', () => run(true));
    }
    if (key === 'base64') {
      const enc = s => btoa(String.fromCharCode(...new TextEncoder().encode(s)));
      const dec = s => new TextDecoder().decode(Uint8Array.from(atob(s), c => c.charCodeAt(0)));
      const run = fn => { const out = $('#b64Out'); try { out.className = 'out ok'; out.textContent = fn($('#b64In').value); } catch { out.className = 'out err'; out.textContent = 'Invalid input'; } };
      $('#b64Enc').addEventListener('click', () => run(enc)); $('#b64Dec').addEventListener('click', () => run(dec));
    }
    if (key === 'counter') {
      $('#cnIn').addEventListener('input', e => {
        const v = e.target.value;
        const words = v.trim() ? v.trim().split(/\s+/).length : 0;
        $('#cnOut').textContent = `${t('words')}: ${words} · ${t('chars')}: ${v.length} · ${t('lines')}: ${v ? v.split('\n').length : 0}`;
      });
    }
    if (key === 'color') {
      const hexToRgb = h => { const m = h.replace('#', ''); const n = parseInt(m.length === 3 ? m.split('').map(c => c + c).join('') : m, 16); return [(n >> 16) & 255, (n >> 8) & 255, n & 255]; };
      const toHsl = ([r, g, b]) => {
        r /= 255; g /= 255; b /= 255;
        const mx = Math.max(r, g, b), mn = Math.min(r, g, b); let h = 0, s = 0; const l = (mx + mn) / 2;
        if (mx !== mn) { const d = mx - mn; s = l > .5 ? d / (2 - mx - mn) : d / (mx + mn);
          h = mx === r ? (g - b) / d + (g < b ? 6 : 0) : mx === g ? (b - r) / d + 2 : (r - g) / d + 4; h *= 60; }
        return [Math.round(h), Math.round(s * 100), Math.round(l * 100)];
      };
      const show = hex => {
        if (!/^#?([0-9a-f]{3}|[0-9a-f]{6})$/i.test(hex)) { $('#clOut').className = 'out err'; $('#clOut').textContent = 'Invalid hex'; return; }
        const h = hex.startsWith('#') ? hex : '#' + hex; const rgb = hexToRgb(h); const hsl = toHsl(rgb);
        $('#clPick').value = h.length === 4 ? '#' + h.slice(1).split('').map(c => c + c).join('') : h;
        $('#clOut').className = 'out ok';
        $('#clOut').textContent = `${t('hexColor')}: ${h.toUpperCase()}\n${t('rgb')}: rgb(${rgb.join(', ')})\n${t('hsl')}: hsl(${hsl[0]}, ${hsl[1]}%, ${hsl[2]}%)`;
      };
      $('#clHex').addEventListener('input', e => show(e.target.value.trim()));
      $('#clPick').addEventListener('input', e => { $('#clHex').value = e.target.value; show(e.target.value); });
      show($('#clHex').value);
    }
  }
  function copyText(txt) {
    (navigator.clipboard ? navigator.clipboard.writeText(txt) : Promise.reject()).then(() => toast(t('copied')), () => toast(txt));
  }

  /* ================= notifications ================= */
  function openNotif() {
    $('#notifList').innerHTML = NOTIFS.map((n, i) => `<div class="note" style="animation:rise .4s ${i * .08}s both;margin-bottom:10px"><b>${esc(pick({ en: n.en[0], bn: n.bn[0] }))}</b><p>${esc(pick({ en: n.en[1], bn: n.bn[1] }))}</p></div>`).join('');
    $('#notifModal').hidden = false;
  }

  /* ================= global events ================= */
  document.addEventListener('click', e => {
    const tgt = e.target;
    const tab = tgt.closest('[data-tab]');
    if (tab) { stack = []; return show(tab.dataset.tab, { push: false }); }
    const go = tgt.closest('[data-go]');
    if (go) return show(go.dataset.go);
    const act = tgt.closest('[data-act]');
    if (act) {
      const a = act.dataset.act;
      if (a === 'back') return back();
      if (a === 'profile') return show('profile');
      if (a === 'notif') return openNotif();
      if (a === 'search') { const b = $('#sSearchBar'); b.hidden = !b.hidden; if (!b.hidden) $('#sSearch').focus(); else { state.scriptQuery = ''; $('#sSearch').value = ''; renderScripts(); } return; }
    }
    const chip = tgt.closest('[data-cat]');
    if (chip) { state.cat = chip.dataset.cat; renderScripts(); return; }
    const dl = tgt.closest('[data-dl]');
    if (dl) return downloadScript(dl.dataset.dl);
    const fv = tgt.closest('[data-fav]');
    if (fv) return toggleFav(fv.dataset.fav);
    const tl = tgt.closest('[data-tool]');
    if (tl) { state.tool = tl.dataset.tool; return show('tool'); }
    const lk = tgt.closest('[data-link]');
    if (lk) {
      const u = lk.dataset.link;
      if (u.includes('your_') || u.includes('XXXX') || u.includes('example.com')) return toast('Set your contact link in js/app.js');
      return window.open(u, '_blank', 'noopener');
    }
    if (tgt.closest('#rowLang')) { state.lang = state.lang === 'en' ? 'bn' : 'en'; saveAll(); applyLang(); setTop(current()); toast(t('selectLang')); return; }
    if (tgt.closest('#rowTheme')) { state.theme = state.theme === 'dark' ? 'light' : 'dark'; saveAll(); applyTheme(); applyLang(); return; }
    if (tgt.closest('#rowAbout')) { $('#aboutCard').hidden = !$('#aboutCard').hidden; return; }
  });
  $('#notifClose').addEventListener('click', () => { $('#notifModal').hidden = true; });
  $('#notifModal').addEventListener('click', e => { if (e.target.id === 'notifModal') $('#notifModal').hidden = true; });
  $('#sSearch').addEventListener('input', e => { state.scriptQuery = e.target.value; renderScripts(); });
  $('#pfName').addEventListener('input', e => { state.name = e.target.value; saveAll(); $('#avatar').textContent = (state.name.trim()[0] || 'T').toUpperCase(); });

  /* ================= init ================= */
  function init() {
    paintIcons(document);
    applyTheme(); applyLang();
    show('home', { push: false });
    setTimeout(() => $('#splash').classList.add('hide'), 2400);
  }
  init();
})();
