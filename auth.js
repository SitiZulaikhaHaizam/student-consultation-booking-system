// ---------- login (student + lecturer) ----------
function loginView(msg) {
  me = null; topbar();
  app.innerHTML = `<section class="hero"><div class="hl"><span class="tag">${I('book', 14)} STUDENT CONSULTATIONS</span><h1>Good questions.<br>Better conversations.</h1><p>Make time to meet your lecturers, get feedback and move forward with confidence.</p><b class="sem">${I('cal', 14)} SEMESTER 1 / 2026-2027</b></div>
  <form class="hr" id="lf" autocomplete="off"><span class="eye">Student Portal</span><h1>Welcome back</h1><p class="mut" style="margin:0">Login with your Student Portal account</p>
  <label for="id">Student ID / Staff ID</label><div class="iw">${I('user')}<input id="id" placeholder="Enter your matric number or staff ID"></div>
  <label for="pw">Password</label><div class="iw">${I('lock')}<input id="pw" type="password" placeholder="Enter your password"></div>
  ${msg ? alertBox(msg) : ''}<button class="p w" style="margin-top:16px">Login ${I('arr', 16)}</button>
  <div class="demo">${I('info', 15)} Fill demo credentials: <button type="button" data-a="fill" data-v="304930|abc123">Student</button><button type="button" data-a="fill" data-v="123456|lect123">Lecturer</button></div></form></section>`;
  $('#lf').onsubmit = async (e) => {
    e.preventDefault(); const id = $('#id').value.trim(), pw = $('#pw').value;
    if (!id || !pw) return loginView('Please enter your ID and password.');
    try { me = await api('/login', 'POST', { id, password: pw }); go(me.role === 'student' ? 'dash' : 'slots'); } catch (er) { loginView(er.message); }
  };
}

