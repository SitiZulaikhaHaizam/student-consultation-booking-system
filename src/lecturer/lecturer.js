// ---------- lecturer ----------
async function slots(msg) {
  topbar('slots'); const sel = cur.lsub || me.subjects[0].code; const list = cur.lslots = await api(`/subjects/${sel}/slots`);
  app.innerHTML = `<div class="banner"><small>${me.program ? esc(me.program.toUpperCase()) + ' · ' : ''}ACADEMIC SESSION 2026-2027</small><h1>Hello, ${esc(me.name)}</h1><p>Create consultation slots for your subjects and manage student requests.</p></div>${msg ? alertBox(msg.t, msg.c) : ''}
  <div class="card"><h2>+ Create Slot</h2><div class="grid" style="grid-template-columns:repeat(auto-fit,minmax(190px,1fr))"><div><label for="sub">Subject</label><select id="sub" style="width:100%;padding:10px;border:1px solid #d3dbe4;border-radius:8px;font:inherit">${me.subjects.map((s) => `<option value="${esc(s.code)}" ${s.code === sel ? 'selected' : ''}>${esc(s.code)} · ${esc(s.name)}</option>`).join('')}</select></div>
  <div><label for="dt">Date</label><input id="dt" type="date"></div><div><label for="st">Start time</label><input id="st" type="time"></div><div><label for="et">End time</label><input id="et" type="time"></div></div><p><button class="p" data-a="createSlot">Create slot ${I('arr', 15)}</button></p></div>
  <div class="card" style="padding:0;overflow:hidden"><div style="padding:18px 20px"><h2>Created slots</h2><span class="mut">${esc(sel)} · times in Malaysia Time (MYT)</span></div><table><tr><th>DATE</th><th>TIME (MYT)</th><th>STATUS</th><th>ACTION</th></tr>${list.map((s) => `<tr><td><b>${fmtDate(s.date)}</b></td><td>${range(s.start, s.end)}</td><td>${pill(s.status)}</td><td>${s.status === 'Available' ? `<button data-a="editSlot" data-v="${s.id}">Edit</button> <button class="d" data-a="delSlot" data-v="${s.id}">Delete</button>` : ''}</td></tr>`).join('') || '<tr><td colspan="4" class="mut">No slots created for this subject yet.</td></tr>'}</table></div>`;
  $('#sub').onchange = (e) => { cur.lsub = e.target.value; slots(); };
}
// Edit slot: a small form with the current date and time. Returns the new values, or null if cancelled.
function editForm(s) {
  return new Promise((res) => {
    const d = document.createElement('div'); d.className = 'ov';
    d.innerHTML = `<form class="modal" role="dialog"><h2>Edit slot</h2><p class="mut">Only unbooked slots can be edited.</p><label for="ed">Date</label><input id="ed" type="date" value="${s.date}" required><label for="es">Start time</label><input id="es" type="time" value="${s.start}" required><label for="ee">End time</label><input id="ee" type="time" value="${s.end}" required><div class="row end" style="margin-top:18px"><button type="button" id="ec">Back</button><button class="p">Save changes</button></div></form>`;
    document.body.append(d);
    $('#ec').onclick = () => { d.remove(); res(null); };
    d.firstChild.onsubmit = (e) => { e.preventDefault(); const v = { date: $('#ed').value, start: $('#es').value, end: $('#ee').value }; d.remove(); res(v); };
  });
}
async function requests(msg) {
  topbar('requests'); const all = await api('/bookings'); const o = { Pending: 0, Approved: 1 }; all.sort((a, b) => (o[a.status] ?? 2) - (o[b.status] ?? 2));
  // MODIFICATION 4: status buttons for the lecturer. Upcoming = Approved and the date has not passed.
  const today = new Date(Date.now() + 8 * 36e5).toISOString().slice(0, 10), tabs = ['All', 'Pending', 'Approved', 'Upcoming', 'Completed', 'Rejected', 'Cancelled'];
  const inTab = (b, tab) => tab === 'All' || b.status === tab || (tab === 'Upcoming' && b.status === 'Approved' && b.date >= today);
  app.innerHTML = `<div class="eye">Lecturer</div><h1 style="margin:4px 0 6px">Booking Requests</h1><p class="mut">Accept or reject requests, then mark finished consultations as completed.</p>${msg ? alertBox(msg) : ''}
  <div class="tabs">${tabs.map((s) => `<button data-a="rfilter" data-v="${s}" class="${filter === s ? 'on' : ''}">${s} (${all.filter((b) => inTab(b, s)).length})</button>`).join('')}</div>${findBar('Student, matric no., subject or topic')}<div id="list"></div>`;
  const show = () => $('#list').innerHTML = all.filter((b) => inTab(b, filter) && matchFind(b)).map((b) => `<div class="card" style="padding:16px 18px"><div class="row"><div class="sp1"><b style="font-size:15px">${esc(b.subject)} · ${esc(b.subjectName)}</b><div class="mut">${esc(b.studentName)} (${esc(b.student)})</div></div>${pill(b.status)}</div>
  <div class="row mut" style="margin-top:8px;gap:16px"><span class="row">${I('cal', 14)} ${fmtDate(b.date)}</span><span class="row">${I('clock', 14)} ${range(b.start, b.end)}</span><span class="row">${I('user', 14)} ${b.type} · ${MODE[b.mode]}</span></div><p style="margin:8px 0 0"><b>Topic:</b> ${esc(b.topic)}</p>${steps(b.status)}
  ${b.members.length ? `<p class="mut" style="margin:4px 0 0">Members: ${b.members.map((m) => esc(m.name + (m.matric ? ' (' + m.matric + ')' : ''))).join(', ')}</p>` : ''}${meetInfo(b)}${b.reason ? `<div class="err">${b.status === 'Cancelled' ? 'Cancelled by lecturer. ' : ''}Reason: ${esc(b.reason)}</div>` : ''}
  <div class="row" style="margin-top:12px">${b.status === 'Pending' ? `<button class="p" data-a="decide" data-v="${b.id}" data-k="approve" data-m="${b.mode}">Accept</button><button class="d" data-a="decide" data-v="${b.id}" data-k="reject">Reject</button>` : ''}${b.status === 'Approved' ? `<button class="p" data-a="decide" data-v="${b.id}" data-k="complete">Mark as completed</button>${b.canCancel ? `<button class="d" data-a="decide" data-v="${b.id}" data-k="cancel">Cancel consultation</button>` : ''}` : ''}</div></div>`).join('') || findEmpty('No booking requests here yet.');
  onFind(show); show();
}

