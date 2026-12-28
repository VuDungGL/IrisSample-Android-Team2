# Flash 12 task tracker

Last updated: 2026-12-28 14:48:14 +07:00

| ID | Task | Status | Evidence / remaining work |
|---|---|---|---|
| F12-001 | Preflight | DONE | Branch/HEAD, clean source/staging, both ZIPs, R50 size/SHA, JDK/SDK/wrapper verified |
| F12-002 | Baseline build/test/lint | DONE | Build/lint PASS; targeted baseline 29 PASS / 1 existing FAIL, details in test results |
| F12-003 | Reference analysis and exact Flash edit scope | DONE | Exact edit scope and port decisions in checkpoint; source confirms recognition/attendance coupling |
| F12-004 | Palette and secure challenge generator | DONE | Exact palette/all conflicts, 10k generation, adversarial shuffle, immutable validation tests PASS C1 |
| F12-005 | Local reflection evaluator and ROI | DONE | Core ROI/NV21/rotation/reference projection and failure tests PASS C1; physical validation separate |
| F12-006 | Camera capture | DONE | Flash buffer-bound capture/rotation/cleanup implemented and compiles; C5 component tests PASS; physical validation separately blocked |
| F12-007 | Flash session controller | DONE | Core C1 and Activity lifecycle C5 PASS; generations/timeouts/cancel/reset/exact-once results |
| F12-008 | Local integration | DONE | Local12 uses existing active/passive/object/recognition gates; C8 affected66 PASS, final Debug/QA builds/lint PASS; physical acceptance separate |
| F12-009 | Server challenge client | DONE | Isolated observed-source adapter, strict challenge/expiry/token validation; C7 mocks PASS, no production activation |
| F12-010 | Server multipart and contract tests | DONE | 13 mocked contract/error/cancel tests PASS C7; in-memory ordered uploads, no real server acceptance |
| F12-011 | Production server integration | BLOCKED | BLOCKED_PENDING_SERVER_CONTRACT; source sample combines MobileFaceNet and checkin_history writes; awaiting confirmation |
| F12-012 | Targeted/full unit regression | DONE | V1 full1296/1296 PASS; after final isolated guard C8 affected66/66 PASS. Separate invocations, no aggregated full-run claim |
| F12-013 | Final build/test/lint and Git scope review | DONE | Final C8 Debug/QA build/lint PASS; Debug0errors/722warnings unchanged, QA0errors/730warnings; scope/model/staging reviewed |
| F12-014 | Handoff/checkpoint/resume prompt | DONE | Six docs updated14:45; source inventory/hash manifest/artifact paths and blocked next steps recorded |
| F12-015 | Physical camera and real reflection acceptance | BLOCKED | BLOCKED_PENDING_PHYSICAL_CAMERA_TEST; synthetic/virtual camera tests cannot certify real optics/anti-spoofing |

Overall: Local/shared/mock-client implementation and review completed; NOT fully DONE because real Server12 integration and physical camera acceptance remain blocked. Latest explicit user decision preserves Server baseline red/blue and enables Flash12 only in Local. No staging/commits/remote/branch/device changes.

## Phase11 final audit

| ID | Audit group | Status | Evidence |
|---|---|---|---|
| A11-01 | Git scope, untracked files and sensitive data | DONE | Correct branch/HEAD, no staged changes,19 expected text candidates; no secret signature/binary payload found |
| A11-02 | Local palette/generator/frame/lifecycle/gates | DONE | Final source/ZIP reviewed; no bypass/serious new defect found; physical/latency limitations retained |
| A11-03 | Server baseline and inactive Flash12 client | DONE | Four legacy bodies and timing match; no production client construction/sample endpoint call path |
| A11-04 | Protected files/model preservation | DONE | R50 expected/LFS SHA and size match;62 protected text files +14 Activity method hashes match HEAD |
| A11-05 | V1/C8 XML/log/source manifest | IN_PROGRESS | Verify13 source hashes and each archived run independently; no unnecessary rerun |
| A11-06 | Final audit report and resumable handoff | NOT_STARTED | GO/NO-GO separate from official acceptance; no Git mutation |
