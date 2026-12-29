import { Form, Link, useLoaderData, useSearchParams } from "react-router";
import type { InstrumentResult } from "@/lib/instrument-api";

export default function InstrumentSearchPage() {
  const { items } = useLoaderData<{ items: InstrumentResult[] }>();
  const [params] = useSearchParams();
  const query = params.get("q")?.trim() ?? "";

  return (
    <main className="app-main">
      <header className="app-header">
        <div>
          <p className="eyebrow">Discover</p>
          <h1>Find an instrument</h1>
          <p>Search by company name, current symbol, or historical symbol.</p>
        </div>
      </header>
      <Form method="get" className="instrument-search-form" role="search">
        <label className="field-label" htmlFor="instrument-query">Instrument search</label>
        <div className="instrument-search-controls">
          <input className="field-input" id="instrument-query" name="q" type="search"
            key={query} defaultValue={query} maxLength={80} autoComplete="off"
            placeholder="Try ZNST, ZDEM, or Northstar" />
          <button className="button button-primary" type="submit">Search</button>
        </div>
      </Form>
      <section className="instrument-results" aria-live="polite" aria-label="Search results">
        {!query ? <p className="search-note">Enter a name or symbol to search the catalog.</p> : null}
        {query && items.length === 0 ? <p className="search-note">No instruments matched “{query}”. Try another name or symbol.</p> : null}
        {items.map((item) => (
          <article className="card instrument-result" key={`${item.listingId}-${item.matchedSymbol}`}>
            <div>
              <div className="instrument-title"><strong>{item.symbol}</strong><h2><Link to={`/app/stocks/${item.id}`}>{item.name}</Link></h2></div>
              <p>{item.exchangeName} · {item.currency} · {item.instrumentType.toLowerCase()}</p>
              {item.matchedSymbol !== item.symbol ? <p>Historical symbol: {item.matchedSymbol}</p> : null}
            </div>
            <div className="instrument-badges">
              {item.synthetic ? <span className="badge">Demo data</span> : null}
              {item.status === "DELISTED" ? <span className="badge badge-neutral">Delisted</span> : null}
            </div>
          </article>
        ))}
      </section>
      <p className="search-disclosure">Demo entries are fictional. Prices and market data are not available yet.</p>
    </main>
  );
}
