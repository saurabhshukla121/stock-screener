import { request } from "@/lib/auth-api";

export type InstrumentResult = {
  id: string;
  listingId: string;
  name: string;
  instrumentType: string;
  status: "ACTIVE" | "DELISTED";
  synthetic: boolean;
  exchangeId: string;
  exchangeName: string;
  currency: string;
  symbol: string;
  matchedSymbol: string;
};

export type InstrumentDetail = {
  instrument: InstrumentResult;
  symbols: { symbol: string; validFrom: string; validTo: string | null }[];
};

export const instrumentApi = {
  search: (query: string, signal?: AbortSignal) =>
    request<{ items: InstrumentResult[] }>(`/instruments?q=${encodeURIComponent(query)}`, { signal }),
  detail: (id: string, signal?: AbortSignal) => request<InstrumentDetail>(`/instruments/${encodeURIComponent(id)}`, { signal }),
};
