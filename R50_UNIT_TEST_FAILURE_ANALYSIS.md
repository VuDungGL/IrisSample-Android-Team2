# Đối chiếu unit test R50 — Phase 2

Ngày audit: 2026-12-27. Branch `feature/r50-student-attendance-integration`, baseline `29efde9`. Không sửa Windows policy, không bỏ assertion, không dùng test filter để gọi full suite PASS.

## Nguồn bằng chứng và phương pháp

Baseline: `artifacts/r50-integration/baseline-test-results/`, log `baseline-r50-testDebugUnitTest.log`. Phase1 cuối: `artifacts/r50-integration/followup-final-test-results/`, log `r50-followup-testDebugUnitTest.log`. XML snapshot riêng được dùng thay cho `app/build/test-results/` có thể bị lượt test sau ghi đè.

Đọc toàn bộ testcase bằng PowerShell/.NET XML. Identity là classname + method, giữ cả hậu tố SDK/parameter. Không có identity trùng. So sánh status, từng exception (kể cả cleanup), deepest `Caused by`, frame application đầu tiên và hash stack đã chuẩn hóa số dòng, đường dẫn DLL tạm, object instance ID. Không chuẩn hóa bỏ exception/root cause khác nhau.

Bảng **từng testcase**: [unit-comparison.csv](artifacts/r50-phase2/unit-comparison.csv); JSON chứa root/stage/stack fingerprint: [unit-comparison.json](artifacts/r50-phase2/unit-comparison.json). Danh sách đủ39 biến thể cause: [changed-causes.json](artifacts/r50-phase2/changed-causes.json). Đây là đối chiếu1245 identities, không chỉ905 failure.

Chỉ ánh xạ hai rename có source evidence trong `QrFlowRobolectricTest`: `failedLivenessOverridesEvenAValidEmbedding` → `failedLivenessOverridesEvenAValidPhoto`; `missingEmbeddingCannotFallBackToMatchFlag` → `missingPhotoCannotFallBackToMatchFlagOrEitherEmbedding`. Không gộp các test khác theo tên gần giống.

## Phân loại baseline → Phase1 cuối

| Nhóm | Số test | Kết luận |
|---|---:|---|
| A: PASS → PASS | 292 | Giữ PASS trong evidence hai lượt |
| B: FAIL → FAIL, cùng exception/root/stage | 866 | Khớp chữ ký lỗi chuẩn hóa, không suy ra assertion nghiệp vụ đã chạy |
| C: FAIL → PASS | 0 | Không có |
| D: PASS → FAIL | 0 | Không có regression quan sát được ở nhóm baseline PASS |
| E: Test mới PASS | 48 | Gồm46 test tích hợp và2 stale-session callback test |
| F: Test mới FAIL | 0 | Không có ở full cuối Phase1 |
| G: Thiếu/discovery mất | 0 | Sau hai rename có chứng cứ |
| H: Native environment hiện rõ trong failure stack | 898 | Nhóm phủ chồng, không cộng vào A–G/I |
| I: FAIL → FAIL, chữ ký nguyên nhân khác | 39 | 38 DLL policy ↔ SQLite nativeOpen;1 DLL policy → VectorDrawable native symbol; cùng application stage |

Tổng baseline1197 =292 PASS+905 FAIL; Phase1 cuối1245 =340 PASS+905 FAIL,0error/skip. B866+I39=905. **Không đồng nhất I39 với39 regression nghiệp vụ, và không biến B866 thành PASS.**

Các failure entry (khác số testcase vì có nhiều failure/cleanup):884 UnsatisfiedLinkError,149 NullPointerException,6 InflateException,6 NoClassDefFoundError,5 ExceptionInInitializerError,2 InvocationTargetException,1 ExecutionException,1 AssertionError. CSV giữ liên hệ giữa các entry và testcase; không cộng các entry thành số test.

## Nguyên nhân môi trường và các giới hạn

Log baseline dòng55 và các vị trí sau ghi rõ `robolectric-nativeruntime.dll: An Application Control policy has blocked this file`. Các lượt sau thường lỗi `SQLiteConnectionNatives.nativeOpen`; graphics có VectorDrawable/Skia. Đây là bằng chứng hệ thống từ trước tích hợp, không phải phỏng đoán dựa vào số failure. Không đổi DLL, signer, đường dẫn tải hoặc policy để né cơ chế bảo vệ.

Trong7 failure không có native signature trực tiếp ở testcase:

- 6 là class-initialization/NoClassDefFoundError secondary ở `StudentPhotoLifecycleTest` (5) và `WholeUiPresentationRobolectricTest` (1), liên quan ColorSpace/graphics initialization. Root đầy đủ không còn trong từng testcase; giữ **ENVIRONMENT_SUSPECTED_SECONDARY**, cần runner sạch xác minh, không gán chắc chắn là lỗi production hay native blocker.
- `CheckinAuthenticationRobolectricTest.verificationDoesNotBlockMainAndReturnsOnMain` có assertion expected1/got0. System-err của chính suite cho thấy worker chết vì SQLite nativeOpen tại `DatabaseHelper.verifyCheckinPassword` → `CheckinAuthentication.lambda$verify$1`. Main callback không tới. Giữ assertion và đánh dấu **BLOCKED_BY_ENVIRONMENT (worker dependency)**; không sửa production thành catch mọi Error để test xanh. Assertion này đã tồn tại ở baseline; không tiếp tục mô tả nó là lỗi nghiệp vụ độc lập đã chứng minh.

898 direct +1 worker có chứng cứ =899 environment-confirmed;6 secondary chưa xác định độc lập. Lỗi setup, tạo bitmap, inflate và worker có thể xảy ra trước business assertion; cleanup NPE là hậu quả không được tính thành bug thứ hai của nghiệp vụ.39 khác chữ ký đều giữ cùng frame application; các biến thể19+19+1 được lưu đầy đủ trong artifact.

Windows CodeIntegrity event query cung cấp thêm bằng chứng hệ thống: event IDs **3077 và3033** ghi Java cố load đúng `robolectric-nativeruntime.dll` nhưng không đạt Enterprise signing level hoặc vi phạm Code Integrity policy. Bản trích ở `artifacts/r50-phase2/code-integrity-events.json`. Python local cũng bị Device Guard chặn và không được dùng; XML được phân tích bằng PowerShell đang được phép. Không thay registry/Defender/Application Control.

## Regression theo chức năng

Ma trận dựa tên test và evidence có thể giao nhau, không cộng các dòng thành tổng test. Nguồn: `regression-feature-evidence.csv`.

| Nhóm chức năng | Cases | PASS Phase1 cuối | FAIL | Giới hạn |
|---|---:|---:|---:|---|
| Schedule/overlap/conflict |78|25|53| Native/UI còn chặn; không chứng minh concurrency Backend |
| Student name/validation |17|8|9| Các case DB chưa tới assertion |
| CSV |135|38|97| Không thay parser/validation baseline |
| Pagination/page/enrollment dialog |38|4|34| Cần UI/8dp nghiệm thu thực tế |
| Sync/Outbox/Push/Pull/session scope |124|53|71| Có6 indirect/worker cause cần runner sạch |
| Backup/restore |59|3|56| Bổ sung31 database instrumentation Phase1, không thay thế toàn bộ UI |
| Roles/access/session |124|10|114| Cần test đầy đủ trên runner được phép |

Hash bảo toàn10 file nghiệp vụ/liveness/handoff nằm trong protected-final.json của Phase1 và được kiểm lại Phase2. Source bảo toàn không tự chứng minh không có regression.

## Kiểm thử Phase2 và hướng chạy hợp lệ

Focused63/63 PASS (51 cũ+12 QR), không skip. Affected36 gồm PhotoResponse6 PASS, QRResponse12 PASS, QrFlow2 PASS/12 native FAIL, FaceReview4 native FAIL:20 PASS/16 FAIL,0error/skip. Có18 test mới thực thi PASS; fixture Infinity lượt đầu sai ở JSON construction đã được sửa thành assertThrows đúng boundary, log thất bại giữ trong focused-initial-*.

Full Phase2 đã được khởi chạy đúng một lần sau source cuối, log `artifacts/r50-phase2/full-tests.log`; kết quả cuối sẽ được thêm ở cuối tài liệu và QA report. Không dùng focused để thay số full. Native helper/model/DB không đổi: tái sử dụng32 instrumentation PASS và500 synthetic inference PASS; không chạy lại benchmark vô ích.

Hướng hợp lệ: workflow Android hiện có dùng Ubuntu/JDK17, có full unit và lint. Chưa kích hoạt remote CI trong phiên này. Trước khi chạy cần owner cung cấp runner được phép, SDK36/build tools thích hợp, model phân phối hợp lệ/pinned checksum và đầy đủ báo cáo XML. Workflow hiện cài rõ SDK29; cần owner đối chiếu với compileSdk36, không giả định CI đã PASS. Không sửa workflow/model pipeline trong Phase2. Một máy QA Windows có policy cho phép native runtime hợp lệ cũng là lựa chọn; chỉ IT/owner quản lý policy, không hướng dẫn tắt/bypass bảo vệ.

Điều kiện đóng blocker: full suite thực sự chạy tới assertion trên runner được phép; phân loại lại từng failure; giữ0 missing/0 skip và sửa production regression nếu có. Release không được quyết định GO chỉ từ failure-count equality.

## Full Phase2 — kết quả thực tế và assertion được mở ra

Full snapshot: **1263 test,950 PASS/313 FAIL,0 error/0 skip**,926.493s. Per-case artifacts: final-unit-comparison.csv/json và final-unit-summary.json. So baseline: A292,B292,C592,D0,E66,F0,G0,I21;H305 direct native. So Phase1,592 case chuyển PASS, nhưng không được quy toàn bộ cho các sửa Android: policy không đổi trong phiên, điều kiện native/test process khác nhau, chỉ ghi observation thực tế.

I21 gồm các biểu hiện native khác nhau và những assertion mới chạy tới được.8 case không có native trong primary failure:

| Class | Cases | Kết luận sau điều tra |
|---|---:|---|
| CheckinAuthenticationRobolectricTest |1| Callback assertion có worker SQLite native error trong system-err; vẫn BLOCKED_BY_ENVIRONMENT |
| ProfileSaveRobolectricTest |5| Fixture192D bị R50 validator từ chối; cập nhật typed fixture, không sửa validator; giữ assertions và thêm storage identity checks |
| ServerFaceRequestRobolectricTest |1| Regression production xóa ảnh trước khi upload hoàn tất; khôi phục deferred cleanup ownership |
| StudentSelfRobolectricTest |1| Regression label/card Student hiển thị thêm absence totals trái UX baseline; giữ label/count và nullable rate, DTO/Teacher summary vẫn đầy đủ |

Không mô tả cả313 case là environment.305 có direct native evidence,1 có worker dependency,7 cần source/fixture correction và đã được đưa vào suite xác minh cuối. Full snapshot này có trước những sửa cuối; kết quả late-regression được ghi riêng.1 test nullable-rate mới nâng expected discovery lên1264 ở source cuối; đây là expected count, không phải một full run1264 đã chạy.
