// ---------- events ----------
document.addEventListener('click', (e) => { const t = e.target.closest('[data-a]'); if (!e.target.closest('#nw')) closeNotes(); if (t) handle(t.dataset); });
async function handle(d) {
  try {
    switch (d.a) {
      case 'go': filter = 'All'; find = { text: '', from: '', to: '' }; return go(d.v);
      case 'slots': return go('subjectSlots', d.v);
      case 'book': return book(d.v);
      case 'submitBook': return submitBook();
      case 'addMember': return addMember();
      case 'notes': return toggleNotes();
      case 'filter': filter = d.v; return bookings();
      case 'rfilter': filter = d.v; return requests();     // MODIFICATION 4
      case 'logout': await api('/logout', 'POST'); return loginView();
      case 'cancel': { if (!await ask({ title: 'Cancel this booking?', msg: 'The slot will be released for other students.', ok: 'Cancel booking', keep: 'Keep booking', danger: true })) return; await api(`/bookings/${d.v}/cancel`, 'POST', {}); return bookings(); }
      case 'createSlot':
        try { cur.lsub = $('#sub').value; await api('/slots', 'POST', { subject: cur.lsub, date: $('#dt').value, start: $('#st').value, end: $('#et').value }); return slots({ t: 'Slot created.', c: 'okb' }); }
        catch (er) { return slots({ t: er.message }); }
      case 'editSlot': {
        const s = cur.lslots.find((x) => x.id == d.v), v = await editForm(s); if (!v) return;
        try { await api(`/slots/${s.id}`, 'PUT', v); return slots({ t: 'Slot updated.', c: 'okb' }); } catch (er) { return slots({ t: er.message }); }
      }
      case 'delSlot': { if (!await ask({ title: 'Delete this slot?', msg: 'Only unbooked slots can be deleted.', ok: 'Delete', danger: true })) return; try { await api(`/slots/${d.v}`, 'DELETE'); return slots({ t: 'Slot deleted.', c: 'okb' }); } catch (er) { return slots({ t: er.message }); } }
      case 'decide': {
        let text = '';
        if (d.k === 'approve') { text = await ask({ title: 'Accept request', msg: d.m === 'Online' ? 'This is an Online consultation. Give the student a meeting link.' : 'This is a Face-to-Face consultation. Tell the student where to meet.', label: d.m === 'Online' ? 'Meeting link (e.g. https://meet.google.com/abc-defg-hij)' : 'Consultation location (e.g. Room 2.14, SOC)', input: true, ok: 'Accept', keep: 'Back' }); if (text === null) return; }
        if (d.k === 'cancel') { text = await ask({ title: 'Cancel this consultation?', msg: 'The student will be notified. This slot will be closed.', label: 'Reason', input: true, ok: 'Cancel consultation', keep: 'Back', danger: true }); if (text === null) return; }
        if (d.k === 'reject') { text = await ask({ title: 'Reject request', msg: 'The slot will become available again.', label: 'Reason (optional)', input: true, ok: 'Reject', keep: 'Back', danger: true }); if (text === null) return; }
        // MODIFICATION 1: Completed is final, so ask the lecturer to confirm first
        if (d.k === 'complete' && !await ask({ title: 'Mark as completed?', msg: 'Do this only after the consultation has taken place. It cannot be changed back.', ok: 'Mark as completed', keep: 'Back' })) return;
        try { await api(`/bookings/${d.v}/${d.k}`, 'POST', { text }); return requests(); }
        catch (er) { await requests(er.message); return scrollTo(0, 0); }     // MODIFICATION 3: go up so the lecturer sees the message
      }
    }
  } catch (er) { if (me) app.insertAdjacentHTML('afterbegin', alertBox(er.message)); }
}
api('/me').then((u) => { me = u; go(me.role === 'student' ? 'dash' : 'slots'); }).catch(() => loginView());

