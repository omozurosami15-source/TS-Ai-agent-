/* TS Earn & Grow — ledger, escrow, listings, referral. Money = integer paisa (৳1 = 100).
   Every transaction must sum to zero. Production: the same rules run on the server. */
(() => {
  'use strict';
  const KEY = 'tse_db_v2';
  const FEE_PCT = 10;          // platform fee on every paid order
  const REF_SHARE = 20;        // referrer gets 20% of the platform fee (only from real sales)
  const MIN_WITHDRAW = 10000;  // ৳100
  const uid = () => Math.random().toString(36).slice(2, 9) + Date.now().toString(36);

  const CATS = [
    { key: 'website', en: 'Websites', bn: 'ওয়েবসাইট', icon: 'webapp' },
    { key: 'app', en: 'Apps', bn: 'অ্যাপ', icon: 'android' },
    { key: 'source', en: 'Source Code', bn: 'সোর্স কোড', icon: 'srccode' },
    { key: 'script', en: 'Scripts', bn: 'স্ক্রিপ্ট', icon: 'srccode' },
    { key: 'theme', en: 'Themes', bn: 'থিম', icon: 'uidesign' },
    { key: 'video', en: 'Videos', bn: 'ভিডিও', icon: 'premium' },
    { key: 'course', en: 'Courses', bn: 'কোর্স', icon: 'support' },
    { key: 'product', en: 'Products', bn: 'পণ্য', icon: 'products' },
    { key: 'service', en: 'Services', bn: 'সার্ভিস', icon: 'services' }
  ];

  const seed = () => ({
    users: [
      { id: 'u1', name: 'Malek Miah', phone: '01700000001', pass: '1234', role: 'Worker', code: 'MALEK1', referredBy: null },
      { id: 'u2', name: 'Demo Seller', phone: '01700000002', pass: '1234', role: 'Seller', code: 'SELL22', referredBy: null },
      { id: 'u3', name: 'Affiliate Partner', phone: '01700000003', pass: '1234', role: 'Affiliate', code: 'AFF333', referredBy: null }
    ],
    session: null,
    ledger: [{ id: 'seed1', ts: Date.now(), ref: 'Job fund', kind: 'fund', lines: [{ acc: 'gateway', amt: -1000000 }, { acc: 'job_fund', amt: 1000000 }] }],
    orders: [], deposits: [], withdrawals: [], submissions: [], notifs: [],
    jobs: [
      { id: 'j1', cat: 'data', title: 'Data Entry Job', titleBn: 'ডাটা এন্ট্রি', reward: 15000, desc: 'Type data from text files into a sheet.', descBn: 'টেক্সট ফাইল থেকে শিটে ডাটা লিখুন।' },
      { id: 'j2', cat: 'image', title: 'Image Tagging', titleBn: 'ছবি ট্যাগিং', reward: 10000, desc: 'Tag objects in product images.', descBn: 'প্রোডাক্ট ছবিতে বস্তু ট্যাগ করুন।' },
      { id: 'j3', cat: 'research', title: 'Research Work', titleBn: 'রিসার্চ ওয়ার্ক', reward: 20000, desc: 'Collect and summarise public data.', descBn: 'তথ্য সংগ্রহ ও সারসংক্ষেপ লিখুন।' },
      { id: 'j4', cat: 'video', title: 'Video Editing', titleBn: 'ভিডিও এডিটিং', reward: 30000, desc: 'Cut and caption a short video.', descBn: 'ছোট ভিডিও কেটে ক্যাপশন দিন।' }
    ],
    listings: [
      { id: 'l1', kind: 'website', title: 'Website Script', titleBn: 'ওয়েবসাইট স্ক্রিপ্ট', price: 100000, seller: 'u2', status: 'active', delivery: 'digital', rating: 4.8, desc: 'Full PHP website script with admin panel.', descBn: 'অ্যাডমিন প্যানেলসহ PHP ওয়েবসাইট স্ক্রিপ্ট।' },
      { id: 'l2', kind: 'theme', title: 'WordPress Theme', titleBn: 'ওয়ার্ডপ্রেস থিম', price: 80000, seller: 'u2', status: 'active', delivery: 'digital', rating: 4.7, desc: 'Responsive business theme.', descBn: 'রেসপন্সিভ বিজনেস থিম।' },
      { id: 'l3', kind: 'app', title: 'Android App Source', titleBn: 'অ্যান্ড্রয়েড অ্যাপ সোর্স', price: 150000, seller: 'u2', status: 'active', delivery: 'digital', rating: 4.9, desc: 'Kotlin source with Firebase.', descBn: 'Firebase সহ Kotlin সোর্স।' },
      { id: 'l4', kind: 'product', title: 'Graphics Pack', titleBn: 'গ্রাফিক্স প্যাক', price: 50000, seller: 'u2', status: 'active', delivery: 'digital', rating: 4.6, desc: '500 social media templates.', descBn: '৫০০টি সোশ্যাল মিডিয়া টেমপ্লেট।' },
      { id: 'l5', kind: 'course', title: 'Web Development Course', titleBn: 'ওয়েব ডেভেলপমেন্ট কোর্স', price: 100000, seller: 'u2', status: 'active', delivery: 'digital', rating: 4.8, desc: '40 lessons from zero to PHP.', descBn: 'শূন্য থেকে PHP পর্যন্ত ৪০ পাঠ।' },
      { id: 'l6', kind: 'video', title: 'Digital Marketing Video', titleBn: 'ডিজিটাল মার্কেটিং ভিডিও', price: 80000, seller: 'u2', status: 'active', delivery: 'digital', rating: 4.7, desc: 'Practical video series.', descBn: 'ব্যবহারিক ভিডিও সিরিজ।' },
      { id: 'l7', kind: 'service', title: 'Logo Design', titleBn: 'লোগো ডিজাইন', price: 150000, seller: 'u2', status: 'active', delivery: 'service', rating: 4.9, desc: 'Custom logo with 3 revisions.', descBn: '৩ বার সংশোধনসহ কাস্টম লোগো।' },
      { id: 'l8', kind: 'product', title: 'Bluetooth Speaker', titleBn: 'ব্লুটুথ স্পিকার', price: 250000, seller: 'u2', status: 'active', delivery: 'physical', rating: 4.5, desc: 'Physical product, shipped by seller.', descBn: 'ফিজিক্যাল পণ্য, বিক্রেতা পাঠাবেন।' }
    ]
  });

  let db;
  function load() {
    try { db = JSON.parse(localStorage.getItem(KEY)) || seed(); } catch { db = seed(); }
    return db;
  }
  const save = () => localStorage.setItem(KEY, JSON.stringify(db));
  function reset() { localStorage.removeItem(KEY); db = seed(); save(); }

  /* ---------- double-entry core ---------- */
  function post(lines, ref, kind) {
    if (lines.reduce((s, l) => s + l.amt, 0) !== 0) throw new Error('Unbalanced transaction');
    if (lines.some(l => !Number.isInteger(l.amt))) throw new Error('Money must be integer paisa');
    db.ledger.push({ id: uid(), ts: Date.now(), ref, kind, lines });
  }
  function balance(acc) { let s = 0; db.ledger.forEach(t => t.lines.forEach(l => { if (l.acc === acc) s += l.amt; })); return s; }
  const availAcc = id => 'u:' + id + ':avail';
  const available = id => balance(availAcc(id));
  const fee = amt => Math.round(amt * FEE_PCT / 100);
  const refShare = platformFee => Math.floor(platformFee * REF_SHARE / 100);
  function sumKind(id, kinds) {
    let s = 0;
    db.ledger.forEach(t => { if (kinds.includes(t.kind)) t.lines.forEach(l => { if (l.acc === availAcc(id) && l.amt > 0) s += l.amt; }); });
    return s;
  }
  const earned = id => sumKind(id, ['earn']);
  const referralEarned = id => db.orders.filter(o => o.referrer === id).reduce((s, o) => s + (o.refAmt || 0), 0);
  const withdrawn = id => db.withdrawals.filter(w => w.uid === id && w.status === 'paid').reduce((s, w) => s + w.amt, 0);
  function pending(id) {
    const o = db.orders.filter(x => x.seller === id && (x.status === 'escrow_held' || x.status === 'delivered'))
      .reduce((s, x) => s + (x.amt - fee(x.amt)), 0);
    const j = db.submissions.filter(s => s.uid === id && s.status === 'submitted').reduce((s, x) => s + x.amt, 0);
    return o + j;
  }
  const notify = (u, en, bn) => db.notifs.unshift({ id: uid(), uid: u, ts: Date.now(), en, bn, read: false });
  const userById = id => db.users.find(u => u.id === id);
  const activeListings = () => db.listings.filter(l => l.status === 'active');

  /* ---------- accounts ---------- */
  function register(name, phone, pass, refCode) {
    if (db.users.some(u => u.phone === phone)) throw new Error('phone_exists');
    const referrer = refCode ? db.users.find(u => u.code === refCode.trim().toUpperCase()) : null;
    const u = { id: uid(), name, phone, pass, role: 'Worker', code: uid().slice(0, 6).toUpperCase(), referredBy: referrer ? referrer.id : null };
    db.users.push(u); notify(u.id, 'Welcome to TS Earn & Grow', 'TS Earn & Grow-এ স্বাগতম'); save(); return u;
  }
  function login(phone, pass) {
    const u = db.users.find(x => x.phone === phone && x.pass === pass);
    if (!u) throw new Error('bad_login');
    db.session = u.id; save(); return u;
  }
  function logout() { db.session = null; save(); }

  /* ---------- deposits (automatic gateway) ---------- */
  function requestDeposit(uidv, amt) {
    if (!(amt >= 1000)) throw new Error('min_deposit');
    const d = { id: uid(), uid: uidv, amt, status: 'awaiting_gateway', ts: Date.now() };
    db.deposits.unshift(d); save(); return d;
  }
  function gatewayDepositPaid(depId) {
    const d = db.deposits.find(x => x.id === depId);
    if (!d || d.status !== 'awaiting_gateway') throw new Error('bad_state');
    post([{ acc: 'gateway', amt: -d.amt }, { acc: availAcc(d.uid), amt: d.amt }], 'Deposit', 'deposit');
    d.status = 'credited'; notify(d.uid, 'Deposit credited', 'ডিপোজিট যোগ হয়েছে'); save();
  }

  /* ---------- listings (sell any product) ---------- */
  function createListing(sellerId, data) {
    if (!data.title || !(data.price >= 1000)) throw new Error('bad_listing');
    const l = { id: uid(), kind: data.kind, title: data.title, titleBn: data.titleBn || data.title, price: data.price,
      seller: sellerId, status: 'pending', delivery: data.delivery || 'digital', rating: 0, desc: data.desc || '', descBn: data.descBn || data.desc || '' };
    db.listings.unshift(l); notify(sellerId, 'Listing submitted for review', 'লিস্টিং যাচাইয়ের জন্য জমা হয়েছে'); save(); return l;
  }
  function approveListing(id) { const l = db.listings.find(x => x.id === id); if (!l || l.status !== 'pending') throw new Error('bad_state');
    l.status = 'active'; notify(l.seller, 'Your listing is live', 'আপনার লিস্টিং চালু হয়েছে'); save(); }
  function rejectListing(id) { const l = db.listings.find(x => x.id === id); if (!l || l.status !== 'pending') throw new Error('bad_state');
    l.status = 'rejected'; notify(l.seller, 'Listing rejected', 'লিস্টিং বাতিল হয়েছে'); save(); }

  /* ---------- marketplace escrow ---------- */
  function buy(buyerId, listingId) {
    const l = db.listings.find(x => x.id === listingId);
    if (!l || l.status !== 'active') throw new Error('no_listing');
    if (l.seller === buyerId) throw new Error('own_listing');
    const o = { id: uid(), buyer: buyerId, seller: l.seller, listingId, title: l.title, titleBn: l.titleBn, kind: l.kind,
      delivery: l.delivery, amt: l.price, status: 'awaiting_payment', ts: Date.now(), rating: 0 };
    db.orders.unshift(o); save(); return o;
  }
  function orderPaid(orderId) {
    const o = db.orders.find(x => x.id === orderId);
    if (!o || o.status !== 'awaiting_payment') throw new Error('bad_state');
    post([{ acc: 'gateway', amt: -o.amt }, { acc: 'escrow', amt: o.amt }], 'Order ' + o.id, 'pay_in');
    o.status = 'escrow_held';
    notify(o.buyer, 'Payment held safely', 'পেমেন্ট নিরাপদে জমা আছে');
    notify(o.seller, 'New order paid', 'নতুন অর্ডার পেমেন্ট হয়েছে'); save();
  }
  function orderDelivered(orderId) {
    const o = db.orders.find(x => x.id === orderId);
    if (!o || o.status !== 'escrow_held') throw new Error('bad_state');
    o.status = 'delivered';
    notify(o.buyer, o.delivery === 'physical' ? 'Shipped — confirm when received' : 'Delivered — please confirm', 'ডেলিভারি হয়েছে — নিশ্চিত করুন');
    save();
  }
  function orderRelease(orderId) {
    const o = db.orders.find(x => x.id === orderId);
    if (!o || o.status !== 'delivered') throw new Error('bad_state');
    const f = fee(o.amt);
    const buyer = userById(o.buyer);
    const ref = buyer && buyer.referredBy ? userById(buyer.referredBy) : null;
    const rs = ref ? refShare(f) : 0;
    const lines = [{ acc: 'escrow', amt: -o.amt }, { acc: availAcc(o.seller), amt: o.amt - f }, { acc: 'fee', amt: f - rs }];
    if (rs > 0) lines.push({ acc: availAcc(ref.id), amt: rs });
    post(lines, 'Release ' + o.id, 'earn');
    o.status = 'released'; o.referrer = ref ? ref.id : null; o.refAmt = rs;
    notify(o.seller, 'Earnings added to balance', 'আয় ব্যালেন্সে যোগ হয়েছে');
    if (ref) notify(ref.id, 'Referral commission earned', 'রেফারেল কমিশন পেয়েছেন');
    save();
  }
  function orderRate(orderId, stars) {
    const o = db.orders.find(x => x.id === orderId);
    if (!o || o.status !== 'released' || o.rating) throw new Error('bad_state');
    o.rating = Math.max(1, Math.min(5, stars));
    const l = db.listings.find(x => x.id === o.listingId);
    if (l) { const n = (l.ratingCount || 0) + 1; l.rating = Math.round(((l.rating || 0) * (n - 1) + o.rating) / n * 10) / 10; l.ratingCount = n; }
    save();
  }
  function orderRefund(orderId) {
    const o = db.orders.find(x => x.id === orderId);
    if (!o || (o.status !== 'escrow_held' && o.status !== 'delivered')) throw new Error('bad_state');
    post([{ acc: 'escrow', amt: -o.amt }, { acc: 'gateway', amt: o.amt }], 'Refund ' + o.id, 'refund');
    o.status = 'refunded'; notify(o.buyer, 'Refund processed', 'রিফান্ড প্রক্রিয়া হয়েছে'); save();
  }

  /* ---------- micro jobs ---------- */
  function submitJob(uidv, jobId, proof) {
    const j = db.jobs.find(x => x.id === jobId);
    if (!j) throw new Error('no_job');
    if (db.submissions.some(s => s.uid === uidv && s.jobId === jobId && s.status === 'submitted')) throw new Error('dup');
    const s = { id: uid(), uid: uidv, jobId, title: j.title, titleBn: j.titleBn, amt: j.reward, proof, status: 'submitted', ts: Date.now() };
    db.submissions.unshift(s); save(); return s;
  }
  function approveSubmission(id) {
    const s = db.submissions.find(x => x.id === id);
    if (!s || s.status !== 'submitted') throw new Error('bad_state');
    if (balance('job_fund') < s.amt) throw new Error('fund_low');
    post([{ acc: 'job_fund', amt: -s.amt }, { acc: availAcc(s.uid), amt: s.amt }], 'Job ' + s.title, 'earn');
    s.status = 'approved'; notify(s.uid, 'Job approved — paid to balance', 'কাজ অনুমোদিত — ব্যালেন্সে যোগ হয়েছে'); save();
  }
  function rejectSubmission(id) {
    const s = db.submissions.find(x => x.id === id);
    if (!s || s.status !== 'submitted') throw new Error('bad_state');
    s.status = 'rejected'; notify(s.uid, 'Submission rejected', 'জমা বাতিল হয়েছে'); save();
  }

  /* ---------- withdrawals (admin pays) ---------- */
  function requestWithdraw(uidv, amt, method) {
    if (amt < MIN_WITHDRAW) throw new Error('min_withdraw');
    if (available(uidv) < amt) throw new Error('insufficient');
    post([{ acc: availAcc(uidv), amt: -amt }, { acc: 'payout_hold', amt }], 'Withdraw request', 'withdraw');
    const w = { id: uid(), uid: uidv, amt, method, status: 'pending', ts: Date.now() };
    db.withdrawals.unshift(w); notify(uidv, 'Withdrawal requested', 'উত্তোলনের অনুরোধ জমা হয়েছে'); save(); return w;
  }
  function payWithdraw(id) {
    const w = db.withdrawals.find(x => x.id === id);
    if (!w || w.status !== 'pending') throw new Error('bad_state');
    post([{ acc: 'payout_hold', amt: -w.amt }, { acc: 'payout_out', amt: w.amt }], 'Payout ' + w.id, 'payout');
    w.status = 'paid'; notify(w.uid, 'Withdrawal sent', 'টাকা পাঠানো হয়েছে'); save();
  }
  function rejectWithdraw(id) {
    const w = db.withdrawals.find(x => x.id === id);
    if (!w || w.status !== 'pending') throw new Error('bad_state');
    post([{ acc: 'payout_hold', amt: -w.amt }, { acc: availAcc(w.uid), amt: w.amt }], 'Withdraw reversed', 'reverse');
    w.status = 'rejected'; notify(w.uid, 'Withdrawal rejected, balance restored', 'উত্তোলন বাতিল, ব্যালেন্স ফেরত'); save();
  }

  function audit() {
    const perTxn = db.ledger.every(t => t.lines.reduce((s, l) => s + l.amt, 0) === 0);
    const total = [...new Set(db.ledger.flatMap(t => t.lines.map(l => l.acc)))].reduce((s, a) => s + balance(a), 0);
    return { balanced: perTxn && total === 0, transactions: db.ledger.length, escrow: balance('escrow'), fee: balance('fee') };
  }

  window.TSE = {
    FEE_PCT, REF_SHARE, MIN_WITHDRAW, CATS, load, save, reset, db: () => db,
    balance, available, earned, referralEarned, withdrawn, pending, fee, refShare,
    register, login, logout, userById, activeListings,
    requestDeposit, gatewayDepositPaid, createListing, approveListing, rejectListing,
    buy, orderPaid, orderDelivered, orderRelease, orderRefund, orderRate,
    submitJob, approveSubmission, rejectSubmission, requestWithdraw, payWithdraw, rejectWithdraw, audit, notify
  };
  load();
})();
