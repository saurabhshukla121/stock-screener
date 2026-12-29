import { forwardRef, useId, useState } from "react";

type TextFieldProps = React.InputHTMLAttributes<HTMLInputElement> & {
  label: string;
  hint?: string;
  error?: string;
};

export const TextField = forwardRef<HTMLInputElement, TextFieldProps>(function TextField(
  { label, hint, error, id: suppliedId, className = "", ...inputProps },
  ref,
) {
  const generatedId = useId();
  const id = suppliedId ?? generatedId;
  const messageId = `${id}-message`;
  return (
    <label className="field" htmlFor={id}>
      <span className="field-label">{label}</span>
      <input
        {...inputProps}
        ref={ref}
        id={id}
        className={`field-input ${className}`}
        aria-invalid={Boolean(error)}
        aria-describedby={hint || error ? messageId : undefined}
      />
      {error ? <span className="field-error" id={messageId}>{error}</span> : null}
      {!error && hint ? <span className="field-hint" id={messageId}>{hint}</span> : null}
    </label>
  );
});

type PasswordFieldProps = Omit<TextFieldProps, "type">;

export const PasswordField = forwardRef<HTMLInputElement, PasswordFieldProps>(function PasswordField(
  { label, hint, error, id: suppliedId, className = "", ...inputProps },
  ref,
) {
  const [visible, setVisible] = useState(false);
  const generatedId = useId();
  const id = suppliedId ?? generatedId;
  const messageId = `${id}-message`;
  return (
    <div className="field">
      <span className="field-row">
        <label className="field-label" htmlFor={id}>{label}</label>
        {hint ? <span className="field-hint">{hint}</span> : null}
      </span>
      <span className="input-wrap">
        <input
          {...inputProps}
          ref={ref}
          id={id}
          type={visible ? "text" : "password"}
          className={`field-input password-input ${className}`}
          aria-invalid={Boolean(error)}
          aria-describedby={error ? messageId : undefined}
        />
        <button
          className="icon-button"
          type="button"
          onClick={() => setVisible((value) => !value)}
          aria-label={visible ? "Hide password" : "Show password"}
        >
          {visible ? "Hide" : "Show"}
        </button>
      </span>
      {error ? <span className="field-error" id={messageId}>{error}</span> : null}
    </div>
  );
});

export function SubmitButton({ busy, children }: { busy: boolean; children: React.ReactNode }) {
  return (
    <button className="button button-primary button-block button-large" type="submit" disabled={busy}>
      {busy ? <span className="spinner" aria-hidden="true" /> : null}
      <span>{busy ? "Please wait" : children}</span>
    </button>
  );
}

export function StatusBanner({ tone = "error", children }: { tone?: "error" | "success"; children: React.ReactNode }) {
  return <div className={`status-banner ${tone}`} role={tone === "error" ? "alert" : "status"}>{children}</div>;
}
