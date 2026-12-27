# Release readiness — Phase 2

Branch `feature/r50-student-attendance-integration`, baseline `29efde9`. **Chưa sẵn sàng merge hoặc release.** Checklist này không cấp quyền stage, commit, push, merge hoặc tạo PR.

| Gate | Trạng thái | Bằng chứng / việc còn lại | Phụ trách |
|---|---|---|---|
| Branch, HEAD và ancestry | PASS | HEAD không đổi; baseline chứa main ffcaaa8 và Student Role17cd7a7 | Nhóm2 |
| Working tree | PASS bảo toàn | Entry39 tracked;14 file Android sửa/thêm trong Phase2; không reset/stash/clean | Nhóm2 |
| Backend, Web, handoff | PASS bảo toàn | Diff rỗng;10 protected hashes giữ nguyên | Nhóm2 |
| Không Git mutation | PASS | Cached diff rỗng; không commit/push/merge/PR | Nhóm2 |
| Audit source | Đã thực hiện, có giới hạn |27 file ưu tiên/caller được review theo luồng;650 Java/XML static triage; không đồng nghĩa mọi hành vi đã PASS | Nhóm2 |
|4 findings Phase2 | FIXED qua local tests | QR response/status; bounded JPEG preview; text resources | Nhóm2 |
| Focused HTTP/auth/model/state | PASS |63/63;18 test mới Phase2 PASS trong focused/affected | Nhóm2 |
| Affected UI/DB | BLOCKED_BY_ENVIRONMENT |36 test:20 PASS/16 native FAIL, không skip | Nhóm2, QA runner |
| Full unit | Chờ đối chiếu cuối | Baseline và Phase1 đều905 FAIL; full Phase2 xem QA report/failure analysis | Nhóm2, CI owner |
| Discovery/rename | PASS đối chiếu Phase1 |0 missing sau2 rename có chứng cứ; không bỏ test | Nhóm2 |
| Model/metadata | PASS local contract |174383860bytes; SHA trong distribution plan; FLOAT input.1/output683 | Nhóm2,3 |
| Preprocessing/identity | PASS synthetic và source |5 landmarks,112x112 RGB NCHW,L2,512D,cosine0.40; không trộn192D/MBF | Nhóm2,3 |
| Native/migration/transaction | PASS fixtures Phase1 |32 case duy nhất; DB14 rerun có enrollment rollback; source không đổi | Nhóm2 |
| Stress/latency/RAM | PASS có giới hạn |500/500 inference tổng hợp; chưa kết luận accuracy, leak hoặc CPU | Nhóm2,3 |
| Real face/FAR/FRR | NOT RUN | Cần ảnh QA, thiết bị và model equivalence với Server | Nhóm3,4 |
| Liveness/capture lifecycle | SOURCE REVIEW; real BLOCKED | Giữ gates; cần camera, cancel, background và đổi tài khoản thực tế | Nhóm2,4 |
| Live API/auth/QR/accounts | BLOCKED_PENDING_EXTERNAL_INFORMATION | User sẽ cấp URL, version, roles, course và context ở Phase3 | Nhóm1,2 |
| Android-Server-Web | BLOCKED_PENDING_EXTERNAL_INFORMATION | Chưa nghiệm thu duplicate, history, count, summary, unenroll | Nhóm1,2,5 |
| Manual mayA/mayB | NOT RUN |136 case:96 P0/32 P1/8 P2; guide có backup, installation, physical-device conditions | User, QA |
| Debug/QA build | PASS | Build cả hai variant; QA signature verify thành công; chưa cài AVD người dùng | Nhóm2 |
| AndroidTest APK | PASS build | Cả hai variant build được; không instrument mayA/mayB | Nhóm2 |
| Debug/QA lint | PASS, còn debt | Debug0error/684warning;QA0error/690warning; không suppress | Nhóm2 |
| Release signing/build/R8/lint | BLOCKED_RELEASE_SIGNING | requireReleaseSigning chủ động chặn; cần owner cấu hình khóa riêng và review guard, không dùng -x | Release owner |
| APK signature warning | REVIEW NEEDED | Giữ warning META-INF app-metadata trong log; không dùng QA/debug key để release | Release owner |
| Model license/distribution | NO-GO_PENDING_LICENSE_AND_OWNER_DECISION | Không đưa174MB vào ordinary Git; provenance/license chưa rõ; chỉ có plan A/B/C | Nhóm3, repo owner |
| CI reproducibility | NOT RUN remote | Có Ubuntu workflow; cần SDK36, model hợp lệ, runner được phép; không kích hoạt/sửa CI | CI owner |
| Untracked hygiene | PASS trong phạm vi kiểm |0 trailing whitespace ở text Android mới; model/log/APK/credential phân loại loại khỏi PR | Nhóm2 |
| Secrets/privacy | SOURCE TRIAGE |0 production flags theo pattern; review TLS/session/backup/no-body-logging; chưa chứng minh absence tuyệt đối | Nhóm2 |

## Quyết định theo phạm vi

| Câu hỏi | Quyết định | Điều kiện |
|---|---|---|
| Có thể build và cài thử? | CONDITIONAL GO | Debug/QA; người dùng kiểm applicationId, version, signature, backup và quyền dữ liệu trước cài |
| Có thể kiểm thử thủ công? | CONDITIONAL GO | Local/non-camera trước; Server/Web để Phase3; dùng thiết bị thật khi emulator bị gate chặn |
| Có thể gọi Server thật? | NO-GO | BLOCKED_PENDING_EXTERNAL_INFORMATION; không suy đoán URL |
| Đủ acceptance để tạo PR? | NO-GO | Có thể review source/docs local; full regression, model distribution và manual P0 chưa đóng; không tạo PR trong phiên |
| Có thể merge main/phát hành? | NO-GO | Cần full unit chạy được assertion, manual P0, licensing/distribution, release signing/R8/lint release |

Không bỏ test, giả liveness, đổi threshold/model hoặc xóa userdata để chuyển gate thành PASS. Không thay Windows security. Xem R50_PHASE2_QA_REPORT.md, R50_UNIT_TEST_FAILURE_ANALYSIS.md và checkpoint để lấy kết quả cuối, command đang chạy và bước tiếp theo.