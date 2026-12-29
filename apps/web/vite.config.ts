import react from "@vitejs/plugin-react";
import { defineConfig, loadEnv } from "vite";

export default defineConfig(({ mode }) => {
  const { API_ORIGIN = "http://localhost:8080" } = loadEnv(mode, process.cwd(), "API_ORIGIN");

  return {
    plugins: [react()],
    resolve: { tsconfigPaths: true },
    server: {
      host: "localhost",
      port: 3000,
      strictPort: true,
      proxy: { "^/api(?:/|$)": { target: API_ORIGIN } },
      headers: {
        "Referrer-Policy": "strict-origin-when-cross-origin",
        "X-Content-Type-Options": "nosniff",
        "X-Frame-Options": "DENY",
        "Permissions-Policy": "camera=(), microphone=(), geolocation=(), payment=()",
        "Content-Security-Policy-Report-Only": [
          "default-src 'self'",
          "base-uri 'self'",
          "object-src 'none'",
          "frame-ancestors 'none'",
          "form-action 'self'",
          "img-src 'self' data:",
          "style-src 'self' 'unsafe-inline'",
          "script-src 'self' 'unsafe-inline'",
          "connect-src 'self' ws: wss:",
        ].join("; "),
      },
    },
    preview: { host: "localhost", port: 3000, strictPort: true },
  };
});
