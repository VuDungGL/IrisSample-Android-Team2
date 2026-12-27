# R50 / Student integration — working verification record

Baseline: `feature/r50-student-attendance-integration`, `29efde9`. No tracked changes at entry. `handoff/` is user-owned and is excluded from this work. No commit, push, merge, pull, rebase, checkout or branch creation is authorized or performed.

## Reference evidence

Read the user's master prompt, both DOCX files (all paragraphs, including table cells via OOXML), `DANH-SACH-API.md`, the archived `API-SINH-VIEN.md`, and the archived OpenAPI contract. The latest DOCX takes precedence over the older MBF-based Markdown/OpenAPI. References were extracted selectively to `%TEMP%/iriaegis-integration-29efde9`, outside the working tree. No delivered scripts were executed. Datasets, biometric examples, benchmark vectors and backend patches were not copied to production.

Normalized Java comparison (CRLF/LF ignored, before edits):

| Reference | Identical | Different | Only reference | Only current |
|---|---:|---:|---:|---:|
| Team 2 main (8) | 345 | 44 | 0 | 25 |
| Team 2 Student Role | 414 | 0 | 0 | 0 |
| Team 3 R50 | 98 | 112 | 17 | 204 |

An absent Team 3 file is not a deletion request. Existing architecture and newer UI remain the integration base.

Model from Team 3: `w600k_r50.onnx`, **174,383,860 bytes**, SHA-256 **4c06341c33c2ca1f86781dab0e829f88ad5b64be9fba56e56bc9ebdefc619e43**. Direct inspection of ModelProto/GraphProto metadata: FLOAT input `input.1`, symbolic batch `None`, shape `[None,3,112,112]`; FLOAT output `683`, `[1,512]`. This verifies binary metadata, not ONNX Runtime execution.

Team 3 preprocessing in the supplied helper: aligned 112×112, RGB NCHW float32, `(pixel - 127.5) / 127.5`, L2-normalized 512D; threshold 0.40. Android/Server model hash and preprocessing equivalence are **unconfirmed** until Team 1/3 provide server evidence.

## Integration matrix

| File / area | Difference and priority | Preserve | Integrate | Risk | Verification |
|---|---|---|---|---|---|
| `face/R50EmbeddingHelper`, extractor interface | Team 3 technical source | Current ONNX 1.20.0 | Streaming model load, R50 inference, identity, metadata validation, shared session ownership | Native memory, stale model cache | Model contract/device tests |
| `face/FaceAlignmentHelper` | Current Team 2 implementation | Existing 5 landmarks, left/right ordering, similarity transform | Reuse for R50, including legacy photo derivation | Resize-only re-indexing is unsafe | Alignment/indexer tests |
| `FaceRepository`, schema | Current transaction/access/audit architecture | Existing MBF and 192D storage, enrollment, locks, authorization | Separate R50 table with model/source identity, atomic saves, scoped deletion | Mixed models, stale vectors, partial writes | Migration/database tests |
| `FaceCaptureActivity` | Current liveness and access controls | Active/passive liveness, security gate, cancellation, same-session checks | Explicit R50 result; photo-only server captures | Old MBF result must never carry R50 | Capture and lifecycle tests |
| `AddStudentActivity`, profile/admin forms | Current Team 2 UI and business rules | Photo staging, rollback, ownership, validation | Active model extraction and atomic R50 persistence | Partial student/embedding save | Persistence regression |
| `QrApi`, scan/session Activities | Latest DOCX | Identity binding, no local attendance write, cancellation | Capability gate, multipart ticket/image, empty close, server refresh timing | Unsupported contract, stale callback, duplicate write | HTTP and state tests |
| `StudentFaceModel`, student self UI | Latest DOCX + current UI | Camera/liveness, pending review, password logout | Photo-only upload, needs_update, nullable statistics, complete page metadata | Treating upload as approval | Student state/HTTP tests |
| `AuthRepository`, `LoginActivity` | Latest DOCX + current session coordinator | Student/local login, identity verification, delayed session publication | Temporary challenge token, live photo second step, strict final response | Premature authentication, token confusion | Two-step auth tests |
| `ServerFaceRequest`, API/repository, student list | Latest DOCX | Local mode, Outbox policy, server session guard | Subject/image identify, authoritative result/time, HTTP 204 unenroll, server summaries/count | Client-generated attendance, stale cache | HTTP/response/UI tests |
| Schedule/CSV/name/pagination modules | Current Team 2 | All existing fixes and tests | No wholesale Team 3 replacement | Regression | Existing suite and diff review |
| Backend | Baseline only | Existing IriAegis README rename | No modifications | Scope violation | `git diff 29efde9 -- backend/` |
| Dataset/benchmark/cache/logs | Reference only | Keep outside production and PR | Adapt isolated synthetic/model tests only | Biometric data leakage | New-file inventory |

## Environment and baseline

JDK `C:/Users/USER/.jdks/jbr-17.0.14` verified. Wrapper Gradle 9.1.0, AGP 9.0.1, compile/target SDK 36, Java 17, ONNX Runtime Android 1.20.0. Existing variants: debug, release, qa (`.qa`, separate application data). No dependency upgrades or global environment changes.

Initial sandbox wrapper attempt could not access network/cache. The approved normal-cache run resolved existing dependencies online. Baseline Robolectric tests encounter Windows Application Control blocking the extracted `robolectric-nativeruntime.dll`; subsequent SQLite native calls fail before business assertions. A baseline CheckinAuthentication assertion also exists; not every failure is attributed to the environment. Final counts and task durations are recorded below and in the checkpoint.

ADB initially reported no devices. Later filesystem inspection found existing mayA/mayB configurations; they were not modified or booted. A fresh temporary API34 x86_64 emulator (emulator-5580,2vCPU/2048MiB,WHPX) runs the isolated QA package. Native model load/inference/latency/RAM and database/migration tests have completed successfully. The500-inference synthetic stress run passed; see measurements below. Camera/liveness/biometric accuracy and live Server interoperability remain **BLOCKED/NOT RUN**; camera is disabled and no confirmed QA server/accounts are available. No security checks are bypassed. No Team3 benchmark is represented as this integration's measurement.

The supplied URL ends in `trycloudflare.ccom`; no guessed correction is used and no live Server request is authorized. Model distribution is also pending: this repository has no established R50 LFS/download policy. The supplied model may be used locally, but must not be included in an ordinary Git PR until its storage/distribution is agreed.

## Final implementation and verification

Native/model/database/stress verification completed. Full JVM/build/lint rerun completed after the authenticated fixture correction and two new stale-session tests. A further ServerFaceRequest class run follows the final primary-identify UI fixture adaptation. Results are below and in artifacts/r50-integration/followup-final-tasks.json. No unchecked acceptance item is claimed PASS. Temporary emulator-5580 was stopped at14:58; user mayA/mayB remain untouched.

## Implementation, model ownership and legacy behavior

New production code adapts Team3 extractor/preprocessing ideas, not their obsolete Activity/Repository source wholesale. `FaceAlignmentHelper` from current Git is reused unchanged, including left/right landmark ordering and similarity transform. R50 new helpers/interface/config are adapted; older Team3 UI/business/database replacements, benchmark/dataset scripts, vectors, logs and backend files were not imported. Source risks confirmed by inspection: no production caller for Team3 re-index method, no R50 handling in old delete path, post-student separate R50 save, resize-only legacy re-index and ambiguous MBF result names. New code addresses these with explicit typed identities, one table and transaction/cleanup boundaries; not every source risk was reproduced as a live failure of the old app.

The R50 table is part of Room v28, shares the existing attendance.db and its account/server archive/clear policy, and has composite entity_id/user_type keys. It records model key/hash and source photo hash. Reads reject wrong model/hash, missing/changed source and malformed vectors. R50 is never written into students.embedding_512 or legacy admin embedding rows. Replacing a photo retains old MBF bytes with old source identity and makes stale references ineligible; metadata-only edits preserve the face. A deletion of a sample removes only that entity/type's biometric data. Scope clear also removes R50. Backup/restore includes the table as part of the existing encrypted DB; weights are kept in noBackupFilesDir.

Student enrollment, password and R50 updates share the physical Room transaction and registration lock. Prepared-photo cleanup is deferred until outer commit so a failed R50 write does not delete the old photo. No destructive migration or schema reset is used. Legacy 192D/MBF APIs remain explicit for retained compatibility; the active new local workflow uses R50. A missing/failed R50 match does not fall back across spaces to produce success. Old valid photos may be derived with the same detect-one-face/5-landmark/alignment pipeline on workers; missing/corrupt/insufficient photos remain unresolved and require valid re-enrollment/recovery, not invented vectors. Native legacy-photo recognition accuracy still requires approved real QA images.

## Local, Server and Student workflows

Local Mode retains the current validation/enrollment/schedule/password/backup architecture, uses R50 references for active captures and attendance, and retains liveness before recording. Gallery remains limited to the existing enrollment/profile use; live Server authentication cannot select a gallery photo. New captures return RESULT_R50_EMBEDDING plus model identity, never R50 inside RESULT_MBF_EMBEDDING.

Server QR/student face/admin-auth flows capture a current liveness-approved photo and do not initialize the local embedding model. QR capability must match the latest seven fields. QR checkin sends multipart ticket/image; face request sends photo only and remains pending on202. Scanning never creates local attendance. Server identify uses only subject_id/image and authoritative student/time; created and already_exists are distinct and the old time is kept. A Server attendance result is not copied into a parallel local Outbox attendance. Summary/count reads do not replace official data with incomplete local counts or null with0. Unenroll uses bodyless DELETE/204, retains old history, and leaves valid Local Mode behavior intact. Existing legacy REST routes are retained rather than erased.

Staff challenge login keeps face_verify_token only inside an uncommitted memory attempt. It cannot access /me, publish session or start sync before a strict same-admin verified/matched/MATCHED R50 response with official tokens. Old/cancelled callback guards remain; cancellation or Activity recreation discards the pending challenge. Student sessions remain separate from Admin persisted sync sessions. Successful student password change clears the old session; the authenticator does not refresh this endpoint or a temporary face-verification request.

## Observed tests and measurements

- Original focused JVM/HTTP/auth: **40/40 PASS**,0 fail/error/skipped,27s. Latest focused rerun: **51/51 PASS**,54s (the40 +6 StudentPhotoState +3 previously failing ServerFaceRequest cases +2 new stale-session cases). The transport tests now supply an authenticated AccessPolicy actor; production callback guards and existing assertions remain unchanged. Signout and relogin as the same actor both reject pending callbacks. Logs r50-followup-focused-tests.log and artifacts/r50-integration/followup-focused-test-results/counts.
- Native QA: **15/15 PASS**,106.42s:1 ONNX contract +14 R50 database tests. Hash/metadata/native load/512D/L2/shared-session close are verified on Android. Database roundtrip/type isolation/MBF+192 preservation/duplicate/rollback/concurrency/photo invalidation/version27→28/backup restore/cache clear passed.
- Legacy Android regression: **Cv1DatabaseTest17/17 PASS**,103.804s. Includes old migration20/21, shared database legacy readers, rollback, backup, enrollment/history preservation and same-ID admin/student separation.
- Combined unique instrumentation: **32/32 PASS**. R50 database suite rerun after strengthening rollback with a real subject/enrollment: **14/14 PASS**,107.223s (r50-followup-database-instrumentation.log). Failed R50 insertion leaves no student/password row, enrollment or vector. Reruns are not added to the unique case count. These are synthetic model/storage tests, not live camera/Server authentication.
- Synthetic R50 inference measurement on the new API34 x86_64 emulator,2vCPU/2048MiB/WHPX:20 samples,init3751.630387ms,mean421.90416045ms,min381.577628ms,max517.706045ms,P50414.418786ms,P95474.098973ms,PSS317229KiB,native heap340237440bytes. Additional stress **500/500 PASS**,instrumentation1/1 PASS202.662s: init5051.637067ms,mean393.99288173ms,min327.904726ms,max742.465638ms,P50375.609107ms,P95509.858314ms,PSS317713KiB,native heap341325440bytes. Evidence r50-stress500-instrumentation.log and artifacts/r50-integration/r50-stress500-benchmark.log. Host full JVM tests ran concurrently during stress; these runs and Team3 benchmarks are not compared as equivalent conditions. No CPU-utilization, camera, biometric-accuracy or memory-leak conclusion is claimed.
- Baseline:1197 tests,292pass,905fail,0error,0skipped. Latest full rerun: **1245 tests,340pass,905fail,0error/skip**,469.715s. First integrated run1243/335pass/908fail,541.795s had three unauthenticated transport-fixture failures, now resolved without changing production guards. Explicit QR test renaming maps the two apparent new native-failure names to baseline cases; no new failing case after this mapping (followup-baseline-comparison.json). The905 failures still prevent full acceptance: DLL/native SQLite/graphics and cleanup errors dominate; preserve the separate baseline CheckinAuthentication assertion. Source preservation/failure-count equality does not prove every business assertion. Latest assembleDebug PASS2.704s,lintDebug PASS11.171s(0error/699warnings),assembleDebugAndroidTest PASS2.791s. The12 added lint warnings are all SetTextI18n, unresolved localization; no suppression added.
- After the full suite, the primary identify UI fixture was aligned with subject/photo identification without selecting a student or requesting an individual password. It asserts liveness/nonce capture contract, authoritative response and no local attendance write. Full suite used its prior compiled version; the entire affected class was then compiled/run: **14 tests,6pass/8fail**,0error/skip,32s. All8 failures stop at native SQLite; the updated UI assertion path remains unverified. Evidence r50-final-serverface-tests.log and artifacts/r50-integration/final-serverface-test-results/counts. No test was skipped/disabled to obtain the51-case pass.

## Preservation evidence and limits

No changes to Backend, ScheduleConflictGuard, ScheduleOverlap, StudentValidation, StudentCsvReader, StudentCsvParser, StudentRepository, LivenessLogic, AntiSpoofHelper or StreamSecurityHelper. All10 baseline protected-file/handoff hashes match; evidence artifacts/r50-integration/protected-final.json. git diff --check PASS, Backend diff against HEAD and29efde9 empty, branch/HEAD unchanged. Existing UI architecture,8dp pagination layout, CSV/import/schedule/role functionality have not been replaced by older Team3 versions. Full acceptance regression is still needed because source preservation alone does not prove every workflow passed.

Test updates follow changed business contracts: QR fixtures now require JPEG rather than MBF and assert no legacy-vector fallback; student face status fixtures include needs_update; rollback fixtures keep separate MBF and R50 vectors and assert both old data and R50 remain correct. No tests/assertions were disabled to force success. Test JPEG is a generated solid black image, not a face or a liveness fixture.

## Remaining risks, dependencies and acceptance boundaries

1. Correct test Server URL and QA accounts must be confirmed. No live request has been made to the potentially mistyped tunnel domain.
2. Server R50 hash/alignment/RGB/normalization equivalence with Android remains unconfirmed by Teams1/3.
3. Model distribution is unresolved: supplied174MB asset is local/untracked. Do not include it in an ordinary Git PR; no LFS/download policy was introduced.
4. Camera/liveness/security environment checks require approved real devices. The new emulator has camera none; existing security checks are intact. No selfie, spoof or biometric accuracy success is claimed.
5. Live QR class windows/rotation/ticket attempt limits, review24h/partial results, account disable/revoke, two-device QR↔identify uniqueness, timeout reconciliation, current-enrollment count/summary/history consistency and overnight rules await confirmed Server QA.
6. Additional lifecycle/strict malformed QR-session payload review and expensive legacy re-index behavior remain review items. All136 required acceptance cases remain in the manual guide with explicit unrun/blocked status; no business requirement is removed.
7. Native transaction tests include R50 failure with a nonempty enrollment payload and rollback of a replacement photo/vector. Real image/source replacement across full UI/lifecycle acceptance remains unverified; synthetic transaction results do not establish biometric correctness.

## Reports and collaboration

API_CONTRACT_COMPATIBILITY.md inventories96 old operations plus latest overrides/new identify and distinguishes direct caller evidence/implementation from live verification. R50_STUDENT_MANUAL_TEST_GUIDE.md retains all136 A–F case IDs, setup, devices/role/mode, steps, expected outcome, evidence/logcat and blank actual status. TEAM_INTEGRATION_HANDOFF.md lists ownership/evidence/reproduction/dependencies for Teams1–5. R50_INTEGRATION_CHECKPOINT.md at project root is the resumable authoritative progress record and is updated after important phases.

## Proposed PR inventory policy

Only Android source/layout/schema/build changes and relevant synthetic tests listed below are candidates. No files are staged. Exclude local model weights pending approved storage, all datasets/biometric images/referenceZIPs/logs/cache/build artifacts, handoff/ and local review reports/checkpoint unless the user explicitly chooses to include reports. Do not alter .gitignore or force-add ignored reports. No commit/push/merge was performed.
| Android PR candidate |
|---|
| `app/build.gradle` |
| `app/schemas/com.iritech.irissample.database.face.FaceDatabase/28.json` |
| `app/src/androidTest/java/com/iritech/irissample/R50DatabaseDeviceTest.java` |
| `app/src/androidTest/java/com/iritech/irissample/R50ModelContractDeviceTest.java` |
| `app/src/main/java/com/iritech/irissample/AddStudentActivity.java` |
| `app/src/main/java/com/iritech/irissample/AdminDetailActivity.java` |
| `app/src/main/java/com/iritech/irissample/AttendanceManagementActivity.java` |
| `app/src/main/java/com/iritech/irissample/auth/AdminFaceChallenge.java` |
| `app/src/main/java/com/iritech/irissample/auth/AuthApi.java` |
| `app/src/main/java/com/iritech/irissample/auth/AuthRepository.java` |
| `app/src/main/java/com/iritech/irissample/auth/LoginResponse.java` |
| `app/src/main/java/com/iritech/irissample/auth/TokenAuthenticator.java` |
| `app/src/main/java/com/iritech/irissample/database/face/FaceDatabase.java` |
| `app/src/main/java/com/iritech/irissample/database/face/FaceRepository.java` |
| `app/src/main/java/com/iritech/irissample/database/face/R50Candidate.java` |
| `app/src/main/java/com/iritech/irissample/database/face/R50EmbeddingEntity.java` |
| `app/src/main/java/com/iritech/irissample/database/StudentSchema.java` |
| `app/src/main/java/com/iritech/irissample/DatabaseHelper.java` |
| `app/src/main/java/com/iritech/irissample/face/Face512EmbeddingExtractor.java` |
| `app/src/main/java/com/iritech/irissample/face/FaceModelConfig.java` |
| `app/src/main/java/com/iritech/irissample/face/FaceModelIdentity.java` |
| `app/src/main/java/com/iritech/irissample/face/FaceVector.java` |
| `app/src/main/java/com/iritech/irissample/face/Mbf512EmbeddingHelper.java` |
| `app/src/main/java/com/iritech/irissample/face/R50EmbeddingHelper.java` |
| `app/src/main/java/com/iritech/irissample/face/R50FaceIndexer.java` |
| `app/src/main/java/com/iritech/irissample/FaceAttendance.java` |
| `app/src/main/java/com/iritech/irissample/FaceCaptureActivity.java` |
| `app/src/main/java/com/iritech/irissample/FaceReferenceGuard.java` |
| `app/src/main/java/com/iritech/irissample/FaceVerification.java` |
| `app/src/main/java/com/iritech/irissample/LoginActivity.java` |
| `app/src/main/java/com/iritech/irissample/network/FaceApiError.java` |
| `app/src/main/java/com/iritech/irissample/PhotoUpload.java` |
| `app/src/main/java/com/iritech/irissample/ProfileActivity.java` |
| `app/src/main/java/com/iritech/irissample/QrApi.java` |
| `app/src/main/java/com/iritech/irissample/QrAttendanceActivity.java` |
| `app/src/main/java/com/iritech/irissample/QrCapabilities.java` |
| `app/src/main/java/com/iritech/irissample/QrScanActivity.java` |
| `app/src/main/java/com/iritech/irissample/ServerCourseApi.java` |
| `app/src/main/java/com/iritech/irissample/ServerCourseSummary.java` |
| `app/src/main/java/com/iritech/irissample/ServerFaceRequest.java` |
| `app/src/main/java/com/iritech/irissample/SpotCheckActivity.java` |
| `app/src/main/java/com/iritech/irissample/StudentFaceModel.java` |
| `app/src/main/java/com/iritech/irissample/StudentListActivity.java` |
| `app/src/main/java/com/iritech/irissample/StudentSelfActivity.java` |
| `app/src/main/java/com/iritech/irissample/StudentSelfApi.java` |
| `app/src/main/java/com/iritech/irissample/StudentSession.java` |
| `app/src/main/java/com/iritech/irissample/SubjectListFragment.java` |
| `app/src/main/java/com/iritech/irissample/sync/api/SyncApiFactory.java` |
| `app/src/main/java/com/iritech/irissample/sync/api/SyncApiService.java` |
| `app/src/main/java/com/iritech/irissample/sync/data/ServerModeRepository.java` |
| `app/src/main/java/com/iritech/irissample/sync/model/FaceIdentifyResponse.java` |
| `app/src/main/res/layout/activity_attendance_management.xml` |
| `app/src/main/res/layout/activity_student_list.xml` |
| `app/src/test/java/com/iritech/irissample/AdminFaceChallengeTest.java` |
| `app/src/test/java/com/iritech/irissample/AuthChallengeRepositoryRobolectricTest.java` |
| `app/src/test/java/com/iritech/irissample/FaceApiErrorContractTest.java` |
| `app/src/test/java/com/iritech/irissample/FaceVectorModelTest.java` |
| `app/src/test/java/com/iritech/irissample/LocalRegistrationRollbackRobolectricTest.java` |
| `app/src/test/java/com/iritech/irissample/QrCapabilitiesTest.java` |
| `app/src/test/java/com/iritech/irissample/QrFlowRobolectricTest.java` |
| `app/src/test/java/com/iritech/irissample/R50ContractFixtures.java` |
| `app/src/test/java/com/iritech/irissample/R50HttpContractTest.java` |
| `app/src/test/java/com/iritech/irissample/R50ServerResponseTest.java` |
| `app/src/test/java/com/iritech/irissample/ServerFaceRequestRobolectricTest.java` |
| `app/src/test/java/com/iritech/irissample/StudentFaceRobolectricTest.java` |
| `app/src/test/java/com/iritech/irissample/StudentPhotoStateRobolectricTest.java` |

## Phase2 follow-up (2026-12-27)

Authoritative Phase2 audit/readiness: R50_PHASE2_QA_REPORT.md; per-test comparison: R50_UNIT_TEST_FAILURE_ANALYSIS.md; model/license/storage decision: R50_MODEL_DISTRIBUTION_PLAN.md; gates: R50_RELEASE_READINESS_CHECKLIST.md. This Phase1 record remains historical where counts differ.

Phase2 fixes14 Android files relative to entry: typed QR response validation (no invented counts/timing, strict TTL/date/time/HTTP status), bounded JPEG review-photo response, and resource-based UI text. No model/preprocessing/threshold/DB migration/Outbox/liveness changes.18 new tests pass (12QR+6PhotoResponse), focused63/63PASS,affected36test20PASS/16nativeFAIL. FullPhase2 is collected separately once complete; do not replace full failures with focused successes.

Debug/QA app and instrumentation APK builds PASS. lintDebug has0errors/684warnings, down15 fromPhase1; lintQa0errors/690warnings. Release build/lint are BLOCKED_RELEASE_SIGNING at the existing unconditional guard; it was not bypassed. QA signature verification passes with the retained metadata warning. No installation onmayA/mayB.

Per-identity baseline/Phase1 comparison:292PASS→PASS,866FAIL same signature,39FAIL native-family variants at same application stage,48newPASS,0newFAIL/0missing after2documentedQRrenames.898direct native failures plus1worker-dependent assertion have environment evidence;6secondary graphics initialization failures need clean-runner confirmation. CodeIntegrity/native DLL blocker remains; no Windows policy altered.

All live Server/Web work is BLOCKED_PENDING_EXTERNAL_INFORMATION per user, deferred toPhase3. Exactmodel/license/distribution,releasekey,physicalcamera/liveness andfullmandatorymanual acceptance remain unresolved.136manualcases are preserved with96P0/32P1/8P2; no manualPASS fabricated. No staging/commit/push/merge/PR,Backend/Web/handoff orpackaging-pipeline changes.
