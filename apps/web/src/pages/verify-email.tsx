import { Link, useNavigate } from "react-router";
import { FormEvent, useEffect, useState } from "react";
import { AuthShell } from "@/components/auth/auth-shell";
import { StatusBanner, SubmitButton, TextField } from "@/components/auth/form-controls";
import { authApi, errorMessage } from "@/lib/auth-api";

export default function VerifyEmailPage() {
  const navigate = useNavigate();
  const [email, setEmail] = useState("");
  const [busy, setBusy] = useState(false);
  const [resending, setResending] = useState(false);
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;
    Promise.resolve(sessionStorage.getItem("northstar.pendingEmail") ?? "").then((pendingEmail) => {
      if (active) setEmail(pendingEmail);
    });
    return () => { active = false; };
  }, []);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    setBusy(true);
    const data = new FormData(event.currentTarget);
    const resolvedEmail = String(data.get("email")).trim().toLowerCase();
    try {
      await authApi.verifyEmail(resolvedEmail, String(data.get("code")));
      sessionStorage.removeItem("northstar.pendingEmail");
      await navigate("/sign-in?verified=1", { replace: true });
    } catch (requestError) {
      setError(errorMessage(requestError));
    } finally {
      setBusy(false);
    }
  }

  async function resend() {
    if (!email) return;
    setError("");
    setResending(true);
    try {
      await authApi.resendVerification(email);
      setMessage("A fresh verification code is on its way.");
    } catch (requestError) {
      setError(errorMessage(requestError));
    } finally {
      setResending(false);
    }
  }

  return (
    <AuthShell>
      <header className="auth-heading">
        <h2>Check your inbox</h2>
        <p>Enter the six-digit code sent to your email address.</p>
      </header>
      <form className="form-stack" onSubmit={handleSubmit}>
        {error ? <StatusBanner>{error}</StatusBanner> : null}
        {message ? <StatusBanner tone="success">{message}</StatusBanner> : null}
        <TextField label="Email address" name="email" type="email" autoComplete="email" value={email} onChange={(event) => setEmail(event.target.value)} required />
        <TextField className="code-input" label="Verification code" name="code" type="text" inputMode="numeric" autoComplete="one-time-code" pattern="[0-9]{6}" maxLength={6} required />
        <SubmitButton busy={busy}>Verify email</SubmitButton>
        <button className="button button-ghost button-block" type="button" disabled={resending || !email} onClick={resend}>
          {resending ? "Sending…" : "Send a new code"}
        </button>
        <div className="form-footer"><Link className="text-link" to="/sign-in">Return to sign in</Link></div>
      </form>
    </AuthShell>
  );
}
