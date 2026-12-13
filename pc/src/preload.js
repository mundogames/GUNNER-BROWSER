const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('gunner', {
  setRefreshActive: (active, keepScreenOn) => ipcRenderer.invoke('gunner:set-refresh-active', active, keepScreenOn),
  clearData: () => ipcRenderer.invoke('gunner:clear-data'),
  openExternal: (url) => ipcRenderer.invoke('gunner:open-external', url)
});