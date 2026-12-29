import { Link, useOutletContext } from "react-router";
import type { CurrentUser } from "@/lib/auth-api";

export default function WorkspacePage() {
  const user = useOutletContext<CurrentUser>();
  return (
      <main className="app-main">
        <header className="app-header">
          <div>
            <p className="eyebrow">Research workspace</p>
            <h1>{`Welcome, ${user.email.split("@")[0]}.`}</h1>
            <p>Explore the instrument catalog. Demo entries are fictional while reference data is being prepared.</p>
          </div>
          <Link className="button button-primary" to="/app/search">Search instruments</Link>
        </header>
        <section className="settings-grid" aria-label="Workspace status">
          <article className="card">
            <div className="card-header"><div><h2>Identity verified</h2><p>Your sign-in is backed by a dedicated Cognito environment.</p></div><span className="badge">Active</span></div>
          </article>
          <article className="card">
            <div className="card-header"><div><h2>Authenticator MFA</h2><p>Add an optional second factor from security settings.</p></div><span className="badge">{user.mfaEnabled ? "Enabled" : "Optional"}</span></div>
          </article>
        </section>
      </main>
  );
}
