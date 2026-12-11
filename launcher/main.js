const { app, BrowserWindow, ipcMain, shell } = require('electron');
const path = require('path');
const fs = require('fs');
const fsp = fs.promises;
const { Client } = require('minecraft-launcher-core');
const { Auth } = require('msmc');

const UA = 'RzanLauncher/1.0 (github.com/NinjaGames-Youtube/rzan-client)';
const ROOT = path.join(app.getPath('appData'), '.rzanlauncher');
const DATA = path.join(ROOT, 'launcher.json');
const FABRIC_API_ID = 'P7dR8mSH'; // Fabric API on Modrinth
const RZAN_JAR = 'rzan-client.jar';

let win;
let state = { profiles: [], settings: { ram: 4, java: 'java' }, auth: null, user: null };

function loadState() {
  try { state = Object.assign(state, JSON.parse(fs.readFileSync(DATA, 'utf8'))); } catch { /* first run */ }
  if (!state.profiles.length) {
    state.profiles.push({ id: 'default', name: 'Rzan Client 1.21.11', mc: '1.21.11', rzan: true, mods: [] });
  }
}
function saveState() { fs.mkdirSync(ROOT, { recursive: true }); fs.writeFileSync(DATA, JSON.stringify(state, null, 2)); }
const send = (ch, ...a) => { if (win && !win.isDestroyed()) win.webContents.send(ch, ...a); };

const instDir = (p) => path.join(ROOT, 'instances', p.id);
const modsDir = (p) => path.join(instDir(p), 'mods');
const getProfile = (id) => { const p = state.profiles.find((x) => x.id === id); if (!p) throw new Error('Profile not found'); return p; };

async function getJson(url) {
  const r = await fetch(url, { headers: { 'User-Agent': UA } });
  if (!r.ok) throw new Error(`${url} -> HTTP ${r.status}`);
  return r.json();
}
async function download(url, dest) {
  const r = await fetch(url, { headers: { 'User-Agent': UA } });
  if (!r.ok) throw new Error(`Download failed (${r.status}): ${url}`);
  await fsp.mkdir(path.dirname(dest), { recursive: true });
  await fsp.writeFile(dest, Buffer.from(await r.arrayBuffer()));
}

/* ---------- Modrinth ---------- */
const enc = encodeURIComponent;
async function searchMods(query, mc) {
  const facets = JSON.stringify([['project_type:mod'], ['categories:fabric'], [`versions:${mc}`]]);
  const j = await getJson(`https://api.modrinth.com/v2/search?query=${enc(query || '')}&facets=${enc(facets)}&limit=24`);
  return j.hits.map((h) => ({ id: h.project_id, title: h.title, desc: h.description, icon: h.icon_url, downloads: h.downloads, author: h.author }));
}

async function installMod(p, projectId, title, seen = new Set()) {
  if (seen.has(projectId)) return;
  seen.add(projectId);
  if (p.mods.some((m) => m.projectId === projectId)) return;
  const vers = await getJson(`https://api.modrinth.com/v2/project/${projectId}/version?loaders=${enc('["fabric"]')}&game_versions=${enc(JSON.stringify([p.mc]))}`);
  if (!vers.length) throw new Error(`No Fabric build of ${title || projectId} for Minecraft ${p.mc}`);
  const v = vers[0];
  const f = v.files.find((x) => x.primary) || v.files[0];
  await download(f.url, path.join(modsDir(p), f.filename));
  if (!title) { try { title = (await getJson(`https://api.modrinth.com/v2/project/${projectId}`)).title; } catch { title = projectId; } }
  p.mods.push({ projectId, title, file: f.filename });
  saveState();
  for (const d of v.dependencies || []) {
    if (d.dependency_type === 'required' && d.project_id) await installMod(p, d.project_id, null, seen);
  }
}

async function removeMod(p, projectId) {
  const m = p.mods.find((x) => x.projectId === projectId);
  if (!m) return;
  try { await fsp.unlink(path.join(modsDir(p), m.file)); } catch { /* already gone */ }
  p.mods = p.mods.filter((x) => x.projectId !== projectId);
  saveState();
}

/* ---------- Rzan Client mod (bundled jar) ---------- */
function bundledJar() {
  const dir = app.isPackaged ? path.join(process.resourcesPath, 'bundled') : path.join(__dirname, 'bundled');
  const f = fs.existsSync(dir) ? fs.readdirSync(dir).find((n) => n.endsWith('.jar')) : null;
  return f ? path.join(dir, f) : null;
}
async function syncRzan(p) {
  const target = path.join(modsDir(p), RZAN_JAR);
  if (!p.rzan) { try { await fsp.unlink(target); } catch { /* none */ } return; }
  if (p.mc !== '1.21.11') throw new Error('The Rzan Client mod only supports Minecraft 1.21.11. Turn it off or use 1.21.11.');
  const src = bundledJar();
  if (!src) throw new Error('This build of the launcher does not include the Rzan Client jar.');
  await installMod(p, FABRIC_API_ID, 'Fabric API');
  await fsp.mkdir(modsDir(p), { recursive: true });
  await fsp.copyFile(src, target);
}

/* ---------- Fabric ---------- */
async function ensureFabric(p) {
  const loaders = await getJson(`https://meta.fabricmc.net/v2/versions/loader/${p.mc}`);
  if (!loaders.length) throw new Error(`Fabric does not support Minecraft ${p.mc} yet`);
  const loader = (loaders.find((l) => l.loader.stable) || loaders[0]).loader.version;
  const prof = await getJson(`https://meta.fabricmc.net/v2/versions/loader/${p.mc}/${loader}/profile/json`);
  const dir = path.join(ROOT, 'shared', 'versions', prof.id);
  await fsp.mkdir(dir, { recursive: true });
  await fsp.writeFile(path.join(dir, `${prof.id}.json`), JSON.stringify(prof));
  return prof.id;
}

/* ---------- Microsoft login ---------- */
async function login(force) {
  const mgr = new Auth('select_window');
  let xbox = null;
  if (state.auth && !force) { try { xbox = await mgr.refresh(state.auth); } catch { xbox = null; } }
  if (!xbox) xbox = await mgr.launch('electron');
  state.auth = xbox.save();
  const mc = await xbox.getMinecraft();
  state.user = mc.profile ? mc.profile.name : null;
  saveState();
  return mc;
}

/* ---------- Java (bundled JRE 21, used unless a custom path is set) ---------- */
function javaExe() {
  const custom = (state.settings.java || '').trim();
  if (custom && custom !== 'java') return custom;
  const dir = app.isPackaged ? path.join(process.resourcesPath, 'bundled', 'jre') : path.join(__dirname, 'bundled', 'jre');
  const exe = path.join(dir, 'bin', 'java.exe');
  return fs.existsSync(exe) ? exe : 'java';
}

/* ---------- Launch ---------- */
let running = false;
async function launch(id) {
  if (running) throw new Error('A game is already running');
  const p = getProfile(id);
  running = true;
  try {
    send('status', 'Signing in...');
    const mc = await login(false);
    send('user', state.user);
    send('status', 'Preparing mods...');
    await fsp.mkdir(modsDir(p), { recursive: true });
    await syncRzan(p);
    send('status', 'Preparing Fabric...');
    const custom = await ensureFabric(p);
    const launcher = new Client();
    launcher.on('debug', (m) => send('log', String(m)));
    launcher.on('data', (m) => send('log', String(m)));
    launcher.on('progress', (e) => send('status', `Downloading ${e.type}: ${e.task}/${e.total}`));
    launcher.on('close', (c) => { running = false; send('status', 'Game closed'); send('closed', c); });
    send('status', 'Starting Minecraft...');
    const proc = await launcher.launch({
      authorization: mc.mclc(),
      root: path.join(ROOT, 'shared'),
      version: { number: p.mc, type: 'release', custom },
      memory: { max: `${state.settings.ram}G`, min: '1G' },
      javaPath: javaExe(),
      overrides: { gameDirectory: instDir(p) }
    });
    if (!proc) { running = false; throw new Error('Minecraft failed to start. If you set a custom Java path in Settings, check it is Java 21 or newer.'); }
    send('status', 'Playing');
  } catch (e) { running = false; throw e; }
}

/* ---------- IPC ---------- */
const handle = (ch, fn) => ipcMain.handle(ch, async (_e, ...a) => {
  try { return { ok: true, data: await fn(...a) }; } catch (e) { return { ok: false, error: String(e.message || e) }; }
});

handle('state', () => ({ profiles: state.profiles, settings: state.settings, user: state.user }));
handle('versions', async () => (await getJson('https://meta.fabricmc.net/v2/versions/game')).filter((v) => v.stable).map((v) => v.version).slice(0, 40));
handle('profile:save', (p) => {
  const i = state.profiles.findIndex((x) => x.id === p.id);
  if (i >= 0) state.profiles[i] = Object.assign(state.profiles[i], { name: p.name, mc: p.mc, rzan: !!p.rzan });
  else state.profiles.push({ id: 'p' + Date.now(), name: p.name, mc: p.mc, rzan: !!p.rzan, mods: [] });
  saveState();
  return state.profiles;
});
handle('profile:delete', async (id) => {
  state.profiles = state.profiles.filter((x) => x.id !== id);
  if (!state.profiles.length) loadState();
  saveState();
  try { await fsp.rm(path.join(ROOT, 'instances', id), { recursive: true, force: true }); } catch { /* ignore */ }
  return state.profiles;
});
handle('mods:search', (q, mc) => searchMods(q, mc));
handle('mods:install', async (id, projectId, title) => { const p = getProfile(id); await installMod(p, projectId, title); return p.mods; });
handle('mods:remove', async (id, projectId) => { const p = getProfile(id); await removeMod(p, projectId); return p.mods; });
handle('settings:save', (s) => { state.settings = { ram: Math.max(1, Math.min(32, Number(s.ram) || 4)), java: s.java || 'java' }; saveState(); return state.settings; });
handle('login', async () => { await login(true); return state.user; });
handle('launch', (id) => launch(id));
handle('open-external', (url) => shell.openExternal(url));
handle('open-folder', (id) => shell.openPath(instDir(getProfile(id))));

app.whenReady().then(() => {
  loadState();
  win = new BrowserWindow({
    width: 1000, height: 650, minWidth: 860, minHeight: 560, backgroundColor: '#070a12', autoHideMenuBar: true, title: 'Rzan Launcher',
    webPreferences: { preload: path.join(__dirname, 'preload.js'), contextIsolation: true, nodeIntegration: false }
  });
  win.removeMenu();
  win.loadFile(path.join(__dirname, 'renderer', 'index.html'));
});
app.on('window-all-closed', () => app.quit());
