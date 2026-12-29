import { Link, useNavigate } from "react-router";
import { FormEvent, useState } from "react";
import { AuthShell } from "@/components/auth/auth-shell";
import { StatusBanner, SubmitButton, TextField } from "@/components/auth/form-controls";
import { authApi, errorMessage } from "@/lib/auth-api";

export default function ForgotPasswordPage() {
  const navigate = useNavigate();
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    setBusy(true);
    const data = new FormData(event.currentTarget);
    const email = String(data.get("email")).trim().toLowerCase();
    try {
      await authApi.requestPasswordReset(email);
      sessionStorage.setItem("northstar.pendingEmail", email);
      await navigate("/reset-password");
    } catch (requestError) {
      setError(errorMessage(requestError));
    } finally {
      setBusy(false);
    }
  }

  return (
    <AuthShell>
      <header className="auth-heading">
        <h2>Reset your password</h2>
        <p>If an account exists for this email, Cognito will send a recovery code.</p>
      </header>
      <form className="form-stack" onSubmit={handleSubmit}>
        {error ? <StatusBanner>{error}</StatusBanner> : null}
        <TextField label="Email address" name="email" type="email" autoComplete="email" required />
        <SubmitButton busy={busy}>Send recovery code</SubmitButton>
        <div className="form-footer"><Link className="text-link" to="/sign-in">Return to sign in</Link></div>
      </form>
    </AuthShell>
  );
}
