const { app, BrowserWindow, ipcMain, session, powerSaveBlocker, Tray, Menu, nativeImage } = require('electron');
const path = require('node:path');

const PARTITION = 'persist:gunner-browser';
let win;
let tray;
let appSuspensionBlocker = null;
let displayBlocker = null;
let quitting = false;

function createTray() {
  if (tray) return;
  const svg = '<svg xmlns="http://www.w3.org/2000/svg" width="32" height="32" viewBox="0 0 32 32"><rect width="32" height="32" rx="7" fill="#090306"/><path d="M24 7H13C5 7 5 25 15 25h9v-6h-9c-3 0-3-6 0-6h9z" fill="#ff1828"/></svg>';
  tray = new Tray(nativeImage.createFromDataURL('data:image/svg+xml;base64,' + Buffer.from(svg).toString('base64')));
  tray.setToolTip('GUNNER BROWSER');
  tray.setContextMenu(Menu.buildFromTemplate([
    { label: 'Abrir GUNNER BROWSER', click: () => { if (win) { win.show(); win.focus(); } } },
    { type: 'separator' },
    { label: 'Sair completamente', click: () => { quitting = true; app.quit(); } }
  ]));
  tray.on('double-click', () => { if (win) { win.show(); win.focus(); } });
}

function createWindow() {
  win = new BrowserWindow({
    width: 1440,
    height: 900,
    minWidth: 900,
    minHeight: 620,
    backgroundColor: '#080306',
    title: 'GUNNER BROWSER',
    autoHideMenuBar: true,
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'),
      contextIsolation: true,
      nodeIntegration: false,
      webviewTag: true,
      sandbox: false
    }
  });
  win.loadFile(path.join(__dirname, 'index.html'));
  win.on('close', (event) => {
    if (!quitting && refreshIsActive) {
      event.preventDefault();
      createTray();
      win.hide();
    }
  });
  win.on('closed', () => { win = null; });
}

let refreshIsActive = false;
app.whenReady().then(() => {
  createWindow();
  app.on('activate', () => {
    if (BrowserWindow.getAllWindows().length === 0) createWindow();
    else if (win) win.show();
  });
});
app.on('before-quit', () => {
  quitting = true;
  stopBackgroundProtection();
});

function stopBackgroundProtection() {
  refreshIsActive = false;
  if (appSuspensionBlocker !== null) {
    try { powerSaveBlocker.stop(appSuspensionBlocker); } catch {}
    appSuspensionBlocker = null;
  }
  if (displayBlocker !== null) {
    try { powerSaveBlocker.stop(displayBlocker); } catch {}
    displayBlocker = null;
  }
}

ipcMain.handle('gunner:set-refresh-active', (_event, active, keepScreenOn) => {
  refreshIsActive = Boolean(active);
  if (refreshIsActive) {
    if (appSuspensionBlocker === null) appSuspensionBlocker = powerSaveBlocker.start('prevent-app-suspension');
    if (keepScreenOn && displayBlocker === null) displayBlocker = powerSaveBlocker.start('prevent-display-sleep');
    if (!keepScreenOn && displayBlocker !== null) {
      powerSaveBlocker.stop(displayBlocker);
      displayBlocker = null;
    }
  } else stopBackgroundProtection();
  return { active: refreshIsActive };
});

ipcMain.handle('gunner:clear-data', async () => {
  const ses = session.fromPartition(PARTITION);
  const webContents = BrowserWindow.getAllWindows().flatMap(w => w.webContents.getAllWebContents?.() || []);
  await Promise.all(webContents.map(async wc => {
    try { wc.stop(); } catch {}
    try { if (wc.navigationHistory?.clear) wc.navigationHistory.clear(); } catch {}
  }));
  await ses.clearStorageData({
    storages: ['appcache', 'cookies', 'filesystem', 'indexdb', 'localstorage', 'shadercache', 'websql', 'serviceworkers', 'cachestorage', ' Trust Tokens'.trim()]
  });
  await ses.clearCache();
  try { await ses.clearAuthCache(); } catch {}
  return { ok: true };
});

ipcMain.handle('gunner:open-external', async (_event, url) => {
  const { shell } = require('electron');
  if (typeof url === 'string' && /^https?:\/\//i.test(url)) await shell.openExternal(url);
  return true;
});

app.on('window-all-closed', () => {
  if (process.platform !== 'darwin' && !refreshIsActive) app.quit();
});