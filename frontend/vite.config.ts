import react from '@vitejs/plugin-react';
import { defineConfig } from 'vitest/config';

export default defineConfig({
  plugins: [react()],
  server: {
    // The dev server has no backend of its own, so API calls go to the running Docker stack,
    // whose certificate is self-signed.
    proxy: { '/api': { target: 'https://localhost', secure: false } },
  },
  test: {
    environment: 'jsdom',
    include: ['src/**/*.test.{ts,tsx}'],
    // Vitest replaces CSS with nothing, but the contrast test reads the real colors.
    css: { include: [/tokens\.css/] },
    setupFiles: './vitest.setup.ts',
  },
});
