import { useState } from "react";
import type { FormEvent } from "react";
import { Link, useNavigate, useSearchParams } from "react-router";
import { AuthShell } from "@/components/auth/auth-shell";
import { PasswordField, StatusBanner, SubmitButton, TextField } from "@/components/auth/form-controls";
import { authApi, errorMessage } from "@/lib/auth-api";
import { postSignInPath } from "@/lib/auth-navigation";

export default function SignInPage() {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const notice = searchParams.has("verified")
    ? "Your email is verified. You can sign in now."
    : searchParams.has("reset")
      ? "Your password has been updated. Sign in with your new password."
      : "";

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    setBusy(true);
    const data = new FormData(event.currentTarget);
    const destination = postSignInPath(searchParams.get("next"));
    try {
      const result = await authApi.signIn(String(data.get("email")), String(data.get("password")));
      if (result.status === "TOTP_REQUIRED") {
        sessionStorage.setItem("northstar.authChallenge", result.challengeToken);
        sessionStorage.setItem("northstar.postSignInPath", destination);
        await navigate("/sign-in/mfa");
        return;
      }
      sessionStorage.removeItem("northstar.authChallenge");
      sessionStorage.removeItem("northstar.postSignInPath");
      await navigate(destination, { replace: true });
    } catch (requestError) {
      setError(errorMessage(requestError));
    } finally {
      setBusy(false);
    }
  }

  return (
    <AuthShell alternate={{ prompt: "New to Northstar?", label: "Create an account", href: "/sign-up" }}>
      <header className="auth-heading">
        <h2>Welcome back</h2>
        <p>Sign in to continue your research.</p>
      </header>
      <form className="form-stack" onSubmit={handleSubmit}>
        {error ? <StatusBanner>{error}</StatusBanner> : null}
        {notice ? <StatusBanner tone="success">{notice}</StatusBanner> : null}
        <TextField label="Email address" name="email" type="email" autoComplete="email" required />
        <div className="field">
          <span className="field-row">
            <span />
            <Link className="subtle-link" to="/forgot-password">Forgot password?</Link>
          </span>
          <PasswordField label="Password" name="password" autoComplete="current-password" required />
        </div>
        <SubmitButton busy={busy}>Sign in</SubmitButton>
      </form>
    </AuthShell>
  );
}
