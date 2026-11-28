import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// The Spring Boot API runs on 8080 by default. The React app calls it directly
// with CORS (allowed for 5173 and 3000 in backend/config/WebConfig.java).
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    strictPort: true,
  },
  preview: {
    port: 5173,
    strictPort: true,
  },
});
