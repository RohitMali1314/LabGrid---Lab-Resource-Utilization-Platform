import { test } from "node:test";
import assert from "node:assert/strict";
import { BackendReadinessError, createBackendReadinessGate, isBackendReadyResponse } from "../src/services/backend-readiness.ts";

test("only application and database readiness counts as ready", () => {
  assert.equal(isBackendReadyResponse({status:"UP",database:"UP"}), true);
  for (const response of [null, "<html>waking up</html>", {status:"UP"}, {status:"UP",database:"DOWN"}, {status:"DOWN",database:"UP"}]) {
    assert.equal(isBackendReadyResponse(response), false);
  }
});

test("handles a cold start longer than the old 90 second timeout without duplicate probes", async () => {
  let time = 0, calls = 0;
  const gate = createBackendReadinessGate(async () => {
    calls++;
    if (time < 150_000) throw new Error("Cold start");
    return true;
  }, { now: () => time, pause: async ms => {time += ms;} });
  await Promise.all([gate(),gate(),gate()]);
  assert.equal(time, 150_000);
  assert.equal(calls,51);
  await gate();
  assert.equal(calls,51);
});

test("bounded timeout, then manual retry can recover", async () => {
  let time = 0, ready = false, calls = 0;
  const gate = createBackendReadinessGate(async () => {calls++; return ready;},
    { budgetMs: 9_000, now: () => time, pause: async ms => {time += ms;} });
  await assert.rejects(gate(), BackendReadinessError);
  assert.equal(time,9000);
  assert.equal(calls,3);
  ready = true;
  await gate();
  assert.equal(calls,4);
});

test("rechecks readiness when the cache expires", async () => {
  let time = 0, calls = 0;
  const gate = createBackendReadinessGate(async () => {calls++; return true;}, {now: () => time});
  await gate();
  time = 9_000; await gate(); assert.equal(calls,1);
  time = 11_000; await gate(); assert.equal(calls,2);
});
