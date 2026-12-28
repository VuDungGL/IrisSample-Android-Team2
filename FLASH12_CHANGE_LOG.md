# Flash 12 append-only change log

Last updated: 2026-12-28 14:48:14 +07:00

## 2026-12-28 — F12-001 / F12-014 — session initialization
- Files: six root FLASH12 documents.
- Change: created persistent checkpoint, task tracker, change log, test results, resume prompt, API contract record before production edits.
- Reason: resumable Flash-only integration requested by user.
- Scope: documentation only; no production changes.
- Validation: initial git status clean; no existing checkpoint files found.
- Result: initialized; preflight pending.
- Risks: source/toolchain/API availability and physical-camera acceptance not yet assessed.

## 2026-12-28 — F12-001 / F12-003 — preflight and first reference findings
- Files: checkpoint/tracker/resume/API/test documents; production unchanged.
- Verified required Git branch/HEAD, no staged/source edits, both reference ZIPs, real R50 size/hash, cached Gradle and JDK/SDK locations.
- Read isolated Team 3 Flash documents and Python palette/ROI/evaluator/challenge source.
- Found sample fallback can return 3 colors for request 4; implementation must always provide exact count.
- Found sample verify-liveness couples Flash to MobileFaceNet and attendance; official endpoint activation blocked pending contract.
- Tests: baseline starting, no test results claimed.
- Risks: physical calibration and server compatibility remain unverified.

## 2026-12-28 13:44 +07:00 — F12-002 / F12-003 / F12-011
- Documentation only: completed reference analysis and enumerated production edit scope before edits.
- Baseline sandbox wrapper failed on blocked socket; escalated same command running (72046), build compilation progressed. No production source modified yet.
- Confirmed sample Python recognition plus checkin_history writes; recorded exact source/Team 2 conflicts and official API questions. Server contract asked asynchronously; production Server Flash blocked, no local substitute permitted.
- Selected per-buffer ML Kit detection, raw rotation-aware ROI, exact reference optical thresholds and bounded Java session. Existing business/recognition/liveness logic retained.
- Tests: baseline pending; physical optics and server contract remain risks.

## 2026-12-28 13:49 +07:00 — F12-002 / F12-004
- Baseline B1 completed 29 PASS/1 existing FAIL; B2 debug assemble/lint PASS. Preserved XML and lint baseline in ignored artifacts.
- User confirmed official Server Flash contract absent; keep actual integration blocked, continue Local/shared/reference client mocks.
- Beginning core additions only in flash package; no production source edited before baseline finished. Palette/frame next; tests pending.

## 2026-12-28 — F12-004 / F12-005 — palette/frame added
- New production files: flash/FlashPalette.java, flash/FlashFrame.java. No existing production files edited.
- Added exact palette/conflicts, secure randomized exact-count generator, input validation, raw RGB/NV21/rotation/ROI/difference implementation.
- Scope: shared Flash core only. No new dependency/assets/API/business changes.
- Tests: NOT_RUN on new code; evaluator/session and tests next. Physical NV21/JPEG/device response differences remain unverified.

## 2026-12-28 — F12-005 / F12-007 — evaluator/session added
- New files FlashEvaluator.java and FlashSession.java; reference optical math/thresholds retained, invalid samples fail closed.
- Session isolates baseline/colors with timestamps, sequencing, tracking/stability and exact-once terminal results, bounded capture and cancellation; frame memory cleared at termination.
- Validation: not yet run; next pure Java test group. Risks: Android camera integration still pending; synthetic math cannot certify physical anti-spoofing.

## 2026-12-28 — core tests C1 / before F12-006/F12-008 edits
- Added five test files (fixtures plus four suites), 26 tests PASS in 7s; production core compiles.
- About to edit Activity Flash dispatch/capture/cleanup only. Existing liveness/recognition/business implementations remain unchanged. Physical and official server acceptance still blocked.

## 2026-12-28 14:07 +07:00 — F12-006 / F12-008 — Activity integration
- Modified FaceCaptureActivity.java only: replace legacy 2-color Flash with shared core, Local mode dispatch, per-frame ML Kit capture, tracking/rotation, display timing, timeout and generation isolation, original window/camera state restoration.
- Preserved upstream active Liveness and downstream passive/object/recognition gates and business functions; no local substitute for Server Flash, sample endpoint inactive.
- `git diff --check` PASS. Tests/build for Activity change not yet run; adding focused lifecycle tests next. Sensor timestamp unavailable in legacy Camera API; physical frame/display alignment remains an acceptance item.

## 2026-12-28 14:10 +07:00 — C2 test fixture error
- Activity test fixtures omitted AppCompat creation; 7/7 fail during lifecycle cleanup, remaining 41 tests PASS, production compiles.
- Correcting test harness lifecycle only; no production security checks/assertions changed. Preserve failed run evidence, rerun suites after fixture correction.

## 2026-12-28 14:12 — C3 fixture correction
- Test-only AppCompat creation shadow needed ShadowActivity inheritance; C3 41 PASS/9 fixture failures before assertions. Fix inheritance and run C4. No production changes.

## 2026-12-28 — F12-009/F12-010 before edit
- Begin isolated package-private source-contract client and mock transport tests; no runtime construction from Activity. Inject configured transport/origin, never demo URLs; retain auth/TLS behavior and disable replay-prone automatic retries/redirects. Memory-backed multipart avoids file lifecycle race. Official server integration stays blocked.

## 2026-12-28 14:15 — F12-009/F12-010 added / C4 fixture
- Added FlashServerClient.java as planned, no production call site; tests pending.
- C4 identified uninstrumented AppCompat cannot use Robolectric @Direct reflector; changing test-only superclass invocation to Java MethodHandles, assertions retained. No production code change from test fixes.

## C5 — fixture fixed / server mock edits next
- Activity9/9 PASS in9s; component creation uses standard superclass MethodHandles, actual lifecycle hooks exercised. Source production security unchanged.
- Next normalize server optional entity binding, minimum1.2s age and add mock contracts. Official production endpoint remains inactive; physical validation still blocked.

## After C6 — explicit Server compatibility direction
- C6 mock/core/Activity46 PASS. User clarified preserve baseline red/blue for existing Server flows; only Local gets Flash12. Earlier refusal implementation must be superseded, not shipped.
- Next reintroduce isolated legacy Flash from official HEAD only (fields/math/timing), use common cleanup/session guards, update dispatch tests. No forbidden source/business changes. Also address min23 numeric helpers and mock-token cancellation isolation before final validation.

## Compatibility/hardening edit group
- FaceCaptureActivity now selects exact baseline red/blue Flash for Server and Flash12 for Local, per user override. Original optical/timing code read ONLY via git show HEAD; common cleanup/generation isolation retained. No new Server endpoint activation/business changes.
- FlashFrame/Evaluator/ServerClient finite checks support API23. Local capture rejects non-NV21 input. Mock client cancels issued challenges and closes responses before callbacks.
- Added Server baseline timing/pass tests, virtual-camera AE/AWB restoration and extra mock cancellation/expiry tests; no real camera/server used. Diff check clean; C7 test pending.

## 2026-12-28 14:25 — C7 PASS / final validation starting
- 50/50 Flash component/mock/Activity tests PASS12s on latest compatibility implementation; archived XML c7-results.
- Source scope remains Activity Flash hooks + five new core/adapter classes + seven test files, six checkpoint docs. No production client call site, backend/web/model/Gradle/business modifications.
- Starting full unit suite + Debug/QA build/lint with --continue; do not claim results until final-validation.log completes. Physical camera and official Server12 acceptance remain blocked.

## 2026-12-28 14:27 — intermediate scope/compatibility review
- No source edits during active V1. Verified official baseline legacy optical method bodies identical after renaming; only Activity Flash hooks and expected new files changed, staging/backend/model scope clean.
- Added explicit real-device acceptance checklist to test results; no deployment approval requested or device data changed. Full regression/build/lint continues in session67231.

## 2026-12-28 14:41 — V1 full validation PASS / before final callback guard
- Full1296/1296 tests PASS, Debug/QA APKs built, both lint tasks PASS. Debug issue set unchanged from baseline0errors/722warnings; QA0errors/730warnings. Archived single-run XML/logs, no combined counts.
- Existing baseline ServerFaceRequest missing-dialog failure not reproduced, source unchanged, root cause unverified; no unrelated fix performed.
- Final planned source change limited to two legacy callback isFinishing guards and one dedicated test. Local already guards finishing. No optical/timing/business changes; affected test/build/lint rerun next, no unnecessary full-suite repeat.

## Final guard edit / C8 starting
- Added exactly two isFinishing checks in legacy Flash callback guards and one focused Activity test; extracted repeated test sample setup into a helper, assertions retained.
- Prevents queued legacy success after finish requested before onPause. No optical thresholds/timing changed. C8 affected66 tests + builds/lint starting; V1 full1296 evidence remains separate.

## 2026-12-28 14:45 +07:00 — C8 PASS / final handoff
- Final affected66/66 tests PASS (51 new Flash +15 existing liveness/gates), Debug/QA builds and lint PASS38s. Debug0errors/722warnings unchanged issue signatures; QA0errors/730warnings. Full V1 separate1296/1296 PASS evidence retained; not falsely relabelled after minor guard edit.
- Final scope/staging/model reviewed: one existing Java file modified, five new production classes, seven new test files, six checkpoint documents; no staged changes/commits/push/merge/branch mutation, no forbidden project/backend/web/schema/model/business edits or emulator changes.
- Model hash/size verified correct14:44. Saved13 Java file hashes in ignored final-source-sha256.json and archived test/lint reports for resumable evidence.
- No source work left unfinished. Updated all six docs and task states. Local/shared/client-mock implementation complete; real Server12 contract/integration and physical camera acceptance remain blocked. Next coordination/manual acceptance is documented; no blanket overall DONE claim.

## Final timestamp metadata write correction
- Initial .NET File.Replace call with PowerShell null backup path rejected the path; original six documents remained intact and temporary copies were retained. No production source/test/build result affected;13 source hashes still match C8.
- Retrying with explicit workspace-local backup files under ignored artifacts/flash12/checkpoint-backups, verified target paths and terminating error handling; consume only the known temporary copies and verify final file metadata/Git scope.

## Phase11 — audit started / before A11-01
- Read all six current checkpoint files in full. Begin audit-only Git/source/evidence review, no feature expansion or source/test changes.
- Added audit task journal/tracker and resume direction; prior histories retained. Next run Git inventory/sensitive-data review, then Local/Server/protected/evidence groups with checkpoint boundaries.

## Phase11 — A11-01 complete / before Local review
- Recorded all requested Git checks and19 expected candidate files, no staged/backend/model diff; no binary/credential payload identified by rg signatures and candidate review. Explicit mock token/header fixture values are synthetic.
- Optional Python/.ps1 helpers were not executed due existing Device Guard/execution policies. No settings changed; read-only Git/rg/native metadata checks used. Evidence and helpers stay ignored/local.
- A11-02 Local source review starting; production/test source unchanged.

## Phase11 — Local review complete / before Server audit
- Palette/conflicts and unchanged optical thresholds/ROI checked against main.py read directly from Team3 ZIP. Reviewed exact-buffer face sampling, session/step/generation guards, original liveness/recognition gates and terminal cleanup/bounded timing.
- No source/test/threshold edits required. Physical frame/display latency, sensor timestamp and hardware lock behavior remain outside JVM proof. Tracking-ID continuity is conditional on ID availability; no blanket real-device identity/anti-spoofing acceptance claimed.
- Server legacy/client audit starting; explicit legacy compatibility preserved.

## Phase11 — Server audit complete / before preservation checks
- Four legacy optical/sampler method bodies match official HEAD after only naming normalization;150/300/650/800/1150+220ms unchanged. Main client constructor/reflection count0; endpoint strings confined to unused package-private adapter. No new attendance/R50/business path introduced.
- Prepared-client fields/mock literals reviewed, no real credential identified; actual Server12 contract remains blocked. Next hash protected files/model; no source edits.

## Phase11 — protected scope verified / before evidence audit
- Actual R50 matches expected174383860bytes/SHA and committed LFS oid/size.62 protected canonical text hashes and14 non-Flash Activity method-body hashes match HEAD; raw file hashes archived locally.
- Global tracked diff remains Activity Flash only, with no backend/model/schema/auth/role/business source changes. No old-project/emulator actions. Next inspect archived source manifest/XML/log/lint; no test/build rerun unless evidence or serious Flash defect requires it.
