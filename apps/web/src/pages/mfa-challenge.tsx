import { useState } from "react";
import type { FormEvent } from "react";
import { Link, useNavigate } from "react-router";
import { AuthShell } from "@/components/auth/auth-shell";
import { StatusBanner, SubmitButton, TextField } from "@/components/auth/form-controls";
import { authApi, errorMessage } from "@/lib/auth-api";
import { postSignInPath } from "@/lib/auth-navigation";

export default function MfaChallengePage() {
  const navigate = useNavigate();
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const challenge = sessionStorage.getItem("northstar.authChallenge");
    if (!challenge) {
      await navigate("/sign-in", { replace: true });
      return;
    }
    setError("");
    setBusy(true);
    const data = new FormData(event.currentTarget);
    try {
      await authApi.confirmTotpSignIn(challenge, String(data.get("code")));
      sessionStorage.removeItem("northstar.authChallenge");
      const requestedPath = sessionStorage.getItem("northstar.postSignInPath");
      sessionStorage.removeItem("northstar.postSignInPath");
      await navigate(postSignInPath(requestedPath), { replace: true });
    } catch (requestError) {
      setError(errorMessage(requestError));
    } finally {
      setBusy(false);
    }
  }

  return (
    <AuthShell story={{ kicker: "Second factor", title: "One more check, then you’re in.", description: "Your authenticator code helps keep portfolio and research data private." }}>
      <header className="auth-heading">
        <h2>Enter your security code</h2>
        <p>Use the six-digit code shown in your authenticator app.</p>
      </header>
      <form className="form-stack" onSubmit={handleSubmit}>
        {error ? <StatusBanner>{error}</StatusBanner> : null}
        <TextField
          className="code-input"
          label="Authenticator code"
          name="code"
          type="text"
          inputMode="numeric"
          autoComplete="one-time-code"
          pattern="[0-9]{6}"
          maxLength={6}
          required
        />
        <SubmitButton busy={busy}>Verify and continue</SubmitButton>
        <div className="form-footer"><Link className="text-link" to="/sign-in">Return to sign in</Link></div>
      </form>
    </AuthShell>
  );
}
