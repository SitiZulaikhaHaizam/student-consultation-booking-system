// ---------- student ----------
// The next Approved consultation that has not ended yet, or undefined
function nextBooking(all) {
  const now = new Date(Date.now() + 8 * 36e5).toISOString().slice(0, 16);      // Malaysia time
  const list = all.filter((b) => b.status === 'Approved' && `${b.date}T${b.end}` > now);
  return list.sort((a, b) => `${a.date}T${a.start}`.localeCompare(`${b.date}T${b.start}`))[0];
}
async function dash() {
  topbar('dash'); const n = nextBooking(await api('/bookings'));
  app.innerHTML = `<div class="banner"><small>${me.program ? esc(me.program.toUpperCase()) + ' · ' : ''}ACADEMIC SESSION 2026-2027</small><h1>Hello, ${esc(me.name.split(' ')[0])}</h1><p>Book a consultation with a lecturer from one of your enrolled subjects.</p></div>
  <h2 style="font-size:24px;margin-bottom:12px">Next Consultation</h2>${n ? `<div class="card" id="next"><div class="row"><b class="sp1" style="font-size:15px">${esc(n.subject)} · ${esc(n.subjectName)}</b>${pill(n.status)}</div>
  <div class="row mut" style="margin-top:8px;gap:16px"><span class="row">${I('cal', 14)} ${fmtDate(n.date)}</span><span class="row">${I('clock', 14)} ${range(n.start, n.end)}</span><span class="row">${I('user', 14)} ${esc(n.lecturerName)} · ${MODE[n.mode]}</span></div>${meetInfo(n)}</div>` : '<div class="card mut" id="next">No approved consultation coming up.</div>'}
  <h2 style="font-size:24px;margin-top:22px">My Subjects (Semester 1)</h2><p class="mut" style="margin:0 0 14px">Choose a subject to see consultation times.</p>
  <div class="grid">${me.subjects.map((s) => `<div class="card"><div class="row"><span class="tile">${I('book')}</span><span class="sp1"></span><span class="code">${esc(s.code)}</span></div><h2 style="margin-top:14px">${esc(s.name)}</h2><p class="mut row" style="margin:6px 0 16px">${I('user', 15)} ${esc(s.lecturer)}</p><button class="w" data-a="slots" data-v="${esc(s.code)}">View Slots ${I('arr', 15)}</button></div>`).join('')}</div>
  <div class="info"><span>${I('cal')}</span><div class="sp1"><b>Looking for an existing request?</b><div class="mut">Track updates and find meeting details in My Bookings.</div></div><button data-a="go" data-v="bookings">My Bookings ${I('arr', 15)}</button></div>`;
}
async function subjectSlots(code) {
  topbar('dash'); cur.sub = me.subjects.find((s) => s.code === code);
  // MODIFICATION 2: hide slots that have already started (now = Malaysia time, e.g. 2026-12-28T14:30)
  const now = new Date(Date.now() + 8 * 36e5).toISOString().slice(0, 16);
  cur.slots = (await api(`/subjects/${code}/slots`)).filter((s) => `${s.date}T${s.start}` > now);
  app.innerHTML = `<a class="back" data-a="go" data-v="dash">${I('back', 15)} Back to dashboard</a><br><span class="code">${esc(code)}</span><h1 style="margin:8px 0 6px">${esc(cur.sub.name)}</h1><p class="mut row">${I('user', 15)} ${esc(cur.sub.lecturer)}</p>
  <div class="card" style="padding:0;overflow:hidden"><div class="row" style="padding:18px 20px"><div class="sp1"><h2>Available Slots</h2><span class="mut">Pick a time to request a consultation.</span></div></div>
  <table><tr><th>DATE</th><th>TIME (MYT)</th><th>STATUS</th><th>ACTION</th></tr>${cur.slots.map((s) => `<tr><td><b>${fmtDate(s.date)}</b></td><td>${range(s.start, s.end)}</td><td>${pill(s.status)}</td><td>${s.status === 'Available' ? `<button class="p" data-a="book" data-v="${s.id}">Book ${I('arr', 14)}</button>` : '<button disabled>Booked</button>'}</td></tr>`).join('') || '<tr><td colspan="4" class="mut">No slots yet. Check again later.</td></tr>'}</table></div>
  <p class="mut row">${I('info', 15)} Times shown in Malaysia Time (MYT). A slot is confirmed only after lecturer approval.</p>`;
}
function book(id, err) {
  topbar('dash'); const s = cur.slots.find((x) => x.id == id); cur.slot = s; const un = !!err;
  const back = `data-a="slots" data-v="${esc(cur.sub.code)}"`;
  app.innerHTML = `<a class="back" ${back}>${I('back', 15)} Back to available slots</a><div class="eye">Book a consultation</div><h1 style="margin:4px 0 6px">${un ? 'Choose another slot' : 'Request a consultation'}</h1><p class="mut">${un ? "Return to the subject's schedule to continue your request." : 'Tell your lecturer how you would like to meet and what you want to discuss.'}</p>
  ${un ? `<div class="err" style="justify-content:space-between">${I('info')}<span class="sp1"><b>${esc(err)}</b><br><span style="font-weight:400">It has been booked or its time has passed. Select a different time to continue.</span></span><button ${back}>Choose another slot</button></div>` : ''}
  <div class="three"><div class="card"><h2>Consultation details</h2>
  <label>Session type</label><div class="opts"><label class="opt"><input type="radio" name="gm" value="Individual" checked> Individual</label><label class="opt"><input type="radio" name="gm" value="Group"> Group</label></div>
  <div id="mem" class="gm" hidden><small>Group members</small><div id="mrows"></div><button type="button" data-a="addMember">+ Add member</button></div>
  <label>Consultation type</label><div class="opts"><label class="opt"><input type="radio" name="cm" value="FaceToFace" checked> Face-to-Face</label><label class="opt"><input type="radio" name="cm" value="Online"> Online</label></div><p id="ctinfo" class="mut" style="margin:6px 0 0"></p>
  <label for="topic">Topic</label><textarea id="topic" rows="3" placeholder="What would you like to discuss?"></textarea><div id="fe"></div>
  <div class="row end" style="margin-top:16px"><button ${back}>Cancel</button>${un ? '' : `<button class="p" data-a="submitBook">Submit request ${I('arr', 15)}</button>`}</div></div>
  <div class="card"><span class="pill ${un ? 'Rejected' : 'Completed'}" style="font-size:10px">${un ? 'SLOT UNAVAILABLE' : 'SELECTED SLOT'}</span><h2 style="margin-top:12px">${esc(cur.sub.name)}</h2><span class="code">${esc(cur.sub.code)}</span><hr style="border:0;border-top:1px solid var(--line);margin:14px 0">
  <p class="row">${I('user', 16)}<span><small class="mut">Lecturer</small><br><b>${esc(cur.sub.lecturer)}</b></span></p><p class="row">${I('cal', 16)}<span><small class="mut">Date</small><br><b>${fmtDate(s.date)}</b></span></p><p class="row">${I('clock', 16)}<span><small class="mut">Time (MYT)</small><br><b>${range(s.start, s.end)}</b></span></p><p class="mut" style="margin:0">Requests remain pending until your lecturer responds.</p></div></div>`;
  addMember(); addMember();
  // MODIFICATION 3: explain what the student will receive for the chosen consultation type
  const typeInfo = () => $('#ctinfo').textContent = $('[name=cm]:checked').value === 'Online' ? 'Your lecturer will give a meeting link after approval.' : 'Your lecturer will give the location after approval.';
  document.querySelectorAll('[name=cm]').forEach((r) => r.onchange = typeInfo); typeInfo();
  document.querySelectorAll('[name=gm]').forEach((r) => r.onchange = () => $('#mem').hidden = $('[name=gm]:checked').value !== 'Group');
}
function addMember() { const d = document.createElement('div'); d.className = 'r'; d.innerHTML = '<input class="mn" placeholder="Name"><input class="mm" placeholder="Matric no.">'; $('#mrows').append(d); }
