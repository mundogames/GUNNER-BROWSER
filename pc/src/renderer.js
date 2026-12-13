const $ = id => document.getElementById(id);
const mainView = $('webview');
const secondView = $('second-webview');
const dialog = $('refresh-dialog');
let refreshTimer = null;
let statusTimer = null;
let active = false;
let keepScreenOn = false;
let intervalMs = 30000;
let count = 0;
let sinceClear = 0;
let startedAt = 0;
let upperWeight = 0.5;
let drag = false;

function toast(message) {
  const el = $('toast'); el.textContent = message; el.classList.add('show');
  clearTimeout(toast.timer); toast.timer = setTimeout(() => el.classList.remove('show'), 2800);
}
function normalizeAddress(value) {
  const text = value.trim(); if (!text) return '';
  if (/^https?:\/\//i.test(text)) return text;
  if (/^[a-z0-9.-]+\.[a-z]{2,}([/:?#].*)?$/i.test(text)) return 'https://' + text;
  return 'https://www.google.com/search?q=' + encodeURIComponent(text);
}
function navigate(view, value) { const url = normalizeAddress(value); if (url) view.loadURL(url); }
$('nav-form').addEventListener('submit', e => { e.preventDefault(); navigate(mainView, $('address').value); });
$('second-nav-form').addEventListener('submit', e => { e.preventDefault(); navigate(secondView, $('second-address').value); });
$('back').addEventListener('click', () => { if (mainView.canGoBack()) mainView.goBack(); });
$('back-bottom').addEventListener('click', () => {
  if (active) stopRefresh();
  else if (mainView.canGoBack()) mainView.goBack();
});
$('reload').addEventListener('click', () => mainView.reload());
mainView.addEventListener('did-navigate', e => { $('address').value = e.url; });
mainView.addEventListener('did-navigate-in-page', e => { $('address').value = e.url; });
secondView.addEventListener('did-navigate', e => { $('second-address').value = e.url; });
secondView.addEventListener('did-navigate-in-page', e => { $('second-address').value = e.url; });
for (const view of [mainView, secondView]) {
  view.addEventListener('new-window', e => window.gunner.openExternal(e.url));
}
$('menu-button').addEventListener('click', () => {
  if (!$('lower-pane').hidden) { closeSplit(); return; }
  openSplit();
});
function openSplit() {
  $('lower-pane').hidden = false; $('split-divider').hidden = false;
  $('upper-pane').style.flex = '1'; $('lower-pane').style.flex = '1';
  if (!secondView.getURL()) secondView.loadURL('https://www.google.com');
  toast('GUNNER SPLIT SCREEN ativado');
}
function closeSplit() {
  $('lower-pane').hidden = true; $('split-divider').hidden = true;
  $('upper-pane').style.flex = '1';
  secondView.stop();
  toast('Painel dividido fechado');
}
$('close-split').addEventListener('click', closeSplit);
$('swap').addEventListener('click', () => {
  const a = mainView.getURL() || 'https://www.google.com';
  const b = secondView.getURL() || 'https://www.google.com';
  mainView.loadURL(b); secondView.loadURL(a);
  $('address').value = b; $('second-address').value = a;
});
$('split-divider').addEventListener('pointerdown', e => { drag = true; e.currentTarget.setPointerCapture(e.pointerId); });
$('split-divider').addEventListener('pointermove', e => {
  if (!drag) return;
  const box = $('browser-container').getBoundingClientRect();
  upperWeight = Math.max(.25, Math.min(.75, (e.clientY - box.top) / box.height));
  $('upper-pane').style.flex = String(upperWeight);
  $('lower-pane').style.flex = String(1 - upperWeight);
});
$('split-divider').addEventListener('pointerup', () => { drag = false; });

function updateStatus() {
  const elapsed = active ? Math.floor((Date.now() - startedAt) / 1000) : 0;
  const h = String(Math.floor(elapsed / 3600)).padStart(2, '0');
  const m = String(Math.floor(elapsed % 3600 / 60)).padStart(2, '0');
  const s = String(elapsed % 60).padStart(2, '0');
  $('state').textContent = active ? 'ATIVO' : 'DESATIVADO';
  $('state').style.color = active ? '#ff334a' : '#a87982';
  $('elapsed').textContent = h + ':' + m + ':' + s;
  $('count').textContent = String(count);
  $('back-bottom').textContent = active ? 'PARAR' : '‹ VOLTAR';
  $('background-label').textContent = active ? 'EXECUÇÃO EM SEGUNDO PLANO ATIVA' : 'MODO DESKTOP';
}
async function clearData() {
  mainView.stop(); secondView.stop();
  await window.gunner.clearData();
}
async function refreshBoth() {
  if (!active) return;
  count++; sinceClear++; updateStatus();
  if (sinceClear < 4) {
    mainView.reload();
    if (!$('lower-pane').hidden) secondView.reload();
    return;
  }
  sinceClear = 0;
  const first = mainView.getURL() || 'https://www.google.com';
  const second = secondView.getURL() || 'https://www.google.com';
  try {
    await clearData();
    if (!active) return;
    mainView.loadURL(first);
    if (!$('lower-pane').hidden) secondView.loadURL(second);
  } catch (err) { toast('Falha ao limpar dados: ' + err.message); }
}
async function startRefresh() {
  const amount = Number($('interval-value').value);
  const unit = Number($('interval-unit').value);
  const ms = amount * unit;
  if (!Number.isFinite(ms) || ms < 250 || ms > 86400000) {
    toast('Usa um intervalo entre 250 ms e 24 horas.'); return;
  }
  stopRefresh(false);
  intervalMs = ms; keepScreenOn = $('keep-screen').checked;
  count = 0; sinceClear = 0; startedAt = Date.now(); active = true;
  await window.gunner.setRefreshActive(true, keepScreenOn);
  refreshTimer = setInterval(refreshBoth, intervalMs);
  statusTimer = setInterval(updateStatus, 1000);
  updateStatus(); dialog.close(); toast('Auto Refresh iniciado. Continua ativo ao minimizar.');
}
function stopRefresh(showToast = true) {
  active = false;
  if (refreshTimer) clearInterval(refreshTimer);
  if (statusTimer) clearInterval(statusTimer);
  refreshTimer = null; statusTimer = null;
  window.gunner.setRefreshActive(false, false);
  updateStatus();
  if (showToast) toast('Auto Refresh parado.');
}
$('auto-refresh').addEventListener('click', () => {
  $('interval-value').value = String(intervalMs >= 1000 ? intervalMs / 1000 : intervalMs);
  $('interval-unit').value = intervalMs >= 1000 ? '1000' : '1';
  $('keep-screen').checked = keepScreenOn;
  dialog.showModal();
});
document.querySelectorAll('[data-seconds]').forEach(button => button.addEventListener('click', () => {
  $('interval-value').value = button.dataset.seconds; $('interval-unit').value = '1000';
}));
$('start-refresh').addEventListener('click', startRefresh);
$('stop-refresh').addEventListener('click', () => { stopRefresh(); dialog.close(); });
$('dismiss-refresh').addEventListener('click', () => dialog.close());
$('clear').addEventListener('click', async () => {
  const first = mainView.getURL() || 'https://www.google.com';
  const second = secondView.getURL() || 'https://www.google.com';
  try {
    await clearData(); mainView.loadURL(first);
    if (!$('lower-pane').hidden) secondView.loadURL(second);
    toast('Cookies, cache, histórico e armazenamento local limpos.');
  } catch (err) { toast('Não foi possível limpar os dados: ' + err.message); }
});
updateStatus();
window.addEventListener('DOMContentLoaded', () => {
  setTimeout(() => $('splash')?.classList.add('done'), 3000);
});
