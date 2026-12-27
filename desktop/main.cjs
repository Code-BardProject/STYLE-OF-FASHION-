const path = require('node:path');
const { app, BrowserWindow, shell } = require('electron');

const modeArg = process.argv.find((arg) => arg.startsWith('--mode='));
const APP_MODE = (
  (modeArg ? modeArg.split('=')[1] : process.env.APP_MODE) ||
  (app.getName().toLowerCase().includes('admin') ? 'admin' : 'user')
).toLowerCase() === 'admin'
  ? 'admin'
  : 'user';

function createWindow() {
  const isAdmin = APP_MODE === 'admin';
  const win = new BrowserWindow({
    width: isAdmin ? 1360 : 1240,
    height: 860,
    minWidth: 960,
    minHeight: 640,
    title: isAdmin ? 'ADMIN — Стиль Моды' : 'Стиль Моды',
    icon: path.join(__dirname, '..', 'assets', 'icon', 'stilmody_deer_icon.jpg'),
    autoHideMenuBar: true,
    webPreferences: {
      contextIsolation: true,
      nodeIntegration: false,
    },
  });

  const indexHtml = path.join(__dirname, '..', 'dist', 'index.html');
  win.loadFile(indexHtml, { query: { mode: APP_MODE } });

  win.webContents.setWindowOpenHandler(({ url }) => {
    if (/^https?:\/\//i.test(url)) {
      shell.openExternal(url);
      return { action: 'deny' };
    }
    return { action: 'allow' };
  });
}

app.whenReady().then(() => {
  createWindow();
  app.on('activate', () => {
    if (BrowserWindow.getAllWindows().length === 0) createWindow();
  });
});

app.on('window-all-closed', () => {
  if (process.platform !== 'darwin') app.quit();
});
