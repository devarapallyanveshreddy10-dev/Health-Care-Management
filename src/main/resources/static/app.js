const $ = selector => document.querySelector(selector);
const content = $('#content');
const modal = $('#modal');
const pages = {
  overview: ['Overview', 'layout-dashboard'],
  appointments: ['Appointments', 'calendar-days'],
  patients: ['Patients', 'users-round'],
  doctors: ['Doctors', 'stethoscope']
};
const statuses = { SCHEDULED: 'Scheduled', COMPLETED: 'Completed', CANCELLED: 'Cancelled' };
const clinicDate = () => new Intl.DateTimeFormat('en-CA', {
  timeZone: 'Asia/Kolkata', year: 'numeric', month: '2-digit', day: '2-digit'
}).format(new Date());
const dateLabel = (date, options = { month: 'short', day: 'numeric', year: 'numeric' }) =>
  new Date(date.slice(0, 10) + 'T12:00:00Z').toLocaleDateString('en-US', { ...options, timeZone: 'UTC' });
const shift = (date, days) => {
  const value = new Date(date + 'T12:00:00Z');
  value.setUTCDate(value.getUTCDate() + days);
  return value.toISOString().slice(0, 10);
};
function clock(time) {
  const [h, m] = time.slice(0, 5).split(':');
  return `${Number(h) % 12 || 12}:${m} ${Number(h) < 12 ? 'AM' : 'PM'}`;
}
const safe = value => String(value ?? '').replace(/[&<>"']/g, c =>
  ({'&':'&amp;', '<':'&lt;', '>':'&gt;', '"':'&quot;', "'":'&#39;'})[c]);
const icon = name => `<svg class="icon" aria-hidden="true"><use href="/icons.svg#${name}"/></svg>`;
const addLabel = { patients: 'Add patient', doctors: 'Add doctor', appointments: 'New appointment' };
const single = key => pages[key][0].slice(0, -1);
const addButton = key => `<button class="primary" data-add="${key}">${icon('plus')}${addLabel[key]}</button>`;
const badge = status => `<span class="badge ${status}">${statuses[status]}</span>`;
const initial = name => name.trim().split(/\s+/u).map(word => [...word][0]).slice(0, 2).join('').toUpperCase();
const avatar = (name, id) => `<span class="avatar color${id % 6}">${safe(initial(name))}</span>`;
const doctor = name => `Dr. ${safe(name.replace(/^dr\.?\s+/i, ''))}`;
const reference = (key, id) => `${key[0].toUpperCase()}-${String(id).padStart(4, '0')}`;
const empty = (title, text, button = '') => `<div class="empty">${icon('clipboard-list')}<h3>${title}</h3><p>${text}</p>${button}</div>`;
const options = (entries, value) => entries.map(([id, label]) =>
  `<option value="${safe(id)}" ${String(id) === String(value) ? 'selected' : ''}>${safe(label)}</option>`).join('');
let data = { patients: [], doctors: [], appointments: [] };
let page = 'overview', current = clinicDate(), search = '', status = '', filterDay = '', toastTimeout;
let loadingId = 0;

async function request(path, method = 'GET', body) {
  const response = await fetch('/api/' + path, {
    method, cache: 'no-store',
    headers: body ? {'Content-Type': 'application/json'} : {},
    body: body ? JSON.stringify(body) : undefined
  });
  if (response.status === 204) return;
  const json = await response.json();
  if (!response.ok) {
    const error = new Error(json.detail || 'The change could not be saved. Please try again.');
    error.fields = json.fields || {};
    throw error;
  }
  return json;
}

async function load() {
  const id = ++loadingId;
  try {
    const [patients, doctors, appointments] = await Promise.all(
      ['patients', 'doctors', 'appointments'].map(key => request(key)));
    if (id !== loadingId) return;
    data = { patients, doctors, appointments };
    render();
  } catch {
    if (id !== loadingId) return;
    content.innerHTML = empty('Clinic unavailable', 'Make sure the Java server is running, then retry.',
      `<button data-retry class="primary">${icon('refresh-cw')}Retry</button>`);
  } finally {
    if (id === loadingId) content.setAttribute('aria-busy', 'false');
  }
}

function toast(text) {
  clearTimeout(toastTimeout);
  $('#message').hidden = false;
  $('#message').textContent = text;
  toastTimeout = setTimeout(() => $('#message').hidden = true, 3500);
}

function changePage() {
  const [key, filter] = location.hash.slice(1).split('/');
  page = Object.hasOwn(pages, key) ? key : 'overview';
  search = status = filterDay = '';
  if (page === 'appointments' && filter) {
    filterDay = clinicDate();
    if (Object.hasOwn(statuses,filter)) status = filter;
  }
  if (modal.open) modal.close();
  document.title = `${pages[page][0]} · CareDesk`;
  $('nav').innerHTML = Object.entries(pages).map(([key, [label, symbol]]) =>
    `<a href="#${key}" ${page === key ? 'aria-current="page"' : ''}>${icon(symbol)}${label}</a>`).join('');
  window.scrollTo(0, 0);
  content.setAttribute('aria-busy', 'true');
  content.replaceChildren();
  load();
}

function render() {
  if (page === 'overview') {
    content.innerHTML = overview();
  } else {
    const appointments = page === 'appointments';
    const sub = {
      patients: 'Manage contact information, notes and visit history.',
      doctors: 'Manage doctor profiles, specialties and schedules.',
      appointments: 'Book and manage 30-minute visits in Indian Standard Time.'
    };
    content.innerHTML = `<header><div><h1>${pages[page][0]}</h1><p>${sub[page]}</p></div>${addButton(page)}</header>
      <section class="panel"><div class="filters">
        <label class="search">${icon('search')}<input id="search" type="search" placeholder="Search ${page}…" aria-label="Search ${page}" value="${safe(search)}"></label>
        ${appointments ? `<input id="day" type="date" aria-label="Filter by date" min="1900-01-01" max="9999-12-31" value="${filterDay}">
          <select aria-label="Filter by status" id="status"><option value="">All statuses</option>${options(Object.entries(statuses),status)}</select>` : ''}
        <button class="secondary" data-clear>Reset</button>
      </div><div id="list"></div></section>`;
    renderList();
  }
}

function renderList() {
  const query = search.toLowerCase().trim();
  const rows = data[page].filter(row => {
    if (status && row.status !== status) return false;
    if (filterDay && !row.startsAt.startsWith(filterDay)) return false;
    const fields = [reference(page, row.id), row.name, row.phone, row.email, row.specialty,
      row.patientName, row.doctorName, row.reason, row.status, row.notes];
    return fields.some(value => value?.toLowerCase().includes(query));
  });
  $('#list').innerHTML = rows.length ?
    `<div class="count">${rows.length} ${rows.length === 1 ? single(page).toLowerCase() : page}</div>` +
    (page === 'appointments' ? visitTable(rows, true) : peopleTable(rows)) :
    search || status || filterDay ? empty('No matching records', 'Try another search or reset the filters.') :
    empty('No ' + page + ' yet', 'Use the button above to add your first record.');
}

function openButton(type, row, label) {
  return `<button class="name" data-view="${type}" data-id="${row.id}">${label}</button>`;
}
function actions(key, row) {
  return `<div class="actions"><button class="square" title="Edit" aria-label="Edit ${single(key).toLowerCase()} ${row.id}" data-edit="${key}" data-id="${row.id}">${icon('pencil')}</button>
    <button class="square remove" title="Delete" aria-label="Delete ${single(key).toLowerCase()} ${row.id}" data-delete="${key}" data-id="${row.id}">${icon('trash-2')}</button></div>`;
}
function peopleTable(rows) {
  const patient = page === 'patients';
  return `<div class="scroll"><table><thead><tr><th>${single(page)}</th><th>${patient ? 'Date of birth' : 'Specialty'}</th>
    <th>Phone</th><th>Email</th><th>Actions</th></tr></thead>
    <tbody>${rows.map(row => `<tr><td>${openButton(page,row, `${avatar(row.name,row.id)}<span>${patient ? safe(row.name) : doctor(row.name)}<small>${reference(page,row.id)}</small></span>`)}</td>
      <td>${patient ? dateLabel(row.dob) : safe(row.specialty)}</td><td>${safe(row.phone)}</td>
      <td>${safe(row.email || '—')}</td><td>${actions(page,row)}</td></tr>`).join('')}</tbody></table></div>`;
}
function visitTable(rows, detailed = false) {
  if (!rows.length) return empty('No visits scheduled', 'Pick another day or book a new appointment.', addButton('appointments'));
  return `<div class="scroll"><table class="visits"><thead><tr>
    <th>${detailed ? 'Date & time' : 'Time'}</th><th>Patient</th><th>Doctor</th>
    ${detailed ? '<th>Reason</th>' : ''}<th>Status</th><th>${detailed ? 'Actions' : ''}</th>
    </tr></thead><tbody>${rows.map(a => `<tr>
      <td class="time">${detailed ? dateLabel(a.startsAt) + '<small>' : ''}${clock(a.startsAt.slice(11))}${detailed ? '</small>' : ''}</td>
      <td>${openButton('appointments',a, `${avatar(a.patientName,a.patientId)}<span>${safe(a.patientName)}${detailed ? '' : `<small>${safe(a.reason)}</small>`}</span>`)}</td>
      <td>${doctor(a.doctorName)}${detailed ? `<small>${safe(a.specialty)}</small>` : ''}</td>
      ${detailed ? `<td>${safe(a.reason)}</td>` : ''}<td>${badge(a.status)}</td>
      <td>${detailed ? actions('appointments',a) : `<button title="View appointment" aria-label="View appointment ${a.id}" class="square" data-view="appointments" data-id="${a.id}">${icon('chevron-right')}</button>`}</td>
    </tr>`).join('')}</tbody></table></div>`;
}
function overview() {
  const today = clinicDate();
  const visits = date => data.appointments.filter(a => a.startsAt.startsWith(date));
  const todayVisits = visits(today);
  const completed = todayVisits.filter(a => a.status === 'COMPLETED').length;
  const metrics = [
    ['calendar-days', 'Today’s visits', todayVisits.length, 'appointments', 'all'],
    ['circle-check-big', 'Completed today', completed, 'appointments', 'COMPLETED'],
    ['users-round', 'Total patients', data.patients.length, 'patients', ''],
    ['stethoscope', 'Doctors', data.doctors.length, 'doctors', '']
  ];
  const monday = shift(current, -((new Date(current + 'T12:00:00Z').getUTCDay() + 6) % 7));
  const week = Array.from({length:7}, (_, i) => shift(monday, i));
  const counts = week.map(date => visits(date).length);
  const max = Math.max(...counts, 1);
  const team = data.doctors.slice(0, 4);
  return `<section class="hero">
      <div class="today">${icon('calendar-days')}${dateLabel(today, {weekday:'long', month:'long',day:'numeric',year:'numeric'})}</div>
      <h1>Clinic overview</h1>
      ${addButton('appointments')}
    </section>
    <div class="metrics">${metrics.map(([symbol,label,value,key,filter],i) => `<button class="metric panel" data-go="${key}" data-filter="${filter}">
      <span class="tile color${i}">${icon(symbol)}</span><span>${label}<strong>${value}</strong></span>${icon('arrow-up-right')}</button>`).join('')}</div>
    <div class="columns"><section class="panel schedule">
      <div class="panel-head"><h2>${current === today ? 'Today’s schedule' : 'Daily schedule'}</h2>
        <div class="date-switch"><button class="square" data-shift="-1" aria-label="Previous day">${icon('chevron-left')}</button>
        <button class="date" data-today title="Go to today">${dateLabel(current, {day:'numeric',month:'short'})}</button>
        <button class="square" data-shift="1" aria-label="Next day">${icon('chevron-right')}</button></div></div>
      ${visitTable(visits(current))}
      <a class="all" href="#appointments">All appointments ${icon('arrow-right')}</a>
    </section><div class="side">
      <section class="panel week"><div class="panel-head"><h2>Weekly visits</h2>${icon('calendar-range')}</div>
        <p>${dateLabel(week[0],{month:'short',day:'numeric'})} – ${dateLabel(week[6])}</p>
        <div class="bars">${week.map((date,i) => `<button data-date="${date}" aria-pressed="${date === current}" aria-label="${dateLabel(date)}, ${counts[i]} visits">
          <b>${counts[i]}</b><span style="height:${Math.max(3, counts[i]/max * 82)}px"></span>${dateLabel(date,{weekday:'short'})}</button>`).join('')}</div>
      </section>
      <section class="panel team"><div class="panel-head"><h2>Doctors</h2><a href="#doctors">View all ${icon('arrow-right')}</a></div>
        ${team.map(d => openButton('doctors',d, `${avatar(d.name,d.id)}<span>${doctor(d.name)}<small>${safe(d.specialty)}</small></span>${icon('chevron-right')}`)).join('') || addButton('doctors')}
      </section></div>
    </div>`;
}

function show(title, body) {
  modal.innerHTML = `<div class="modal-head"><h2 id="title">${title}</h2>
    <button class="square" data-close aria-label="Close">${icon('x')}</button></div>${body}`;
  if (!modal.open) modal.showModal();
  modal.scrollTop = 0;
}
function field(label, name, value, attrs = '', full = false) {
  return `<label class="${full ? 'full' : ''}">${label}
    <input name="${name}" value="${safe(value)}" ${attrs}></label>`;
}
function choose(label, name, entries, value, full = false) {
  return `<label class="${full ? 'full' : ''}">${label}
    <select name="${name}" required>${options(entries, value)}</select></label>`;
}
function appointmentFields(row, defaults) {
  const patientOptions = [['', 'Choose a patient'], ...data.patients.map(p =>
    [p.id, `${p.name} · ${reference('patients',p.id)}`])];
  const doctorOptions = [['', 'Choose a doctor'], ...data.doctors.map(d =>
    [d.id, `${d.name} · ${d.specialty}`])];
  const slots = Array.from({length:24}, (_, i) => {
    const time = String(8 + Math.floor(i / 2)).padStart(2,'0') + (i % 2 ? ':30' : ':00');
    return [time, clock(time)];
  });
  return choose('Patient', 'patientId', patientOptions, row.patientId || defaults.patientId, true)
    + choose('Doctor', 'doctorId', doctorOptions, row.doctorId || defaults.doctorId, true)
    + field('Date', 'date', row.startsAt?.slice(0,10) || (page === 'overview' ? current : filterDay || clinicDate()),
      'type="date" required min="1900-01-01" max="9999-12-31"')
    + choose('Time (IST)', 'time', slots, row.startsAt?.slice(11,16) || '09:00')
    + '<small class="full hint">Visits last 30 minutes. Times marked busy are already booked.</small>'
    + field('Reason for visit', 'reason', row.reason, 'maxlength="160" required', true)
    + choose('Status', 'status', Object.entries(statuses), row.status || 'SCHEDULED', true);
}
function markSlots(form, editingId) {
  const { doctorId, patientId, date, time, status } = form.elements;
  for (const option of time.options) {
    const busy = status.value !== 'CANCELLED' && data.appointments.some(a =>
      a.id !== editingId && a.status !== 'CANCELLED' &&
      (a.doctorId === +doctorId.value || a.patientId === +patientId.value) &&
      a.startsAt.slice(0,16) === date.value + 'T' + option.value);
    option.disabled = busy;
    option.textContent = clock(option.value) + (busy ? ' · busy' : '');
  }
  if (!time.value || time.selectedOptions[0]?.disabled) time.value = [...time.options].find(o => !o.disabled)?.value || '';
  $('.hint').textContent = [...time.options].every(o => o.disabled)
    ? 'No free times. Choose another day, patient or doctor.'
    : 'Visits last 30 minutes. Times marked busy are already booked.';
}
function personFields(key, row) {
  const patient = key === 'patients';
  const genders = ['Female','Male','Non-binary','Prefer not to say'];
  if (row.gender && !genders.includes(row.gender)) genders.push(row.gender);
  let fields = field(patient ? 'Full name' : 'Full name (without Dr.)', 'name', row.name, 'required maxlength="90"', true);
  if (patient) {
    fields += field('Date of birth', 'dob', row.dob, `type="date" required min="1900-01-01" max="${clinicDate()}"`)
      + choose('Gender', 'gender', [['','Choose'], ...genders.map(g => [g, g])], row.gender);
  } else {
    fields += field('Specialty', 'specialty', row.specialty, 'required maxlength="80"', true);
  }
  fields += field('Phone', 'phone', row.phone, 'type="tel" required pattern="[+]?[0-9]{7,15}" maxlength="16" title="7 to 15 digits with an optional + prefix"')
    + field(patient ? 'Email (optional)' : 'Email', 'email', row.email, `type="email" maxlength="160" ${patient ? '' : 'required'}`);
  if (patient) fields += `<label class="full">Notes (optional)<textarea name="notes" rows="3" maxlength="1000">${safe(row.notes)}</textarea></label>`;
  return fields;
}
const footer = (label, danger = false) => `<p id="form-error" role="alert" hidden></p><footer>
  <button type="button" class="secondary" data-close>Cancel</button>
  <button class="primary ${danger ? 'danger' : ''}" type="submit">${label}</button></footer>`;

function handleForm(save) {
  const form = $('dialog form');
  form.onsubmit = async event => {
    event.preventDefault();
    const submit = form.querySelector('[type=submit]');
    if (submit.disabled) return;
    const errorBox = $('#form-error');
    errorBox.hidden = true;
    form.querySelectorAll('[aria-invalid]').forEach(field => field.removeAttribute('aria-invalid'));
    submit.disabled = true;
    try {
      const message = await save(Object.fromEntries(new FormData(form)));
      if (form.isConnected) modal.close();
      toast(message);
      await load();
    } catch (error) {
      submit.disabled = false;
      const issues = Object.entries(error.fields || {});
      for (const [key] of issues) form.elements.namedItem(key)?.setAttribute('aria-invalid','true');
      errorBox.textContent = issues.length ? issues.map(([key, issue]) => `${key} — ${issue}`).join('. ') : error.message;
      errorBox.hidden = false;
      errorBox.scrollIntoView({block:'nearest'});
    }
  };
}

function edit(key, row = {}, defaults = {}) {
  if (key === 'appointments' && (!data.patients.length || !data.doctors.length)) {
    const missing = !data.patients.length ? 'patients' : 'doctors';
    show('Before you book', `<p>Each visit needs a patient and a doctor. Add a ${single(missing).toLowerCase()} first.</p>${addButton(missing)}`);
    return;
  }
  const title = row.id ? 'Edit ' + single(key).toLowerCase() : addLabel[key];
  const fields = key === 'appointments' ? appointmentFields(row, defaults) : personFields(key, row);
  show(title, `<form autocomplete="off"><div class="fields">${fields}</div>${footer(row.id ? 'Save changes' : addLabel[key])}</form>`);
  if (key === 'appointments') {
    const form = $('dialog form');
    form.onchange = () => markSlots(form, row.id);
    markSlots(form, row.id);
  }
  $('dialog input, dialog select')?.focus();
  handleForm(async payload => {
    for (const key of Object.keys(payload)) payload[key] = payload[key].trim();
    if (key === 'appointments') {
      payload.startsAt = payload.date + 'T' + payload.time + ':00';
      payload.patientId = +payload.patientId;
      payload.doctorId = +payload.doctorId;
      delete payload.date;
      delete payload.time;
    }
    if (row.id) payload.version = row.version;
    const saved = await request(key + (row.id ? '/' + row.id : ''), row.id ? 'PUT' : 'POST', payload);
    if (key === 'appointments') current = saved.startsAt.slice(0,10);
    if (page === key) {
      search = status = filterDay = '';
      if (key === 'appointments') filterDay = current;
    }
    return single(key) + (row.id ? ' updated' : ' added');
  });
}

function confirmDelete(key, row) {
  const entry = key === 'appointments' ? `${safe(row.patientName)} · ${dateLabel(row.startsAt)}, ${clock(row.startsAt.slice(11))}` : safe(row.name);
  show('Delete ' + single(key).toLowerCase() + '?', `<form><p>${entry}</p><p>This permanently removes the record.</p>${footer('Delete', true)}</form>`);
  handleForm(async () => {
    await request(key + '/' + row.id, 'DELETE');
    return single(key) + ' deleted';
  });
}

function view(key, row) {
  const label = single(key).toLowerCase();
  const visit = key === 'appointments';
  const patient = key === 'patients';
  const fields = visit ? [
    ['Patient', openButton('patients', {id:row.patientId}, safe(row.patientName))],
    ['Doctor', openButton('doctors', {id:row.doctorId}, doctor(row.doctorName))],
    ['Date', dateLabel(row.startsAt)], ['Time', clock(row.startsAt.slice(11)) + ' IST · 30 min'],
    ['Reason', safe(row.reason)], ['Status', badge(row.status)]
  ] : [
    ['Name', patient ? safe(row.name) : doctor(row.name)],
    ...(patient ? [['Date of birth', dateLabel(row.dob)], ['Gender',safe(row.gender)]] : [['Specialty',safe(row.specialty)]]),
    ['Phone', safe(row.phone)], ['Email',safe(row.email || '—')],
    ...(patient ? [['Notes',safe(row.notes || '—')]] : [])
  ];
  const history = data.appointments.filter(a => a[patient ? 'patientId' : 'doctorId'] === row.id);
  const linked = visit ? '' : `<h3>Visits (${history.length})</h3><div class="history">${history.map(a =>
    `<button data-view="appointments" data-id="${a.id}"><span>${dateLabel(a.startsAt)} · ${clock(a.startsAt.slice(11))}
      <small>${patient ? doctor(a.doctorName) : safe(a.patientName)}</small></span>${badge(a.status)}</button>`).join('')}</div>
      <button class="link" data-book="${key}" data-id="${row.id}">${icon('calendar-plus')}New appointment</button>`;
  show(single(key) + ' details', `<dl>${fields.map(([name,value])=> `<dt>${name}</dt><dd>${value}</dd>`).join('')}</dl>
    ${linked}<footer><button class="secondary remove" data-delete="${key}" data-id="${row.id}">${icon('trash-2')}Delete</button>
    <button class="primary" data-edit="${key}" data-id="${row.id}">${icon('pencil')}Edit ${label}</button></footer>`);
}

document.addEventListener('click', event => {
  const button = event.target.closest('button');
  if (!button) return;
  const d = button.dataset;
  const key = d.edit || d.delete || d.view;
  const row = key && data[key].find(r => r.id === +d.id);
  if ('close' in d) modal.close();
  else if ('retry' in d) load();
  else if (d.add) edit(d.add);
  else if (d.view) view(key,row);
  else if (d.edit) edit(key,row);
  else if (d.delete) confirmDelete(key,row);
  else if (d.book) edit('appointments', {}, {[d.book === 'patients' ? 'patientId' : 'doctorId']: +d.id});
  else if ('clear' in d) {
    search = filterDay = status = '';
    render();
  } else if (d.shift || d.date || 'today' in d) {
    current = d.date || (d.shift ? shift(current, Number(d.shift)) : clinicDate());
    render();
  } else if (d.go) {
    location.hash = d.go + (d.filter ? '/' + d.filter : '');
  }
});
content.addEventListener('input', event => {
  const target = event.target;
  if (target.id === 'search') search = target.value;
  else if (target.id === 'status') status = target.value;
  else if (target.id === 'day') filterDay = target.value;
  else return;
  renderList();
});
$('#help').onclick = () => show('Quick guide', `<div class="guide">
  <h3>Start with a profile</h3><p>Add a patient and a doctor. Select a name to view details and appointment history.</p>
  <h3>Book a visit</h3><p>Select New appointment. The clinic uses 30-minute slots from 8 AM to 8 PM IST. You can enter historical visits too.</p>
  <h3>Manage the schedule</h3><p>Pick a bar to see that day. Use the arrows to move between days and the date to return to today. Totals include cancelled records.</p>
  <h3>Update a visit</h3><p>Open the visit and choose Edit appointment. Cancelled visits free the slot and retain history. Deleting a visit removes it permanently.</p>
  <p class="notice">Local portfolio demo. Use fictional data only. There is no user authentication.</p></div>`);
window.addEventListener('hashchange', changePage);
changePage();
