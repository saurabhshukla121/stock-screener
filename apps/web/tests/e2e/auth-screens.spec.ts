import { randomUUID } from "node:crypto";
import { expect, test } from "@playwright/test";
import type { Page } from "@playwright/test";

const originalPassword = "Initial-password-1!";
const newPassword = "Recovery-password-2!";

async function signIn(page: Page, email: string, password: string) {
  await page.getByLabel("Email address").fill(email);
  await page.getByLabel("Password", { exact: true }).fill(password);
  await page.getByRole("button", { name: "Sign in", exact: true }).click();
}

async function register(page: Page, email: string) {
  await page.goto("/sign-up");
  await page.getByLabel("Email address").fill(email);
  await page.getByLabel("Password", { exact: true }).fill(originalPassword);
  await page.getByLabel("Confirm password").fill(originalPassword);
  await page.getByRole("button", { name: "Create account" }).click();
  await expect(page).toHaveURL(/\/verify-email$/);
  await expect(page.getByLabel("Email address")).toHaveValue(email);
  await page.getByRole("button", { name: "Send a new code" }).click();
  await expect(page.getByRole("status")).toContainText("fresh verification code");
  await page.getByLabel("Verification code").fill("111111");
  await page.getByRole("button", { name: "Verify email" }).click();
  await expect(page.getByRole("status")).toContainText("email is verified");
}

test("protected screens redirect to sign-in without an application session", async ({ page }) => {
  await page.goto("/app/settings/security");
  await expect(page).toHaveURL(/\/sign-in\?next=%2Fapp%2Fsettings%2Fsecurity$/);
  await expect(page.getByRole("heading", { name: "Welcome back" })).toBeVisible();
});

test("sign-in screen is accessible and links to recovery", async ({ page }) => {
  await page.goto("/sign-in?verified=1");
  await expect(page.getByRole("heading", { name: "Welcome back" })).toBeVisible();
  await expect(page.locator(".status-banner.success")).toContainText("email is verified");
  await expect(page.getByLabel("Email address")).toBeVisible();
  await expect(page.getByLabel("Password", { exact: true })).toBeVisible();
  await expect(page.getByRole("link", { name: "Create an account" })).toBeVisible();
  await page.getByRole("link", { name: "Forgot password?" }).click();
  await expect(page.getByRole("heading", { name: "Reset your password" })).toBeVisible();
});

test("sign-up screen validates matching passwords", async ({ page }) => {
  await page.goto("/sign-up");
  await page.getByLabel("Email address").fill("investor@example.com");
  await page.getByLabel("Password", { exact: true }).fill("long-enough-password");
  await page.getByLabel("Confirm password").fill("different-password");
  await page.getByRole("button", { name: "Create account" }).click();
  await expect(page.locator(".status-banner[role='alert']")).toContainText("passwords do not match");
});

test("registration, verification, password reset and sign-in use the Spring API", async ({ page }) => {
  const email = `reset-${randomUUID()}@example.test`;
  await register(page, email);

  await page.getByRole("link", { name: "Forgot password?" }).click();
  await page.getByLabel("Email address").fill(email);
  await page.getByRole("button", { name: "Send recovery code" }).click();
  await expect(page).toHaveURL(/\/reset-password$/);
  await expect(page.getByLabel("Email address")).toHaveValue(email);
  await page.getByLabel("Recovery code").fill("222222");
  await page.getByLabel("New password", { exact: true }).fill(newPassword);
  await page.getByLabel("Confirm new password").fill(newPassword);
  await page.getByRole("button", { name: "Update password" }).click();
  await expect(page.getByRole("status")).toContainText("password has been updated");

  await signIn(page, email, originalPassword);
  await expect(page.getByRole("alert")).toContainText("Email or password is incorrect");
  await signIn(page, email, newPassword);
  await expect(page).toHaveURL(/\/app$/);
  await expect(page.getByRole("heading", { name: /Welcome, reset-/ })).toBeVisible();
  const cookies = await page.context().cookies();
  expect(cookies).toEqual(expect.arrayContaining([
    expect.objectContaining({ name: "northstar_session", httpOnly: true, sameSite: "Lax" }),
    expect.objectContaining({ name: "XSRF-TOKEN", httpOnly: false }),
  ]));
  await page.getByRole("button", { name: "Sign out" }).click();
  await expect(page).toHaveURL(/\/sign-in$/);
  expect((await page.context().cookies()).map(({ name }) => name)).not.toContain("northstar_session");
});

test("optional MFA and per-device revocation preserve protected deep links", async ({ page, context }) => {
  const email = `mfa-${randomUUID()}@example.test`;
  const securityPath = "/app/settings/security?source=bookmark";
  await register(page, email);
  await page.goto(securityPath);
  await expect(page).toHaveURL(/\/sign-in\?next=%2Fapp%2Fsettings%2Fsecurity%3Fsource%3Dbookmark$/);
  await signIn(page, email, originalPassword);
  await expect(page).toHaveURL(/\/app\/settings\/security\?source=bookmark$/);
  await expect(page.getByText("This session", { exact: false })).toBeVisible();
  await page.getByRole("button", { name: "Set up authenticator" }).click();
  await expect(page.getByRole("heading", { name: "Scan and verify" })).toBeVisible();
  await page.getByLabel("Authenticator code").fill("333333");
  await page.getByRole("button", { name: "Enable authenticator" }).click();
  await expect(page.getByText("Enabled", { exact: true })).toBeVisible();

  const firstSessionCookies = await context.cookies();
  await context.clearCookies();
  await page.goto(securityPath);
  await signIn(page, email, originalPassword);
  await expect(page).toHaveURL(/\/sign-in\/mfa$/);
  await page.getByLabel("Authenticator code").fill("000000");
  await page.getByRole("button", { name: "Verify and continue" }).click();
  await expect(page.getByRole("alert")).toContainText("security code is incorrect");
  await page.getByLabel("Authenticator code").fill("333333");
  await page.getByRole("button", { name: "Verify and continue" }).click();
  await expect(page).toHaveURL(/\/app\/settings\/security\?source=bookmark$/);
  await expect(page.getByRole("heading", { name: "Privacy & security" })).toBeVisible();

  await expect(page.getByRole("button", { name: "Revoke" })).toHaveCount(1);
  await page.getByRole("button", { name: "Revoke" }).click();
  await expect(page.getByRole("button", { name: "Revoke" })).toHaveCount(0);
  await page.reload();
  await expect(page.getByRole("heading", { name: "Privacy & security" })).toBeVisible();
  await page.getByRole("button", { name: "Sign out" }).click();
  await expect(page).toHaveURL(/\/sign-in$/);
  await page.goto("/sign-in/mfa");
  await expect(page).toHaveURL(/\/sign-in$/);

  await context.addCookies(firstSessionCookies);
  await page.goto(securityPath);
  await expect(page).toHaveURL(/\/sign-in\?next=/);
});
