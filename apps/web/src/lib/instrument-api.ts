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

export const instrumentApi = {
  search: (query: string, signal?: AbortSignal) =>
    request<{ items: InstrumentResult[] }>(`/instruments?q=${encodeURIComponent(query)}`, { signal }),
};
