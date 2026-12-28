import { useEffect, useState } from "react";
import { CircleAlert, Loader2 } from "lucide-react";
import { ensureBackendReady } from "@/services/api";

export function BackendStatus() {
  const [attempt, setAttempt] = useState(0);
  const [state, setState] = useState<"connecting" | "ready" | "unavailable">("connecting");

  useEffect(() => {
    let active = true;
    setState("connecting");
    ensureBackendReady().then(
      () => { if (active) setState("ready"); },
      () => { if (active) setState("unavailable"); },
    );
    return () => { active = false; };
  }, [attempt]);

  if (state === "ready") return null;
  return (
    <div role="status" aria-live="polite" className="mb-5 flex items-start gap-3 rounded-xl border bg-muted/40 p-3.5 text-sm">
      {state === "connecting" ? <>
        <Loader2 className="mt-0.5 size-4 shrink-0 animate-spin text-primary" />
        <div><p className="font-medium">Connecting to LabGrid</p><p className="mt-1 text-muted-foreground">The free server may need a few minutes to start. You can enter your details now; we'll wait automatically.</p></div>
      </> : <>
        <CircleAlert className="mt-0.5 size-4 shrink-0 text-amber-500" />
        <div className="flex-1"><p className="font-medium">Server is not ready yet</p><p className="mt-1 text-muted-foreground">The connection timed out. Retry without re-entering your details.</p>
          <button type="button" onClick={() => setAttempt(a => a + 1)} className="mt-2 font-medium text-primary underline">Retry connection</button>
        </div>
      </>}
    </div>
  );
}
