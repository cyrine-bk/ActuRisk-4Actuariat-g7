import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react-swc';
import { fileURLToPath } from 'node:url';

const server = {
  port: 5173,
  strictPort: true,
  proxy: { '/api': { target: 'http://127.0.0.1:8090', changeOrigin: true } },
};

export default defineConfig({
  plugins: [react()],
  resolve: { alias: { src: fileURLToPath(new URL('./src', import.meta.url)) } },
  build: {
    rollupOptions: {
      output: {
        manualChunks: {
          mui: ['@mui/material', '@emotion/react', '@emotion/styled'],
          react: ['react', 'react-dom', 'react-router-dom'],
        },
      },
    },
  },
  server,
  preview: server,
});
