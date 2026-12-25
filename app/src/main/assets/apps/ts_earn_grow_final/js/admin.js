/* Admin panel — lives inside the app. Opened only after the password check in app.js. */
(() => {
  'use strict';
  const S = window.TSE;
  const $ = s => document.querySelector(s);
  const esc = s => String(s == null ? '' : s).replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  const fmt = p => '৳ ' + (p / 100).toLocaleString('en-US', { maximumFractionDigits: 2 });
  const userName = id => (S.userById(id) || { name: id }).name;
  const TABS = [['listings','Listings'],['deposits','Deposits'],['orders','Orders'],['withdrawals','Withdrawals'],['jobs','Jobs'],['ledger','Ledger'],['users','Users']];
  let tab = 'listings';
  let flash = '';

  function table(head, rows) {
    if (!rows.length) return `<div class="empty">Nothing here.</div>`;
    return `<div class="tblwrap"><table><thead><tr>${head.map(h => `<th>${h}</th>`).join('')}</tr></thead><tbody>${rows.join('')}</tbody></table></div>`;
  }
  const btns = list => `<div class="act-btns">${list.join('')}</div>`;

  function kpis() {
    const db = S.db(), a = S.audit();
    const cards = [['Users', db.users.length], ['In escrow', fmt(a.escrow)], ['Fees earned', fmt(a.fee)],
      ['Job fund left', fmt(S.balance('job_fund'))], ['Pending listings', db.listings.filter(l => l.status === 'pending').length], ['Pending withdrawals', db.withdrawals.filter(w => w.status === 'pending').length]];
    $('#kpis').innerHTML = cards.map(([k, v]) => `<div class="kpi"><small>${esc(k)}</small><b>${esc(v)}</b></div>`).join('');
    const a2 = S.audit();
    $('#audit').innerHTML = `<div class="audit ${a2.balanced ? 'ok' : 'bad'}"><b>${a2.balanced ? '✔ Ledger balanced' : '✖ Ledger mismatch'}</b>
      <span class="muted">${a2.transactions} transaction(s)</span></div>${flash ? `<div class="note">${esc(flash)}</div>` : ''}`;
  }
  function tabsHTML() { $('#tabs').innerHTML = TABS.map(([k, l]) => `<button data-atab="${k}" class="${k === tab ? 'on' : ''}">${l}</button>`).join(''); }

  function listingsTab() {
    const rows = S.db().listings.map(l => `<tr><td>${esc(l.title)}</td><td>${esc(l.kind)}</td><td>${esc(userName(l.seller))}</td>
      <td class="num">${fmt(l.price)}</td><td>${esc(l.delivery)}</td><td>${esc(l.status)}</td>
      <td>${l.status === 'pending' ? btns([`<button data-a="lapp" data-id="${l.id}">Approve</button>`, `<button class="bad" data-a="lrej" data-id="${l.id}">Reject</button>`]) : '—'}</td></tr>`);
    return `<p class="note">Only approved listings are visible to buyers. Check each item first.</p>` + table(['Title','Type','Seller','Price','Delivery','Status','Action'], rows);
  }
  function depositsTab() {
    const rows = S.db().deposits.map(d => `<tr><td>${esc(userName(d.uid))}</td><td class="num">${fmt(d.amt)}</td><td>${esc(d.status)}</td>
      <td>${d.status === 'awaiting_gateway' ? btns([`<button data-a="dep" data-id="${d.id}">Gateway confirmed</button>`]) : '—'}</td></tr>`);
    return table(['User','Amount','Status','Action'], rows);
  }
  function ordersTab() {
    const rows = S.db().orders.map(o => {
      let a = '';
      if (o.status === 'awaiting_payment') a = `<button data-a="pay" data-id="${o.id}">Hold in escrow</button>`;
      if (o.status === 'delivered') a = `<button data-a="release" data-id="${o.id}">Release</button><button class="bad" data-a="refund" data-id="${o.id}">Refund</button>`;
      if (o.status === 'escrow_held') a = `<button class="bad" data-a="refund" data-id="${o.id}">Refund</button>`;
      return `<tr><td>${esc(o.title)}</td><td>${esc(userName(o.buyer))}</td><td>${esc(userName(o.seller))}</td><td class="num">${fmt(o.amt)}</td><td class="num">${fmt(S.fee(o.amt))}</td><td>${esc(o.status)}</td><td>${btns([a || '—'])}</td></tr>`;
    });
    return `<p class="note">Buyer pays gateway → escrow → seller delivers → release (seller gets price − fee).</p>` + table(['Item','Buyer','Seller','Amount','Fee','Status','Action'], rows);
  }
  function withdrawalsTab() {
    const rows = S.db().withdrawals.map(w => `<tr><td>${esc(userName(w.uid))}</td><td class="num">${fmt(w.amt)}</td><td>${esc(w.method)}</td><td>${esc(w.status)}</td>
      <td>${w.status === 'pending' ? btns([`<button data-a="wpaid" data-id="${w.id}">Sent via ${esc(w.method)}</button>`, `<button class="bad" data-a="wrej" data-id="${w.id}">Reject</button>`]) : '—'}</td></tr>`);
    return `<p class="note">Send money from your bKash/Nagad business account first, then press "Sent".</p>` + table(['User','Amount','Method','Status','Action'], rows);
  }
  function jobsTab() {
    const rows = S.db().submissions.map(s => `<tr><td>${esc(s.title)}</td><td>${esc(userName(s.uid))}</td><td class="num">${fmt(s.amt)}</td><td>${esc(s.proof)}</td><td>${esc(s.status)}</td>
      <td>${s.status === 'submitted' ? btns([`<button data-a="japp" data-id="${s.id}">Approve</button>`, `<button class="bad" data-a="jrej" data-id="${s.id}">Reject</button>`]) : '—'}</td></tr>`);
    return table(['Job','Worker','Pay','Proof','Status','Action'], rows);
  }
  function ledgerTab() {
    const rows = S.db().ledger.slice().reverse().slice(0, 120).map(t => `<tr><td>${new Date(t.ts).toLocaleString()}</td><td>${esc(t.kind)}</td><td>${esc(t.ref)}</td>
      <td>${t.lines.map(l => `${esc(l.acc)} ${l.amt >= 0 ? '+' : '−'}${fmt(Math.abs(l.amt))}`).join('<br>')}</td></tr>`);
    return table(['When','Type','Ref','Lines (double-entry)'], rows);
  }
  function usersTab() {
    const rows = S.db().users.map(u => `<tr><td>${esc(u.name)}</td><td>${esc(u.phone)}</td><td>${esc(u.role)}</td><td class="num">${fmt(S.available(u.id))}</td><td class="num">${fmt(S.pending(u.id))}</td></tr>`);
    return table(['Name','Phone','Role','Available','Pending'], rows);
  }

  function render() {
    kpis(); tabsHTML();
    const map = { listings: listingsTab, deposits: depositsTab, orders: ordersTab, withdrawals: withdrawalsTab, jobs: jobsTab, ledger: ledgerTab, users: usersTab };
    $('#body').innerHTML = map[tab]();
  }

  function act(a, id) {
    const run = (fn, msg) => { try { fn(); S.save(); flash = msg; } catch (e) { flash = '⚠ ' + e.message; } render(); };
    if (a === 'lapp') return run(() => S.approveListing(id), 'Listing approved and live');
    if (a === 'lrej') return run(() => S.rejectListing(id), 'Listing rejected');
    if (a === 'dep') return run(() => S.gatewayDepositPaid(id), 'Deposit credited');
    if (a === 'pay') return run(() => S.orderPaid(id), 'Payment held in escrow');
    if (a === 'release') return run(() => S.orderRelease(id), 'Released to seller balance');
    if (a === 'refund') return run(() => S.orderRefund(id), 'Refunded to buyer');
    if (a === 'wpaid') return run(() => S.payWithdraw(id), 'Payout recorded as sent');
    if (a === 'wrej') return run(() => S.rejectWithdraw(id), 'Withdrawal rejected, balance restored');
    if (a === 'japp') return run(() => S.approveSubmission(id), 'Job approved and paid');
    if (a === 'jrej') return run(() => S.rejectSubmission(id), 'Submission rejected');
  }

  document.addEventListener('click', e => {
    const t = e.target.closest('[data-atab]'); if (t) { tab = t.dataset.atab; flash = ''; return render(); }
    const b = e.target.closest('[data-a]'); if (b && $('#admin').classList.contains('active')) return act(b.dataset.a, b.dataset.id);
  });

  window.AdminUI = {
    render: () => { S.load(); render(); },
    resetData: () => { S.reset(); flash = 'Demo data reset'; render(); }
  };
})();
