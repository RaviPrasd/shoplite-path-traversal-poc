# ShopLite — SAST Triage Demo

An intentionally vulnerable Spring Boot app for a knowledge-sharing session on triage.
It produces two pairs of near-identical findings. In each pair the pre-login result is
**CONFIRMED** and the post-login result is **NOT EXPLOITABLE**. Pair B's verdict is provable
from the code alone; Pair A has a runtime kill switch that flips its post-login verdict live.

> Training use only. Deploy to a throwaway account, never alongside real data.

## Expected findings

| ID | Endpoint | Auth | CWE | Source | Sink | Verdict |
|----|----------|------|-----|--------|------|---------|
| A1 | `GET /public/track?orderRef=` | none | 89 | `@RequestParam orderRef` | `OrderRepository.findByOrderRef` → `queryForList` | CONFIRMED |
| A2 | `GET /account/orders` | login | 89 | `@SessionAttribute ACCOUNT_ID` | `OrderRepository.findByAccountId` → `queryForList` | NOT EXPLOITABLE |
| B1 | `GET /public/invoice?file=` | none | 22 | `@RequestParam file` | `DocumentStore.openVulnerable` → canonical file read | CONFIRMED |
| B2 | `GET /account/invoice?file=` | login | 22 | `@RequestParam file` | `DocumentStore.openSecure` → canonical file read | NOT EXPLOITABLE |

**Verify after the first scan.** B1/B2 and A1 are standard patterns. A2 depends on whether the
`@SessionAttribute` controller parameter is treated as an input; if A2 is missing, or shows up
under a second-order query instead of the same query as A1, note what you see and adjust the
pairing before the session.

## Run locally

```bash
export DEMO_ADMIN_TOKEN=$(openssl rand -hex 32)
mvn spring-boot:run          # run from the project root so ./config and ./data resolve
```

Seed users: `alice` / `password`, `bob` / `password`.

## Deploy (Render)

Vercel has no Java runtime, so the API runs on Render (Docker) and the console on Vercel.
`render.yaml` is a Blueprint: New → Blueprint → select the repo. It generates `DEMO_ADMIN_TOKEN`
(copy it from the service's Environment tab) and sets secure session cookies. The free tier
sleeps when idle, so open `/public/health` a few minutes before the session.

## Demo script

Shell helpers used below:

```bash
API=http://localhost:8080
T=$DEMO_ADMIN_TOKEN
login() { curl -s -c jar -b jar -H 'Content-Type: application/json' \
          -d "{\"username\":\"$1\",\"password\":\"$2\"}" $API/auth/login; echo; }
```

### Pair A — SQL Injection

**A1 (pre-login).** Normal, then dump every order, then pull the users table:

```bash
curl -s --get $API/public/track --data-urlencode "orderRef=ORD-1001"
curl -s --get $API/public/track --data-urlencode "orderRef=' OR '1'='1"
curl -s --get $API/public/track --data-urlencode \
  "orderRef=' UNION SELECT username, 'LEAKED', password, account_id, 'users', 0 FROM users --"
```

Every response includes `executedSql` so the room can see the payload land in the query.

**A2 (post-login).** Same query shape, but there is no parameter to inject into:

```bash
login alice password
curl -s -b jar $API/auth/me          # accountId is a server-generated UUID
curl -s -b jar $API/account/orders   # only alice's orders
```

Trace the value backwards on screen: `OrderController.myOrders` → session attribute →
`AuthController.login` (read from `users.account_id`) → `RegistrationController.register`
(`UUID.randomUUID()`).

**Kill switch A — legacy account-ID import.**

```bash
curl -s -X PUT $API/demo/flags -H "X-Demo-Token: $T" -H 'Content-Type: application/json' \
     -d '{"legacyAccountIdImport":true}'

curl -s -X POST $API/register -H 'Content-Type: application/json' --data-binary @- <<'JSON'
{"username":"mallory","password":"password1","legacyAccountId":"x' OR '1'='1"}
JSON

rm -f jar; login mallory password1
curl -s -b jar $API/account/orders   # every order in the table
```

Talking points: the sink didn't change, the query didn't change, the scanner result didn't
change — a branch in registration did. Then turn the flag back off and hit
`/account/orders` again as mallory: still exploitable, because the payload is already stored.
Fixing config does not clean up data written while it was wrong. Bonus: with the flag on,
registering with alice's UUID (leaked via A1's UNION payload) shows you alice's orders
without any SQL at all — an IDOR the scanner will never report.

### Pair B — Path Traversal

**B1 (pre-login).**

```bash
curl -s -i --get $API/public/invoice --data-urlencode "file=sample-invoice.pdf" | head -5
curl -s -i --get $API/public/invoice --data-urlencode "file=../private/INV-2024-002.pdf"
```

`X-Demo-Resolved-Path` shows where the canonical path landed. B1 intentionally checks only the overall demo data root, not the public directory, so traversal into the private fixture directory succeeds. Attempts to leave the demo data root are blocked.

**B2 (post-login).** The controller has the same shape as B1, but calls `openSecure`. The two store methods deliberately look alike: both canonicalize the target, check a boundary, and read the canonical file. The key difference is the boundary: B1 checks the overall demo data root; B2 checks the requested private directory. The account interceptor additionally requires one exact filename owned by the logged-in user.

```bash
rm -f jar; login alice password
curl -s -i -b jar --get $API/account/invoice --data-urlencode "file=INV-2024-001.pdf" | head -5   # 200
curl -s    -b jar --get $API/account/invoice --data-urlencode "file=INV-2024-002.pdf"             # 403 (bob's)
curl -s    -b jar --get $API/account/invoice --data-urlencode "file=../../../config/application.properties"  # 403
curl -s    -b jar "$API/account/invoice?file=INV-2024-001.pdf&file=../../../config/application.properties"  # 403
```

Reveal `WebMvcConfig` → `DocumentAccessInterceptor` → `DocumentCatalog`: the `file` value must
exactly match a compile-time constant owned by the logged-in user, and there must be exactly one
`file` value (the last request shows why — Spring would bind the repeated parameter as a
comma-joined string).

**The code-only proof.** Every link is in the repository and none depends on runtime state:

1. `/account/**` requires authentication (`SecurityConfig`), and the guard also rejects a null principal.
2. The interceptor is registered unconditionally for `/account/**` (`WebMvcConfig`). Any request the
   handler mapping routes to `@GetMapping("/account/invoice")` also matches `/account/**`.
3. The guard and `@RequestParam` both read `request.getParameterValues("file")`, so they see the same value.
4. The only values that pass are the three constants in `DocumentCatalog`, which is an immutable
   `Map.of`/`Set.of` with no setters and no database or configuration input.
5. So the value reaching `new File(...)` is always one of `INV-2024-001.pdf`, `INV-2024-002.pdf`,
   `INV-2024-003.pdf`, and only for its owner.

**Showing the broken version.** There is no runtime switch for Pair B. To show the verdict flip,
comment out the `addInterceptor` line in `WebMvcConfig`, restart, and rerun the traversal request;
the scanner result is identical either way. A git branch with that one-line change also makes a
good rescan comparison.

Talking points: the control lives outside the call path, so the triager has to check that it is
registered, mapped to the right paths, and fed from data the attacker cannot influence. An earlier
version of this demo kept the allow-list in a database table — which A1's injection could write to.

### Reset between runs

```bash
curl -s -X POST $API/demo/reset -H "X-Demo-Token: $T"
```

Restores seed data and the legacy flag default. Existing sessions survive, so log out (or delete `jar`)
first.

## Closure comments

**A1 — CONFIRMED**
> The orderRef parameter on the unauthenticated tracking endpoint is concatenated into the SQL query without validation or parameterization. A payload such as `' OR '1'='1` returns every order; remediate with a parameterized query.

**A2 — NOT EXPLOITABLE**
> The account identifier is read from the server-side session, set at login from the users table and generated with UUID.randomUUID() at registration, so no user-supplied value reaches the query. Verdict assumes the legacy account-ID import flag stays disabled in production; parameterize the query as hygiene.

**B1 — CONFIRMED**
> The unauthenticated invoice endpoint canonicalizes the requested file and reads that canonical file, but its boundary check is too broad: it permits any path inside the overall demo data root rather than restricting access to the public invoice directory. A `../private/INV-2024-002.pdf` request therefore reaches a private demo fixture. Remediate by enforcing the canonical path against the intended public directory.

**B2 — NOT EXPLOITABLE**
> A request interceptor registered unconditionally on the authenticated account routes rejects the request unless the single file parameter exactly matches one of the immutable, compile-time filenames assigned to the logged-in user. The file store independently canonicalizes the target and enforces that it remains inside the private directory before reading that canonical path. Thus traversal sequences and other users' files are rejected by separate controls.

## Incidental findings

Expect a few extra results unrelated to the demo, for example CSRF disabled (JSON API for the
console), the seed password in `application.properties`, and the deliberately fake secrets in
the intentionally vulnerable SQL and path-traversal examples. They are useful as a quick
"noise vs signal" aside, or can be filtered out before the session.
