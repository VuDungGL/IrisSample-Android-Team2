# PHASE 2 — Integration QA, regression, security audit và release readiness

Ngày2026-12-27. Báo cáo tổng hợp evidence; chi tiết từng case/test/file nằm trong các tài liệu và artifact liên kết. Không có nghiệm thu Server/Web hoặc camera thật trong Phase2.

## A. Tổng kết

Branch `feature/r50-student-attendance-integration`; baseline/HEAD `29efde9deb61588d392c1629de449a76c12d4a2a` giữ nguyên. Baseline chứa main `ffcaaa8` và Student Role `17cd7a7` theo kiểm tra ancestry.

Inventory75 file Android thay đổi/mới so baseline, bao gồm model, schema và test. Static triage đọc650 Java/XML production/test/resources. Review theo các luồng rủi ro của đủ27 file ưu tiên trong MASTER PROMPT và helper/caller liên quan. Đây không phải tuyên bố650 file đã được nghiệm thu từng hành vi. Trong Phase2 sửa/thêm18 file Android so entry:13 tracked,5 file mới. Hash/delta/delivery inventory: `artifacts/r50-phase2/android-file-inventory.csv`; entry snapshot: `entry-files.json`.

Có6 nhóm finding Android/quality đã sửa với evidence: QR session defaults/coercion; QR scan/receipt/status validation; bounded JPEG preview; lint text resources; ảnh upload bị xóa khi request còn sở hữu; Student course card bị đổi label và hiển thị số vắng trái UX cũ. Fixture Profile được cập nhật từ192D sangR50, giữ nguyên assertion transaction/session. Các blocker vẫn còn: native JVM tests, real Server/Web QA, camera/biometric acceptance, model license/distribution, release signing. Không khẳng định không còn bug trong những luồng chưa chạy được.

| Luồng review | File chính đã đối chiếu | Kết luận / giới hạn |
|---|---|---|
| Capture/liveness | FaceCaptureActivity, FaceAttendance, FaceVerification, FaceReferenceGuard, SpotCheckActivity, FaceCaptureLivenessGate | Active completion và passive cùng frame; gate invalidation theo lifecycle; caller/owner checks giữ nguyên; camera thật chưa chạy |
| R50 | R50EmbeddingHelper, R50FaceIndexer, FaceVector, FaceModelIdentity, FaceModelConfig, FaceAlignmentHelper | Hash/metadata/preprocessing/model identity; shared lease và cleanup; không so khớp chéo model; source không đổi |
| Persistence/forms | FaceRepository, FaceDatabase, DatabaseHelper, StudentSchema, AddStudentActivity, AdminDetailActivity, ProfileActivity | Bảng riêng, source hash, transaction và deferred cleanup; rollback/type-scope/cache; dữ liệu legacy thật cần nghiệm thu |
| Auth/student | LoginActivity, AuthRepository, AdminFaceChallenge, TokenAuthenticator, AuthTokenStore, StudentSession, StudentSelfActivity, StudentSelfApi | Token tạm memory-only; final verify trước session/me; generation/identity guard; Student session riêng; live revocation chưa xác minh |
| QR/photo/accounts | QrApi, QrScanActivity, QrAttendanceActivity, QrCapabilities, StudentFaceModel, PhotoUpload, TermApi, FaceReviewActivity, ClassAccountsActivity, FacePhotoFiles | Validation response và download guard đã sửa; request photo-only, pending/approval và role checks giữ; UI native/live còn chặn |
| Identify/report/sync | ServerFaceRequest, SyncApiFactory, SyncApiService, ServerModeRepository, ServerCourseApi, ServerCourseSummary, StudentListActivity, SubjectListFragment | Server identity/time; HTTP200/201 guard đã có; nullable metrics, official count,204; giữ Outbox transport |
| Release/privacy | Gradle, manifest, backup/extraction/file-provider XML, ProGuard, Android CI và resource diff | Không trust-all/body logging tìm thấy theo pattern; release HTTPS/signing guard giữ nguyên; quyền weights chưa đủ |

Static scan không có production flag theo các pattern đã kiểm;1 flag chỉ thuộc fixture test. Đây là triage, không chứng minh tuyệt đối không có secret hoặc vulnerability.10 protected hashes và Backend/Web/handoff giữ nguyên. Không thay policy lưu biometric hoặc xóa dữ liệu người dùng.

## B. Kiểm thử

| Suite/task | Kết quả | Evidence |
|---|---|---|
| Baseline full |1197:292 PASS/905 FAIL,0 error/skip | baseline-test-results |
| Phase1 full cuối |1245:340 PASS/905 FAIL,0 error/skip | followup-final-test-results |
| Phase2 focused |63/63 PASS,0 error/skip,71s | focused-tests.log, focused-counts.json |
| Phase2 affected |36:20 PASS/16 FAIL,0 error/skip,78s | affected-counts.json;12 QR và6 PhotoResponse PASS; QrFlow2 PASS/12 native FAIL; FaceReview4 native FAIL |
| Phase2 full trước hai sửa cuối |1263:950 PASS/313 FAIL,0 error/skip;926.493s | full-tests.log, full-task.json, full-test-results |
| Native/database Phase1 |32 case duy nhất PASS; R50 DB14 rerun PASS với enrollment rollback | native/Cv1/database logs trong checkpoint |
| Stress Phase1 |500/500 inference tổng hợp PASS | r50-stress500-instrumentation.log |
| assembleDebug/assembleQa | PASS8.302s/PASS9.322s | build-tasks.json |
| Debug/QA AndroidTest APK | PASS2.394s/PASS2.476s | build-tasks.json; không cài AVD người dùng |
| lintDebug |0 error/684 warnings, PASS15.693s | lint-debug.xml; từ699 giảm15 |
| lintQa |0 error/690 warnings, PASS12.377s | lint-qa.xml; variant usage khác debug |
| assembleRelease/lintRelease | BLOCKED_RELEASE_SIGNING, exit1 | Guard requireReleaseSigning chủ động chặn; không bypass |
| QA APK signature | Verify exit0, giữ metadata warning | qa-apk-signature.log |

Đường dẫn Phase2 trong bảng nằm dưới `artifacts/r50-phase2/`. Không cộng rerun thành test mới.18 test mới đã PASS trong focused/affected;1 test nullable-rate bổ sung đang được xác minh trong suite cuối; một fixture Infinity ban đầu sai ở JSON construction đã được sửa thành assertThrows tại đúng boundary, log fail ban đầu được giữ. Không nới production để hợp thức hóa test.

Debug applicationId `com.iritech.android.irissample`, APK342956530bytes; QA `com.iritech.android.irissample.qa`, APK342956562bytes, versionCode2020127/versionName2.1.0-qa. Metadata/signature đã đọc; chưa kiểm signature/version của app trên mayA/mayB và chưa cài lên chúng. QA dùng khóa debug hiện có, không phải khóa release.

Native/model/DB source không đổi so Phase1 nên tái sử dụng evidence32 case và500 stress; không gọi đó là instrumentation chạy mới ở Phase2. Không có kết luận mới về real accuracy, CPU utilization hoặc memory leak.

## C. Ma trận liên nhóm

| Nhóm | Đã xác minh local | Trạng thái thực tế | Cần phối hợp |
|---|---|---|---|
|1 Backend | Android request/DTO/status/error theo DOCX; HTTP loopback và auth/state tests | Local automated PASS; live BLOCKED_PENDING_EXTERNAL_INFORMATION | URL/version/roles/course/context; TTL/replay/revocation và preview JPEG cap; không sửa Backend |
|2 Android/Student | Source risk review,4 findings sửa, build debug/QA, lint và persistence fixtures | Full/UI native còn BLOCKED_BY_ENVIRONMENT | Runner được phép; manual Local/UI/CSV/schedule/roles và data lifecycle |
|3 Face Services | Hash/metadata/RGB/NCHW/alignment/L2/512D/cosine0.40; native/stress evidence | PASS synthetic; real equivalence/accuracy chưa nghiệm thu | License/provenance weights, phân phối, Server hash/preprocessing, ARM/device memory |
|4 Liveness | Active/passive/caller/session/capture gates giữ nguyên; photo thuộc passive frame | Source review; real camera BLOCKED/NOT RUN | Thiết bị phù hợp, spoof/quality/cancel/background/account switching; không bypass |
|5 Web | Identify/summary/null/count/204 phía Android theo source/DTO/wire | Live BLOCKED_PENDING_EXTERNAL_INFORMATION | QR↔Identify uniqueness, refresh/history/count/summary/unenroll, overnight policy |

User xác nhận môi trường Server/Web để Phase3. Không sửa `.ccom`, không gọi host chưa xác nhận, không gửi credentials/token/photo. `/api/v1` chỉ là base path theo tài liệu, chưa phải bằng chứng deployment.

## D. Findings và cách sửa

| ID / mức | Module | Nguyên nhân / tái hiện | Sửa / test | Trạng thái |
|---|---|---|---|---|
| P2-01 Medium | QR session | Payload có id/code nhưng thiếu counts/refresh vẫn hiển thị0 hoặc tự dùng15s | Validate required fields/types/owner/recent trước render;12 QR tests có payload thiếu/sai kiểu/null/overflow | FIXED unit; UI native còn chặn |
| P2-02 Medium | QR scan/receipt | TTL string bị coercion; ngày giờ receipt chưa validate; HTTP/body status có thể trái nhau | Numeric TTL1..120, calendar/clock/course và201created/200already_exists binding; giữ giờ cũ | FIXED,12-case suite PASS |
| P2-03 High availability | TermApi/PhotoResponse | body.bytes() đọc ảnh preview không giới hạn/MIME guard; chunked response có thể gây áp lực RAM | JPEG MIME/magic, cap trước đọc nếu biết length, dừng5MiB+1 khi chưa biết;6 tests PASS | FIXED; cần Server xác nhận transformed JPEG không vượt client cap |
| P2-04 Low | Resource text |12 SetTextI18n mới và3 HardcodedText có source đổi ID, net+12 | Chuyển sang resources/placeholders, không suppress; debug còn684 warnings | FIXED; không dọn rộng baseline |

Identify production giữ nguyên vì Repository đã có guard HTTP/body đúng. Không sửa CheckinAuthentication thành catch mọi Error: assertion callback có worker-native evidence. Không đổi model/threshold, migration, Outbox, liveness/security hoặc biometric retention. Giới hạn preview5MiB là client resource protection, chưa phải live Server compatibility đã chứng minh.

## E.905 unit failures

[R50_UNIT_TEST_FAILURE_ANALYSIS.md](R50_UNIT_TEST_FAILURE_ANALYSIS.md) có bảng A–I và CSV từng identity/cause/stage. Baseline→Phase1: A292/B866/C0/D0/E48/F0/G0/I39.39 biến thể đều thuộc native family tại cùng application stage.898 direct native signatures,1 assertion có worker native error,6 secondary graphics cần runner sạch. Code Integrity events3077/3033 xác nhận Enterprise signing policy chặn DLL. Full Phase2 đã đối chiếu độc lập: A292/B292/C592/D0/E66/F0/G0/I21;305 direct native failures và8 primary assertion cases. Trong8 case có1 worker-native dependency,5 fixture Profile192D/R50 và2 regression production đã xác định từ source. Không quy592 test vừa PASS là công lao sửa code; điều kiện thực thi/native giữa các lượt khác nhau dù phiên không đổi policy. Chi tiết và kết quả suite sửa cuối được ghi dưới đây.

## F. Model R50

174383860bytes; SHA256 `4c06341c33c2ca1f86781dab0e829f88ad5b64be9fba56e56bc9ebdefc619e43`. FLOAT input `input.1` [None,3,112,112], FLOAT output `683` [1,512]. Alignment5landmarks112×112; RGB NCHW(pixel−127.5)/127.5; L2; cosine threshold0.40. ORT1.20.0 AAR chứa arm64-v8a,armeabi-v7a,x86,x86_64; native chỉ đo API34 x86_64, không suy ARM/16KB-device PASS.

20 samples: mean421.904ms/P95474.099ms/PSS317229KiB;500 samples: mean393.993ms/P95509.858ms/PSS317713KiB. Host có full JVM workload đồng thời trong stress; không so hai lượt như cùng điều kiện, không claim accuracy/leak/CPU. Chi tiết tại checkpoint.

[R50_MODEL_DISTRIBUTION_PLAN.md](R50_MODEL_DISTRIBUTION_PLAN.md) đánh giá LFS, private release asset và artifact repository bằng nguồn chính thức. Chưa có license/provenance gắn đúng hash. Giữ model local, không stage/upload/LFS/pipeline changes; chỉ đề xuất pinned private artifact sau owner quyết định và quyền phân phối được xác nhận.

## G. Manual testing

[Manual guide](R50_STUDENT_MANUAL_TEST_GUIDE.md) giữ136 case, có96 P0/32 P1/8 P2 với module/role/prerequisite/steps/expected/actual/status/evidence/owner. Index CSV liệt kê đầy đủ ID; không có manual PASS mới.

Playbook mayA/mayB có inventory/version/signature, backup, cài QA cạnh production, kiểm Local/Server, TeacherA/StudentB, approve/QR/Identify/count/unenroll/Web và log/screenshot rules. Chỉ người dùng mở/cài AVD sau review; agent chưa làm. Các case cần người thật/camera được liệt kê; nếu emulator không đáp ứng hoặc bị gate chặn thì dùng thiết bị vật lý được phép, không disable challenge.

## H. Git và bàn giao

Entry39 tracked; hiện42 tracked vì TermApi và2 test baseline được sửa thêm.18 file delta Phase2 gồm13 tracked và5 mới; inventory Android75 file gồm model. Không stage/commit/push/merge/PR. Backend/Web/handoff/.github/.gitignore/.gitattributes giữ nguyên; diff --check PASS; text Android mới không có trailing whitespace;10 protected hashes giữ nguyên. Model local còn nguyên. Không xóa/thay dữ liệu AVD.

- Candidate Android: source/layout/schema/tests trong android-file-inventory, chưa stage.
- Tài liệu bàn giao:9 root reports/checkpoint; một số bị ignore từ baseline, không force-add.
- Chỉ giữ local: logs/XML/analysis CSV/APK/cache/build/reference extractions; không đưa raw credential/biometric vào PR.
- Cần owner quyết định: model rights/distribution, release signing, QA environment.
- Loại khỏi PR: weights chưa duyệt, dataset, ảnh mặt, credential, log, APK, cache và handoff cũ.

## I. Release readiness

| Câu hỏi | Quyết định | Lý do |
|---|---|---|
| Build và cài thử? | CONDITIONAL GO | Debug/QA đã build và verify QA signature; người dùng phải kiểm package/version/signature/backup trước cài |
| Manual testing? | CONDITIONAL GO | Phần Local/non-camera có thể chuẩn bị; Server/Web và camera cần thông tin/thiết bị phù hợp |
| Live Server? | NO-GO | BLOCKED_PENDING_EXTERNAL_INFORMATION |
| PR acceptance? | NO-GO | Full native regression, model rights/distribution và manual P0 chưa đóng; source/docs có thể review local |
| Merge main/release? | NO-GO | Thêm release signing/guard,R8 và lint release chưa được xác minh |

Rủi ro chưa loại trừ gồm stale lifecycle/session, real false accept/reject, live duplicates/revocation, summary/count/unenroll consistency và restore/legacy UI trong các test bị native blocker.32 instrumentation case chứng minh các fixture đã chạy, không phải mọi dữ liệu triển khai thật.

Tiếp theo: người dùng review9 tài liệu; owner chuẩn bị runner QA/CI được phép; Nhóm3 xác nhận license/hash/preprocessing; Phase3 cung cấp môi trường, roles, dữ liệu và thiết bị. Không yêu cầu duyệt lại từng sửa Android nhỏ đã được ủy quyền.
## Bổ sung sau full Phase2 — không gộp thành full PASS

| ID / mức | Evidence / root cause | Sửa và xác minh |
|---|---|---|
| P2-05 High availability | Test rotationRetainsUploadAndDestroyCleansFileAfterCallback phát hiện onCleared xóa file trong lúc legacy upload còn dùng; dòng xóa này được thêm ởPhase1 so29efde9 | Giữ cancellation cho Call có handle; complete() dọn file sau callback và không publish vào screen đã cleared. Không thay retention policy; khôi phục ownership/deferred cleanup cũ |
| P2-06 Medium UI regression | presentCountIsShownButAbsenceNumbersNeverAre phát hiện card Student bị ghi đè label cũ và hiện absence totals; Teacher report/DTO vẫn cần giữ các field mới | Giữ label present_count cũ, nullable rate mới, không đưa absence totals vào course card;1 regression test phân biệt rate50% vànull, không đổi thiếu thành0 |
| P2-T01 Fixture maintenance |5 ProfileSave assertion bị chặn vì fixture vẫn inject192D vào pendingFaceEmbedding nay có R50 identity | Đổi fixture512D; giữ byte/profile/session/rollback assertions và thêm kiểm R50 riêng/legacy trống trên worker; không nới production validation |

Ba suite ProfileSave/StudentSelf/ServerFaceRequest được chạy lại sau sửa, độc lập với full trước đó. Lượt đầu có2 lỗi trong assertion mới (Room getter trên main thread và substring0% khớp cả50%); đã sửa đúng thread/boundary và giữ initial log. Lượt xác minh cuối và build/lint sau source cuối đang được thu vào late-regression-* / final-build-tasks.json.

**1263/950 PASS/313 FAIL là full snapshot trước hai sửa production cuối.** Không tự suy957/306 hoặc1264 là một full run đã thực thi. Không chạy lại toàn bộ15phút khi đã biết305 native-blocked cases; chạy đủ các suite chịu ảnh hưởng, compile toàn bộ test và build/lint lại. Full trên runner được phép vẫn là gate trước nghiệm thu/merge.
