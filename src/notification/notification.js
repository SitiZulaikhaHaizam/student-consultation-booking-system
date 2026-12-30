// ---------- notification button (student + lecturer) ----------
const NCOL = { New: 'Pending', Reminder: 'Booked' };
let notes = [], timer;

// Button in the top bar. The number shows how many notifications are new.
function noteButton() {
  const n = notes.filter((x) => !x.read).length;
  return `${I('bell', 16)} Notifications${n ? ` <span class="badge">${n}</span>` : ''}`;
}
// Get the list again every 15 seconds, so that a new notification appears without refreshing the page.
// This request does not count as activity. When the session has ended, the server answers 401 (automatic logout).
async function loadNotes() {
  clearTimeout(timer); if (!me) return;
  try {
    const user = me, r = await fetch('/api/notifications'), j = await r.json();
    if (me !== user) return;
    if (r.status === 401) { sessionEnded(j.error); return; }
    if (r.ok) { notes = j; const b = $('#nb'); if (b) b.innerHTML = noteButton(); if ($('#np')) showNotes(); }
  } catch (e) { /* server is not running: try again later */ }
  clearTimeout(timer); timer = setTimeout(loadNotes, 15000);
}
// The server sends the newest notification first
function showNotes() {
  $('#np').innerHTML = `<div class="nh">Notifications</div>${notes.map((n) => `<div class="ni ${n.read ? '' : 'new'}"><div class="row"><b class="sp1">${esc(n.title)}</b><span class="pill ${NCOL[n.type] || n.type}">${n.type}</span></div>
  <p class="msg">${esc(n.message)}</p><small class="mut">${fmtDate(n.created.slice(0, 10))}, ${time12(n.created.slice(11))}</small></div>`).join('') || '<div class="ni mut">No notifications yet.</div>'}`;
}
function closeNotes() { const p = $('#np'); if (p) p.remove(); }
async function toggleNotes() {
  if ($('#np')) return closeNotes();
  await loadNotes(); if (!me || $('#np')) return;
  const p = document.createElement('div'); p.id = 'np'; $('#nw').append(p); showNotes();
  await api('/notifications', 'POST');                       // opened, so all are read now
  notes.forEach((n) => n.read = true); $('#nb').innerHTML = noteButton();
}
