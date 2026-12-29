import { Link } from "react-router";

export default function HomePage() {
  return (
    <main className="landing-shell">
      <nav className="landing-nav" aria-label="Primary navigation">
        <Link className="brand" to="/">
          <span className="brand-mark" aria-hidden="true">N</span>
          <span>Northstar</span>
        </Link>
        <div className="nav-actions">
          <Link className="button button-ghost" to="/sign-in">Sign in</Link>
          <Link className="button button-primary" to="/sign-up">Create account</Link>
        </div>
      </nav>
      <section className="hero">
        <p className="eyebrow">Research with receipts</p>
        <h1>Market context without the black box.</h1>
        <p className="hero-copy">
          Trace every metric to its source, understand what changed, and make your own call with confidence.
        </p>
        <div className="hero-actions">
          <Link className="button button-primary button-large" to="/sign-up">Start researching</Link>
          <Link className="text-link" to="/sign-in">I already have an account <span aria-hidden="true">→</span></Link>
        </div>
      </section>
      <section className="proof-strip" aria-label="Product principles">
        <div><strong>Point-in-time</strong><span>Know what was available when.</span></div>
        <div><strong>Source-linked</strong><span>Open the evidence behind each claim.</span></div>
        <div><strong>Risk-aware</strong><span>Ranges and uncertainty, never false precision.</span></div>
      </section>
    </main>
  );
}
