import { Link, useNavigate } from "react-router";
import { FormEvent, useEffect, useState } from "react";
import { AuthShell } from "@/components/auth/auth-shell";
import { PasswordField, StatusBanner, SubmitButton, TextField } from "@/components/auth/form-controls";
import { authApi, errorMessage } from "@/lib/auth-api";

export default function ResetPasswordPage() {
  const navigate = useNavigate();
  const [email, setEmail] = useState("");
  const [busy, setBusy] = useState(false);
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
    const data = new FormData(event.currentTarget);
    const password = String(data.get("password"));
    if (password !== String(data.get("confirmPassword"))) {
      setError("The passwords do not match.");
      return;
    }
    setBusy(true);
    try {
      await authApi.confirmPasswordReset(String(data.get("email")), String(data.get("code")), password);
      sessionStorage.removeItem("northstar.pendingEmail");
      await navigate("/sign-in?reset=1", { replace: true });
    } catch (requestError) {
      setError(errorMessage(requestError));
    } finally {
      setBusy(false);
    }
  }

  return (
    <AuthShell>
      <header className="auth-heading">
        <h2>Choose a new password</h2>
        <p>Enter the recovery code from your email and a new password.</p>
      </header>
      <form className="form-stack" onSubmit={handleSubmit}>
        {error ? <StatusBanner>{error}</StatusBanner> : null}
        <TextField label="Email address" name="email" type="email" autoComplete="email" value={email} onChange={(event) => setEmail(event.target.value)} required />
        <TextField className="code-input" label="Recovery code" name="code" type="text" inputMode="numeric" autoComplete="one-time-code" pattern="[0-9]{6}" maxLength={6} required />
        <PasswordField label="New password" hint="12+ characters" name="password" autoComplete="new-password" minLength={12} required />
        <PasswordField label="Confirm new password" name="confirmPassword" autoComplete="new-password" minLength={12} required />
        <SubmitButton busy={busy}>Update password</SubmitButton>
        <div className="form-footer"><Link className="text-link" to="/sign-in">Return to sign in</Link></div>
      </form>
    </AuthShell>
  );
}
