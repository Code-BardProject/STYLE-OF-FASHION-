import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

const __dirname = path.dirname(fileURLToPath(import.meta.url));

function copyInstallerFiles(srcDir, destDir, ext) {
  if (!fs.existsSync(srcDir)) return;
  const entries = fs.readdirSync(srcDir, { withFileTypes: true });
  for (const entry of entries) {
    if (entry.isFile() && entry.name.toLowerCase().endsWith(ext)) {
      fs.mkdirSync(destDir, { recursive: true });
      fs.copyFileSync(path.join(srcDir, entry.name), path.join(destDir, entry.name));
    }
  }
}

function copyApkAssetsPlugin() {
  return {
    name: 'copy-installer-assets',
    closeBundle() {
      copyInstallerFiles(path.resolve(__dirname, 'apk'), path.resolve(__dirname, 'dist/apk'), '.apk');
      copyInstallerFiles(path.resolve(__dirname, 'iOS'), path.resolve(__dirname, 'dist/iOS'), '.ipa');
    },
  };
}

export default defineConfig({
  base: './',
  plugins: [react(), copyApkAssetsPlugin()],
  server: {
    host: '0.0.0.0',
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://127.0.0.1:8787',
        changeOrigin: true,
      },
    },
  },
  build: {
    outDir: 'dist',
    assetsInlineLimit: 0,
  },
});
