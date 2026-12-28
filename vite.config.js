import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

const __dirname = path.dirname(fileURLToPath(import.meta.url));

function copyApkAssetsPlugin() {
  return {
    name: 'copy-apk-assets',
    closeBundle() {
      const srcDir = path.resolve(__dirname, 'apk');
      if (!fs.existsSync(srcDir)) return;
      const apkFiles = fs
        .readdirSync(srcDir)
        .filter((file) => file.toLowerCase().endsWith('.apk'));
      if (apkFiles.length === 0) return;
      const destDir = path.resolve(__dirname, 'dist/apk');
      fs.mkdirSync(destDir, { recursive: true });
      for (const file of apkFiles) {
        fs.copyFileSync(path.join(srcDir, file), path.join(destDir, file));
      }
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
