import { Link } from "react-router";

type AuthShellProps = {
  children: React.ReactNode;
  alternate?: { prompt: string; label: string; href: string };
  story?: { kicker: string; title: string; description: string };
};

const defaultStory = {
  kicker: "Clarity compounds",
  title: "A calmer way to understand the market.",
  description: "Research built around evidence, data freshness and honest uncertainty—not attention-grabbing predictions.",
};

export function AuthShell({ children, alternate, story = defaultStory }: AuthShellProps) {
  return (
    <main className="auth-shell">
      <aside className="auth-story">
        <Link className="brand" to="/" aria-label="Northstar home">
          <span className="brand-mark" aria-hidden="true">N</span>
          <span>Northstar</span>
        </Link>
        <div className="story-copy">
          <span className="story-kicker">{story.kicker}</span>
          <h1>{story.title}</h1>
          <p>{story.description}</p>
        </div>
        <div className="story-signal">
          <span className="signal-dot" aria-hidden="true" />
          <span>Protected by Amazon Cognito</span>
        </div>
      </aside>
      <section className="auth-panel">
        <div className="auth-panel-top">
          {alternate ? (
            <>
              <span>{alternate.prompt}</span>
              <Link className="text-link" to={alternate.href}>{alternate.label}</Link>
            </>
          ) : null}
        </div>
        <div className="auth-content">{children}</div>
      </section>
    </main>
  );
}
