import { useNavigate } from "react-router";
import { FormEvent, useState } from "react";
import { AuthShell } from "@/components/auth/auth-shell";
import { PasswordField, StatusBanner, SubmitButton, TextField } from "@/components/auth/form-controls";
import { authApi, errorMessage } from "@/lib/auth-api";

export default function SignUpPage() {
  const navigate = useNavigate();
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    const data = new FormData(event.currentTarget);
    const password = String(data.get("password"));
    const confirmation = String(data.get("confirmPassword"));
    if (password !== confirmation) {
      setError("The passwords do not match.");
      return;
    }
    setBusy(true);
    const email = String(data.get("email")).trim().toLowerCase();
    try {
      await authApi.register(email, password);
      sessionStorage.setItem("northstar.pendingEmail", email);
      await navigate("/verify-email");
    } catch (requestError) {
      setError(errorMessage(requestError));
    } finally {
      setBusy(false);
    }
  }

  return (
    <AuthShell
      alternate={{ prompt: "Already have an account?", label: "Sign in", href: "/sign-in" }}
      story={{ kicker: "Build conviction", title: "Start with evidence. End with your own view.", description: "A research workspace designed to keep sources, assumptions and uncertainty visible." }}
    >
      <header className="auth-heading">
        <h2>Create your account</h2>
        <p>Begin with a secure, private research workspace.</p>
      </header>
      <form className="form-stack" onSubmit={handleSubmit}>
        {error ? <StatusBanner>{error}</StatusBanner> : null}
        <TextField label="Email address" name="email" type="email" autoComplete="email" required />
        <PasswordField
          label="Password"
          hint="12+ characters"
          name="password"
          autoComplete="new-password"
          minLength={12}
          required
        />
        <PasswordField label="Confirm password" name="confirmPassword" autoComplete="new-password" minLength={12} required />
        <SubmitButton busy={busy}>Create account</SubmitButton>
        <p className="legal-copy">
          By continuing, you agree to our terms and acknowledge that research outputs are informational, not investment advice.
        </p>
      </form>
    </AuthShell>
  );
}
