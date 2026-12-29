import { createBrowserRouter, Link, replace, useRevalidator } from "react-router";
import type { LoaderFunctionArgs } from "react-router";
import { AppShell } from "@/components/app/app-shell";
import { ApiError, authApi } from "@/lib/auth-api";
import { signInPath } from "@/lib/auth-navigation";
import ForgotPasswordPage from "@/pages/forgot-password";
import HomePage from "@/pages/home";
import InstrumentSearchPage from "@/pages/instrument-search";
import InstrumentDetailPage from "@/pages/instrument-detail";
import { instrumentApi } from "@/lib/instrument-api";
import MfaChallengePage from "@/pages/mfa-challenge";
import ResetPasswordPage from "@/pages/reset-password";
import SecuritySettingsPage from "@/pages/security-settings";
import SignInPage from "@/pages/sign-in";
import SignUpPage from "@/pages/sign-up";
import VerifyEmailPage from "@/pages/verify-email";
import WorkspacePage from "@/pages/workspace";

async function loadProtected<T>(request: Request, load: (signal: AbortSignal) => Promise<T>) {
  try {
    return await load(request.signal);
  } catch (error) {
    if (error instanceof ApiError && error.status === 401) {
      const { pathname, search } = new URL(request.url);
      throw replace(signInPath(pathname + search));
    }
    throw error;
  }
}

function WorkspaceUnavailable() {
  const { revalidate, state } = useRevalidator();
  return (
    <main className="app-main">
      <h1>Could not load your workspace</h1>
      <button className="button button-primary" type="button" disabled={state === "loading"} onClick={() => void revalidate()}>
        {state === "loading" ? "Retrying…" : "Try again"}
      </button>
    </main>
  );
}

export const router = createBrowserRouter([
  { path: "/", Component: HomePage },
  { path: "/sign-in", Component: SignInPage },
  {
    path: "/sign-in/mfa",
    loader: () => sessionStorage.getItem("northstar.authChallenge") ? null : replace("/sign-in"),
    HydrateFallback: () => null,
    Component: MfaChallengePage,
  },
  { path: "/sign-up", Component: SignUpPage },
  { path: "/verify-email", Component: VerifyEmailPage },
  { path: "/forgot-password", Component: ForgotPasswordPage },
  { path: "/reset-password", Component: ResetPasswordPage },
  {
    path: "/app",
    loader: ({ request }: LoaderFunctionArgs) => loadProtected(request, authApi.me),
    shouldRevalidate: ({ currentUrl, nextUrl, defaultShouldRevalidate }) =>
      currentUrl.pathname !== nextUrl.pathname || defaultShouldRevalidate,
    Component: AppShell,
    HydrateFallback: () => <main className="app-main" role="status">Loading your workspace…</main>,
    ErrorBoundary: WorkspaceUnavailable,
    children: [
      { index: true, Component: WorkspacePage },
      {
        path: "search",
        loader: ({ request }: LoaderFunctionArgs) =>
          loadProtected(request, (signal) => instrumentApi.search(new URL(request.url).searchParams.get("q") ?? "", signal)),
        Component: InstrumentSearchPage,
      },
      {
        path: "stocks/:id",
        loader: ({ request, params }: LoaderFunctionArgs) =>
          loadProtected(request, (signal) => instrumentApi.detail(params.id ?? "", signal)),
        Component: InstrumentDetailPage,
      },
      {
        path: "settings/security",
        loader: ({ request }: LoaderFunctionArgs) => loadProtected(request, authApi.sessions),
        Component: SecuritySettingsPage,
      },
    ],
  },
  {
    path: "*",
    Component: () => <main className="app-main"><h1>Page not found</h1><Link to="/">Back to Northstar</Link></main>,
  },
]);
