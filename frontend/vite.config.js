import { defineConfig } from 'vite';

const apiTarget = process.env.ETOUR_API_TARGET || 'http://localhost:8080';

export default defineConfig({
  server: { proxy: { '/api': apiTarget } },
  preview: { proxy: { '/api': apiTarget } }
});
