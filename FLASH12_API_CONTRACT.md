# Flash 12 API contract record

Last updated: 2026-12-28 14:48:14 +07:00

## Current confirmation status — 2026-12-28 14:45 +07:00
- Team3 sample contract INSPECTED and mock-tested13/13; Team2 APIs inspected/preserved. Official Team1/3 Flash-only contract NOT_CONFIRMED (user explicitly confirmed absent).
- New Server12 production integration: BLOCKED_PENDING_SERVER_CONTRACT, client UNUSED/package-private. No sample endpoint activation.
- Latest explicit user choice: Server keeps baseline Android red/blue; ONLY Local enables Flash12. Earlier refusal language below is historical/superseded. Do not equate legacy Android Flash with new server-side verification.
- Local/shared components and mock client implemented. Real server acceptance NOT_RUN. Questions and precise observed contract are below; no credentials/biometric examples are stored.
- Validation complete for prepared scope: full V1 unit1296/1296 PASS, final C8 affected66/66 PASS (mock13 included), final Debug/QA build/lint PASS. This does not change the absent official contract or activate the adapter. Next work requires Team1/3 answers below and real-server/physical-camera acceptance.

## Historical initial status — 2026-12-28 (superseded)
- Team 3 reference source: NOT_INSPECTED.
- Team 2 current API: NOT_INSPECTED.
- Team 1 official Flash endpoint confirmation: NOT_PROVIDED.
- Production activation: not authorized by an established contract; analysis pending.

## Fields to verify from source (not a confirmed contract)
- Candidate GET `/api/v1/liveness/challenge`: success, challenge_token, ttl, colors with id/name/hex/rgb.
- Candidate POST `/api/v1/verify-liveness`: entity_id/folder/subject_id if actually required, challenge_token, bbox_x/y/w/h, baseline_file, ordered flash_files, response semantics.
- Authentication, challenge expiry/replay/account-session binding, error/cancellation handling: unknown.

## Required coordination
- Does verify-liveness also perform recognition, attendance or check-in history writes? It must not replace R50 or duplicate attendance.
- What are official Flash-only endpoints, auth, TTL/token/replay/bindings, and how is Flash proof used by existing Team 2 business endpoints?
- How are identity-unknown identify, enrollment, face-login, subject/ticket/session flows handled?

Never put tokens, passwords, secret keys, or biometric samples in these documents. Distinguish observed sample behavior from official confirmation.

## Observed Team 3 source, 2026-12-28 (NOT official confirmation)
- GET `/api/v1/liveness/challenge`, optional entity_id query: success true, opaque UUID challenge_token, ttl 65 seconds, colors 3/4 entries with id/name/hex/rgb. Tokens held in server RAM, single-use; optional entity binding, minimum elapsed 1.2 seconds. No endpoint auth dependency visible in this sample.
- POST `/api/v1/verify-liveness`: required entity_id and baseline_file; folder defaults students; subject_id/token/bbox/ordered flash_files; legacy red/blue and optional deepfake frames. Token consumed before image validation; expired/used/mismatch/too-fast gives 403, count/dimensions 400, negative optical result can be HTTP 200 success false.
- Sample endpoint also checks database account/photo, runs passive/object/deepfake models, MobileFaceNet matching and attendance. BLOCKED_PENDING_SERVER_CONTRACT: unsafe to treat this as a Flash-only endpoint for official Team 2 flows.

## Team 2 source / gate
- SyncApiService currently has POST api/v1/attendance/face and api/v1/attendance/face/identify with their existing multipart business fields; ApiService/auth modules cover face login and student requests. No Flash challenge/proof API observed or confirmed.
- Existing server URL policy is SyncApiFactory.normalizeAndValidateBaseUrl; existing OkHttp auth/token refresh must be reused/injected once official Flash auth is known. Do not copy demo LAN URLs, add tokens to logs, disable TLS or change current business methods.
- Source main.py 194–223 saves successful student liveness into checkin_history; lines 888–900 match MobileFaceNet. Sample success/is_matched is a combined result, NOT a standalone Flash proof.
- Prepared client will remain isolated/package-private and exercised only with mocks; no Activity activation until confirmation. Server capture requiring Flash must explicitly refuse pending contract rather than silently use local Flash or skip it. This prevents complete server face verification until contract is resolved; existing API/business implementations are preserved.
- Confirmation question presented to user at 13:44 +07:00. Need endpoint/fields/auth/proof consumption and identity-unknown/enrollment/login/account/subject/ticket bindings. No confirmation received yet.

## User response — 2026-12-28
User explicitly confirmed no official API confirmation from Teams 1/3. Continue Local, shared Flash components, source-contract server client/mock tests; do not activate unconfirmed endpoints or replace R50/write duplicate attendance. Actual server integration remains BLOCKED_PENDING_SERVER_CONTRACT. Business/API/database/backend/web implementations must remain preserved.

## Explicit compatibility decision (latest, overrides earlier Server refusal)
User chose to retain the existing baseline Android red/blue Flash in Server flows and enable the new 12-color implementation ONLY in Local Mode. Preserve official baseline red/blue math/timing as a separate compatibility path. This does NOT validate Server12 or activate sample endpoints, and is not an automatic fallback after Server12 errors. Do not label legacy Android red/blue as server-side Flash verification. Actual Server12 integration stays BLOCKED_PENDING_SERVER_CONTRACT.

## Prepared client evidence and constraints
- FlashServerClient is package-private and unused by Activity/factories. Constructor accepts an explicit HTTPS origin and injected configured OkHttp transport/executor/monotonic clock. No default/demo URL, auth field invention or TLS changes; reuse official auth policies when integration is confirmed. Automatic retry/redirects disabled for one-use uploads.
- Strict source challenge: true boolean success, nonempty string token, integer ttl1..65 anchored to request start (conservative), exactly3/4 canonical RGB/HEX colors with unique nonconflicting IDs; name required. Sample minimum1.2s age, expiry, optional entity binding and one-use semantics enforced. cancelAll revokes locally issued challenges and queued callbacks.
- Multipart exactly entity_id/folder/challenge_token/bbox_x/y/w/h/baseline_file, optional subject_id, repeated ordered flash_files. Owned memory buffers (local5MiB/image bound), no image files deleted during request. No deepfake/legacy/extraneous fields emitted by prepared adapter.
- Combined response accepts only typed success/is_matched and finite metrics.shift_score for a positive combined result. HTTP200 alone never passes. CombinedResult is NOT standalone Flash proof/R50/attendance acceptance. C7 13 mock tests PASS; official real-server test NOT_RUN.

## Questions Teams 1/3 must resolve before activation
1. Official Flash-only challenge and verify URLs, version, method, request and response schema; does verify have ANY recognition/attendance/logging side effect?
2. Authentication/token refresh requirements and permitted client URL/TLS policy; account-switch cancellation semantics.
3. Challenge token shape, TTL origin/units, single-use timing, minimum capture interval, retry/error rules and replay protection enforced by server.
4. Binding to authenticated account/device/camera session and selected subject/ticket/attendance session; what is the identity-unknown identify contract?
5. Which image representation, dimensions/orientation/mirror, bbox definition/fixed or per-frame ROI, JPEG quality/limits, color metadata/order and timestamps are required?
6. Does Flash verification issue an opaque proof? How do existing attendance/face[/identify], QR check-in, face registration and teacher face-login consume it atomically without duplicate attendance or changing R50?
7. Are failure codes/statuses and positive proof fields stable? How are expired/used/mismatched tokens distinguished from optical rejection, cancellation, unauthorized accounts and network ambiguity?
8. What real endpoint/test environment, fixtures, expected calibration and coordinated physical-camera acceptance are approved? No biometric/credential examples should enter checkpoints.

## Validation update — 2026-12-28 14:41 +07:00
V1 full1296/1296 tests, Debug/QA builds and lint PASS; mock13/13 included. This adds no official contract/live-server confirmation. Explicit Server baseline compatibility remains; new client unused. Final minor legacy callback finishing guard is being validated separately; endpoint activation stays blocked.

## Final status — 2026-12-28 14:45 +07:00
C8 final source/build/lint and66 affected tests PASS, including13 source-contract mocks. Final production search found no FlashServerClient construction; observed sample endpoint paths exist only in the unused adapter. Explicit baseline Server compatibility preserved; F12-011 remains BLOCKED_PENDING_SERVER_CONTRACT. Read the eight coordination questions above before any activation. Do not introduce recognition/attendance side effects, replace R50, invent proof fields or change database/business APIs to force compatibility.
