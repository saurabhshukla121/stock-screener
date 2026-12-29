import { useState } from "react";
import type { FormEvent } from "react";
import { QRCodeSVG } from "qrcode.react";
import { useLoaderData, useOutletContext, useRevalidator } from "react-router";
import { StatusBanner, SubmitButton, TextField } from "@/components/auth/form-controls";
import { authApi, errorMessage } from "@/lib/auth-api";
import type { CurrentUser, SessionSummary, TotpSetup } from "@/lib/auth-api";

function formatDate(value: string) {
  return new Intl.DateTimeFormat(undefined, { dateStyle: "medium", timeStyle: "short" }).format(new Date(value));
}

export default function SecuritySettingsPage() {
  const user = useOutletContext<CurrentUser>();
  const { items: sessions } = useLoaderData<Awaited<ReturnType<typeof authApi.sessions>>>();
  const { revalidate } = useRevalidator();
  const [setup, setSetup] = useState<TotpSetup>();
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");

  async function beginTotpSetup() {
    setError("");
    setBusy(true);
    try {
      setSetup(await authApi.startTotpSetup());
    } catch (requestError) {
      setError(errorMessage(requestError));
    } finally {
      setBusy(false);
    }
  }

  async function confirmTotp(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    setBusy(true);
    const data = new FormData(event.currentTarget);
    try {
      await authApi.confirmTotpSetup(String(data.get("code")));
      setSetup(undefined);
      setMessage("Authenticator MFA is now active. You will be asked for a code at your next sign-in.");
      await revalidate();
    } catch (requestError) {
      setError(errorMessage(requestError));
    } finally {
      setBusy(false);
    }
  }

  async function revoke(session: SessionSummary) {
    setError("");
    try {
      await authApi.revokeSession(session.id);
      await revalidate();
    } catch (requestError) {
      setError(errorMessage(requestError));
    }
  }

  return (
      <main className="app-main">
        <header className="app-header">
          <div>
            <p className="eyebrow">Account controls</p>
            <h1>Privacy & security</h1>
            <p>Manage your sign-in protection and active application sessions.</p>
          </div>
        </header>
        <div className="form-stack" style={{ marginBottom: 20 }}>
          {error ? <StatusBanner>{error}</StatusBanner> : null}
          {message ? <StatusBanner tone="success">{message}</StatusBanner> : null}
        </div>
        <section className="settings-grid">
          <article className="card card-wide">
            <div className="card-header">
              <div><h2>Authenticator MFA</h2><p>Use a six-digit code from an authenticator application after your password.</p></div>
              <span className="badge">{user.mfaEnabled ? "Enabled" : "Optional"}</span>
            </div>
            {!user.mfaEnabled && !setup ? (
              <button className="button button-primary" type="button" onClick={beginTotpSetup} disabled={busy}>
                Set up authenticator
              </button>
            ) : null}
            {setup ? (
              <div className="mfa-setup">
                <div className="qr-frame"><QRCodeSVG value={setup.setupUri} size={126} level="M" /></div>
                <form className="form-stack" onSubmit={confirmTotp}>
                  <div><h2>Scan and verify</h2><p>Scan this code with your authenticator app, then enter the generated six-digit code.</p><div className="secret-code">{setup.secret}</div></div>
                  <TextField className="code-input" label="Authenticator code" name="code" inputMode="numeric" autoComplete="one-time-code" pattern="[0-9]{6}" maxLength={6} required />
                  <SubmitButton busy={busy}>Enable authenticator</SubmitButton>
                </form>
              </div>
            ) : null}
            {user.mfaEnabled ? <p>Authenticator MFA is active. Contact support for secure factor recovery if you lose the enrolled device.</p> : null}
          </article>
          <article className="card card-wide">
            <div className="card-header"><div><h2>Application sessions</h2><p>Review devices that currently have access to your account.</p></div></div>
            <div className="session-list">
              {sessions.length === 0 ? <p>No sessions are available yet.</p> : sessions.map((session) => (
                <div className="session-row" key={session.id}>
                  <div className="session-meta">
                    <strong>{session.deviceLabel} {session.current ? "· This session" : ""}</strong>
                    <span>Last active {formatDate(session.lastSeenAt)} · Expires {formatDate(session.expiresAt)}</span>
                  </div>
                  {!session.current ? <button className="button button-danger button-compact" type="button" onClick={() => revoke(session)}>Revoke</button> : null}
                </div>
              ))}
            </div>
          </article>
        </section>
      </main>
  );
}
