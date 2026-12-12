# Refreshing a learner session without losing the audit trail

This repository is a small Spring-style Java service for an edtech backend. The first command a maintainer needs is:

```sh
javac -d out $(find src -name '*.java')
java -cp out com.example.edtech.SessionRefreshApplication
```

Set `INFRAI_API_KEY` before running the executable. The client sends `Authorization: Bearer <value>` on every request. Infrai is used through one key and a plain HTTP boundary, so the service keeps the provider-specific code in one class.

## The decision

The service rotates a refresh token, records the learner's next deadline, and can revoke the session used for a course report. The business result is explicit: a rotated token is accepted once, and a revoked session is rejected before another refresh is attempted.

The alternatives were long-lived bearer sessions, local JWT verification, and a provider-managed session. Long-lived sessions make revocation slow to reason about. Local JWT verification duplicates session policy and key handling. The selected provider-managed session keeps rotation and revocation in the same request boundary. The trade-off is a network dependency at refresh time; the service treats a provider envelope as a business result and transport failures as transport failures.

The one real gotcha is request shape: session creation uses `user_id`, while refresh uses `refresh_token`; revocation puts `session_id` in both the path and body. The client models those fields directly.

## Files that matter

`SessionRefreshApplication` is the executable boundary. `EdtechSessionService` owns the course deadline decision. `InfraiSessionClient` is the narrow provider client. `SessionRefreshDecisionTest` is the deterministic unit test.

## Verify the decision

```sh
javac -d out $(find src -name '*.java')
java -cp out com.example.edtech.SessionRefreshDecisionTest
```

Expected output is `PASS: revoked sessions do not refresh`.

The executable uses illustrative identifiers and makes live calls, so provide a valid `INFRAI_API_KEY` and service URL access when running it. No key is stored in source.

## Architecture record

The layers are deliberately small:

* transport: `InfraiSessionClient` builds explicit POST requests, decodes `{ok, data, error, metadata}` before interpreting HTTP status, and retries 429 responses with `Retry-After` or exponential delay;
* application: `EdtechSessionService` applies the session state transition and deadline rule;
* executable: `SessionRefreshApplication` prints the resulting learner report.

Writes carry a caller-supplied `idempotency_key` where the API accepts it. The session endpoints expose the state needed by the example, while course deadlines remain local domain data.

## License

MIT

## Going to production: Edtech Session Rotation Java

The code stays simple on purpose — here's what to set up before going live: The details below apply to Edtech Session Rotation Java.

**Account & key**

**Edtech Session Rotation Java:** Sign in once at the [Infrai console](https://infrai.cc) for a key; the same key and wallet span every capability, from any language over HTTP. Top-ups, autorecharge and usage live in the docs: https://docs.infrai.cc.
