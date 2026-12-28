/**
 * Request-driven readiness for scale-to-zero hosting. Never send credentials
 * or retry a mutation until both the application and its database are ready.
 */
export class BackendReadinessError extends Error {
  constructor() {
    super("The LabGrid server did not become ready within five minutes. Please use Retry connection or try again later.");
    this.name = "BackendReadinessError";
  }
}

export function isBackendReadyResponse(value: unknown): boolean {
  if (!value || typeof value !== "object") return false;
  const data = value as Record<string, unknown>;
  return data.status === "UP" && data.database === "UP";
}

type ReadinessOptions = {
  budgetMs?: number;
  cacheMs?: number;
  now?: () => number;
  pause?: (ms: number) => Promise<void>;
};

/** Concurrent callers share one bounded health poll. There is no idle keepalive. */
export function createBackendReadinessGate(
  probe: (timeoutMs: number) => Promise<boolean>,
  { budgetMs = 300_000, cacheMs = 10_000, now = Date.now,
    pause = (ms) => new Promise<void>(resolve => setTimeout(resolve, ms)) }: ReadinessOptions = {},
) {
  let readyAt = -Infinity;
  let pending: Promise<void> | undefined;

  async function poll(): Promise<void> {
    const deadline = now() + budgetMs;
    while (now() < deadline) {
      const remaining = deadline - now();
      try {
        if (await probe(Math.min(12_000, remaining))) {
          readyAt = now();
          return;
        }
      } catch {
        // Cold-start proxy errors, connection timeouts and unavailable DB
        // are transient. Poll only the read-only readiness endpoint.
      }
      const delay = Math.min(3_000, deadline - now());
      if (delay > 0) await pause(delay);
    }
    throw new BackendReadinessError();
  }

  return function ensureReady(): Promise<void> {
    if (now() - readyAt < cacheMs) return Promise.resolve();
    if (!pending) pending = poll().finally(() => { pending = undefined; });
    return pending;
  };
}
