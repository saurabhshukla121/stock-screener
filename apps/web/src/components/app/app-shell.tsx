import { useState } from "react";
import { Link, Outlet, useLoaderData, useNavigate } from "react-router";
import { StatusBanner } from "@/components/auth/form-controls";
import { ApiError, authApi, errorMessage } from "@/lib/auth-api";
import type { CurrentUser } from "@/lib/auth-api";

export function AppShell() {
  const navigate = useNavigate();
  const user = useLoaderData<CurrentUser>();
  const [signingOut, setSigningOut] = useState(false);
  const [error, setError] = useState("");

  async function signOut() {
    setSigningOut(true);
    setError("");
    try {
      await authApi.logout();
      await navigate("/sign-in", { replace: true });
    } catch (requestError) {
      if (requestError instanceof ApiError && requestError.status === 401) {
        await navigate("/sign-in", { replace: true });
      } else {
        setError(errorMessage(requestError));
      }
    } finally {
      setSigningOut(false);
    }
  }

  return (
    <div className="app-shell">
      <nav className="app-nav" aria-label="Application navigation">
        <Link className="brand" to="/app">
          <span className="brand-mark" aria-hidden="true">N</span>
          <span>Northstar</span>
        </Link>
        <div className="app-nav-links">
          <Link to="/app">Workspace</Link>
          <Link to="/app/search">Search</Link>
          <Link to="/app/settings/security">Security</Link>
          <button className="button button-ghost button-compact" type="button" onClick={signOut} disabled={signingOut}>
            {signingOut ? "Signing out…" : "Sign out"}
          </button>
        </div>
      </nav>
      {error ? <div className="app-main"><StatusBanner>{error}</StatusBanner></div> : null}
      <Outlet context={user} />
    </div>
  );
}
