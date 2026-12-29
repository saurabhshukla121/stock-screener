import { describe, expect, it } from "vitest";
import { postSignInPath } from "./auth-navigation";

describe("postSignInPath", () => {
  it("preserves workspace deep links", () => {
    expect(postSignInPath("/app/settings/security?source=bookmark#sessions"))
      .toBe("/app/settings/security?source=bookmark#sessions");
    expect(postSignInPath("/app?source=bookmark")).toBe("/app?source=bookmark");
  });

  it.each([null, "//example.test/app", "https://example.test/app", "/app/%2e%2e/sign-in", "/app/../sign-in"])(
    "falls back to the workspace for %s",
    (url) => expect(postSignInPath(url)).toBe("/app"),
  );
});
