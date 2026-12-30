// Shared helpers: API calls, header, modal, router
const $ = (s) => document.querySelector(s), app = $('#app');
const esc = (s) => String(s ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const IC = { bell: 'M18 8a6 6 0 0 0-12 0c0 7-3 9-3 9h18s-3-2-3-9|M13.7 21a2 2 0 0 1-3.4 0', book: 'M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z', grid: 'M3 3h7v7H3z|M14 3h7v7h-7z|M14 14h7v7h-7z|M3 14h7v7H3z', cal: 'M3 4h18v18H3z|M16 2v4M8 2v4M3 10h18', user: 'M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2|M12 3a4 4 0 1 0 0 8 4 4 0 0 0 0-8z', lock: 'M3 11h18v11H3z|M7 11V7a5 5 0 0 1 10 0v4', out: 'M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4|M16 17l5-5-5-5M21 12H9', arr: 'M5 12h14M12 5l7 7-7 7', back: 'M19 12H5M12 19l-7-7 7-7', clock: 'M12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20z|M12 6v6l4 2', info: 'M12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20z|M12 16v-4M12 8h.01', pin: 'M21 10c0 7-9 13-9 13S3 17 3 10a9 9 0 0 1 18 0z|M12 7a3 3 0 1 0 0 6 3 3 0 0 0 0-6z', tick: 'M20 6L9 17l-5-5' };
const I = (k, s = 17) => `<svg width="${s}" height="${s}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">${IC[k].split('|').map((d) => `<path d="${d}"/>`).join('')}</svg>`;
const MODE = { FaceToFace: 'Face-to-Face', Online: 'Online' };
// MODIFICATION 3 (Consultation Type): Online shows a link to click, Face-to-Face shows the location
function meetInfo(b) {
  if (!b.note) return '';
  if (b.mode === 'FaceToFace') return `<div class="note">${I('pin', 15)}<span><b>Location:</b> ${esc(b.note)}</span></div>`;
  const link = /^https?:\/\//.test(b.note) ? `<a href="${esc(b.note)}" target="_blank" rel="noopener">${esc(b.note)}</a>` : esc(b.note);
  return `<div class="note">${I('arr', 15)}<span><b>Meeting link:</b> ${link}</span></div>`;
}
const COL = { All: '#1b3382', Pending: '#c08a00', Approved: '#15803d', Rejected: '#b42318', Completed: '#2f5bd2', Cancelled: '#6b7280' };
const pill = (s) => `<span class="pill ${s}">${s}</span>`;
// MODIFICATION 1 (Consultation Status): progress line on every booking, e.g. Pending > Approved > Completed
function steps(status) {
  let list = ['Pending', 'Approved', 'Completed'];
  if (status === 'Rejected') list = ['Pending', 'Rejected'];
  if (status === 'Cancelled') list = ['Cancelled'];
  const now = list.indexOf(status);
  return `<div class="steps">${list.map((s, i) => `<span class="${i <= now ? 'done ' + s : ''}">${s}</span>`).join('<i></i>')}</div>`;
}
const fmtDate = (d) => new Date(d + 'T00:00').toLocaleDateString('en-GB', { weekday: 'short', day: '2-digit', month: 'short', year: 'numeric' });
const t12 = (t) => { const h = +t.slice(0, 2); return String(h % 12 || 12).padStart(2, '0') + t.slice(2); };
const ap = (t) => +t.slice(0, 2) >= 12 ? 'PM' : 'AM', time12 = (t) => `${t12(t)} ${ap(t)}`;
const range = (a, b) => ap(a) === ap(b) ? `${t12(a)}–${time12(b)}` : `${time12(a)}–${time12(b)}`;
let me = null, filter = 'All', cur = {};

// MODIFICATION 4 (Improve an Existing Function): search and date filter for the consultation list.
// Used by My Bookings (student) and Booking Requests (lecturer).
let find = { text: '', from: '', to: '' };
function findBar(hint) {
  return `<div class="card find"><div><label for="ft">Search</label><input id="ft" placeholder="${hint}" value="${esc(find.text)}"></div><div><label for="ff">From date</label><input id="ff" type="date" value="${find.from}"></div><div><label for="fd">To date</label><input id="fd" type="date" value="${find.to}"></div><button type="button" id="fc">Clear</button></div>`;
}
// Call show() again every time the user types or changes a date
function onFind(show) {
  const read = () => { find = { text: $('#ft').value, from: $('#ff').value, to: $('#fd').value }; show(); };
  $('#ft').oninput = read; $('#ff').onchange = read; $('#fd').onchange = read;
  $('#fc').onclick = () => { $('#ft').value = $('#ff').value = $('#fd').value = ''; read(); };
}
// true if the booking has every search word and its date is in the chosen range
function matchFind(b) {
  const all = [b.subject, b.subjectName, b.lecturerName, b.studentName, b.student, b.topic].join(' ').toLowerCase();
  const words = find.text.toLowerCase().split(' ').filter((w) => w);
  return words.every((w) => all.includes(w)) && (!find.from || b.date >= find.from) && (!find.to || b.date <= find.to);
}
// Message when nothing is found, or when the dates are the wrong way round
function findEmpty(none) {
  if (find.from && find.to && find.from > find.to) return alertBox('"From date" must be before "To date".');
  return `<div class="card mut">${find.text || find.from || find.to ? 'No bookings match your search.' : none}</div>`;
}

// The session has ended (30 minutes without activity, or the server was restarted)
function sessionEnded(msg) { me = null; loginView(msg.includes('inactivity') ? msg : 'Session expired. Please log in again.'); }

async function api(path, method = 'GET', body) {
  let r, j;
  try {
    r = await fetch('/api' + path, { method, headers: { 'Content-Type': 'application/json' }, body: body ? JSON.stringify(body) : undefined });
    j = await r.json();
  } catch (e) { throw new Error('Cannot reach the server. Run src/Main.java again, then open http://localhost:3000 (not Live Server).'); }
  if (r.status === 401 && me) sessionEnded(j.error);
  if (!r.ok) throw new Error(j.error || 'Something went wrong.');
  return j;
}
const alertBox = (m, c = '') => `<div class="err ${c}" role="alert">${I(c ? 'tick' : 'info')}<span>${esc(m)}</span></div>`;
const brand = `<div class="brand"><div class="mark">${I('book', 22)}</div><div><b>Consult</b><small>UUM STUDENT SERVICES</small></div></div>`;
function topbar(active) {
  loadNotes();
  if (!me) { $('#hd').innerHTML = `${brand}<span class="sp"></span><span class="row" style="color:var(--navy);font-weight:600">${I('lock')} Student Portal access</span>`; return; }
  const tabs = me.role === 'student' ? [['dash', 'grid', 'Dashboard'], ['bookings', 'cal', 'My Bookings']] : [['slots', 'cal', 'My Slots'], ['requests', 'grid', 'Booking Requests']];
  $('#hd').innerHTML = `${brand}<nav>${tabs.map(([k, i, t]) => `<a data-a="go" data-v="${k}" class="${active === k ? 'on' : ''}">${I(i, 16)} ${t}</a>`).join('')}</nav><span class="sp"></span><div id="nw"><button id="nb" data-a="notes">${noteButton()}</button></div><span class="chip"><span class="av">${I('user', 16)}</span>${esc(me.name)}</span><button data-a="logout">Logout ${I('out', 16)}</button>`;
}
function ask({ title, msg = '', label, ok = 'Confirm', keep = 'Keep', danger, input }) {
  return new Promise((res) => {
    const d = document.createElement('div'); d.className = 'ov';
    d.innerHTML = `<div class="modal" role="dialog"><h2>${title}</h2><p class="mut">${msg}</p>${input ? `<label for="mi">${label}</label><input id="mi">` : ''}<div class="row end" style="margin-top:18px"><button id="mc">${keep}</button><button id="mo" class="${danger ? 'd2' : 'p'}">${ok}</button></div></div>`;
    document.body.append(d); const mi = d.querySelector('#mi'); if (mi) mi.focus();
    d.querySelector('#mc').onclick = () => { d.remove(); res(null); };
    d.querySelector('#mo').onclick = () => { const v = mi ? mi.value.trim() : 'yes'; d.remove(); res(v); };
  });
}
async function go(view, arg) {
  try { if (!me) me = await api('/me'); await ({ dash, subjectSlots, bookings, slots, requests }[view])(arg); }
  catch (e) { if (me) app.innerHTML = alertBox(e.message); else if (!$('#lf')) loginView(); }
}

