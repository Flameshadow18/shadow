import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

const wolProxy = {
  '/wol-proxy': {
    target: 'https://wol.jw.org',
    changeOrigin: true,
    rewrite: (path) => path.replace(/^\/wol-proxy/, '')
  }
};

export default defineConfig({
  base: '/shadow/',
  plugins: [react()],
  build: {
    outDir: 'dist',
    emptyOutDir: true,
  },
  server: {
    port: 3000,
    host: true,
    proxy: wolProxy
  },
  preview: {
    proxy: wolProxy
  }
});
