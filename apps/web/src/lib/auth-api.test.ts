import { afterEach, describe, expect, it, vi } from "vitest";
import { authApi, ApiError } from "./auth-api";

describe("authApi", () => {
  afterEach(() => vi.restoreAllMocks());

  it("sends sign-in credentials to the same-origin API", async () => {
    const fetchMock = vi.spyOn(globalThis, "fetch").mockResolvedValue(
      new Response(JSON.stringify({ status: "AUTHENTICATED", user: { id: "1", email: "a@example.com", emailVerified: true, mfaEnabled: false } }), {
        status: 200,
        headers: { "Content-Type": "application/json" },
      }),
    );

    await authApi.signIn("a@example.com", "correct horse battery staple");

    expect(fetchMock).toHaveBeenCalledWith("/api/auth/sign-in", expect.objectContaining({
      method: "POST",
      credentials: "include",
      body: JSON.stringify({ email: "a@example.com", password: "correct horse battery staple" }),
    }));
  });

  it("turns problem details into a stable API error", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValue(
      new Response(JSON.stringify({ detail: "Email or password is incorrect.", code: "INVALID_CREDENTIALS" }), {
        status: 401,
        headers: { "Content-Type": "application/problem+json" },
      }),
    );

    await expect(authApi.signIn("a@example.com", "bad password")).rejects.toEqual(
      expect.objectContaining({ message: "Email or password is incorrect.", status: 401, code: "INVALID_CREDENTIALS" }) as ApiError,
    );
  });
});
