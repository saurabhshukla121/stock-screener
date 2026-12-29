import { defineConfig, devices } from "@playwright/test";
import { fileURLToPath } from "node:url";

const externalBaseUrl = process.env.PLAYWRIGHT_BASE_URL;
const baseURL = externalBaseUrl ?? "http://localhost:3000";
const apiOrigin = "http://127.0.0.1:18080";
const channel = process.env.PLAYWRIGHT_BROWSER_CHANNEL;
const systemBrowser = channel ? { browserName: "chromium" as const, channel } : {};
const gradle = process.platform === "win32" ? "gradlew.bat" : "./gradlew";

if (!["localhost", "127.0.0.1", "[::1]"].includes(new URL(baseURL).hostname)) {
  throw new Error("Auth browser tests require a loopback URL backed by the test identity provider.");
}

export default defineConfig({
  testDir: "./tests/e2e",
  fullyParallel: true,
  retries: process.env.CI ? 2 : 0,
  reporter: [["list"], ["html", { open: "never" }]],
  use: {
    baseURL,
    trace: "on-first-retry",
  },
  webServer: externalBaseUrl
    ? undefined
    : [
        {
          command: `${gradle} :apps:api:bootTestRun`,
          cwd: fileURLToPath(new URL("../..", import.meta.url)),
          url: `${apiOrigin}/actuator/health`,
          timeout: 120_000,
        },
        {
          command: "pnpm build && pnpm preview",
          env: { API_ORIGIN: apiOrigin },
          url: `${baseURL}/sign-in`,
          timeout: 120_000,
        },
      ],
  projects: [
    { name: "chromium", use: { ...devices["Desktop Chrome"], ...systemBrowser } },
    { name: "mobile", use: { ...devices["iPhone 13"], ...systemBrowser } },
  ],
});
