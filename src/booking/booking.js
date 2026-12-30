// ---------- booking: submit, view and cancel ----------
async function submitBook() {
  const members = [...document.querySelectorAll('#mrows .r')].map((r) => `${r.querySelector('.mn').value.trim()}, ${r.querySelector('.mm').value.trim()}`).filter((l) => !l.startsWith(',')).join('\n');
  try {
    const b = await api('/bookings', 'POST', { slot_id: cur.slot.id, group_mode: $('[name=gm]:checked').value, consultation_type: $('[name=cm]:checked').value, topic: $('#topic').value, members });
    topbar('dash');
    app.innerHTML = `<div style="max-width:560px;margin:20px auto;text-align:center"><div class="tile" style="margin:0 auto 12px;border-radius:50%;width:48px;height:48px;background:#dff5e7;color:#15703a">${I('tick', 24)}</div><h1>Request submitted</h1><p class="mut">Your consultation request has been sent to your lecturer for review.</p>
    <div class="card" style="text-align:left"><div class="row"><div class="sp1"><div class="eye">Booking statement</div><h2>Consultation request</h2></div>${pill('Pending')}</div><hr style="border:0;border-top:1px solid var(--line)">
    <div class="grid" style="grid-template-columns:1fr 1fr"><div><small class="mut">Subject</small><br><b>${esc(b.subject)} · ${esc(b.subjectName)}</b></div><div><small class="mut">Lecturer</small><br><b>${esc(b.lecturerName)}</b></div><div><small class="mut">Date</small><br><b>${fmtDate(b.date)}</b></div><div><small class="mut">Time (MYT)</small><br><b>${range(b.start, b.end)}</b></div><div><small class="mut">Session type</small><br><b>${b.type}</b></div><div><small class="mut">Consultation type</small><br><b>${MODE[b.mode]}</b></div></div>
    <div class="info" style="margin-top:14px">${I('info', 15)} Check My Bookings for approval and meeting details.</div></div>
    <div class="row" style="justify-content:center"><button data-a="go" data-v="dash">Back to dashboard</button><button class="p" data-a="go" data-v="bookings">View My Bookings ${I('arr', 15)}</button></div></div>`;
  } catch (e) { e.message.includes('no longer available') ? book(cur.slot.id, e.message) : $('#fe').innerHTML = alertBox(e.message); }
}
async function bookings() {
  topbar('bookings'); const all = await api('/bookings'); const sts = ['All', 'Pending', 'Approved', 'Rejected', 'Completed', 'Cancelled'];
  app.innerHTML = `<div class="eye">Consultation history</div><h1 style="margin:4px 0 6px">My Bookings</h1><p class="mut">Track consultation requests across all your subjects.</p><div class="two">
  <div><div class="card side" style="padding:10px">${sts.map((s) => `<button data-a="filter" data-v="${s}" class="${filter === s ? 'on' : ''}"><span><i class="dot" style="background:${COL[s]}"></i>${s === 'All' ? 'All bookings' : s}</span><span class="mut">${s === 'All' ? all.length : all.filter((b) => b.status === s).length}</span></button>`).join('')}</div>
  <div class="info" style="align-items:flex-start;flex-direction:column;gap:2px">${I('info', 15)}<b>Meeting details</b><span class="mut">The location or meeting link appears on approved bookings.</span></div></div>
  <div><h2 style="margin-bottom:12px">${filter === 'All' ? 'All bookings' : filter}</h2>${findBar('Subject, lecturer or topic')}<div id="list"></div></div></div>`;
  // MODIFICATION 4: only the list is drawn again while the user is searching
  const show = () => $('#list').innerHTML = all.filter((b) => (filter === 'All' || b.status === filter) && matchFind(b)).map((b) => `<div class="card" style="padding:16px 18px"><div class="row"><div class="sp1"><b style="font-size:15px">${esc(b.subject)} · ${esc(b.subjectName)}</b><div class="mut">${esc(b.lecturerName)}</div></div>${pill(b.status)}</div>
  <div class="row mut" style="margin-top:8px;gap:16px"><span class="row">${I('cal', 14)} ${fmtDate(b.date)}</span><span class="row">${I('clock', 14)} ${range(b.start, b.end)}</span><span class="row">${I('user', 14)} ${b.type} · ${MODE[b.mode]}</span><span class="sp1"></span>${b.canCancel ? `<button data-a="cancel" data-v="${b.id}">Cancel booking</button>` : ''}</div>${steps(b.status)}
  ${b.status === 'Approved' ? meetInfo(b) : ''}${b.reason ? `<div class="err">${I('info', 15)} ${b.status === 'Cancelled' ? 'Cancelled by lecturer. ' : ''}Reason: ${esc(b.reason)}</div>` : ''}</div>`).join('') || findEmpty('No bookings here yet.');
  onFind(show); show();
}

