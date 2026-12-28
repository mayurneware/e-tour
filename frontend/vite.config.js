import { defineConfig } from 'vite';

const apiTarget = process.env.ETOUR_API_TARGET || 'http://localhost:8080';
const proxy = { '/api': apiTarget };

export default defineConfig({
  server: { proxy },
  preview: { proxy }
});
