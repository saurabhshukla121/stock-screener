export type AuthenticatedResponse = {
  status: "AUTHENTICATED";
  user: CurrentUser;
};

export type TotpRequiredResponse = {
  status: "TOTP_REQUIRED";
  challengeToken: string;
};

export type SignInResponse = AuthenticatedResponse | TotpRequiredResponse;

export type CurrentUser = {
  id: string;
  email: string;
  emailVerified: boolean;
  mfaEnabled: boolean;
};

export type SessionSummary = {
  id: string;
  current: boolean;
  createdAt: string;
  lastSeenAt: string;
  expiresAt: string;
  deviceLabel: string;
};

export type TotpSetup = {
  secret: string;
  setupUri: string;
};

type Problem = {
  title?: string;
  detail?: string;
  code?: string;
  status?: number;
};

export class ApiError extends Error {
  constructor(
    message: string,
    readonly status: number,
    readonly code = "REQUEST_FAILED",
  ) {
    super(message);
  }
}

function readCookie(name: string): string | undefined {
  if (typeof document === "undefined") return undefined;
  const prefix = `${encodeURIComponent(name)}=`;
  return document.cookie
    .split("; ")
    .find((part) => part.startsWith(prefix))
    ?.slice(prefix.length);
}

export async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const method = (init.method ?? "GET").toUpperCase();
  const headers = new Headers(init.headers);
  if (init.body && !headers.has("Content-Type")) headers.set("Content-Type", "application/json");
  if (!["GET", "HEAD", "OPTIONS"].includes(method)) {
    const csrf = readCookie("XSRF-TOKEN");
    if (csrf) headers.set("X-CSRF-Token", decodeURIComponent(csrf));
  }

  const response = await fetch(`/api${path}`, {
    ...init,
    headers,
    credentials: "include",
    cache: "no-store",
  });

  if (!response.ok) {
    const problem = (await response.json().catch(() => ({}))) as Problem;
    throw new ApiError(problem.detail ?? problem.title ?? "The request could not be completed.", response.status, problem.code);
  }

  if (response.status === 204) return undefined as T;
  return (await response.json()) as T;
}

export const authApi = {
  register: (email: string, password: string) =>
    request<{ status: "VERIFICATION_REQUIRED" }>("/auth/register", {
      method: "POST",
      body: JSON.stringify({ email, password }),
    }),
  verifyEmail: (email: string, code: string) =>
    request<void>("/auth/confirm-registration", { method: "POST", body: JSON.stringify({ email, code }) }),
  resendVerification: (email: string) =>
    request<void>("/auth/resend-confirmation", { method: "POST", body: JSON.stringify({ email }) }),
  signIn: (email: string, password: string) =>
    request<SignInResponse>("/auth/sign-in", { method: "POST", body: JSON.stringify({ email, password }) }),
  confirmTotpSignIn: (challengeToken: string, code: string) =>
    request<AuthenticatedResponse>("/auth/sign-in/totp", {
      method: "POST",
      body: JSON.stringify({ challengeToken, code }),
    }),
  requestPasswordReset: (email: string) =>
    request<void>("/auth/password-reset", { method: "POST", body: JSON.stringify({ email }) }),
  confirmPasswordReset: (email: string, code: string, newPassword: string) =>
    request<void>("/auth/password-reset/confirm", {
      method: "POST",
      body: JSON.stringify({ email, code, newPassword }),
    }),
  me: (signal?: AbortSignal) => request<CurrentUser>("/me", { signal }),
  logout: () => request<void>("/auth/logout", { method: "POST" }),
  sessions: (signal?: AbortSignal) => request<{ items: SessionSummary[] }>("/me/sessions", { signal }),
  revokeSession: (id: string) => request<void>(`/me/sessions/${encodeURIComponent(id)}`, { method: "DELETE" }),
  startTotpSetup: () => request<TotpSetup>("/auth/mfa/totp/setup", { method: "POST" }),
  confirmTotpSetup: (code: string) =>
    request<void>("/auth/mfa/totp/confirm", { method: "POST", body: JSON.stringify({ code }) }),
};

export function errorMessage(error: unknown): string {
  return error instanceof ApiError ? error.message : "Something went wrong. Please try again.";
}
