const $ = (s) => document.querySelector(s);
const esc = (s) => String(s ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
let S = { profiles: [], settings: {}, user: null };
let versions = [];
let editingId = null;

function toast(msg) { const t = $('#toast'); t.textContent = msg; t.classList.remove('hidden'); clearTimeout(toast.t); toast.t = setTimeout(() => t.classList.add('hidden'), 5000); }
async function call(ch, ...a) { const r = await window.api.invoke(ch, ...a); if (!r.ok) { toast(r.error); throw new Error(r.error); } return r.data; }

document.querySelectorAll('nav button').forEach((b) => b.addEventListener('click', () => {
  document.querySelectorAll('nav button').forEach((x) => x.classList.toggle('active', x === b));
  document.querySelectorAll('.view').forEach((v) => v.classList.add('hidden'));
  $('#view-' + b.dataset.view).classList.remove('hidden');
  if (b.dataset.view === 'mods') renderMods();
}));

function setUser(u) { $('#user').textContent = u ? 'Signed in as ' + u : 'Not signed in'; }

function renderProfiles() {
  const box = $('#profiles'); box.innerHTML = '';
  S.profiles.forEach((p) => {
    const c = document.createElement('div'); c.className = 'card';
    c.innerHTML = `<div class="name">${esc(p.name)}</div><div class="meta">Minecraft ${esc(p.mc)} · Fabric${p.rzan ? ' · Rzan Client' : ''} · ${p.mods.length} mods</div>
      <div class="btns"><button data-a="play">Play</button><button class="ghost" data-a="edit">Edit</button></div>`;
    c.querySelector('[data-a=play]').onclick = () => play(p.id);
    c.querySelector('[data-a=edit]').onclick = () => openEditor(p);
    box.appendChild(c);
  });
  const sel = $('#modProfile'); const cur = sel.value; sel.innerHTML = '';
  S.profiles.forEach((p) => { const o = document.createElement('option'); o.value = p.id; o.textContent = `${p.name} (${p.mc})`; sel.appendChild(o); });
  if (S.profiles.some((p) => p.id === cur)) sel.value = cur;
}

function openEditor(p) {
  editingId = p ? p.id : null;
  $('#editor').classList.remove('hidden');
  $('#editorTitle').textContent = p ? 'Edit profile' : 'New profile';
  $('#pName').value = p ? p.name : 'My profile';
  $('#pVersion').value = p ? p.mc : (versions[0] || '1.21.11');
  $('#pRzan').checked = p ? p.rzan : false;
  $('#deleteProfile').classList.toggle('hidden', !p);
}

async function play(id) {
  $('#log').textContent = '';
  try { await call('launch', id); } catch { /* shown as toast */ }
}

$('#newProfile').onclick = () => openEditor(null);
$('#cancelProfile').onclick = () => $('#editor').classList.add('hidden');
$('#saveProfile').onclick = async () => {
  S.profiles = await call('profile:save', { id: editingId || 'new', name: $('#pName').value.trim() || 'Profile', mc: $('#pVersion').value, rzan: $('#pRzan').checked });
  $('#editor').classList.add('hidden'); renderProfiles();
};
$('#deleteProfile').onclick = async () => {
  if (!editingId || !confirm('Delete this profile and its mods?')) return;
  S.profiles = await call('profile:delete', editingId); $('#editor').classList.add('hidden'); renderProfiles();
};
$('#loginBtn').onclick = async () => { try { setUser(await call('login')); } catch { /* toast */ } };

/* ---- mods ---- */
const curProfile = () => S.profiles.find((p) => p.id === $('#modProfile').value);
function renderMods() {
  const p = curProfile(); const box = $('#installed'); box.innerHTML = '';
  if (!p) return;
  if (!p.mods.length) box.innerHTML = '<div class="hint">No mods installed from Modrinth in this profile yet.</div>';
  p.mods.forEach((m) => {
    const d = document.createElement('div'); d.className = 'item';
    d.innerHTML = `<div class="info"><div class="t">${esc(m.title)}</div><div class="d">${esc(m.file)}</div></div><button class="danger">Remove</button>`;
    d.querySelector('button').onclick = async () => { p.mods = await call('mods:remove', p.id, m.projectId); renderMods(); renderProfiles(); };
    box.appendChild(d);
  });
}
$('#modProfile').onchange = () => { renderMods(); $('#results').innerHTML = ''; };
$('#openFolder').onclick = () => { const p = curProfile(); if (p) call('open-folder', p.id); };
async function search() {
  const p = curProfile(); if (!p) return;
  const box = $('#results'); box.innerHTML = '<div class="hint">Searching...</div>';
  let hits = [];
  try { hits = await call('mods:search', $('#modQuery').value.trim(), p.mc); } catch { box.innerHTML = ''; return; }
  box.innerHTML = hits.length ? '' : '<div class="hint">No results for this Minecraft version.</div>';
  hits.forEach((h) => {
    const installed = p.mods.some((m) => m.projectId === h.id);
    const d = document.createElement('div'); d.className = 'item';
    d.innerHTML = `<img src="${esc(h.icon || '')}" alt=""><div class="info"><div class="t">${esc(h.title)} <span class="hint">by ${esc(h.author)}</span></div><div class="d">${esc(h.desc)}</div></div><button ${installed ? 'disabled' : ''}>${installed ? 'Installed' : 'Install'}</button>`;
    const btn = d.querySelector('button');
    btn.onclick = async () => {
      btn.disabled = true; btn.textContent = 'Installing...';
      try { p.mods = await call('mods:install', p.id, h.id, h.title); btn.textContent = 'Installed'; renderMods(); renderProfiles(); }
      catch { btn.disabled = false; btn.textContent = 'Install'; }
    };
    box.appendChild(d);
  });
}
$('#modSearch').onclick = search;
$('#modQuery').addEventListener('keydown', (e) => { if (e.key === 'Enter') search(); });

/* ---- settings ---- */
$('#saveSettings').onclick = async () => { S.settings = await call('settings:save', { ram: $('#sRam').value, java: $('#sJava').value.trim() }); toast('Saved'); };

window.api.on('status', (s) => { $('#status').textContent = s; });
window.api.on('log', (l) => { const p = $('#log'); p.textContent += l + '\n'; p.scrollTop = p.scrollHeight; if (p.textContent.length > 20000) p.textContent = p.textContent.slice(-10000); });
window.api.on('user', setUser);

(async () => {
  S = await call('state');
  setUser(S.user);
  $('#sRam').value = S.settings.ram; $('#sJava').value = (S.settings.java && S.settings.java !== 'java') ? S.settings.java : '';
  try { versions = await call('versions'); } catch { versions = ['1.21.11']; }
  const sel = $('#pVersion'); versions.forEach((v) => { const o = document.createElement('option'); o.value = v; o.textContent = v; sel.appendChild(o); });
  renderProfiles(); renderMods();
})();
