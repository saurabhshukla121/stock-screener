import { Link, useLoaderData } from "react-router";
import type { InstrumentDetail } from "@/lib/instrument-api";

export default function InstrumentDetailPage() {
  const { instrument, symbols } = useLoaderData<InstrumentDetail>();
  return (
    <main className="app-main">
      <Link className="subtle-link" to="/app/search">← Back to search</Link>
      <header className="app-header instrument-detail-header">
        <div>
          <p className="eyebrow">Instrument</p>
          <h1>{instrument.name}</h1>
          <p>{instrument.symbol} · {instrument.exchangeName} · {instrument.currency}</p>
        </div>
        <div className="instrument-badges">
          {instrument.synthetic ? <span className="badge">Demo data</span> : null}
          {instrument.status === "DELISTED" ? <span className="badge badge-neutral">Delisted</span> : null}
        </div>
      </header>
      <section className="settings-grid" aria-label="Instrument details">
        <article className="card">
          <h2>Listing</h2>
          <p>{instrument.instrumentType.toLowerCase()} on {instrument.exchangeName}</p>
          <p>Exchange code: {instrument.exchangeId}</p>
          <p>Currency: {instrument.currency}</p>
        </article>
        <article className="card">
          <h2>Symbol history</h2>
          <ul className="symbol-history">
            {symbols.map((period) => (
              <li key={`${period.symbol}-${period.validFrom}`}>
                <strong>{period.symbol}</strong>
                <span>{period.validFrom} to {period.validTo ?? "present"}</span>
              </li>
            ))}
          </ul>
        </article>
      </section>
      <p className="search-disclosure">This catalog entry is fictional demo data. Quotes, filings, and valuations are not available yet.</p>
    </main>
  );
}
