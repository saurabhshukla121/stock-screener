import { mkdir } from "node:fs/promises";
import { fileURLToPath } from "node:url";
import path from "node:path";
import { chromium, devices } from "@playwright/test";

const baseURL = process.env.PLAYWRIGHT_BASE_URL ?? "http://localhost:3000";
const channel = process.env.PLAYWRIGHT_BROWSER_CHANNEL;
const outputDirectory = fileURLToPath(new URL("../artifacts/", import.meta.url));

await mkdir(outputDirectory, { recursive: true });

const browser = await chromium.launch({ headless: true, channel });
const checks = [
  { name: "desktop", viewport: { width: 1440, height: 960 } },
  { name: "mobile", ...devices["iPhone 13"] },
];

try {
  for (const check of checks) {
    const context = await browser.newContext(check);
    const page = await context.newPage();
    const runtimeErrors = [];
    const responseErrors = [];
    page.on("console", (message) => {
      if (message.type() === "error" && !message.text().startsWith("Failed to load resource:")) {
        runtimeErrors.push(message.text());
      }
    });
    page.on("pageerror", (error) => runtimeErrors.push(error.message));
    page.on("response", (response) => {
      if (response.status() >= 400) responseErrors.push(`${response.status()} ${response.url()}`);
    });

    await page.goto(`${baseURL}/sign-in`, { waitUntil: "networkidle" });
    await page.getByRole("heading", { name: "Welcome back" }).waitFor();

    const hasHorizontalOverflow = await page.evaluate(() => {
      // This callback runs in the browser.
      // eslint-disable-next-line no-undef
      return document.documentElement.scrollWidth > window.innerWidth;
    });
    if (hasHorizontalOverflow) throw new Error(`${check.name}: sign-in screen has horizontal overflow`);
    if (runtimeErrors.length > 0) throw new Error(`${check.name}: ${runtimeErrors.join("; ")}`);
    if (responseErrors.length > 0) throw new Error(`${check.name}: ${responseErrors.join("; ")}`);

    await page.screenshot({
      path: path.join(outputDirectory, `sign-in-${check.name}.png`),
      fullPage: true,
    });
    await context.close();
  }
} finally {
  await browser.close();
}

console.log(`Auth UI verified at desktop and mobile widths. Screenshots: ${outputDirectory}`);
