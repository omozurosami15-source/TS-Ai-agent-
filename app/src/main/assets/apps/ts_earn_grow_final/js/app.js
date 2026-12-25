/* TS Earn & Grow — user app. All money moves go through TSE (escrow + ledger). */
(() => {
  'use strict';
  const S = window.TSE;
  const $ = (s, r = document) => r.querySelector(s);
  const $$ = (s, r = document) => Array.from(r.querySelectorAll(s));
  const esc = s => String(s == null ? '' : s).replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  const store = {
    get(k, d) { try { const v = localStorage.getItem('tse_' + k); return v === null ? d : JSON.parse(v); } catch { return d; } },
    set(k, v) { try { localStorage.setItem('tse_' + k, JSON.stringify(v)); } catch { } }
  };
  const PACK = ['home','scripts','srccode','webapp','android','tools','uidesign','services','products','orders','payment','premium','download','support','profile','settings'];
  const GLYPH = {
    shield: '<path d="M12 2l8 3v6c0 5-3.5 9-8 11-4.5-2-8-6-8-11V5z"/><path d="M9 12l2 2 4-4"/>',
    bell: '<path d="M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9"/><path d="M13.7 21a2 2 0 0 1-3.4 0"/>',
    chevL: '<polyline points="15 18 9 12 15 6"/>', chevR: '<polyline points="9 18 15 12 9 6"/>',
    star: '<polygon points="12 2 15 9 22 9.5 17 14 18.5 21 12 17.5 5.5 21 7 14 2 9.5 9 9"/>',
    cart: '<circle cx="9" cy="21" r="1"/><circle cx="20" cy="21" r="1"/><path d="M1 1h4l2.7 13.4a2 2 0 0 0 2 1.6h9.7a2 2 0 0 0 2-1.6L23 6H6"/>',
    plus: '<path d="M12 5v14M5 12h14"/>', link: '<path d="M10 13a5 5 0 0 0 7 0l3-3a5 5 0 0 0-7-7l-1 1"/><path d="M14 11a5 5 0 0 0-7 0l-3 3a5 5 0 0 0 7 7l1-1"/>',
    check: '<polyline points="20 6 9 17 4 12"/>', x: '<line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/>',
    user: '<circle cx="12" cy="8" r="4"/><path d="M4 21a8 8 0 0 1 16 0"/>', menu: '<line x1="4" y1="7" x2="20" y2="7"/><line x1="4" y1="12" x2="20" y2="12"/><line x1="4" y1="17" x2="20" y2="17"/>',
    truck: '<rect x="1" y="6" width="15" height="11"/><path d="M16 10h4l3 3v4h-7"/><circle cx="5.5" cy="18.5" r="2"/><circle cx="18.5" cy="18.5" r="2"/>',
    gift: '<rect x="3" y="8" width="18" height="13" rx="1"/><path d="M12 8v13M3 12h18"/><path d="M12 8c-2-4-6-4-6-1 0 2 6 1 6 1zm0 0c2-4 6-4 6-1 0 2-6 1-6 1z"/>',
    info: '<circle cx="12" cy="12" r="9"/><path d="M12 11v5M12 8h.01"/>', search: '<circle cx="11" cy="11" r="7"/><line x1="21" y1="21" x2="16.5" y2="16.5"/>'
  };
  const ic = n => PACK.includes(n) ? `<img class="pk" src="assets/ic/${n}.png" alt="">`
    : `<svg viewBox="0 0 24 24" aria-hidden="true">${GLYPH[n] || ''}</svg>`;
  const paint = root => $$('[data-icon]', root).forEach(el => { el.innerHTML = ic(el.dataset.icon); });
  const catOf = key => S.CATS.find(c => c.key === key) || S.CATS[0];

  /* ---------- i18n (labels bilingual; listing names come from data) ---------- */
  const L = {
    en: { available:'Available Balance', totalEarned:'Total Earned', pending:'Pending', withdraw:'Withdraw Money', deposit:'Add Money',
      quick:['Jobs','Freelance','Market','Courses','Affiliate','Sell'], hot:'Hot Deals', seeAll:'See All', jobs:'Find Jobs', market:'Marketplace',
      wallet:'Wallet', withdrawn:'Withdrawn', referral:'Referral Bonus', recent:'Recent Transactions', apply:'Apply', buy:'Buy Now',
      orders:'My Orders', earnings:'My Earnings', referralLink:'Referral Link', kyc:'KYC Verification', sellItem:'Sell a Product', support:'Support Center', settings:'Settings', logout:'Logout',
      member:'Verified Member', timeline:['Payment Successful','Product Delivered','Order Completed'], confirm:'Confirm received', deliver:'Mark as delivered', rate:'Rate this seller', rated:'Thanks for rating!',
      sellTitle:'Sell a product or service', sellType:'Type', sellName:'Title', sellPrice:'Price (৳)', sellDelivery:'Delivery', sellDesc:'Description', sellSubmit:'Submit for review', myListings:'My listings',
      affTitle:'Earn from real sales', affText:'Share your code. When a buyer you referred completes a real order, you earn 20% of the platform fee. No joining fees, no member-based income.', affCode:'Your code', affCount:'Referred buyers', affEarned:'Referral earnings',
      deposited:'Saved', escrowTitle:'Secure escrow', escrowText:'Buyer money is held by the platform and released to the seller only after delivery.',
      kycText:'Upload NID and selfie to verify your account. Coming soon in the full version.',
      min_withdraw:'Minimum withdrawal is ৳100', insufficient:'Not enough available balance', min_deposit:'Minimum amount is ৳10', own_listing:"You can't buy your own listing",
      bad_listing:'Enter a title and a price of at least ৳10', dup:'Already submitted', bad_state:'Not allowed now', no_listing:'Item not available', fund_low:'Job fund is low',
      bad_login:'Wrong phone or password', phone_exists:'This phone is already registered',
      st:{ awaiting_payment:'Awaiting payment', escrow_held:'Held in escrow', delivered:'Delivered', released:'Completed', refunded:'Refunded', submitted:'Under review', approved:'Approved', rejected:'Rejected', pending:'Processing', paid:'Paid', credited:'Credited', awaiting_gateway:'Awaiting payment', active:'Live' }
    },
    bn: { available:'উত্তোলনযোগ্য ব্যালেন্স', totalEarned:'মোট আয়', pending:'অপেক্ষমাণ', withdraw:'টাকা তুলুন', deposit:'টাকা যোগ করুন',
      quick:['কাজ','ফ্রিল্যান্স','মার্কেট','কোর্স','অ্যাফিলিয়েট','বিক্রি'], hot:'হট ডিল', seeAll:'সব দেখুন', jobs:'কাজ খুঁজুন', market:'মার্কেটপ্লেস',
      wallet:'ওয়ালেট', withdrawn:'উত্তোলিত', referral:'রেফারেল বোনাস', recent:'সাম্প্রতিক লেনদেন', apply:'আবেদন', buy:'এখন কিনুন',
      orders:'আমার অর্ডার', earnings:'আমার আয়', referralLink:'রেফারেল লিংক', kyc:'KYC যাচাই', sellItem:'পণ্য বিক্রি করুন', support:'সাপোর্ট', settings:'সেটিংস', logout:'লগআউট',
      member:'যাচাইকৃত সদস্য', timeline:['পেমেন্ট সফল','পণ্য পৌঁছেছে','অর্ডার সম্পন্ন'], confirm:'পেয়েছি, নিশ্চিত করুন', deliver:'ডেলিভারি দিয়েছি', rate:'বিক্রেতাকে রেটিং দিন', rated:'রেটিং দেওয়ার জন্য ধন্যবাদ!',
      sellTitle:'পণ্য বা সার্ভিস বিক্রি করুন', sellType:'ধরন', sellName:'শিরোনাম', sellPrice:'দাম (৳)', sellDelivery:'ডেলিভারি', sellDesc:'বিবরণ', sellSubmit:'যাচাইয়ের জন্য জমা দিন', myListings:'আমার লিস্টিং',
      affTitle:'প্রকৃত বিক্রি থেকে আয়', affText:'আপনার কোড শেয়ার করুন। আপনার রেফার করা ক্রেতা প্রকৃত অর্ডার সম্পন্ন করলে প্ল্যাটফর্ম ফির ২০% পাবেন। কোনো জয়েনিং ফি নেই।', affCode:'আপনার কোড', affCount:'রেফার করা ক্রেতা', affEarned:'রেফারেল আয়',
      deposited:'সংরক্ষিত', escrowTitle:'নিরাপদ এস্ক্রো', escrowText:'ক্রেতার টাকা প্ল্যাটফর্মে জমা থাকে এবং ডেলিভারির পরেই বিক্রেতা পান।',
      kycText:'অ্যাকাউন্ট যাচাইয়ের জন্য NID ও সেলফি দিন। পূর্ণ সংস্করণে আসছে।',
      min_withdraw:'সর্বনিম্ন উত্তোলন ৳১০০', insufficient:'উত্তোলনযোগ্য ব্যালেন্স যথেষ্ট নয়', min_deposit:'সর্বনিম্ন ৳১০', own_listing:'নিজের লিস্টিং কেনা যাবে না',
      bad_listing:'শিরোনাম ও কমপক্ষে ৳১০ দাম দিন', dup:'আগেই জমা দেওয়া হয়েছে', bad_state:'এখন এটি করা যাবে না', no_listing:'আইটেমটি পাওয়া যাচ্ছে না', fund_low:'কাজের ফান্ড কম',
      bad_login:'ফোন বা পাসওয়ার্ড ভুল', phone_exists:'এই নম্বরে আগেই অ্যাকাউন্ট আছে',
      st:{ awaiting_payment:'পেমেন্ট বাকি', escrow_held:'নিরাপদে জমা', delivered:'ডেলিভারি হয়েছে', released:'সম্পন্ন', refunded:'ফেরত', submitted:'যাচাই চলছে', approved:'অনুমোদিত', rejected:'বাতিল', pending:'প্রক্রিয়াধীন', paid:'পাঠানো হয়েছে', credited:'যোগ হয়েছে', awaiting_gateway:'পেমেন্ট বাকি', active:'চালু' } }
  };
  const TITLES = { home:['TS Earn & Grow','TS Earn & Grow'], jobs:['Find Jobs','কাজ খুঁজুন'], market:['Marketplace','মার্কেটপ্লেস'], wallet:['Wallet','ওয়ালেট'],
    profile:['Profile','প্রোফাইল'], orders:['My Orders','আমার অর্ডার'], order:['Order Details','অর্ডারের বিবরণ'], sell:['Sell','বিক্রি'],
    affiliate:['Affiliate','অ্যাফিলিয়েট'], admin:['Admin Panel','অ্যাডমিন প্যানেল'], notifications:['Notifications','নোটিফিকেশন'], help:['Support','সাপোর্ট'] };
  const lang = () => state.lang;
  const T = k => { const d = L[lang()]; return d[k] !== undefined ? d[k] : L.en[k]; };
  const tx = (en, bn) => lang() === 'bn' ? bn : en;
  const nm = o => lang() === 'bn' ? (o.titleBn || o.title) : o.title;
  const fmt = p => '৳ ' + (p / 100).toLocaleString('en-US', { maximumFractionDigits: 2 });
  const errMsg = e => (L[lang()][e.message] || L.en[e.message] || e.message);
  const statusTxt = s => (T('st')[s] || s);
  const statusPill = s => {
    const cls = ['escrow_held','released','approved','paid','credited','active'].includes(s) ? 'ok'
      : ['awaiting_payment','awaiting_gateway','submitted','pending','delivered'].includes(s) ? 'wait'
      : ['rejected','refunded'].includes(s) ? 'bad' : 'info';
    return `<span class="pill ${cls}">${esc(statusTxt(s))}</span>`;
  };

  /* ---------- state ---------- */
  const state = { lang: store.get('lang', 'en'), theme: store.get('theme', 'dark'), onboarded: store.get('onboarded', false),
    authMode: 'login', obIndex: 0, jobCat: 'all', marketCat: 'all', orderId: null };
  const me = () => { const id = S.db().session; return id ? S.userById(id) : null; };

  function toast(msg) {
    const el = document.createElement('div'); el.className = 'toast'; el.textContent = msg;
    $('#toasts').appendChild(el);
    setTimeout(() => { el.style.transition = 'opacity .3s'; el.style.opacity = '0'; setTimeout(() => el.remove(), 300); }, 2300);
  }

  /* ---------- count-up animation ---------- */
  function countUp(root) {
    $$('[data-count]', root).forEach(el => {
      const target = +el.dataset.count, start = performance.now(), dur = 900;
      const step = now => {
        const k = Math.min(1, (now - start) / dur), e = 1 - Math.pow(1 - k, 3);
        el.textContent = fmt(Math.round(target * e));
        if (k < 1) requestAnimationFrame(step);
      };
      requestAnimationFrame(step);
    });
  }

  /* ---------- navigation ---------- */
  let stack = [];
  const current = () => { const s = $('.screen.active'); return s ? s.dataset.screen : null; };
  const TABS = ['home', 'jobs', 'market', 'wallet', 'profile'];
  function show(name, { push = true } = {}) {
    if (current() === name) return;
    const bar = $('#navLoader'); bar.classList.remove('go'); void bar.offsetWidth; bar.classList.add('go');
    const cur = current(); if (push && cur) stack.push(cur);
    $$('.screen').forEach(s => s.classList.toggle('active', s.dataset.screen === name));
    const tab = ['orders','order','sell','affiliate','notifications','help','admin'].includes(name) ? 'profile' : name;
    $$('.nav-btn').forEach(b => b.classList.toggle('on', b.dataset.tab === tab));
    setTop(name); render(name); paint($('#content')); countUp($('#content'));
    $('#content').scrollTop = 0;
  }
  function back() { show(stack.pop() || 'home', { push: false }); }
  function setTop(name) {
    const t = TITLES[name] || TITLES.home;
    const home = name === 'home';
    $('#topTitle').innerHTML = home ? `<span class="tb-logo"><img src="assets/app_icon.png" alt=""></span> <span class="brand-txt">TS Earn <b>&amp; Grow</b></span>` : esc(tx(t[0], t[1]));
    const left = $('#topLeft');
    left.innerHTML = home ? `<span class="avatar-mini">${esc((me() && me().name[0]) || 'T')}</span>` : `<span class="ti">${ic('chevL')}</span>`;
    left.setAttribute('data-act', home ? 'profile' : 'back');
    const unread = S.db().notifs.filter(n => n.uid === S.db().session && !n.read).length;
    $('#topRight').innerHTML = `<button class="bar-btn" data-act="notif" aria-label="Notifications" style="position:relative"><span class="ti">${ic('bell')}</span>${unread ? '<span class="dot"></span>' : ''}</button>`;
    paint($('#topbar'));
  }

  /* ---------- views ---------- */
  function render(name) {
    const u = me(); if (!u) return;
    if (name === 'admin') return renderAdmin();
    const fn = { home: renderHome, jobs: renderJobs, market: renderMarket, wallet: renderWallet, profile: renderProfile,
      orders: renderOrders, order: renderOrder, sell: renderSell, affiliate: renderAffiliate, notifications: renderNotifs, help: renderHelp, admin: renderAdmin }[name];
    if (fn) fn(u);
  }
  const setScreen = (name, html) => { $(`.screen[data-screen="${name}"]`).innerHTML = html; };

  function balanceCard(u, label) {
    return `<div class="balance-card">
      <div class="bc-head"><span>${esc(label || T('available'))}</span><span class="ti bc-ic">${ic('payment')}</span></div>
      <div class="bc-amt" data-count="${S.available(u.id)}">${fmt(S.available(u.id))}</div>
      <div class="bc-sub"><span>${esc(T('pending'))}</span><b>${fmt(S.pending(u.id))}</b></div>
      <div class="bc-btns"><button data-act="withdraw">${esc(T('withdraw'))} <span class="arrow">→</span></button><button class="alt" data-act="deposit">${esc(T('deposit'))}</button></div>
    </div>`;
  }

  function renderHome(u) {
    const db = S.db();
    const hot = S.activeListings().slice().sort((a, b) => (b.rating || 0) - (a.rating || 0)).slice(0, 4);
    const quick = [['services','jobs','jobs'], ['uidesign','market',''], ['products','market',''], ['support','market','course'], ['user','affiliate',''], ['download','sell','']];
    const quickHTML = quick.map(([icn, go, cat], i) => {
      const label = T('quick')[i];
      const attr = go === 'market' ? `data-go="market" data-cat="${cat}"` : `data-go="${go}"`;
      return `<button class="qtile" ${attr} style="animation-delay:${i * 60}ms"><span class="qi" data-icon="${icn}"></span><span>${esc(label)}</span></button>`;
    }).join('');
    setScreen('home', `
      <div class="welcome"><div><small>${tx('Welcome Back!','স্বাগতম!')}</small><h2>${esc(u.name)}</h2>
        <div class="rank">${ic('premium')}<span>${esc(T('member'))}</span></div></div>
        <div class="avatar-lg">${esc(u.name[0])}</div></div>
      ${balanceCard(u)}
      <div class="mini-row">
        <div class="mini"><small>${esc(T('totalEarned'))}</small><b data-count="${S.earned(u.id) + S.referralEarned(u.id)}">${fmt(S.earned(u.id) + S.referralEarned(u.id))}</b></div>
        <div class="mini"><small>${esc(T('pending'))}</small><b data-count="${S.pending(u.id)}">${fmt(S.pending(u.id))}</b></div>
      </div>
      <div class="qgrid">${quickHTML}</div>
      <div class="sec-head"><h4>${esc(T('hot'))}</h4><button class="link" data-go="market">${esc(T('seeAll'))}</button></div>
      <div class="hscroll">${hot.map((l, i) => productCard(l, i, true)).join('')}</div>
      <button class="promo" data-go="affiliate">
        <span class="promo-ic" data-icon="user"></span>
        <span class="promo-txt"><b>${esc(T('affTitle'))}</b><small>${esc(tx('Share your code & earn 20% of real sales','কোড শেয়ার করে প্রকৃত বিক্রিতে ২০% আয় করুন'))}</small></span>
        <span class="chev" data-icon="chevron"></span></button>`);
  }

  function productCard(l, i = 0, compact = false) {
    const c = catOf(l.kind);
    return `<div class="pcard ${compact ? 'compact' : ''}" style="animation-delay:${i * 60}ms">
      <div class="pthumb"><span class="pthumb-ic" data-icon="${esc(c.icon)}"></span><span class="ptag">${esc(lang() === 'bn' ? c.bn : c.en)}</span></div>
      <div class="pbody"><div class="ptitle">${esc(nm(l))}</div>
        <div class="pmeta"><span class="star">${ic('star')}</span>${(l.rating || 0).toFixed(1)}<span class="dotsep">•</span>${esc(l.delivery)}</div>
        <div class="pprice">${fmt(l.price)}</div></div>
      <button class="cart" data-buy="${l.id}" aria-label="${esc(T('buy'))}">${ic('cart')}</button></div>`;
  }

  function renderJobs(u) {
    const cats = [['all', 'All'], ['data', 'Data Entry'], ['image', 'Image'], ['research', 'Research'], ['video', 'Video']];
    const list = S.db().jobs.filter(j => state.jobCat === 'all' || j.cat === state.jobCat);
    setScreen('jobs', `
      <div class="chips">${cats.map(([k, l]) => `<button class="chip ${state.jobCat === k ? 'on' : ''}" data-jcat="${k}">${l}</button>`).join('')}</div>
      <div class="list">${list.map((j, i) => jobRow(j, i)).join('')}</div>
      <p class="hint">${tx('Your work is reviewed before earnings are added.','কাজ যাচাইয়ের পরেই আয় যোগ হবে।')}</p>`);
  }
  function jobRow(j, i) {
    const done = S.db().submissions.some(s => s.uid === S.db().session && s.jobId === j.id && s.status !== 'rejected');
    return `<div class="jcard" style="animation-delay:${i * 50}ms">
      <div class="jic"><span class="ti" data-icon="services"></span></div>
      <div class="jbody"><div class="ptitle">${esc(nm(j))}</div>
        <div class="pmeta">${esc(lang() === 'bn' ? j.descBn : j.desc)}</div>
        <div class="pprice">${fmt(j.reward)}</div></div>
      <button class="apply" data-job="${j.id}" ${done ? 'disabled' : ''}>${esc(done ? tx('Sent','জমা') : T('apply'))}</button></div>`;
  }

  function renderMarket(u) {
    const cats = [{ key: 'all', en: 'All', bn: 'সব' }].concat(S.CATS.map(c => ({ key: c.key, en: c.en, bn: c.bn })));
    const list = S.activeListings().filter(l => state.marketCat === 'all' || l.kind === state.marketCat);
    setScreen('market', `
      <div class="chips">${cats.map(c => `<button class="chip ${state.marketCat === c.key ? 'on' : ''}" data-mcat="${c.key}">${esc(lang() === 'bn' ? c.bn : c.en)}</button>`).join('')}</div>
      <div class="pgrid">${list.map((l, i) => productCard(l, i)).join('') || `<div class="empty"><p>${tx('Nothing here yet.','এখানে এখনো কিছু নেই।')}</p></div>`}</div>
      <button class="fab" data-go="sell">${ic('plus')}<span>${esc(T('sellItem'))}</span></button>`);
  }

  function renderWallet(u) {
    const items = recentActivity(u.id);
    setScreen('wallet', `${balanceCard(u)}
      <div class="mini-grid">
        <div class="mini"><small>${esc(T('totalEarned'))}</small><b data-count="${S.earned(u.id)}">${fmt(S.earned(u.id))}</b></div>
        <div class="mini"><small>${esc(T('pending'))}</small><b data-count="${S.pending(u.id)}">${fmt(S.pending(u.id))}</b></div>
        <div class="mini"><small>${esc(T('withdrawn'))}</small><b data-count="${S.withdrawn(u.id)}">${fmt(S.withdrawn(u.id))}</b></div>
        <div class="mini"><small>${esc(T('referral'))}</small><b data-count="${S.referralEarned(u.id)}">${fmt(S.referralEarned(u.id))}</b></div>
      </div>
      <div class="sec-head"><h4>${esc(T('recent'))}</h4></div>
      <div class="list">${items.length ? items.map(txRow).join('') : `<div class="empty"><p>${tx('No transactions yet.','এখনো কোনো লেনদেন নেই।')}</p></div>`}</div>`);
  }
  function txRow(a) {
    const inn = a.sign > 0;
    return `<div class="tx"><div class="sign ${inn ? 'in' : 'out'}">${inn ? '↓' : '↑'}</div>
      <div class="body"><b>${esc(lang() === 'bn' ? a.titleBn : a.title)}</b><small>${new Date(a.ts).toLocaleDateString()} · ${esc(statusTxt(a.status))}</small></div>
      <div class="val" style="color:${inn ? 'var(--success)' : 'var(--danger)'}">${inn ? '+' : '−'}${fmt(a.amt)}</div></div>`;
  }
  function recentActivity(id) {
    const db = S.db(), out = [];
    db.deposits.filter(d => d.uid === id).forEach(d => out.push({ ts: d.ts, title: 'Deposit', titleBn: 'ডিপোজিট', amt: d.amt, sign: 1, status: d.status }));
    db.withdrawals.filter(w => w.uid === id).forEach(w => out.push({ ts: w.ts, title: 'Withdraw · ' + w.method, titleBn: 'উত্তোলন · ' + w.method, amt: w.amt, sign: -1, status: w.status }));
    db.submissions.filter(s => s.uid === id).forEach(s => out.push({ ts: s.ts, title: s.title, titleBn: s.titleBn, amt: s.amt, sign: s.status === 'approved' ? 1 : 0, status: s.status }));
    db.orders.filter(o => o.seller === id && o.status === 'released').forEach(o => out.push({ ts: o.ts, title: o.title, titleBn: o.titleBn, amt: o.amt - S.fee(o.amt), sign: 1, status: 'released' }));
    db.orders.filter(o => o.buyer === id).forEach(o => out.push({ ts: o.ts, title: 'Bought · ' + o.title, titleBn: 'কেনা · ' + o.titleBn, amt: o.amt, sign: -1, status: o.status }));
    db.orders.filter(o => o.referrer === id).forEach(o => out.push({ ts: o.ts, title: 'Referral bonus', titleBn: 'রেফারেল বোনাস', amt: o.refAmt, sign: 1, status: 'released' }));
    return out.sort((a, b) => b.ts - a.ts);
  }

  function renderProfile(u) {
    setScreen('profile', `
      <div class="pf-hero"><div class="avatar-lg">${esc(u.name[0])}</div>
        <div><h3>${esc(u.name)}</h3><div class="rank">${ic('premium')}<span>${esc(T('member'))}</span></div><small class="muted">${esc(u.phone)}</small></div></div>
      <div class="menu">
        <button class="mrow" data-go="orders"><span class="ti" data-icon="orders"></span><span>${esc(T('orders'))}</span><span class="chev" data-icon="chevron"></span></button>
        <button class="mrow" data-go="wallet"><span class="ti" data-icon="payment"></span><span>${esc(T('earnings'))}</span><span class="chev" data-icon="chevron"></span></button>
        <button class="mrow" data-go="affiliate"><span class="ti" data-icon="user"></span><span>${esc(T('referralLink'))}</span><span class="chev" data-icon="chevron"></span></button>
        <button class="mrow" data-act="kyc"><span class="ti" data-icon="shield"></span><span>${esc(T('kyc'))}</span><span class="chev" data-icon="chevron"></span></button>
        <button class="mrow" data-go="sell"><span class="ti" data-icon="products"></span><span>${esc(T('sellItem'))}</span><span class="chev" data-icon="chevron"></span></button>
        <button class="mrow" data-go="help"><span class="ti" data-icon="support"></span><span>${esc(T('support'))}</span><span class="chev" data-icon="chevron"></span></button>
        <button class="mrow" data-act="theme"><span class="ti" data-icon="uidesign"></span><span>${tx('Theme','থিম')}</span><span class="val">${state.theme === 'light' ? 'Light' : 'Dark'}</span></button>
        <button class="mrow" data-act="lang"><span class="ti" data-icon="settings"></span><span>${esc(T('settings'))}</span><span class="val">${state.lang === 'bn' ? 'বাংলা' : 'English'}</span></button>
        <button class="mrow" data-act="admin"><span class="ti" data-icon="settings"></span><span>${tx('Admin Panel','অ্যাডমিন প্যানেল')}</span><span class="chev" data-icon="chevron"></span></button>
        <button class="mrow danger" data-act="logout"><span class="ti" data-icon="profile"></span><span>${esc(T('logout'))}</span></button>
      </div>`);
  }

  function renderOrders(u) {
    const list = S.db().orders.filter(o => o.buyer === u.id || o.seller === u.id);
    setScreen('orders', list.length ? `<div class="list">${list.map(o => `
      <button class="ocard" data-order="${o.id}"><div class="pthumb sm"><span class="pthumb-ic" data-icon="${esc(catOf(o.kind).icon)}"></span></div>
        <div class="obody"><div class="ptitle">${esc(nm(o))}</div><div class="pmeta">${o.buyer === u.id ? tx('You bought','আপনি কিনেছেন') : tx('You sold','আপনি বিক্রি করেছেন')} · ${fmt(o.amt)}</div></div>
        ${statusPill(o.status)}</button>`).join('')}</div>`
      : `<div class="empty"><span class="ti big" data-icon="orders"></span><p>${tx('No orders yet. Visit the Market to buy.','এখনো কোনো অর্ডার নেই। মার্কেট থেকে কিনুন।')}</p></div>`);
  }

  function renderOrder(u) {
    const o = S.db().orders.find(x => x.id === state.orderId);
    if (!o) return setScreen('order', `<div class="empty"><p>${tx('Order not found','অর্ডার পাওয়া যায়নি')}</p></div>`);
    const isBuyer = o.buyer === u.id, isSeller = o.seller === u.id;
    const done = o.status === 'released';
    const stageOf = { awaiting_payment: 0, escrow_held: 1, delivered: 2, released: 3, refunded: 3 }[o.status] || 0;
    const steps = [
      { t: T('timeline')[0], ok: stageOf >= 1, when: o.ts },
      { t: T('timeline')[1], ok: stageOf >= 2, when: o.ts },
      { t: T('timeline')[2], ok: done, when: o.ts }
    ];
    const tl = steps.map((s, i) => `<div class="tl-step ${s.ok ? 'ok' : ''}"><span class="tl-dot">${s.ok ? ic('check') : ''}</span>
      <div><b>${esc(s.t)}</b><small>${s.ok ? new Date(s.when).toLocaleString() : tx('Pending','অপেক্ষমাণ')}</small></div></div>`).join('');
    let act = '';
    if (isSeller && o.status === 'escrow_held') act = `<button class="btn-glow wide" data-deliver="${o.id}">${esc(T('deliver'))}</button>`;
    if (isBuyer && o.status === 'delivered') act = `<button class="btn-glow wide" data-confirm="${o.id}">${esc(T('confirm'))}</button>`;
    if (isBuyer && done && !o.rating) act = `<div class="rate">${[1,2,3,4,5].map(n => `<button data-rate="${o.id}:${n}" aria-label="${n} star">${ic('star')}</button>`).join('')}</div><p class="muted center">${esc(T('rate'))}</p>`;
    if (done && o.rating) act = `<p class="center success">${esc(T('rated'))} ${'★'.repeat(o.rating)}</p>`;
    setScreen('order', `
      <div class="order-hero"><div class="pthumb lg"><span class="pthumb-ic" data-icon="${esc(catOf(o.kind).icon)}"></span></div>
        <div><h3>${esc(nm(o))}</h3><div class="pprice">${fmt(o.amt)}</div><div>${statusPill(o.status)}</div></div></div>
      <div class="escrow-note"><span class="shield" data-icon="shield"></span><div><b>${esc(T('escrowTitle'))}</b><p>${esc(T('escrowText'))}</p></div></div>
      <div class="timeline">${tl}</div>
      <div class="order-meta">
        <div><small>${tx('Buyer','ক্রেতা')}</small><b>${esc((S.userById(o.buyer) || {}).name || '—')}</b></div>
        <div><small>${tx('Seller','বিক্রেতা')}</small><b>${esc((S.userById(o.seller) || {}).name || '—')}</b></div>
        <div><small>${esc(T('sellDelivery'))}</small><b>${esc(o.delivery)}</b></div>
        <div><small>${tx('Seller receives','বিক্রেতা পাবেন')}</small><b>${fmt(o.amt - S.fee(o.amt))}</b></div>
      </div>
      <div class="order-act">${act || (isBuyer || isSeller ? '' : '')}</div>
      <div class="note-box">${esc(tx('Your money is safe. Admin releases payment only after delivery.','আপনার টাকা নিরাপদ। ডেলিভারির পরেই অ্যাডমিন টাকা ছাড়ে।'))}</div>`);
  }

  function renderSell(u) {
    const mine = S.db().listings.filter(l => l.seller === u.id);
    setScreen('sell', `
      <div class="sell-card">
        <h3>${esc(T('sellTitle'))}</h3>
        <label class="field"><span>${esc(T('sellType'))}</span><select id="sType">${S.CATS.map(c => `<option value="${c.key}">${esc(lang() === 'bn' ? c.bn : c.en)}</option>`).join('')}</select></label>
        <label class="field"><span>${esc(T('sellName'))}</span><input id="sName" maxlength="60"></label>
        <label class="field"><span>${esc(T('sellPrice'))}</span><input id="sPrice" type="number" min="10" inputmode="numeric" value="500"></label>
        <label class="field"><span>${esc(T('sellDelivery'))}</span><select id="sDel"><option value="digital">Digital (file/link)</option><option value="service">Service</option><option value="physical">Physical (courier)</option></select></label>
        <label class="field"><span>${esc(T('sellDesc'))}</span><textarea id="sDesc" rows="3" maxlength="300"></textarea></label>
        <button class="btn-glow wide" id="sSubmit">${esc(T('sellSubmit'))}</button>
        <p class="hint">${tx('Listings are checked by admin before going live.','লিস্টিং চালুর আগে অ্যাডমিন যাচাই করে।')}</p>
      </div>
      <div class="sec-head"><h4>${esc(T('myListings'))}</h4></div>
      <div class="list">${mine.length ? mine.map(l => `<div class="tx"><div class="body"><b>${esc(nm(l))}</b><small>${fmt(l.price)}</small></div>${statusPill(l.status)}</div>`).join('') : `<div class="empty"><p>${tx('Nothing yet.','এখনো কিছু নেই।')}</p></div>`}</div>`);
    $('#sSubmit').onclick = () => {
      try {
        const kind = $('#sType').value;
        S.createListing(u.id, { kind, title: $('#sName').value.trim(), price: Math.round(parseFloat($('#sPrice').value) * 100), delivery: $('#sDel').value, desc: $('#sDesc').value.trim() });
        toast(T('deposited')); show('profile', { push: false }); show('sell', { push: false }); refresh();
      } catch (e) { toast(errMsg(e)); }
    };
  }

  function renderAffiliate(u) {
    const refs = S.db().users.filter(x => x.referredBy === u.id).length;
    setScreen('affiliate', `
      <div class="aff-hero"><div class="aff-ic" data-icon="user"></div><h3>${esc(T('affTitle'))}</h3><p>${esc(T('affText'))}</p></div>
      <div class="code-box"><small>${esc(T('affCode'))}</small><b class="code">${esc(u.code)}</b>
        <button class="btn-ghost" id="copyCode">${ic('link')}<span>${tx('Copy','কপি')}</span></button></div>
      <div class="mini-grid">
        <div class="mini"><small>${esc(T('affCount'))}</small><b>${refs}</b></div>
        <div class="mini"><small>${esc(T('affEarned'))}</small><b data-count="${S.referralEarned(u.id)}">${fmt(S.referralEarned(u.id))}</b></div>
      </div>
      <div class="note-box">${tx('Referral bonus is paid only from real completed orders of the people you refer. There is no joining fee and no income from new members.','রেফার করা মানুষের প্রকৃত সম্পন্ন অর্ডার থেকেই বোনাস পাবেন। কোনো জয়েনিং ফি বা নতুন সদস্যের টাকা থেকে আয় নেই।')}</div>`);
    $('#copyCode').onclick = () => { (navigator.clipboard ? navigator.clipboard.writeText(u.code) : Promise.reject()).then(() => toast(tx('Copied','কপি হয়েছে')), () => toast(u.code)); };
  }

  function renderNotifs(u) {
    const list = S.db().notifs.filter(n => n.uid === u.id);
    list.forEach(n => { n.read = true; }); store.set('notifread', 1); S.save();
    setScreen('notifications', list.length ? `<div class="list">${list.map(n => `<div class="item"><div class="item-ic"><span class="ti" data-icon="bell"></span></div><div class="item-body"><div class="item-title">${esc(lang() === 'bn' ? n.bn : n.en)}</div><small class="muted">${new Date(n.ts).toLocaleString()}</small></div></div>`).join('')}</div>`
      : `<div class="empty"><p>${tx('No notifications yet.','এখনো কোনো নোটিফিকেশন নেই।')}</p></div>`);
  }
  function renderHelp() {
    const qa = lang() === 'bn' ? [['এস্ক্রো কী?', 'ক্রেতার টাকা প্ল্যাটফর্মে নিরাপদে জমা থাকে। ডেলিভারির পরে বিক্রেতা পান।'], ['টাকা কোথায় যায়?', 'পেমেন্ট অটো গেটওয়েতে যায়, সরাসরি বিক্রেতার কাছে নয়।'], ['উত্তোলন কতদিনে?', 'অ্যাডমিন যাচাইয়ের পর সাধারণত ২৪ ঘণ্টায়।'], ['কমিশন কত?', `${S.FEE_PCT}% প্ল্যাটফর্ম ফি। রেফারেল কমিশন ফির ${S.REF_SHARE}%।`]]
      : [['What is escrow?', 'Buyer money is held safely by the platform. The seller is paid after delivery is confirmed.'], ['Where does payment go?', 'To our automatic gateway, never directly to the seller.'], ['When is my withdrawal paid?', 'Usually within 24 hours after admin verification.'], ['What is the commission?', `${S.FEE_PCT}% platform fee. Referral bonus is ${S.REF_SHARE}% of that fee.`]];
    setScreen('help', `<div class="list">${qa.map(([q, a]) => `<details class="faq"><summary>${esc(q)}</summary><p>${esc(a)}</p></details>`).join('')}</div>`);
  }

  /* ---------- sheets ---------- */
  function openSheet(html) { $('#sheetBody').innerHTML = html; $('#sheetModal').hidden = false; paint($('#sheetBody')); }
  function closeSheet() { $('#sheetModal').hidden = true; }

  function openDeposit() {
    openSheet(`<h3>${esc(T('deposit'))}</h3><p class="muted">${tx('Paid through our automatic payment gateway.','অটো পেমেন্ট গেটওয়ের মাধ্যমে জমা হবে।')}</p>
      <label class="field"><span>${tx('Amount (৳)','পরিমাণ (৳)')}</span><input id="depAmt" type="number" min="10" value="500" inputmode="numeric"></label>
      <div class="row2"><button class="btn-ghost" data-close>${tx('Cancel','বাতিল')}</button><button class="btn-glow" id="depGo">${tx('Pay now','এখন পে করুন')}</button></div>`);
    $('#depGo').onclick = () => { try { const d = S.requestDeposit(me().id, Math.round(parseFloat($('#depAmt').value) * 100)); S.gatewayDepositPaid(d.id); toast(T('deposited')); closeSheet(); refresh(); } catch (e) { toast(errMsg(e)); } };
  }
  function openWithdraw() {
    const u = me();
    openSheet(`<h3>${esc(T('withdraw'))}</h3><div class="big">${fmt(S.available(u.id))}</div><small class="muted">${esc(T('available'))}</small>
      <label class="field"><span>${tx('Amount (৳)','পরিমাণ (৳)')}</span><input id="wdAmt" type="number" min="100" value="100" inputmode="numeric"></label>
      <label class="field"><span>${tx('Method','মাধ্যম')}</span><select id="wdMethod"><option>bKash</option><option>Nagad</option><option>Rocket</option><option>Upay</option></select></label>
      <p class="note-box">${tx('Admin sends your money after verification, usually within 24 hours.','যাচাইয়ের পর অ্যাডমিন টাকা পাঠান, সাধারণত ২৪ ঘণ্টায়।')}</p>
      <div class="row2"><button class="btn-ghost" data-close>${tx('Cancel','বাতিল')}</button><button class="btn-glow" id="wdGo">${esc(T('withdraw'))}</button></div>`);
    $('#wdGo').onclick = () => { try { S.requestWithdraw(u.id, Math.round(parseFloat($('#wdAmt').value) * 100), $('#wdMethod').value); toast(T('deposited')); closeSheet(); refresh(); } catch (e) { toast(errMsg(e)); } };
  }
  function openBuy(id) {
    const u = me(), l = S.db().listings.find(x => x.id === id);
    if (!l) return;
    if (l.seller === u.id) return toast(T('own_listing'));
    openSheet(`<h3>${esc(nm(l))}</h3><div class="pprice big">${fmt(l.price)}</div>
      <div class="row"><span>${tx('Platform fee (seller side)','প্ল্যাটফর্ম ফি (বিক্রেতার অংশ)')}</span><span>${fmt(S.fee(l.price))}</span></div>
      <div class="row"><span>${tx('Seller receives','বিক্রেতা পাবেন')}</span><span>${fmt(l.price - S.fee(l.price))}</span></div>
      <p class="note-box">${tx('You pay our gateway. Money is held in escrow until you confirm delivery.','আপনি আমাদের গেটওয়েতে পে করবেন। ডেলিভারি নিশ্চিত করা পর্যন্ত টাকা এস্ক্রোয় থাকবে।')}</p>
      <div class="row2"><button class="btn-ghost" data-close>${tx('Cancel','বাতিল')}</button><button class="btn-glow" id="buyGo">${esc(T('buy'))}</button></div>`);
    $('#buyGo').onclick = () => {
      try { const o = S.buy(u.id, id); S.orderPaid(o.id); toast(tx('Payment held in escrow','পেমেন্ট এস্ক্রোয় জমা হয়েছে')); closeSheet(); state.orderId = o.id; show('order'); refresh(); }
      catch (e) { toast(errMsg(e)); }
    };
  }
  function openApply(id) {
    const j = S.db().jobs.find(x => x.id === id);
    openSheet(`<h3>${esc(nm(j))}</h3><p class="muted">${esc(lang() === 'bn' ? j.descBn : j.desc)}</p>
      <label class="field"><span>${tx('Proof (link or note)','প্রমাণ (লিংক বা নোট)')}</span><textarea id="prf" rows="3"></textarea></label>
      <div class="row2"><button class="btn-ghost" data-close>${tx('Cancel','বাতিল')}</button><button class="btn-glow" id="subGo">${esc(T('apply'))}</button></div>`);
    $('#subGo').onclick = () => { try { S.submitJob(me().id, id, $('#prf').value.trim() || 'submitted'); toast(T('deposited')); closeSheet(); refresh(); } catch (e) { toast(errMsg(e)); } };
  }
  function openKyc() { openSheet(`<h3>${esc(T('kyc'))}</h3><p class="muted">${esc(T('kycText'))}</p><div class="row2"><button class="btn-glow" data-close>OK</button></div>`); }

  /* ---------- auth & onboarding ---------- */
  const OB = [
    { icon: 'services', t: ['Earn by real work', 'প্রকৃত কাজে আয়'], d: ['Complete jobs and freelance orders. Earnings are added after verification.', 'কাজ সম্পন্ন করুন। যাচাইয়ের পর আয় যোগ হবে।'] },
    { icon: 'shield', t: ['Sell anything, safely', 'যেকোনো কিছু নিরাপদে বিক্রি'], d: ['Websites, apps, source code, scripts, videos, courses and products. Payments are held in escrow.', 'ওয়েবসাইট, অ্যাপ, সোর্স কোড, স্ক্রিপ্ট, ভিডিও, কোর্স ও পণ্য। পেমেন্ট এস্ক্রোয় থাকে।'] },
    { icon: 'payment', t: ['Withdraw anytime', 'যেকোনো সময় উত্তোলন'], d: ['Send your balance to bKash, Nagad, Rocket or Upay. Admin confirms each payout.', 'bKash, Nagad, Rocket বা Upay-তে টাকা পাঠান। প্রতিটি পেমেন্ট অ্যাডমিন নিশ্চিত করে।'] }
  ];
  function renderOnboard() {
    $('#obSlides').innerHTML = OB.map((s, i) => `<div class="ob-slide" style="display:${i === state.obIndex ? 'block' : 'none'}">
      <div class="ob-ic" data-icon="${s.icon}"></div><h2>${esc(tx(s.t[0], s.t[1]))}</h2><p>${esc(tx(s.d[0], s.d[1]))}</p></div>`).join('');
    $('#obDots').innerHTML = OB.map((_, i) => `<i class="${i === state.obIndex ? 'on' : ''}"></i>`).join('');
    $('#obNext').textContent = state.obIndex === OB.length - 1 ? tx('Get started','শুরু করুন') : tx('Next','পরবর্তী');
    $('#obSkip').textContent = tx('Skip','এড়িয়ে যান');
    paint($('#onboard'));
  }
  function finishOnboard() { state.onboarded = true; store.set('onboarded', true); $('#onboard').hidden = true; routeAfterSplash(); }
  function renderAuth() {
    const reg = state.authMode === 'register';
    $('#authTitle').textContent = reg ? 'Create account' : 'Login';
    $('#authSub').textContent = reg ? 'Join and start earning' : 'Continue with your phone number';
    $('#authSwitch').textContent = reg ? 'Already have an account? Login' : 'New here? Create account';
    $('#authForm').innerHTML = `${reg ? `<label class="field"><span>Full name</span><input id="aName"></label>` : ''}
      <label class="field"><span>Phone number</span><input id="aPhone" inputmode="numeric" maxlength="11"></label>
      <label class="field"><span>Password</span><input id="aPass" type="password"></label>
      ${reg ? `<label class="field"><span>Referral code (optional)</span><input id="aRef" maxlength="8"></label>` : ''}
      <p class="err" id="aErr"></p><button class="btn-glow wide" id="aGo">${reg ? 'Create account' : 'Login'}</button>`;
    $('#aGo').onclick = () => {
      try {
        const phone = $('#aPhone').value.trim(), pass = $('#aPass').value;
        if (reg) { S.register(($('#aName').value.trim() || 'User'), phone, pass, $('#aRef').value.trim() || null); }
        S.login(phone, pass);
        $('#auth').hidden = true; document.body.classList.remove('no-chrome'); show('home', { push: false });
      } catch (e) { $('#aErr').textContent = errMsg(e); }
    };
  }
  function routeAfterSplash() {
    const chrome = v => document.body.classList.toggle('no-chrome', v);
    if (!state.onboarded) { chrome(true); state.obIndex = 0; renderOnboard(); $('#onboard').hidden = false; return; }
    if (!me()) { chrome(true); $('#auth').hidden = false; renderAuth(); return; }
    chrome(false); show('home', { push: false });
  }

  /* ---------- admin gate (password required; only a hash is stored in code) ---------- */
  const ADMIN_HASH = '81709fa23160666f9f6c17f8ebaca9792ea4c0e70d047857fa6f16631d37c945';
  async function sha256(text) {
    const buf = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(text));
    return Array.from(new Uint8Array(buf), b => b.toString(16).padStart(2, '0')).join('');
  }
  function openAdminGate() {
    if (sessionStorage.getItem('tse_admin') === '1') return show('admin');
    openSheet(`<h3>${tx('Admin Panel','অ্যাডমিন প্যানেল')}</h3><p class="muted">${tx('Enter admin password to continue.','চালিয়ে যেতে অ্যাডমিন পাসওয়ার্ড দিন।')}</p>
      <label class="field"><span>${tx('Password','পাসওয়ার্ড')}</span><input id="admPass" type="password" autocomplete="off"></label>
      <p class="err" id="admErr"></p>
      <div class="row2"><button class="btn-ghost" data-close>${tx('Cancel','বাতিল')}</button><button class="btn-glow" id="admGo">${tx('Open','খুলুন')}</button></div>`);
    setTimeout(() => $('#admPass') && $('#admPass').focus(), 60);
    const go = async () => {
      const val = $('#admPass').value;
      if (!val) { $('#admErr').textContent = tx('Password is required','পাসওয়ার্ড দিন'); return; }
      if (!(window.crypto && crypto.subtle)) { $('#admErr').textContent = tx('Secure mode needed','নিরাপদ মোড প্রয়োজন'); return; }
      const h = await sha256(val);
      if (h === ADMIN_HASH) { sessionStorage.setItem('tse_admin', '1'); closeSheet(); show('admin'); }
      else { $('#admErr').textContent = tx('Wrong password','ভুল পাসওয়ার্ড'); $('#admPass').value = ''; }
    };
    $('#admGo').onclick = go;
    $('#admPass').addEventListener('keydown', e => { if (e.key === 'Enter') go(); });
  }
  function renderAdmin() {
    if (sessionStorage.getItem('tse_admin') !== '1') { setScreen('admin', ''); return; }
    setScreen('admin', `<div class="admin-bar">
        <button class="btn-ghost" data-act="admin-lock">${tx('Lock admin','অ্যাডমিন লক')}</button>
        <button class="btn-ghost" data-act="admin-reset">${tx('Reset demo data','ডেমো ডেটা রিসেট')}</button></div>
      <div id="audit"></div><div class="kpis" id="kpis"></div><div class="tabs" id="tabs"></div><div id="body"></div>`);
    window.AdminUI && AdminUI.render();
  }

  function refresh() { const c = current(); if (c) render(c); setTop(c || 'home'); paint($('#content')); }

  /* ---------- events ---------- */
  document.addEventListener('click', e => {
    const t = e.target;
    const tab = t.closest('[data-tab]'); if (tab) { stack = []; return show(tab.dataset.tab, { push: false }); }
    const go = t.closest('[data-go]');
    if (go) { if (go.dataset.cat) state.marketCat = go.dataset.cat; if (go.dataset.go === 'market') state.marketCat = go.dataset.cat || 'all'; return show(go.dataset.go); }
    const close = t.closest('[data-close]'); if (close) return closeSheet();
    if (t.id === 'sheetModal') return closeSheet();
    const act = t.closest('[data-act]');
    if (act) {
      const a = act.dataset.act;
      if (a === 'back') return back();
      if (a === 'profile') return show('profile');
      if (a === 'notif') return show('notifications');
      if (a === 'deposit') return openDeposit();
      if (a === 'withdraw') return openWithdraw();
      if (a === 'kyc') return openKyc();
      if (a === 'theme') { state.theme = state.theme === 'light' ? 'dark' : 'light'; store.set('theme', state.theme); document.documentElement.dataset.theme = state.theme; return refresh(); }
      if (a === 'lang') { state.lang = state.lang === 'bn' ? 'en' : 'bn'; store.set('lang', state.lang); applyLang(); return refresh(); }
      if (a === 'admin') return openAdminGate();
      if (a === 'admin-lock') { sessionStorage.removeItem('tse_admin'); setScreen('admin', ''); toast(tx('Admin locked','অ্যাডমিন লক হয়েছে')); return show('profile', { push: false }); }
      if (a === 'admin-reset') { if (confirm(tx('Reset all demo data?','সব ডেমো ডেটা রিসেট করবেন?'))) { AdminUI.resetData(); } return; }
      if (a === 'logout') { sessionStorage.removeItem('tse_admin'); S.logout(); stack = []; document.body.classList.add('no-chrome'); $('#auth').hidden = false; renderAuth(); return; }
    }
    const mc = t.closest('[data-mcat]'); if (mc) { state.marketCat = mc.dataset.mcat; return refresh(); }
    const jc = t.closest('[data-jcat]'); if (jc) { state.jobCat = jc.dataset.jcat; return refresh(); }
    const buy = t.closest('[data-buy]'); if (buy) return openBuy(buy.dataset.buy);
    const job = t.closest('[data-job]'); if (job && !job.disabled) return openApply(job.dataset.job);
    const od = t.closest('[data-order]'); if (od) { state.orderId = od.dataset.order; return show('order'); }
    const dv = t.closest('[data-deliver]');
    if (dv) { try { S.orderDelivered(dv.dataset.deliver); toast(T('deposited')); refresh(); } catch (e) { toast(errMsg(e)); } return; }
    const cf = t.closest('[data-confirm]');
    if (cf) { try { S.orderRelease(cf.dataset.confirm); toast(T('deposited')); refresh(); } catch (e) { toast(errMsg(e)); } return; }
    const rt = t.closest('[data-rate]');
    if (rt) { const [id, n] = rt.dataset.rate.split(':'); try { S.orderRate(id, +n); toast(T('rated')); refresh(); } catch (e) { toast(errMsg(e)); } return; }
  });
  $('#obNext').addEventListener('click', () => { if (state.obIndex < OB.length - 1) { state.obIndex++; renderOnboard(); } else finishOnboard(); });
  $('#obSkip').addEventListener('click', finishOnboard);
  $('#authSwitch').addEventListener('click', () => { state.authMode = state.authMode === 'login' ? 'register' : 'login'; renderAuth(); });
  $('#topLeft').addEventListener('click', () => { if ($('#topLeft').dataset.act === 'back') back(); else show('profile'); });

  function applyLang() {
    document.documentElement.lang = state.lang === 'bn' ? 'bn' : 'en';
    document.body.classList.toggle('bn', state.lang === 'bn');
    $$('.nav-btn span:last-child').forEach((sp, i) => { sp.textContent = [['Home','হোম'],['Jobs','কাজ'],['Market','মার্কেট'],['Wallet','ওয়ালেট'],['Profile','প্রোফাইল']][i][state.lang === 'bn' ? 1 : 0]; });
  }

  function init() {
    S.load(); applyLang();
    document.documentElement.dataset.theme = state.theme;
    paint(document);
    setTimeout(() => { $('#splash').classList.add('hide'); routeAfterSplash(); }, 2600);
  }
  init();
})();
