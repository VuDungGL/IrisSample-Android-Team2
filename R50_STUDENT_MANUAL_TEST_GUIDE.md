# Manual test guide — R50, Student, QR và API

Phase2 giữ nguyên **136 ID**, bổ sung **96 P0 /32 P1 /8 P2** cùng module/account/owner cho từng case. Index có thể lọc: `artifacts/r50-phase2/manual-case-priorities.csv`. Không có manual case nào được chuyển PASS chỉ vì automated PASS. Tất cả case cần Server/Web thật dùng trạng thái BLOCKED, lý do `BLOCKED_PENDING_EXTERNAL_INFORMATION`; user đã dành môi trường đó cho Phase3. Backend URL/API deploy/roles/course/Web QA đều chưa xác nhận; `/api/v1` chỉ được biết từ tài liệu.

Toàn bộ 136 case A01–F30 của MASTER PROMPT được giữ. Các test automated được dẫn để tái lập; PASS automated không thay thế live Server/camera/liveness. Kết quả thực tế để người kiểm thử điền. Chỉ chạy với QA accounts, QA photos và HTTPS Server URL đã được người dùng xác nhận. Không thay giờ máy, bypass security/liveness, clear data/uninstall app đang có dữ liệu hoặc ghi Server thật chưa được phép.

Thiết bị A: ADMIN phụ trách hoặc SUPER_ADMIN, Server Mode để cấp account/duyệt ảnh/mở QR/identify/summary/unenroll. Thiết bị B: STUDENT Server Mode để face request/scan/liveness/history/password. Local Mode dùng QA app riêng. Emulator tạm emulator-5580 là máy mới chỉ phục vụ synthetic/model/database instrumentation, đã đóng14:58 sau kiểm thử, camera none; không phải bằng chứng live capture. mayA/mayB của người dùng chưa bị sửa. StreamSecurityHelper hiện có có thể chặn emulator; dùng thiết bị thật khi cần, không tắt gate.

QA fixture labels (không phải account thật): QA_SUPER, QA_ADMIN_1, QA_ADMIN_OTHER, QA_STUDENT_1/2, QA_COURSE_1/OTHER; Team1 chuẩn bị lịch trong/ngoài khung, enrolled/withdrawn/disabled, legacy MBF/192 có/thiếu ảnh và approved/pending R50. Không ghi password/token/ticket/embedding/ảnh mặt vào report hoặc PR. Bằng chứng chỉ UI kết quả đã che PII, HTTP method/path/content type/field names và whitelist status/code/reason/count/time; không raw auth/request/photo.

Lệnh native đã chạy: QA build property instrumentationBuildType=qa; adb -s emulator-5580 shell am instrument -w -e class com.iritech.irissample.R50ModelContractDeviceTest,com.iritech.irissample.R50DatabaseDeviceTest com.iritech.android.irissample.qa.test/androidx.test.runner.AndroidJUnitRunner. Log r50-native-instrumentation.log,15/15PASS; Cv1 thêm17/17PASS, tổng32 case duy nhất. Database suite chạy lại với rollback enrollment thật PASS14/14,107.223s (r50-followup-database-instrumentation.log). JVM focused mới nhất51/51PASS, gồm40 ban đầu+6 trạng thái ảnh+5 callback. Full cuối1245test/340pass/905fail,0skip; stress500/500PASS; emulator tạm đã đóng. Class ServerFace sau UI fixture6pass/8nativefail. Chi tiết xem checkpoint; không suy ra manual PASS từ các số này.

## Nhóm A

Dùng QA isolated instrumentation hoặc ảnh QA legacy được xác nhận; chạy case/method liên quan, kiểm tra DB read-only đúng table/model/source hash và không xuất vector. Với A11/A12, đăng ký/điểm danh từ ảnh có đúng một mặt và đủ năm landmark; với ảnh lỗi/thiếu phải yêu cầu đăng ký lại.

### A01 — Load model R50 thành công.

- Priority: **P0**.
- Module: R50 / model / storage / migration.
- Tài khoản QA: QA_SUPER, fixture Android QA tách biệt.
- Nhóm phụ trách nếu thất bại: Nhóm2+3.


- Mục tiêu: Load model R50 thành công.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A hoặc emulator QA isolated / SUPER_ADMIN fixture. Mode: Local / QA instrumentation.
- Dữ liệu QA: fixture labels trên, thêm biến thể A01; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Chạy R50ModelContractDeviceTest; asset hash/metadata phải đúng, native session load thành công.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo A01; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN manual; xem automated evidence riêng. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### A02 — Vector đúng 512 chiều.

- Priority: **P0**.
- Module: R50 / model / storage / migration.
- Tài khoản QA: QA_SUPER, fixture Android QA tách biệt.
- Nhóm phụ trách nếu thất bại: Nhóm2+3.


- Mục tiêu: Vector đúng 512 chiều.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A hoặc emulator QA isolated / SUPER_ADMIN fixture. Mode: Local / QA instrumentation.
- Dữ liệu QA: fixture labels trên, thêm biến thể A02; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Chạy native contract, assert output.length=512, không chấp nhận vector192/511/513.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo A02; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN manual; xem automated evidence riêng. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### A03 — Vector L2-normalized.

- Priority: **P0**.
- Module: R50 / model / storage / migration.
- Tài khoản QA: QA_SUPER, fixture Android QA tách biệt.
- Nhóm phụ trách nếu thất bại: Nhóm2+3.


- Mục tiêu: Vector L2-normalized.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A hoặc emulator QA isolated / SUPER_ADMIN fixture. Mode: Local / QA instrumentation.
- Dữ liệu QA: fixture labels trên, thêm biến thể A03; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Chạy native contract + FaceVectorModelTest, đo norm L2 xấp xỉ1 trong tolerance1e-5.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo A03; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN manual; xem automated evidence riêng. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### A04 — Từ chối NaN, Infinity, zero, sai chiều.

- Priority: **P0**.
- Module: R50 / model / storage / migration.
- Tài khoản QA: QA_SUPER, fixture Android QA tách biệt.
- Nhóm phụ trách nếu thất bại: Nhóm2+3.


- Mục tiêu: Từ chối NaN, Infinity, zero, sai chiều.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A hoặc emulator QA isolated / SUPER_ADMIN fixture. Mode: Local / QA instrumentation.
- Dữ liệu QA: fixture labels trên, thêm biến thể A04; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Chạy FaceVectorModelTest với null,zero,NaN,+/-Infinity,sai chiều và malformed byte blobs; phải reject trước lưu/match.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo A04; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN manual; xem automated evidence riêng. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### A05 — Nhận diện cùng model.

- Priority: **P0**.
- Module: R50 / model / storage / migration.
- Tài khoản QA: QA_SUPER, fixture Android QA tách biệt.
- Nhóm phụ trách nếu thất bại: Nhóm2+3.


- Mục tiêu: Nhận diện cùng model.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A hoặc emulator QA isolated / SUPER_ADMIN fixture. Mode: Local / QA instrumentation.
- Dữ liệu QA: fixture labels trên, thêm biến thể A05; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Dùng QA isolated instrumentation hoặc ảnh QA legacy được xác nhận; chạy case/method liên quan, kiểm tra DB read-only đúng table/model/source hash và không xuất vector. Với A11/A12, đăng ký/điểm danh từ ảnh có đúng một mặt và đủ năm landmark; với ảnh lỗi/thiếu phải yêu cầu đăng ký lại. Biến thể cần thực hiện: Nhận diện cùng model.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo A05; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN manual; xem automated evidence riêng. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### A06 — Không so khớp chéo MBF/R50/192D.

- Priority: **P0**.
- Module: R50 / model / storage / migration.
- Tài khoản QA: QA_SUPER, fixture Android QA tách biệt.
- Nhóm phụ trách nếu thất bại: Nhóm2+3.


- Mục tiêu: Không so khớp chéo MBF/R50/192D.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A hoặc emulator QA isolated / SUPER_ADMIN fixture. Mode: Local / QA instrumentation.
- Dữ liệu QA: fixture labels trên, thêm biến thể A06; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Dùng cùng512 số với nhãn mbf/r50 và192D trong FaceVectorModelTest; so chéo phải throw, không padding/cắt/relabel.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo A06; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN manual; xem automated evidence riêng. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### A07 — Lưu R50 chính xác.

- Priority: **P0**.
- Module: R50 / model / storage / migration.
- Tài khoản QA: QA_SUPER, fixture Android QA tách biệt.
- Nhóm phụ trách nếu thất bại: Nhóm2+3.


- Mục tiêu: Lưu R50 chính xác.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A hoặc emulator QA isolated / SUPER_ADMIN fixture. Mode: Local / QA instrumentation.
- Dữ liệu QA: fixture labels trên, thêm biến thể A07; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Dùng QA isolated instrumentation hoặc ảnh QA legacy được xác nhận; chạy case/method liên quan, kiểm tra DB read-only đúng table/model/source hash và không xuất vector. Với A11/A12, đăng ký/điểm danh từ ảnh có đúng một mặt và đủ năm landmark; với ảnh lỗi/thiếu phải yêu cầu đăng ký lại. Biến thể cần thực hiện: Lưu R50 chính xác.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo A07; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN manual; xem automated evidence riêng. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### A08 — Đọc R50 chính xác.

- Priority: **P0**.
- Module: R50 / model / storage / migration.
- Tài khoản QA: QA_SUPER, fixture Android QA tách biệt.
- Nhóm phụ trách nếu thất bại: Nhóm2+3.


- Mục tiêu: Đọc R50 chính xác.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A hoặc emulator QA isolated / SUPER_ADMIN fixture. Mode: Local / QA instrumentation.
- Dữ liệu QA: fixture labels trên, thêm biến thể A08; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Dùng QA isolated instrumentation hoặc ảnh QA legacy được xác nhận; chạy case/method liên quan, kiểm tra DB read-only đúng table/model/source hash và không xuất vector. Với A11/A12, đăng ký/điểm danh từ ảnh có đúng một mặt và đủ năm landmark; với ảnh lỗi/thiếu phải yêu cầu đăng ký lại. Biến thể cần thực hiện: Đọc R50 chính xác.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo A08; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN manual; xem automated evidence riêng. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### A09 — Không ghi đè MBF cũ.

- Priority: **P0**.
- Module: R50 / model / storage / migration.
- Tài khoản QA: QA_SUPER, fixture Android QA tách biệt.
- Nhóm phụ trách nếu thất bại: Nhóm2+3.


- Mục tiêu: Không ghi đè MBF cũ.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A hoặc emulator QA isolated / SUPER_ADMIN fixture. Mode: Local / QA instrumentation.
- Dữ liệu QA: fixture labels trên, thêm biến thể A09; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Chạy preexistingMbfAnd192BytesRemainDistinct: lưu3 vector khác trục, đọc từng kho và đối chiếu độc lập.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo A09; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN manual; xem automated evidence riêng. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### A10 — Upgrade database không mất dữ liệu.

- Priority: **P0**.
- Module: R50 / model / storage / migration.
- Tài khoản QA: QA_SUPER, fixture Android QA tách biệt.
- Nhóm phụ trách nếu thất bại: Nhóm2+3.


- Mục tiêu: Upgrade database không mất dữ liệu.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A hoặc emulator QA isolated / SUPER_ADMIN fixture. Mode: Local / QA instrumentation.
- Dữ liệu QA: fixture labels trên, thêm biến thể A10; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Chạy version27UpgradePreservesLegacyDataAndAddsEmptyR50Table rồi Cv1 migration20/21; kiểm dữ liệu/enrollment/history vẫn tồn tại.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo A10; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN manual; xem automated evidence riêng. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### A11 — Tái tạo R50 từ ảnh hợp lệ.

- Priority: **P0**.
- Module: R50 / model / storage / migration.
- Tài khoản QA: QA_SUPER, fixture Android QA tách biệt.
- Nhóm phụ trách nếu thất bại: Nhóm2+3.


- Mục tiêu: Tái tạo R50 từ ảnh hợp lệ.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A hoặc emulator QA isolated / SUPER_ADMIN fixture. Mode: Local / QA instrumentation.
- Dữ liệu QA: fixture labels trên, thêm biến thể A11; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Dùng QA isolated instrumentation hoặc ảnh QA legacy được xác nhận; chạy case/method liên quan, kiểm tra DB read-only đúng table/model/source hash và không xuất vector. Với A11/A12, đăng ký/điểm danh từ ảnh có đúng một mặt và đủ năm landmark; với ảnh lỗi/thiếu phải yêu cầu đăng ký lại. Biến thể cần thực hiện: Tái tạo R50 từ ảnh hợp lệ.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo A11; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN manual; xem automated evidence riêng. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### A12 — Tái tạo sử dụng đúng Face Alignment.

- Priority: **P0**.
- Module: R50 / model / storage / migration.
- Tài khoản QA: QA_SUPER, fixture Android QA tách biệt.
- Nhóm phụ trách nếu thất bại: Nhóm2+3.


- Mục tiêu: Tái tạo sử dụng đúng Face Alignment.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A hoặc emulator QA isolated / SUPER_ADMIN fixture. Mode: Local / QA instrumentation.
- Dữ liệu QA: fixture labels trên, thêm biến thể A12; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Dùng QA isolated instrumentation hoặc ảnh QA legacy được xác nhận; chạy case/method liên quan, kiểm tra DB read-only đúng table/model/source hash và không xuất vector. Với A11/A12, đăng ký/điểm danh từ ảnh có đúng một mặt và đủ năm landmark; với ảnh lỗi/thiếu phải yêu cầu đăng ký lại. Biến thể cần thực hiện: Tái tạo sử dụng đúng Face Alignment.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo A12; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN manual; xem automated evidence riêng. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### A13 — Thiếu ảnh hoặc ảnh lỗi.

- Priority: **P0**.
- Module: R50 / model / storage / migration.
- Tài khoản QA: QA_SUPER, fixture Android QA tách biệt.
- Nhóm phụ trách nếu thất bại: Nhóm2+3.


- Mục tiêu: Thiếu ảnh hoặc ảnh lỗi.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A hoặc emulator QA isolated / SUPER_ADMIN fixture. Mode: Local / QA instrumentation.
- Dữ liệu QA: fixture labels trên, thêm biến thể A13; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Dùng QA isolated instrumentation hoặc ảnh QA legacy được xác nhận; chạy case/method liên quan, kiểm tra DB read-only đúng table/model/source hash và không xuất vector. Với A11/A12, đăng ký/điểm danh từ ảnh có đúng một mặt và đủ năm landmark; với ảnh lỗi/thiếu phải yêu cầu đăng ký lại. Biến thể cần thực hiện: Thiếu ảnh hoặc ảnh lỗi.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo A13; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN manual; xem automated evidence riêng. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### A14 — Đổi ảnh và vô hiệu hóa vector lỗi thời.

- Priority: **P0**.
- Module: R50 / model / storage / migration.
- Tài khoản QA: QA_SUPER, fixture Android QA tách biệt.
- Nhóm phụ trách nếu thất bại: Nhóm2+3.


- Mục tiêu: Đổi ảnh và vô hiệu hóa vector lỗi thời.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A hoặc emulator QA isolated / SUPER_ADMIN fixture. Mode: Local / QA instrumentation.
- Dữ liệu QA: fixture labels trên, thêm biến thể A14; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Chạy changedImageBytesInvalidateOldVectorWithoutRelabelingAnything; đổi bytes ảnh cùng path rồi đọc R50 phải null.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo A14; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN manual; xem automated evidence riêng. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### A15 — Xóa mẫu khuôn mặt R50 đúng phạm vi.

- Priority: **P0**.
- Module: R50 / model / storage / migration.
- Tài khoản QA: QA_SUPER, fixture Android QA tách biệt.
- Nhóm phụ trách nếu thất bại: Nhóm2+3.


- Mục tiêu: Xóa mẫu khuôn mặt R50 đúng phạm vi.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A hoặc emulator QA isolated / SUPER_ADMIN fixture. Mode: Local / QA instrumentation.
- Dữ liệu QA: fixture labels trên, thêm biến thể A15; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Chạy deleteOnlyRequestedTypeEvenWhenStudentAndLecturerShareId; xóa student không xóa lecturer cùng ID.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo A15; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN manual; xem automated evidence riêng. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### A16 — Kiểm tra trùng khuôn mặt.

- Priority: **P0**.
- Module: R50 / model / storage / migration.
- Tài khoản QA: QA_SUPER, fixture Android QA tách biệt.
- Nhóm phụ trách nếu thất bại: Nhóm2+3.


- Mục tiêu: Kiểm tra trùng khuôn mặt.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A hoặc emulator QA isolated / SUPER_ADMIN fixture. Mode: Local / QA instrumentation.
- Dữ liệu QA: fixture labels trên, thêm biến thể A16; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Dùng QA isolated instrumentation hoặc ảnh QA legacy được xác nhận; chạy case/method liên quan, kiểm tra DB read-only đúng table/model/source hash và không xuất vector. Với A11/A12, đăng ký/điểm danh từ ảnh có đúng một mặt và đủ năm landmark; với ảnh lỗi/thiếu phải yêu cầu đăng ký lại. Biến thể cần thực hiện: Kiểm tra trùng khuôn mặt.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo A16; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN manual; xem automated evidence riêng. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### A17 — Rollback khi lưu thất bại.

- Priority: **P0**.
- Module: R50 / model / storage / migration.
- Tài khoản QA: QA_SUPER, fixture Android QA tách biệt.
- Nhóm phụ trách nếu thất bại: Nhóm2+3.


- Mục tiêu: Rollback khi lưu thất bại.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A hoặc emulator QA isolated / SUPER_ADMIN fixture. Mode: Local / QA instrumentation.
- Dữ liệu QA: fixture labels trên, thêm biến thể A17; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Chạy hai failedR50* rollback tests; gây trigger abort ở R50 insert; student/password/enrollment/ảnh cũ/vector cũ phải rollback.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo A17; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN manual; xem automated evidence riêng. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### A18 — Hai thao tác ghi đồng thời.

- Priority: **P0**.
- Module: R50 / model / storage / migration.
- Tài khoản QA: QA_SUPER, fixture Android QA tách biệt.
- Nhóm phụ trách nếu thất bại: Nhóm2+3.


- Mục tiêu: Hai thao tác ghi đồng thời.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A hoặc emulator QA isolated / SUPER_ADMIN fixture. Mode: Local / QA instrumentation.
- Dữ liệu QA: fixture labels trên, thêm biến thể A18; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Chạy twoConcurrentWritersCommitOnlyOneMatchingFace; hai writer cùng mặt commit đúng một hồ sơ.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo A18; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN manual; xem automated evidence riêng. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### A19 — Backup/restore dữ liệu R50.

- Priority: **P1**.
- Module: R50 / model / storage / migration.
- Tài khoản QA: QA_SUPER, fixture Android QA tách biệt.
- Nhóm phụ trách nếu thất bại: Nhóm2+3.


- Mục tiêu: Backup/restore dữ liệu R50.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A hoặc emulator QA isolated / SUPER_ADMIN fixture. Mode: Local / QA instrumentation.
- Dữ liệu QA: fixture labels trên, thêm biến thể A19; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Chạy encryptedDatabaseBackupRestoreIncludesR50AndSourceBinding; restore giữ vector/source hash, sai password không sửa DB.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo A19; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN manual; xem automated evidence riêng. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### A20 — Lifecycle và giải phóng tài nguyên.

- Priority: **P0**.
- Module: R50 / model / storage / migration.
- Tài khoản QA: QA_SUPER, fixture Android QA tách biệt.
- Nhóm phụ trách nếu thất bại: Nhóm2+3.


- Mục tiêu: Lifecycle và giải phóng tài nguyên.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A hoặc emulator QA isolated / SUPER_ADMIN fixture. Mode: Local / QA instrumentation.
- Dữ liệu QA: fixture labels trên, thêm biến thể A20; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Chạy lease/close/invalid bitmap contract; trên thiết bị thật lặp camera/back/background trong inference; không crash/ANR/leak.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo A20; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN manual; xem automated evidence riêng. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.


## Nhóm B

Đăng nhập/chuyển account theo role của case; với xác thực hai bước chụp trực tiếp sau liveness rồi kiểm navigation/session. Với quản lý tài khoản mở lớp > menu > Tạo tài khoản cho lớp hoặc hồ sơ tài khoản; thực hiện tạo/khóa/mở/đổi mật khẩu theo tình huống.

### B01 — SUPER_ADMIN đăng nhập.

- Priority: **P0**.
- Module: Authentication / accounts / session.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo role trong mục tiêu; B16–B19 dùng QA_SUPER.
- Nhóm phụ trách nếu thất bại: Nhóm1+2.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: SUPER_ADMIN đăng nhập.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể B01; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Đăng nhập/chuyển account theo role của case; với xác thực hai bước chụp trực tiếp sau liveness rồi kiểm navigation/session. Với quản lý tài khoản mở lớp > menu > Tạo tài khoản cho lớp hoặc hồ sơ tài khoản; thực hiện tạo/khóa/mở/đổi mật khẩu theo tình huống. Biến thể cần thực hiện: SUPER_ADMIN đăng nhập.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo B01; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### B02 — ADMIN đăng nhập.

- Priority: **P0**.
- Module: Authentication / accounts / session.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo role trong mục tiêu; B16–B19 dùng QA_SUPER.
- Nhóm phụ trách nếu thất bại: Nhóm1+2.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: ADMIN đăng nhập.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể B02; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Đăng nhập/chuyển account theo role của case; với xác thực hai bước chụp trực tiếp sau liveness rồi kiểm navigation/session. Với quản lý tài khoản mở lớp > menu > Tạo tài khoản cho lớp hoặc hồ sơ tài khoản; thực hiện tạo/khóa/mở/đổi mật khẩu theo tình huống. Biến thể cần thực hiện: ADMIN đăng nhập.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo B02; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### B03 — STUDENT đăng nhập.

- Priority: **P0**.
- Module: Authentication / accounts / session.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo role trong mục tiêu; B16–B19 dùng QA_SUPER.
- Nhóm phụ trách nếu thất bại: Nhóm1+2.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: STUDENT đăng nhập.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể B03; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Đăng nhập/chuyển account theo role của case; với xác thực hai bước chụp trực tiếp sau liveness rồi kiểm navigation/session. Với quản lý tài khoản mở lớp > menu > Tạo tài khoản cho lớp hoặc hồ sơ tài khoản; thực hiện tạo/khóa/mở/đổi mật khẩu theo tình huống. Biến thể cần thực hiện: STUDENT đăng nhập.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo B03; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### B04 — Sai mật khẩu.

- Priority: **P0**.
- Module: Authentication / accounts / session.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo role trong mục tiêu; B16–B19 dùng QA_SUPER.
- Nhóm phụ trách nếu thất bại: Nhóm1+2.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Sai mật khẩu.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể B04; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Đăng nhập/chuyển account theo role của case; với xác thực hai bước chụp trực tiếp sau liveness rồi kiểm navigation/session. Với quản lý tài khoản mở lớp > menu > Tạo tài khoản cho lớp hoặc hồ sơ tài khoản; thực hiện tạo/khóa/mở/đổi mật khẩu theo tình huống. Biến thể cần thực hiện: Sai mật khẩu.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo B04; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### B05 — Tài khoản bị khóa.

- Priority: **P0**.
- Module: Authentication / accounts / session.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo role trong mục tiêu; B16–B19 dùng QA_SUPER.
- Nhóm phụ trách nếu thất bại: Nhóm1+2.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Tài khoản bị khóa.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể B05; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Đăng nhập/chuyển account theo role của case; với xác thực hai bước chụp trực tiếp sau liveness rồi kiểm navigation/session. Với quản lý tài khoản mở lớp > menu > Tạo tài khoản cho lớp hoặc hồ sơ tài khoản; thực hiện tạo/khóa/mở/đổi mật khẩu theo tình huống. Biến thể cần thực hiện: Tài khoản bị khóa.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo B05; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### B06 — ADMIN xác thực hai bước thành công.

- Priority: **P0**.
- Module: Authentication / accounts / session.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo role trong mục tiêu; B16–B19 dùng QA_SUPER.
- Nhóm phụ trách nếu thất bại: Nhóm1+2.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: ADMIN xác thực hai bước thành công.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể B06; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: ADMIN đã có mẫu R50: login trả challenge, chưa vào Main/sync; camera+liveness; face-verify đúng mới /me và publish session.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo B06; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### B07 — Token tạm không cấp quyền chính thức.

- Priority: **P0**.
- Module: Authentication / accounts / session.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo role trong mục tiêu; B16–B19 dùng QA_SUPER.
- Nhóm phụ trách nếu thất bại: Nhóm1+2.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Token tạm không cấp quyền chính thức.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể B07; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Chạy AuthChallengeRepositoryRobolectricTest.firstStepNeverPublishesAnyTokenOrCallsMe; kiểm access/refresh null ở phase pending.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo B07; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### B08 — Token tạm hết hạn.

- Priority: **P0**.
- Module: Authentication / accounts / session.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo role trong mục tiêu; B16–B19 dùng QA_SUPER.
- Nhóm phụ trách nếu thất bại: Nhóm1+2.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Token tạm hết hạn.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể B08; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Để challenge hết expires_in rồi trả camera; phải yêu cầu đăng nhập lại, không dùng token tạm làm session.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo B08; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### B09 — Xác thực khuôn mặt sai.

- Priority: **P0**.
- Module: Authentication / accounts / session.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo role trong mục tiêu; B16–B19 dùng QA_SUPER.
- Nhóm phụ trách nếu thất bại: Nhóm1+2.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Xác thực khuôn mặt sai.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể B09; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Đăng nhập/chuyển account theo role của case; với xác thực hai bước chụp trực tiếp sau liveness rồi kiểm navigation/session. Với quản lý tài khoản mở lớp > menu > Tạo tài khoản cho lớp hoặc hồ sơ tài khoản; thực hiện tạo/khóa/mở/đổi mật khẩu theo tình huống. Biến thể cần thực hiện: Xác thực khuôn mặt sai.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo B09; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### B10 — Hủy camera khi đăng nhập.

- Priority: **P0**.
- Module: Authentication / accounts / session.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo role trong mục tiêu; B16–B19 dùng QA_SUPER.
- Nhóm phụ trách nếu thất bại: Nhóm1+2.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Hủy camera khi đăng nhập.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể B10; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Hủy camera ở pending login; không vào Main, không sync, token challenge bị discard.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo B10; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### B11 — Đổi tài khoản lúc callback chưa trả.

- Priority: **P0**.
- Module: Authentication / accounts / session.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo role trong mục tiêu; B16–B19 dùng QA_SUPER.
- Nhóm phụ trách nếu thất bại: Nhóm1+2.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Đổi tài khoản lúc callback chưa trả.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể B11; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Bắt đầu login account1, giữ callback/camera, chuyển account2 rồi trả kết quả cũ; không ghi đè phiên account2.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo B11; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### B12 — Đổi mật khẩu sinh viên.

- Priority: **P0**.
- Module: Authentication / accounts / session.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo role trong mục tiêu; B16–B19 dùng QA_SUPER.
- Nhóm phụ trách nếu thất bại: Nhóm1+2.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Đổi mật khẩu sinh viên.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể B12; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: STUDENT đổi mật khẩu khác cũ,6..128 ký tự; thành công về Login và không tự refresh token cũ.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo B12; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### B13 — Token cũ hết hiệu lực.

- Priority: **P0**.
- Module: Authentication / accounts / session.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo role trong mục tiêu; B16–B19 dùng QA_SUPER.
- Nhóm phụ trách nếu thất bại: Nhóm1+2.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Token cũ hết hiệu lực.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể B13; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Team1 thử token QA cũ sau đổi mật khẩu/disable/reactivate; phải bị từ chối cả access và refresh.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo B13; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### B14 — Sinh viên không vào màn Admin.

- Priority: **P0**.
- Module: Authentication / accounts / session.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo role trong mục tiêu; B16–B19 dùng QA_SUPER.
- Nhóm phụ trách nếu thất bại: Nhóm1+2.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Sinh viên không vào màn Admin.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể B14; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: STUDENT thử Back/Intent/deep link/khôi phục Activity vào màn Admin; phải bị chặn cả UI và API.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo B14; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### B15 — Đăng xuất và Back.

- Priority: **P0**.
- Module: Authentication / accounts / session.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo role trong mục tiêu; B16–B19 dùng QA_SUPER.
- Nhóm phụ trách nếu thất bại: Nhóm1+2.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Đăng xuất và Back.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể B15; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Đăng nhập/chuyển account theo role của case; với xác thực hai bước chụp trực tiếp sau liveness rồi kiểm navigation/session. Với quản lý tài khoản mở lớp > menu > Tạo tài khoản cho lớp hoặc hồ sơ tài khoản; thực hiện tạo/khóa/mở/đổi mật khẩu theo tình huống. Biến thể cần thực hiện: Đăng xuất và Back.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo B15; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### B16 — Tạo tài khoản cả lớp.

- Priority: **P1**.
- Module: Authentication / accounts / session.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo role trong mục tiêu; B16–B19 dùng QA_SUPER.
- Nhóm phụ trách nếu thất bại: Nhóm1+2.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Tạo tài khoản cả lớp.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể B16; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: SUPER_ADMIN tạo cả lớp {} hoặc danh sách<=200; kiểm created/skipped và password tạm chỉ lần tạo; không log/xuất report chứa password.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo B16; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### B17 — Tạo tài khoản đã tồn tại.

- Priority: **P1**.
- Module: Authentication / accounts / session.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo role trong mục tiêu; B16–B19 dùng QA_SUPER.
- Nhóm phụ trách nếu thất bại: Nhóm1+2.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Tạo tài khoản đã tồn tại.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể B17; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Đăng nhập/chuyển account theo role của case; với xác thực hai bước chụp trực tiếp sau liveness rồi kiểm navigation/session. Với quản lý tài khoản mở lớp > menu > Tạo tài khoản cho lớp hoặc hồ sơ tài khoản; thực hiện tạo/khóa/mở/đổi mật khẩu theo tình huống. Biến thể cần thực hiện: Tạo tài khoản đã tồn tại.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo B17; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### B18 — Thiếu email hoặc email bị trùng.

- Priority: **P1**.
- Module: Authentication / accounts / session.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo role trong mục tiêu; B16–B19 dùng QA_SUPER.
- Nhóm phụ trách nếu thất bại: Nhóm1+2.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Thiếu email hoặc email bị trùng.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể B18; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Seed QA thiếu email/trùng email; tạo bulk phải trả NO_EMAIL/EMAIL_TAKEN từng sinh viên, không làm hỏng các sinh viên khác.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo B18; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### B19 — Khóa/mở khóa tài khoản.

- Priority: **P0**.
- Module: Authentication / accounts / session.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo role trong mục tiêu; B16–B19 dùng QA_SUPER.
- Nhóm phụ trách nếu thất bại: Nhóm1+2.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Khóa/mở khóa tài khoản.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể B19; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Đăng nhập/chuyển account theo role của case; với xác thực hai bước chụp trực tiếp sau liveness rồi kiểm navigation/session. Với quản lý tài khoản mở lớp > menu > Tạo tài khoản cho lớp hoặc hồ sơ tài khoản; thực hiện tạo/khóa/mở/đổi mật khẩu theo tình huống. Biến thể cần thực hiện: Khóa/mở khóa tài khoản.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo B19; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### B20 — Chuyển đổi session Admin/Student.

- Priority: **P0**.
- Module: Authentication / accounts / session.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo role trong mục tiêu; B16–B19 dùng QA_SUPER.
- Nhóm phụ trách nếu thất bại: Nhóm1+2.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Chuyển đổi session Admin/Student.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể B20; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Đăng nhập/chuyển account theo role của case; với xác thực hai bước chụp trực tiếp sau liveness rồi kiểm navigation/session. Với quản lý tài khoản mở lớp > menu > Tạo tài khoản cho lớp hoặc hồ sơ tài khoản; thực hiện tạo/khóa/mở/đổi mật khẩu theo tình huống. Biến thể cần thực hiện: Chuyển đổi session Admin/Student.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo B20; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.


## Nhóm C

B mở Tôi > Khuôn mặt điểm danh, kiểm trạng thái rồi chụp trực tiếp qua liveness. A mở đúng môn > Duyệt khuôn mặt, tải JPEG và chọn request để duyệt/từ chối. Không dùng gallery thay live capture. Tạo điều kiện chất lượng/trạng thái theo tên case.

### C01 — Sinh viên chưa đăng ký khuôn mặt.

- Priority: **P0**.
- Module: Student face registration / review.
- Tài khoản QA: QA_STUDENT_1 và QA_ADMIN_1 phụ trách QA_COURSE_1; case ngoài quyền dùng QA_ADMIN_OTHER.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Sinh viên chưa đăng ký khuôn mặt.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể C01; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: B mở Tôi > Khuôn mặt điểm danh, kiểm trạng thái rồi chụp trực tiếp qua liveness. A mở đúng môn > Duyệt khuôn mặt, tải JPEG và chọn request để duyệt/từ chối. Không dùng gallery thay live capture. Tạo điều kiện chất lượng/trạng thái theo tên case. Biến thể cần thực hiện: Sinh viên chưa đăng ký khuôn mặt.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo C01; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### C02 — Đăng ký bằng multipart photo.

- Priority: **P0**.
- Module: Student face registration / review.
- Tài khoản QA: QA_STUDENT_1 và QA_ADMIN_1 phụ trách QA_COURSE_1; case ngoài quyền dùng QA_ADMIN_OTHER.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Đăng ký bằng multipart photo.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể C02; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Kiểm HTTP multipart chỉ field photo JPEG<=5MiB, bearer student;202pending, không tự registered.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo C02; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### C03 — Không gửi vector MBF/R50.

- Priority: **P0**.
- Module: Student face registration / review.
- Tài khoản QA: QA_STUDENT_1 và QA_ADMIN_1 phụ trách QA_COURSE_1; case ngoài quyền dùng QA_ADMIN_OTHER.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Không gửi vector MBF/R50.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể C03; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: R50HttpContractTest kiểm field names: không face_embedding_512 hoặc face_embedding_512_model, không raw vector.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo C03; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### C04 — Ảnh vượt 5 MiB.

- Priority: **P0**.
- Module: Student face registration / review.
- Tài khoản QA: QA_STUDENT_1 và QA_ADMIN_1 phụ trách QA_COURSE_1; case ngoài quyền dùng QA_ADMIN_OTHER.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Ảnh vượt 5 MiB.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể C04; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Dùng fixture upload >5MiB ở test contract; từ chối trước transport; nếu Server trả413 phải báo chụp lại.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo C04; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### C05 — Sai loại file hoặc ảnh lỗi.

- Priority: **P0**.
- Module: Student face registration / review.
- Tài khoản QA: QA_STUDENT_1 và QA_ADMIN_1 phụ trách QA_COURSE_1; case ngoài quyền dùng QA_ADMIN_OTHER.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Sai loại file hoặc ảnh lỗi.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể C05; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Dùng bytes hỏng/type sai; Android không submit ảnh live không decode được; Server không duyệt ảnh không hợp lệ.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo C05; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### C06 — Không phát hiện khuôn mặt.

- Priority: **P0**.
- Module: Student face registration / review.
- Tài khoản QA: QA_STUDENT_1 và QA_ADMIN_1 phụ trách QA_COURSE_1; case ngoài quyền dùng QA_ADMIN_OTHER.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Không phát hiện khuôn mặt.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể C06; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: B mở Tôi > Khuôn mặt điểm danh, kiểm trạng thái rồi chụp trực tiếp qua liveness. A mở đúng môn > Duyệt khuôn mặt, tải JPEG và chọn request để duyệt/từ chối. Không dùng gallery thay live capture. Tạo điều kiện chất lượng/trạng thái theo tên case. Biến thể cần thực hiện: Không phát hiện khuôn mặt.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo C06; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### C07 — Nhiều khuôn mặt.

- Priority: **P0**.
- Module: Student face registration / review.
- Tài khoản QA: QA_STUDENT_1 và QA_ADMIN_1 phụ trách QA_COURSE_1; case ngoài quyền dùng QA_ADMIN_OTHER.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Nhiều khuôn mặt.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể C07; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: B mở Tôi > Khuôn mặt điểm danh, kiểm trạng thái rồi chụp trực tiếp qua liveness. A mở đúng môn > Duyệt khuôn mặt, tải JPEG và chọn request để duyệt/từ chối. Không dùng gallery thay live capture. Tạo điều kiện chất lượng/trạng thái theo tên case. Biến thể cần thực hiện: Nhiều khuôn mặt.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo C07; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### C08 — Ảnh bị che khuất.

- Priority: **P2**.
- Module: Student face registration / review.
- Tài khoản QA: QA_STUDENT_1 và QA_ADMIN_1 phụ trách QA_COURSE_1; case ngoài quyền dùng QA_ADMIN_OTHER.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Ảnh bị che khuất.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể C08; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: B mở Tôi > Khuôn mặt điểm danh, kiểm trạng thái rồi chụp trực tiếp qua liveness. A mở đúng môn > Duyệt khuôn mặt, tải JPEG và chọn request để duyệt/từ chối. Không dùng gallery thay live capture. Tạo điều kiện chất lượng/trạng thái theo tên case. Biến thể cần thực hiện: Ảnh bị che khuất.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo C08; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### C09 — Ảnh có mask.

- Priority: **P2**.
- Module: Student face registration / review.
- Tài khoản QA: QA_STUDENT_1 và QA_ADMIN_1 phụ trách QA_COURSE_1; case ngoài quyền dùng QA_ADMIN_OTHER.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Ảnh có mask.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể C09; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: B mở Tôi > Khuôn mặt điểm danh, kiểm trạng thái rồi chụp trực tiếp qua liveness. A mở đúng môn > Duyệt khuôn mặt, tải JPEG và chọn request để duyệt/từ chối. Không dùng gallery thay live capture. Tạo điều kiện chất lượng/trạng thái theo tên case. Biến thể cần thực hiện: Ảnh có mask.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo C09; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### C10 — Ảnh mờ.

- Priority: **P2**.
- Module: Student face registration / review.
- Tài khoản QA: QA_STUDENT_1 và QA_ADMIN_1 phụ trách QA_COURSE_1; case ngoài quyền dùng QA_ADMIN_OTHER.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Ảnh mờ.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể C10; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: B mở Tôi > Khuôn mặt điểm danh, kiểm trạng thái rồi chụp trực tiếp qua liveness. A mở đúng môn > Duyệt khuôn mặt, tải JPEG và chọn request để duyệt/từ chối. Không dùng gallery thay live capture. Tạo điều kiện chất lượng/trạng thái theo tên case. Biến thể cần thực hiện: Ảnh mờ.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo C10; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### C11 — Trạng thái pending.

- Priority: **P0**.
- Module: Student face registration / review.
- Tài khoản QA: QA_STUDENT_1 và QA_ADMIN_1 phụ trách QA_COURSE_1; case ngoài quyền dùng QA_ADMIN_OTHER.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Trạng thái pending.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể C11; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Upload202 rồi tải lại GET face; trạng thái pending hiển thị chờ duyệt, chưa cho là registered; hết24h kiểm lại chính thức.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo C11; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### C12 — Duyệt thành công.

- Priority: **P0**.
- Module: Student face registration / review.
- Tài khoản QA: QA_STUDENT_1 và QA_ADMIN_1 phụ trách QA_COURSE_1; case ngoài quyền dùng QA_ADMIN_OTHER.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Duyệt thành công.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể C12; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: B mở Tôi > Khuôn mặt điểm danh, kiểm trạng thái rồi chụp trực tiếp qua liveness. A mở đúng môn > Duyệt khuôn mặt, tải JPEG và chọn request để duyệt/từ chối. Không dùng gallery thay live capture. Tạo điều kiện chất lượng/trạng thái theo tên case. Biến thể cần thực hiện: Duyệt thành công.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo C12; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### C13 — Từ chối.

- Priority: **P0**.
- Module: Student face registration / review.
- Tài khoản QA: QA_STUDENT_1 và QA_ADMIN_1 phụ trách QA_COURSE_1; case ngoài quyền dùng QA_ADMIN_OTHER.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Từ chối.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể C13; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: B mở Tôi > Khuôn mặt điểm danh, kiểm trạng thái rồi chụp trực tiếp qua liveness. A mở đúng môn > Duyệt khuôn mặt, tải JPEG và chọn request để duyệt/từ chối. Không dùng gallery thay live capture. Tạo điều kiện chất lượng/trạng thái theo tên case. Biến thể cần thực hiện: Từ chối.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo C13; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### C14 — Duyệt nhiều yêu cầu.

- Priority: **P1**.
- Module: Student face registration / review.
- Tài khoản QA: QA_STUDENT_1 và QA_ADMIN_1 phụ trách QA_COURSE_1; case ngoài quyền dùng QA_ADMIN_OTHER.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Duyệt nhiều yêu cầu.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể C14; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: A chọn nhiều request_id cùng lớp rồi duyệt một batch; kiểm approved/rejected là student_id, failed riêng.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo C14; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### C15 — Thành công một phần.

- Priority: **P1**.
- Module: Student face registration / review.
- Tài khoản QA: QA_STUDENT_1 và QA_ADMIN_1 phụ trách QA_COURSE_1; case ngoài quyền dùng QA_ADMIN_OTHER.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Thành công một phần.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể C15; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Batch gồm request hợp lệ và trùng mặt/hết hạn; hiển thị partial kết quả và reload, không nhận nhầm tất cả thành công.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo C15; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### C16 — Needs_update từ mẫu MBF cũ.

- Priority: **P0**.
- Module: Student face registration / review.
- Tài khoản QA: QA_STUDENT_1 và QA_ADMIN_1 phụ trách QA_COURSE_1; case ngoài quyền dùng QA_ADMIN_OTHER.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Needs_update từ mẫu MBF cũ.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể C16; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: GET face needs_update=true cho hồ sơ MBF cũ; UI cho chụp lại photo; không đổi nhãn MBF thànhR50.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo C16; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### C17 — Đã có R50 hợp lệ.

- Priority: **P0**.
- Module: Student face registration / review.
- Tài khoản QA: QA_STUDENT_1 và QA_ADMIN_1 phụ trách QA_COURSE_1; case ngoài quyền dùng QA_ADMIN_OTHER.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Đã có R50 hợp lệ.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể C17; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: B mở Tôi > Khuôn mặt điểm danh, kiểm trạng thái rồi chụp trực tiếp qua liveness. A mở đúng môn > Duyệt khuôn mặt, tải JPEG và chọn request để duyệt/từ chối. Không dùng gallery thay live capture. Tạo điều kiện chất lượng/trạng thái theo tên case. Biến thể cần thực hiện: Đã có R50 hợp lệ.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo C17; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### C18 — Giảng viên không có quyền.

- Priority: **P0**.
- Module: Student face registration / review.
- Tài khoản QA: QA_STUDENT_1 và QA_ADMIN_1 phụ trách QA_COURSE_1; case ngoài quyền dùng QA_ADMIN_OTHER.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Giảng viên không có quyền.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể C18; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: B mở Tôi > Khuôn mặt điểm danh, kiểm trạng thái rồi chụp trực tiếp qua liveness. A mở đúng môn > Duyệt khuôn mặt, tải JPEG và chọn request để duyệt/từ chối. Không dùng gallery thay live capture. Tạo điều kiện chất lượng/trạng thái theo tên case. Biến thể cần thực hiện: Giảng viên không có quyền.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo C18; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### C19 — Request hết hạn.

- Priority: **P2**.
- Module: Student face registration / review.
- Tài khoản QA: QA_STUDENT_1 và QA_ADMIN_1 phụ trách QA_COURSE_1; case ngoài quyền dùng QA_ADMIN_OTHER.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Request hết hạn.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể C19; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: B mở Tôi > Khuôn mặt điểm danh, kiểm trạng thái rồi chụp trực tiếp qua liveness. A mở đúng môn > Duyệt khuôn mặt, tải JPEG và chọn request để duyệt/từ chối. Không dùng gallery thay live capture. Tạo điều kiện chất lượng/trạng thái theo tên case. Biến thể cần thực hiện: Request hết hạn.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo C19; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### C20 — Phân biệt request_id và student_id.

- Priority: **P0**.
- Module: Student face registration / review.
- Tài khoản QA: QA_STUDENT_1 và QA_ADMIN_1 phụ trách QA_COURSE_1; case ngoài quyền dùng QA_ADMIN_OTHER.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Phân biệt request_id và student_id.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể C20; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Seed request_id khác student_id; decision gửi request_id, hiển thị result theo student_id; tải photo theo request_id.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo C20; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.


## Nhóm D

A mở môn > Điểm danh QR; B mở Quét mã điểm danh, kiểm tên môn, xác thực trực tiếp qua liveness rồi gửi. Thực hiện biến thể của case. Đọc history/status chính thức; đối chiếu không có local checkin/Outbox mới chỉ vì scan hoặc upload chưa xác nhận.

### D01 — QR capability enabled.

- Priority: **P0**.
- Module: QR attendance / Liveness.
- Tài khoản QA: mayA: QA_ADMIN_1, mayB: QA_STUDENT_1; SUPER chỉ khi case yêu cầu.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: QR capability enabled.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể D01; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: GET capability đủ7 field đúng DOCX; chỉ sau success mới mở/quét QR.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo D01; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### D02 — QR capability disabled.

- Priority: **P0**.
- Module: QR attendance / Liveness.
- Tài khoản QA: mayA: QA_ADMIN_1, mayB: QA_STUDENT_1; SUPER chỉ khi case yêu cầu.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: QR capability disabled.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể D02; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: QA Server enabled=false; UI báo tắt và không gọi mở/scan/checkin.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo D02; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### D03 — Contract không tương thích.

- Priority: **P0**.
- Module: QR attendance / Liveness.
- Tài khoản QA: mayA: QA_ADMIN_1, mayB: QA_STUDENT_1; SUPER chỉ khi case yêu cầu.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Contract không tương thích.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể D03; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Bỏ từng capability field hoặc trả MBF/JSON contract cũ; fail closed, không fallback.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo D03; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### D04 — Giảng viên mở phiên đúng quyền.

- Priority: **P0**.
- Module: QR attendance / Liveness.
- Tài khoản QA: mayA: QA_ADMIN_1, mayB: QA_STUDENT_1; SUPER chỉ khi case yêu cầu.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Giảng viên mở phiên đúng quyền.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể D04; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: A mở môn > Điểm danh QR; B mở Quét mã điểm danh, kiểm tên môn, xác thực trực tiếp qua liveness rồi gửi. Thực hiện biến thể của case. Đọc history/status chính thức; đối chiếu không có local checkin/Outbox mới chỉ vì scan hoặc upload chưa xác nhận. Biến thể cần thực hiện: Giảng viên mở phiên đúng quyền.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo D04; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### D05 — Giảng viên mở phiên sai quyền.

- Priority: **P0**.
- Module: QR attendance / Liveness.
- Tài khoản QA: mayA: QA_ADMIN_1, mayB: QA_STUDENT_1; SUPER chỉ khi case yêu cầu.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Giảng viên mở phiên sai quyền.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể D05; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: A mở môn > Điểm danh QR; B mở Quét mã điểm danh, kiểm tên môn, xác thực trực tiếp qua liveness rồi gửi. Thực hiện biến thể của case. Đọc history/status chính thức; đối chiếu không có local checkin/Outbox mới chỉ vì scan hoặc upload chưa xác nhận. Biến thể cần thực hiện: Giảng viên mở phiên sai quyền.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo D05; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### D06 — Mở phiên ngoài giờ.

- Priority: **P0**.
- Module: QR attendance / Liveness.
- Tài khoản QA: mayA: QA_ADMIN_1, mayB: QA_STUDENT_1; SUPER chỉ khi case yêu cầu.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Mở phiên ngoài giờ.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể D06; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Team1 tạo lịch QA ngoài khung15phút đầu/sau giờ kết thúc; open trả409NOT_CLASS_TIME; không đổi giờ máy/nới luật.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo D06; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### D07 — QR đổi mỗi 15 giây.

- Priority: **P1**.
- Module: QR attendance / Liveness.
- Tài khoản QA: mayA: QA_ADMIN_1, mayB: QA_STUDENT_1; SUPER chỉ khi case yêu cầu.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: QR đổi mỗi 15 giây.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể D07; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: A giữ màn QR qua nhiều chu kỳ; so code/poll interval với refresh_in, rotate_seconds15; không timer cố định5s thay server.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo D07; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### D08 — QR hết hạn.

- Priority: **P0**.
- Module: QR attendance / Liveness.
- Tài khoản QA: mayA: QA_ADMIN_1, mayB: QA_STUDENT_1; SUPER chỉ khi case yêu cầu.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: QR hết hạn.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể D08; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Quét mã quá hạn;410QR_EXPIRED, không ticket/attendance mới; hướng dẫn mã mới.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo D08; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### D09 — Sinh viên quét QR hợp lệ.

- Priority: **P0**.
- Module: QR attendance / Liveness.
- Tài khoản QA: mayA: QA_ADMIN_1, mayB: QA_STUDENT_1; SUPER chỉ khi case yêu cầu.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Sinh viên quét QR hợp lệ.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể D09; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: A mở môn > Điểm danh QR; B mở Quét mã điểm danh, kiểm tên môn, xác thực trực tiếp qua liveness rồi gửi. Thực hiện biến thể của case. Đọc history/status chính thức; đối chiếu không có local checkin/Outbox mới chỉ vì scan hoặc upload chưa xác nhận. Biến thể cần thực hiện: Sinh viên quét QR hợp lệ.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo D09; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### D10 — Sinh viên không thuộc lớp.

- Priority: **P0**.
- Module: QR attendance / Liveness.
- Tài khoản QA: mayA: QA_ADMIN_1, mayB: QA_STUDENT_1; SUPER chỉ khi case yêu cầu.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Sinh viên không thuộc lớp.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể D10; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: A mở môn > Điểm danh QR; B mở Quét mã điểm danh, kiểm tên môn, xác thực trực tiếp qua liveness rồi gửi. Thực hiện biến thể của case. Đọc history/status chính thức; đối chiếu không có local checkin/Outbox mới chỉ vì scan hoặc upload chưa xác nhận. Biến thể cần thực hiện: Sinh viên không thuộc lớp.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo D10; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### D11 — Quét QR chưa ghi điểm danh.

- Priority: **P0**.
- Module: QR attendance / Liveness.
- Tài khoản QA: mayA: QA_ADMIN_1, mayB: QA_STUDENT_1; SUPER chỉ khi case yêu cầu.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Quét QR chưa ghi điểm danh.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể D11; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Dừng sau qr-scan cấp ticket; history/DB/outbox không có checkin mới.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo D11; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### D12 — Ticket hết hạn 120 giây.

- Priority: **P0**.
- Module: QR attendance / Liveness.
- Tài khoản QA: mayA: QA_ADMIN_1, mayB: QA_STUDENT_1; SUPER chỉ khi case yêu cầu.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Ticket hết hạn 120 giây.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể D12; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Giữ ticket quá120giây hoặc đóng phiên trước hạn; không nhận điểm danh, yêu cầu scan lại.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo D12; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### D13 — Ticket không đúng phiên.

- Priority: **P0**.
- Module: QR attendance / Liveness.
- Tài khoản QA: mayA: QA_ADMIN_1, mayB: QA_STUDENT_1; SUPER chỉ khi case yêu cầu.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Ticket không đúng phiên.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể D13; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Không dùng lại ticket/capture từ phiên/account khác; Server từ chối và Android owner/nonce guards không submit.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo D13; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### D14 — Liveness thành công mới gửi ảnh.

- Priority: **P0**.
- Module: QR attendance / Liveness.
- Tài khoản QA: mayA: QA_ADMIN_1, mayB: QA_STUDENT_1; SUPER chỉ khi case yêu cầu.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Liveness thành công mới gửi ảnh.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể D14; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Thực hiện đủ active+passive trên thiết bị thật; chỉ ảnh frame hiện tại được gửi sau gate.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo D14; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### D15 — Liveness thất bại không gửi ảnh.

- Priority: **P0**.
- Module: QR attendance / Liveness.
- Tài khoản QA: mayA: QA_ADMIN_1, mayB: QA_STUDENT_1; SUPER chỉ khi case yêu cầu.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Liveness thất bại không gửi ảnh.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể D15; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Làm thất bại active/passive hoặc bỏ liveness result; không upload; không dùng ảnh có sẵn để thay.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo D15; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### D16 — Request đúng multipart ticket/image.

- Priority: **P0**.
- Module: QR attendance / Liveness.
- Tài khoản QA: mayA: QA_ADMIN_1, mayB: QA_STUDENT_1; SUPER chỉ khi case yêu cầu.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Request đúng multipart ticket/image.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể D16; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: R50HttpContractTest: POST qr-checkin multipart đúng ticket text/image file JPEG/PNG<=5MiB và bearerstudent.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo D16; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### D17 — Không gửi embedding.

- Priority: **P0**.
- Module: QR attendance / Liveness.
- Tài khoản QA: mayA: QA_ADMIN_1, mayB: QA_STUDENT_1; SUPER chỉ khi case yêu cầu.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Không gửi embedding.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể D17; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Wire multipart không có embedding/model cũ; photo-only camera không initialize R50 local.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo D17; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### D18 — HTTP 201 created.

- Priority: **P0**.
- Module: QR attendance / Liveness.
- Tài khoản QA: mayA: QA_ADMIN_1, mayB: QA_STUDENT_1; SUPER chỉ khi case yêu cầu.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: HTTP 201 created.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể D18; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Server201 statuscreated: hiển thị ngày giờ chính thức và đọc lại history; không tạo local attendance song song.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo D18; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### D19 — HTTP 200 already_exists.

- Priority: **P0**.
- Module: QR attendance / Liveness.
- Tài khoản QA: mayA: QA_ADMIN_1, mayB: QA_STUDENT_1; SUPER chỉ khi case yêu cầu.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: HTTP 200 already_exists.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể D19; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Server200 statusalready_exists: hiện lượt cũ, giữ nguyên ngày giờ cũ; không mark lại giờ hiện tại.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo D19; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### D20 — Khuôn mặt không khớp.

- Priority: **P0**.
- Module: QR attendance / Liveness.
- Tài khoản QA: mayA: QA_ADMIN_1, mayB: QA_STUDENT_1; SUPER chỉ khi case yêu cầu.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Khuôn mặt không khớp.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể D20; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: A mở môn > Điểm danh QR; B mở Quét mã điểm danh, kiểm tên môn, xác thực trực tiếp qua liveness rồi gửi. Thực hiện biến thể của case. Đọc history/status chính thức; đối chiếu không có local checkin/Outbox mới chỉ vì scan hoặc upload chưa xác nhận. Biến thể cần thực hiện: Khuôn mặt không khớp.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo D20; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### D21 — Hiển thị attempts_left.

- Priority: **P1**.
- Module: QR attendance / Liveness.
- Tài khoản QA: mayA: QA_ADMIN_1, mayB: QA_STUDENT_1; SUPER chỉ khi case yêu cầu.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Hiển thị attempts_left.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể D21; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Server422FACE_NOT_MATCHED kèm attempts_left; UI dùng số còn lại, không reset giới hạn khi scan lại.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo D21; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### D22 — Quá số lượt thử.

- Priority: **P0**.
- Module: QR attendance / Liveness.
- Tài khoản QA: mayA: QA_ADMIN_1, mayB: QA_STUDENT_1; SUPER chỉ khi case yêu cầu.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Quá số lượt thử.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể D22; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Gửi đủ5 lần sai ở cùng phiên;429, dừng retry; không đổi token/ticket nhằm vượt giới hạn.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo D22; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### D23 — Giảng viên đóng phiên.

- Priority: **P0**.
- Module: QR attendance / Liveness.
- Tài khoản QA: mayA: QA_ADMIN_1, mayB: QA_STUDENT_1; SUPER chỉ khi case yêu cầu.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Giảng viên đóng phiên.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể D23; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: A bấm kết thúc: POST close body0byte; polling dừng, tickets cũ hết hiệu lực.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo D23; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### D24 — Mất mạng khi upload.

- Priority: **P2**.
- Module: QR attendance / Liveness.
- Tài khoản QA: mayA: QA_ADMIN_1, mayB: QA_STUDENT_1; SUPER chỉ khi case yêu cầu.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Mất mạng khi upload.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể D24; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Ngắt mạng lúc upload; UI chưa xác định kết quả, không ghi local, kiểm tra history trước retry.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo D24; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### D25 — Server trả 503.

- Priority: **P2**.
- Module: QR attendance / Liveness.
- Tài khoản QA: mayA: QA_ADMIN_1, mayB: QA_STUDENT_1; SUPER chỉ khi case yêu cầu.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Server trả 503.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể D25; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Server503FACE_SERVICE_ERROR: báo dịch vụ chưa sẵn sàng, không tuyên bố attendance thành công.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo D25; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### D26 — Timeout sau khi gửi.

- Priority: **P2**.
- Module: QR attendance / Liveness.
- Tài khoản QA: mayA: QA_ADMIN_1, mayB: QA_STUDENT_1; SUPER chỉ khi case yêu cầu.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Timeout sau khi gửi.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể D26; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Team1 QA xử lý thành công nhưng làm rơi response; Android không tự retry mù; người dùng đọc history chính thức.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo D26; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### D27 — Response không hợp lệ.

- Priority: **P0**.
- Module: QR attendance / Liveness.
- Tài khoản QA: mayA: QA_ADMIN_1, mayB: QA_STUDENT_1; SUPER chỉ khi case yêu cầu.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Response không hợp lệ.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể D27; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Trả200JSONhỏng/thiếu ID/status/time hoặc sai subject; không chuyển DONE/success.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo D27; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### D28 — Hai lần gửi đồng thời.

- Priority: **P0**.
- Module: QR attendance / Liveness.
- Tài khoản QA: mayA: QA_ADMIN_1, mayB: QA_STUDENT_1; SUPER chỉ khi case yêu cầu.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Hai lần gửi đồng thời.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể D28; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Bấm xác thực/kết quả camera2lần nhanh; một request active, không hai checkin client.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo D28; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### D29 — Retry không tạo điểm danh trùng.

- Priority: **P0**.
- Module: QR attendance / Liveness.
- Tài khoản QA: mayA: QA_ADMIN_1, mayB: QA_STUDENT_1; SUPER chỉ khi case yêu cầu.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Retry không tạo điểm danh trùng.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể D29; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Thử lại sau kết quả chưa xác định theo trạng thái chính thức; Server giữ một bản ghi business key.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo D29; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### D30 — Đổi tài khoản trong lúc xác thực.

- Priority: **P0**.
- Module: QR attendance / Liveness.
- Tài khoản QA: mayA: QA_ADMIN_1, mayB: QA_STUDENT_1; SUPER chỉ khi case yêu cầu.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Đổi tài khoản trong lúc xác thực.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể D30; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Đổi student trong khi camera/network chưa trả; callback cũ không gửi/làm thay phiên mới.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo D30; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### D31 — Hủy Activity trước khi callback trả.

- Priority: **P0**.
- Module: QR attendance / Liveness.
- Tài khoản QA: mayA: QA_ADMIN_1, mayB: QA_STUDENT_1; SUPER chỉ khi case yêu cầu.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Hủy Activity trước khi callback trả.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể D31; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Đóng Activity/ViewModel đang gửi; request bị cancel/cleanup, không callback UI đã hủy; kiểm history vì Server có thể đã xử lý.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo D31; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### D32 — Không ghi local khi Server chưa xác nhận.

- Priority: **P0**.
- Module: QR attendance / Liveness.
- Tài khoản QA: mayA: QA_ADMIN_1, mayB: QA_STUDENT_1; SUPER chỉ khi case yêu cầu.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Không ghi local khi Server chưa xác nhận.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể D32; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Quan sát fixture DB/outbox trước và sau scan/upload lỗi; không local attendance nếu chưa official success.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo D32; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### D33 — Lịch sử điểm danh hiển thị đúng ngày giờ Server.

- Priority: **P0**.
- Module: QR attendance / Liveness.
- Tài khoản QA: mayA: QA_ADMIN_1, mayB: QA_STUDENT_1; SUPER chỉ khi case yêu cầu.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+3+4.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Lịch sử điểm danh hiển thị đúng ngày giờ Server.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A ADMIN/SUPER_ADMIN + B STUDENT. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể D33; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: So history B, response QR và Web QA: cùng checkin_date/time, latest-first; ca qua đêm giữ ngày bắt đầu ca.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo D33; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.


## Nhóm E

A mở môn ở Server Mode, bấm điểm danh không chọn sinh viên, hoàn thành liveness và kiểm kết quả Server. Với summary chọn khoảng ngày; với unenroll dùng menu xác nhận. Dùng B để kiểm history/QR và tính nhất quán khi case yêu cầu.

### E01 — Nhận diện không cần chọn sinh viên.

- Priority: **P0**.
- Module: Identify / summary / count / unenroll / Web.
- Tài khoản QA: QA_ADMIN_1 phụ trách môn, QA_STUDENT_1; Web QA do Nhóm5 cấp.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+5.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Nhận diện không cần chọn sinh viên.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A giảng viên phụ trách/SUPER_ADMIN; B khi đối chiếu. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể E01; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Không chọn sinh viên; A bấm điểm danh Server → liveness → identify; Server chọn ID, không matcher local ghi ID khác.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo E01; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### E02 — Request identify có subject_id và image.

- Priority: **P0**.
- Module: Identify / summary / count / unenroll / Web.
- Tài khoản QA: QA_ADMIN_1 phụ trách môn, QA_STUDENT_1; Web QA do Nhóm5 cấp.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+5.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Request identify có subject_id và image.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A giảng viên phụ trách/SUPER_ADMIN; B khi đối chiếu. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể E02; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Wire identify chỉ subject_id text + image; bearer đúng giảng viên phụ trách/SUPER_ADMIN.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo E02; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### E03 — Không gửi student_id hoặc UUID tự tạo.

- Priority: **P0**.
- Module: Identify / summary / count / unenroll / Web.
- Tài khoản QA: QA_ADMIN_1 phụ trách môn, QA_STUDENT_1; Web QA do Nhóm5 cấp.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+5.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Không gửi student_id hoặc UUID tự tạo.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A giảng viên phụ trách/SUPER_ADMIN; B khi đối chiếu. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể E03; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Wire identify không student_id,UUID,client date/time hoặc embedding.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo E03; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### E04 — Sử dụng đúng sinh viên Server trả.

- Priority: **P0**.
- Module: Identify / summary / count / unenroll / Web.
- Tài khoản QA: QA_ADMIN_1 phụ trách môn, QA_STUDENT_1; Web QA do Nhóm5 cấp.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+5.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Sử dụng đúng sinh viên Server trả.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A giảng viên phụ trách/SUPER_ADMIN; B khi đối chiếu. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể E04; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Seed hai sinh viên; Server trả sinh viên khác lựa chọn cũ UI; hiển thị full_name/ID chính thức, không local record khác.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo E04; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### E05 — HTTP 201 tạo lượt mới.

- Priority: **P0**.
- Module: Identify / summary / count / unenroll / Web.
- Tài khoản QA: QA_ADMIN_1 phụ trách môn, QA_STUDENT_1; Web QA do Nhóm5 cấp.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+5.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: HTTP 201 tạo lượt mới.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A giảng viên phụ trách/SUPER_ADMIN; B khi đối chiếu. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể E05; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: POSTidentify201created; map đủ response/checkin và đọc lại officialhistory.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo E05; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### E06 — HTTP 200 đã tồn tại.

- Priority: **P0**.
- Module: Identify / summary / count / unenroll / Web.
- Tài khoản QA: QA_ADMIN_1 phụ trách môn, QA_STUDENT_1; Web QA do Nhóm5 cấp.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+5.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: HTTP 200 đã tồn tại.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A giảng viên phụ trách/SUPER_ADMIN; B khi đối chiếu. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể E06; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: POSTidentify200already_exists; map created=false/already_checked_in=true, giữ giờ cũ.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo E06; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### E07 — QR và identify không tạo trùng.

- Priority: **P0**.
- Module: Identify / summary / count / unenroll / Web.
- Tài khoản QA: QA_ADMIN_1 phụ trách môn, QA_STUDENT_1; Web QA do Nhóm5 cấp.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+5.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: QR và identify không tạo trùng.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A giảng viên phụ trách/SUPER_ADMIN; B khi đối chiếu. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể E07; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Hai thiết bị lần lượt QR→identify, identify→QR rồi đồng thời; một student/course/day, không duplicate dù UUID khác.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo E07; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### E08 — Thống kê đúng khoảng ngày.

- Priority: **P1**.
- Module: Identify / summary / count / unenroll / Web.
- Tài khoản QA: QA_ADMIN_1 phụ trách môn, QA_STUDENT_1; Web QA do Nhóm5 cấp.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+5.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Thống kê đúng khoảng ngày.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A giảng viên phụ trách/SUPER_ADMIN; B khi đối chiếu. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể E08; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Chọn from/to có buổi chưa kết thúc và đã kết thúc; GET đúng ISOdates; vắng chỉ sau kết thúc; tổng buổi completed.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo E08; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### E09 — Xử lý attendance_rate=null.

- Priority: **P1**.
- Module: Identify / summary / count / unenroll / Web.
- Tài khoản QA: QA_ADMIN_1 phụ trách môn, QA_STUDENT_1; Web QA do Nhóm5 cấp.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+5.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Xử lý attendance_rate=null.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A giảng viên phụ trách/SUPER_ADMIN; B khi đối chiếu. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể E09; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Server rate=null hoặc bốn metricnull; UI hiện chưa có dữ liệu/tỷ lệ, không0%.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo E09; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### E10 — Sĩ số student_count.

- Priority: **P1**.
- Module: Identify / summary / count / unenroll / Web.
- Tài khoản QA: QA_ADMIN_1 phụ trách môn, QA_STUDENT_1; Web QA do Nhóm5 cấp.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+5.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Sĩ số student_count.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A giảng viên phụ trách/SUPER_ADMIN; B khi đối chiếu. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể E10; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Lớp có activeEnrolled/withdrawn/softdeleted; GETlist/detail student_count chính xác, cache local thiếu không ghi đè.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo E10; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### E11 — Hủy ghi danh HTTP 204.

- Priority: **P1**.
- Module: Identify / summary / count / unenroll / Web.
- Tài khoản QA: QA_ADMIN_1 phụ trách môn, QA_STUDENT_1; Web QA do Nhóm5 cấp.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+5.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Hủy ghi danh HTTP 204.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A giảng viên phụ trách/SUPER_ADMIN; B khi đối chiếu. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể E11; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: DELETEunenroll không body →204bodyrỗng; không parseJSON hoặc báo lỗi vì response rỗng.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo E11; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### E12 — Bảo toàn lịch sử cũ.

- Priority: **P0**.
- Module: Identify / summary / count / unenroll / Web.
- Tài khoản QA: QA_ADMIN_1 phụ trách môn, QA_STUDENT_1; Web QA do Nhóm5 cấp.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+5.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Bảo toàn lịch sử cũ.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A giảng viên phụ trách/SUPER_ADMIN; B khi đối chiếu. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể E12; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Sau unenroll xác minh profile/account/photo/vector/history cũ còn; current summary loại sinh viên khỏi activeenrollment.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo E12; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.

### E13 — Không hủy ghi danh ngoài quyền.

- Priority: **P0**.
- Module: Identify / summary / count / unenroll / Web.
- Tài khoản QA: QA_ADMIN_1 phụ trách môn, QA_STUDENT_1; Web QA do Nhóm5 cấp.
- Nhóm phụ trách nếu thất bại: Nhóm1+2+5.
- Dependency: BLOCKED_PENDING_EXTERNAL_INFORMATION — Server URL/API version/roles/course/Web QA chưa xác nhận; không tự gọi Server.


- Mục tiêu: Không hủy ghi danh ngoài quyền.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A giảng viên phụ trách/SUPER_ADMIN; B khi đối chiếu. Mode: Server.
- Dữ liệu QA: fixture labels trên, thêm biến thể E13; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: ADMIN ngoài môn thử unenroll;403, không thay membership/history.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo E13; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: BLOCKED — BLOCKED_PENDING_EXTERNAL_INFORMATION. Manual chưa chạy; automated evidence không thay thế live QA. Ghi kết quả sau Phase3: __________.


## Nhóm F

Trên QA isolated thực hiện luồng hồi quy đúng tên case với fixture synthetic/QA được xác nhận; so sánh baseline. Chạy test class hiện có tương ứng và quan sát UI/DB/outbox. Không sửa assertion hoặc xóa dữ liệu ứng dụng thật để lấy PASS.

### F01 — Trùng lịch giảng viên.

- Priority: **P1**.
- Module: Legacy regression / schedule / CSV / sync / backup / UI.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo chức năng; database và CSV QA riêng.
- Nhóm phụ trách nếu thất bại: Nhóm2; Nhóm1 khi kiểm consistency/concurrency Server.


- Mục tiêu: Trùng lịch giảng viên.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Local và Server theo case.
- Dữ liệu QA: fixture labels trên, thêm biến thể F01; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Tạo hai môn cùng giảng viên, cùng ngày/giờ giao nhau; ScheduleConflictGuard từ chối.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo F01; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN / native host blocker nếu liên quan. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### F02 — Trùng lịch sinh viên.

- Priority: **P1**.
- Module: Legacy regression / schedule / CSV / sync / backup / UI.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo chức năng; database và CSV QA riêng.
- Nhóm phụ trách nếu thất bại: Nhóm2; Nhóm1 khi kiểm consistency/concurrency Server.


- Mục tiêu: Trùng lịch sinh viên.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Local và Server theo case.
- Dữ liệu QA: fixture labels trên, thêm biến thể F02; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Ghi danh sinh viên vào hai ca giao nhau, kể cả qua nửa đêm; phải từ chối và giữ dữ liệu cũ.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo F02; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN / native host blocker nếu liên quan. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### F03 — Sửa môn gây xung đột lịch.

- Priority: **P1**.
- Module: Legacy regression / schedule / CSV / sync / backup / UI.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo chức năng; database và CSV QA riêng.
- Nhóm phụ trách nếu thất bại: Nhóm2; Nhóm1 khi kiểm consistency/concurrency Server.


- Mục tiêu: Sửa môn gây xung đột lịch.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Local và Server theo case.
- Dữ liệu QA: fixture labels trên, thêm biến thể F03; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Sửa lịch môn đang có giảng viên/sinh viên thành xung đột; rollback lịch/assignment/enrollment.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo F03; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN / native host blocker nếu liên quan. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### F04 — Ghi danh gây xung đột.

- Priority: **P1**.
- Module: Legacy regression / schedule / CSV / sync / backup / UI.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo chức năng; database và CSV QA riêng.
- Nhóm phụ trách nếu thất bại: Nhóm2; Nhóm1 khi kiểm consistency/concurrency Server.


- Mục tiêu: Ghi danh gây xung đột.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Local và Server theo case.
- Dữ liệu QA: fixture labels trên, thêm biến thể F04; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Ghi danh từ danh sách có sẵn vào ca xung đột; không ghi nửa chừng.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo F04; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN / native host blocker nếu liên quan. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### F05 — Import CSV gây xung đột.

- Priority: **P1**.
- Module: Legacy regression / schedule / CSV / sync / backup / UI.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo chức năng; database và CSV QA riêng.
- Nhóm phụ trách nếu thất bại: Nhóm2; Nhóm1 khi kiểm consistency/concurrency Server.


- Mục tiêu: Import CSV gây xung đột.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Local và Server theo case.
- Dữ liệu QA: fixture labels trên, thêm biến thể F05; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Import CSV có lịch/enrollment xung đột; hiển thị lỗi cụ thể và không mất dữ liệu hợp lệ cũ.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo F05; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN / native host blocker nếu liên quan. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### F06 — Batch enrollment rollback.

- Priority: **P1**.
- Module: Legacy regression / schedule / CSV / sync / backup / UI.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo chức năng; database và CSV QA riêng.
- Nhóm phụ trách nếu thất bại: Nhóm2; Nhóm1 khi kiểm consistency/concurrency Server.


- Mục tiêu: Batch enrollment rollback.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Local và Server theo case.
- Dữ liệu QA: fixture labels trên, thêm biến thể F06; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Batch gồm một enrollment không hợp lệ; kiểm rollback nguyên tử theo contract baseline.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo F06; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN / native host blocker nếu liên quan. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### F07 — Tên sinh viên chỉ chứa dấu câu.

- Priority: **P1**.
- Module: Legacy regression / schedule / CSV / sync / backup / UI.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo chức năng; database và CSV QA riêng.
- Nhóm phụ trách nếu thất bại: Nhóm2; Nhóm1 khi kiểm consistency/concurrency Server.


- Mục tiêu: Tên sinh viên chỉ chứa dấu câu.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Local và Server theo case.
- Dữ liệu QA: fixture labels trên, thêm biến thể F07; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Nhập tên chỉ .,;!? hoặc dấu cách; bị chặn, không lưu student vô danh.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo F07; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN / native host blocker nếu liên quan. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### F08 — CSV UTF-8/BOM.

- Priority: **P1**.
- Module: Legacy regression / schedule / CSV / sync / backup / UI.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo chức năng; database và CSV QA riêng.
- Nhóm phụ trách nếu thất bại: Nhóm2; Nhóm1 khi kiểm consistency/concurrency Server.


- Mục tiêu: CSV UTF-8/BOM.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Local và Server theo case.
- Dữ liệu QA: fixture labels trên, thêm biến thể F08; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Import UTF8 có/không BOM, kiểm ký tự không bị hỏng và headers đúng.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo F08; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN / native host blocker nếu liên quan. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### F09 — CSV có tiếng Việt.

- Priority: **P1**.
- Module: Legacy regression / schedule / CSV / sync / backup / UI.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo chức năng; database và CSV QA riêng.
- Nhóm phụ trách nếu thất bại: Nhóm2; Nhóm1 khi kiểm consistency/concurrency Server.


- Mục tiêu: CSV có tiếng Việt.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Local và Server theo case.
- Dữ liệu QA: fixture labels trên, thêm biến thể F09; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Import tên tiếng Việt có dấu rồi đọc lại DB/export; Unicode giữ nguyên.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo F09; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN / native host blocker nếu liên quan. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### F10 — CSV có dấu ngoặc kép.

- Priority: **P1**.
- Module: Legacy regression / schedule / CSV / sync / backup / UI.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo chức năng; database và CSV QA riêng.
- Nhóm phụ trách nếu thất bại: Nhóm2; Nhóm1 khi kiểm consistency/concurrency Server.


- Mục tiêu: CSV có dấu ngoặc kép.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Local và Server theo case.
- Dữ liệu QA: fixture labels trên, thêm biến thể F10; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: CSV quoted field chứa dấu phẩy/dấu ngoặc kép escape; parse đúng số cột/nội dung.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo F10; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN / native host blocker nếu liên quan. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### F11 — Phân trang đúng khoảng cách.

- Priority: **P1**.
- Module: Legacy regression / schedule / CSV / sync / backup / UI.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo chức năng; database và CSV QA riêng.
- Nhóm phụ trách nếu thất bại: Nhóm2; Nhóm1 khi kiểm consistency/concurrency Server.


- Mục tiêu: Phân trang đúng khoảng cách.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Local và Server theo case.
- Dữ liệu QA: fixture labels trên, thêm biến thể F11; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Mở list nhiều trang ở font lớn/hẹp320dp; hai nút phân trang cách8dp, không chồng/cắt chữ.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo F11; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN / native host blocker nếu liên quan. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### F12 — Giao diện Student Role.

- Priority: **P1**.
- Module: Legacy regression / schedule / CSV / sync / backup / UI.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo chức năng; database và CSV QA riêng.
- Nhóm phụ trách nếu thất bại: Nhóm2; Nhóm1 khi kiểm consistency/concurrency Server.


- Mục tiêu: Giao diện Student Role.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Local và Server theo case.
- Dữ liệu QA: fixture labels trên, thêm biến thể F12; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Trên QA isolated thực hiện luồng hồi quy đúng tên case với fixture synthetic/QA được xác nhận; so sánh baseline. Chạy test class hiện có tương ứng và quan sát UI/DB/outbox. Không sửa assertion hoặc xóa dữ liệu ứng dụng thật để lấy PASS. Biến thể cần thực hiện: Giao diện Student Role.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo F12; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN / native host blocker nếu liên quan. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### F13 — Giao diện giảng viên.

- Priority: **P1**.
- Module: Legacy regression / schedule / CSV / sync / backup / UI.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo chức năng; database và CSV QA riêng.
- Nhóm phụ trách nếu thất bại: Nhóm2; Nhóm1 khi kiểm consistency/concurrency Server.


- Mục tiêu: Giao diện giảng viên.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Local và Server theo case.
- Dữ liệu QA: fixture labels trên, thêm biến thể F13; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Trên QA isolated thực hiện luồng hồi quy đúng tên case với fixture synthetic/QA được xác nhận; so sánh baseline. Chạy test class hiện có tương ứng và quan sát UI/DB/outbox. Không sửa assertion hoặc xóa dữ liệu ứng dụng thật để lấy PASS. Biến thể cần thực hiện: Giao diện giảng viên.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo F13; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN / native host blocker nếu liên quan. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### F14 — Local Mode.

- Priority: **P0**.
- Module: Legacy regression / schedule / CSV / sync / backup / UI.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo chức năng; database và CSV QA riêng.
- Nhóm phụ trách nếu thất bại: Nhóm2; Nhóm1 khi kiểm consistency/concurrency Server.


- Mục tiêu: Local Mode.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Local và Server theo case.
- Dữ liệu QA: fixture labels trên, thêm biến thể F14; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Local Mode với R50 asset: enroll hợp lệ, duplicate, password và live checkin; không gọi Server bắt buộc.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo F14; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN / native host blocker nếu liên quan. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### F15 — Local Mode mất Internet.

- Priority: **P0**.
- Module: Legacy regression / schedule / CSV / sync / backup / UI.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo chức năng; database và CSV QA riêng.
- Nhóm phụ trách nếu thất bại: Nhóm2; Nhóm1 khi kiểm consistency/concurrency Server.


- Mục tiêu: Local Mode mất Internet.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Local và Server theo case.
- Dữ liệu QA: fixture labels trên, thêm biến thể F15; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Tắt Internet ở Local Mode sau model có sẵn; CRUD/checkin/backup hợp lệ vẫn dùng được; giữ liveness.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo F15; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN / native host blocker nếu liên quan. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### F16 — Server Mode.

- Priority: **P0**.
- Module: Legacy regression / schedule / CSV / sync / backup / UI.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo chức năng; database và CSV QA riêng.
- Nhóm phụ trách nếu thất bại: Nhóm2; Nhóm1 khi kiểm consistency/concurrency Server.


- Mục tiêu: Server Mode.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Local và Server theo case.
- Dữ liệu QA: fixture labels trên, thêm biến thể F16; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Server Mode chỉ photo không yêu cầu initialize R50local, API đúng identity/scope.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo F16; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN / native host blocker nếu liên quan. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### F17 — Đồng bộ ảnh.

- Priority: **P1**.
- Module: Legacy regression / schedule / CSV / sync / backup / UI.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo chức năng; database và CSV QA riêng.
- Nhóm phụ trách nếu thất bại: Nhóm2; Nhóm1 khi kiểm consistency/concurrency Server.


- Mục tiêu: Đồng bộ ảnh.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Local và Server theo case.
- Dữ liệu QA: fixture labels trên, thêm biến thể F17; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Đổi ảnh rồi sync giữa QA devices; sourcehash thay, vector stale không dùng; không push clientR50 khi chưa contract.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo F17; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN / native host blocker nếu liên quan. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### F18 — Đồng bộ dữ liệu.

- Priority: **P1**.
- Module: Legacy regression / schedule / CSV / sync / backup / UI.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo chức năng; database và CSV QA riêng.
- Nhóm phụ trách nếu thất bại: Nhóm2; Nhóm1 khi kiểm consistency/concurrency Server.


- Mục tiêu: Đồng bộ dữ liệu.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Local và Server theo case.
- Dữ liệu QA: fixture labels trên, thêm biến thể F18; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Push/Pull sau CRUD/enroll/checkin baseline; sequence/softdelete/retry và protected local changes không bị phá.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo F18; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN / native host blocker nếu liên quan. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### F19 — Hash mật khẩu.

- Priority: **P0**.
- Module: Legacy regression / schedule / CSV / sync / backup / UI.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo chức năng; database và CSV QA riêng.
- Nhóm phụ trách nếu thất bại: Nhóm2; Nhóm1 khi kiểm consistency/concurrency Server.


- Mục tiêu: Hash mật khẩu.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Local và Server theo case.
- Dữ liệu QA: fixture labels trên, thêm biến thể F19; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Tạo/đổi password; DB lưu hash theo baseline, không plaintext/log; phân biệt login và checkin credential.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo F19; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN / native host blocker nếu liên quan. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### F20 — Reset mật khẩu.

- Priority: **P0**.
- Module: Legacy regression / schedule / CSV / sync / backup / UI.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo chức năng; database và CSV QA riêng.
- Nhóm phụ trách nếu thất bại: Nhóm2; Nhóm1 khi kiểm consistency/concurrency Server.


- Mục tiêu: Reset mật khẩu.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Local và Server theo case.
- Dữ liệu QA: fixture labels trên, thêm biến thể F20; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Reset password đúngrole/token; mã hết hạn/dùng lại bị chặn; không sửa policyServer.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo F20; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN / native host blocker nếu liên quan. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### F21 — Đăng nhập và session.

- Priority: **P0**.
- Module: Legacy regression / schedule / CSV / sync / backup / UI.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo chức năng; database và CSV QA riêng.
- Nhóm phụ trách nếu thất bại: Nhóm2; Nhóm1 khi kiểm consistency/concurrency Server.


- Mục tiêu: Đăng nhập và session.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Local và Server theo case.
- Dữ liệu QA: fixture labels trên, thêm biến thể F21; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Logout/login/back/recreate/accountswitch; phiên cũ không sống lại, Student táchAdmin.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo F21; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN / native host blocker nếu liên quan. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### F22 — Phân quyền.

- Priority: **P0**.
- Module: Legacy regression / schedule / CSV / sync / backup / UI.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo chức năng; database và CSV QA riêng.
- Nhóm phụ trách nếu thất bại: Nhóm2; Nhóm1 khi kiểm consistency/concurrency Server.


- Mục tiêu: Phân quyền.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Local và Server theo case.
- Dữ liệu QA: fixture labels trên, thêm biến thể F22; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Kiểm Action/ownership cảUI và API choSUPER_ADMIN/ADMIN/STUDENT; Intent giả không cấp quyền.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo F22; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN / native host blocker nếu liên quan. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### F23 — Backup/restore.

- Priority: **P1**.
- Module: Legacy regression / schedule / CSV / sync / backup / UI.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo chức năng; database và CSV QA riêng.
- Nhóm phụ trách nếu thất bại: Nhóm2; Nhóm1 khi kiểm consistency/concurrency Server.


- Mục tiêu: Backup/restore.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Local và Server theo case.
- Dữ liệu QA: fixture labels trên, thêm biến thể F23; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Backup/restore QA DB có192/MBF/R50/enrollment/history/photo; sai password/DBlỗi rollback, không đụng data thật.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo F23; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN / native host blocker nếu liên quan. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### F24 — Điểm danh dữ liệu cũ.

- Priority: **P0**.
- Module: Legacy regression / schedule / CSV / sync / backup / UI.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo chức năng; database và CSV QA riêng.
- Nhóm phụ trách nếu thất bại: Nhóm2; Nhóm1 khi kiểm consistency/concurrency Server.


- Mục tiêu: Điểm danh dữ liệu cũ.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Local và Server theo case.
- Dữ liệu QA: fixture labels trên, thêm biến thể F24; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Dữ liệu cũ có ảnh hợp lệ/thiếu/lỗi; chỉ deriveR50 qua5landmark, không padding/fallback để match.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo F24; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN / native host blocker nếu liên quan. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### F25 — Quản lý môn học.

- Priority: **P1**.
- Module: Legacy regression / schedule / CSV / sync / backup / UI.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo chức năng; database và CSV QA riêng.
- Nhóm phụ trách nếu thất bại: Nhóm2; Nhóm1 khi kiểm consistency/concurrency Server.


- Mục tiêu: Quản lý môn học.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Local và Server theo case.
- Dữ liệu QA: fixture labels trên, thêm biến thể F25; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: CRUDmôn, assignteacher, semester/overnight/scheduleconflict và local/servermode giữ baseline.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo F25; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN / native host blocker nếu liên quan. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### F26 — Báo cáo chuyên cần.

- Priority: **P1**.
- Module: Legacy regression / schedule / CSV / sync / backup / UI.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo chức năng; database và CSV QA riêng.
- Nhóm phụ trách nếu thất bại: Nhóm2; Nhóm1 khi kiểm consistency/concurrency Server.


- Mục tiêu: Báo cáo chuyên cần.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Local và Server theo case.
- Dữ liệu QA: fixture labels trên, thêm biến thể F26; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: So reportperiod/null/currentenrollment giữaAndroid vàServerQA; phân biệt localexcused/adjustments hiện có.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo F26; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN / native host blocker nếu liên quan. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### F27 — Email.

- Priority: **P1**.
- Module: Legacy regression / schedule / CSV / sync / backup / UI.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo chức năng; database và CSV QA riêng.
- Nhóm phụ trách nếu thất bại: Nhóm2; Nhóm1 khi kiểm consistency/concurrency Server.


- Mục tiêu: Email.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Local và Server theo case.
- Dữ liệu QA: fixture labels trên, thêm biến thể F27; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Dùng mailboxQA được xác nhận, recipient/reportjob đúngrole; không gửi email thật khi chưa cho phép.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo F27; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN / native host blocker nếu liên quan. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### F28 — Smart Schedule.

- Priority: **P1**.
- Module: Legacy regression / schedule / CSV / sync / backup / UI.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo chức năng; database và CSV QA riêng.
- Nhóm phụ trách nếu thất bại: Nhóm2; Nhóm1 khi kiểm consistency/concurrency Server.


- Mục tiêu: Smart Schedule.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Local và Server theo case.
- Dữ liệu QA: fixture labels trên, thêm biến thể F28; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: SmartSchedule bộ lọc hôm nay/trongkỳ/quađêm, không sửa lịchServer/giờ máy để ép kết quả.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo F28; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN / native host blocker nếu liên quan. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### F29 — Không crash hoặc ANR.

- Priority: **P2**.
- Module: Legacy regression / schedule / CSV / sync / backup / UI.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo chức năng; database và CSV QA riêng.
- Nhóm phụ trách nếu thất bại: Nhóm2; Nhóm1 khi kiểm consistency/concurrency Server.


- Mục tiêu: Không crash hoặc ANR.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Local và Server theo case.
- Dữ liệu QA: fixture labels trên, thêm biến thể F29; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Lặp mở/đóng camera/inference/back/background, logcat không crash/ANR; đoRAM/thời gian thực, không bịa số liệu.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo F29; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN / native host blocker nếu liên quan. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.

### F30 — Regression toàn bộ test hiện có.

- Priority: **P0**.
- Module: Legacy regression / schedule / CSV / sync / backup / UI.
- Tài khoản QA: QA_SUPER / QA_ADMIN_1 / QA_STUDENT_1 theo chức năng; database và CSV QA riêng.
- Nhóm phụ trách nếu thất bại: Nhóm2; Nhóm1 khi kiểm consistency/concurrency Server.


- Mục tiêu: Regression toàn bộ test hiện có.
- Điều kiện ban đầu: QA fixture ở trạng thái khớp mục tiêu, không dùng dữ liệu thật; case âm phải seed đúng điều kiện (thiếu/sai/hết hạn/ngoài quyền), ghi snapshot baseline không chứa dữ liệu sinh trắc học.
- Thiết bị / role: A/B đúng role trong mục tiêu. Mode: Local và Server theo case.
- Dữ liệu QA: fixture labels trên, thêm biến thể F30; Team1/3 xác nhận ảnh/account/lịch nếu case cần.
- Bước 1: kiểm branch/build QA, identity/mode/ownership và điều kiện fixture; ghi nhận trạng thái trước thao tác.
- Bước 2: Chạy fullunit,assembleDebug,lintDebug,assembleDebugAndroidTest tuần tự và instrumentationQA cô lập; ghi counts/PASS/FAIL/BLOCKED riêng so baseline.
- Bước 3: đọc lại trạng thái chính thức/DB fixture read-only và đối chiếu với UI; thử Back/reload khi hợp lý, không retry ghi mù.
- Kết quả mong đợi: đạt mục tiêu trên theo DOCX mới; dữ liệu khác/role khác không bị đổi; lỗi không được thành success; không tạo attendance trùng hoặc đổi giờ cũ; null không tự thành0; không lộ credential/biometric.
- Kết quả thực tế: ____________________.
- Bằng chứng: test XML/instrumentation method hoặc UI/result HTTP whitelist theo F30; tên thiết bị/API/build/date/time, không token/password/ticket/vector/ảnh mặt.
- Logcat: TestRunner, R50_CONTRACT (nếu model), AndroidRuntime; FaceCapture/liveness chỉ status lỗi đã lọc, không thu raw sensitive payload.
- Trạng thái: NOT RUN / native host blocker nếu liên quan. Người kiểm thử điền PASS / FAIL / BLOCKED / NOT RUN và lý do: __________.


## Playbook Phase2 — người dùng thực hiện trên mayA/mayB sau review

Đây là hướng dẫn, các lệnh cài/khởi động AVD bên dưới **chưa được agent thực thi**. Phase2 không boot, reset, wipe, cài đè hoặc xóa dữ liệu mayA/mayB. Emulator QA tạm Phase1 đã đóng. Phase2 không cần boot emulator mới vì model/native/database source không đổi; bằng chứng32native/500stress được tái sử dụng có ghi nguồn.

### 1. Inventory, backup và xác định máy

1. Người dùng mở mayA bằng Android Studio Device Manager, ghi tên cửa sổ/serial từ `adb devices -l`. Mở mayB sau và ghi serial mới; không mặc định5554/5556 hoặc đồng nhất tên AVD với tên thư mục Pixel_6.avd.
2. Trước cài, kiểm tra package/version/data hiện có trên **từng serial**. Nếu có production app hoặc QA app có dữ liệu, dùng chức năng backup mã hóa hợp lệ trong ứng dụng và lưu vào vị trí riêng do người dùng kiểm soát. Không dùng adb pull database/ảnh mặt để đưa vào report.
3. Package production là `com.iritech.android.irissample`; QA là `com.iritech.android.irissample.qa`; test runner package là `.qa.test`. Ưu tiên QA để không thay production. QA suffix không đảm bảo QA data trên máy hiện có là dữ liệu bỏ được.
4. Nếu không biết bản đã cài ký bằng khóa nào hoặc schema nào, dừng nâng cấp để kiểm chứng. Không dùng uninstall/clear data/wipe như cách xử lý lỗi signature hoặc downgrade.

Lệnh đọc, thay đúng serial trước chạy:

```powershell
$adb = 'C:\Users\USER\AppData\Local\Android\Sdk\platform-tools\adb.exe'
& $adb devices -l
& $adb -s '<SERIAL_A>' shell pm list packages com.iritech.android.irissample
& $adb -s '<SERIAL_B>' shell pm list packages com.iritech.android.irissample
& $adb -s '<SERIAL_A>' shell dumpsys package com.iritech.android.irissample.qa
& $adb -s '<SERIAL_B>' shell dumpsys package com.iritech.android.irissample.qa
```

Chỉ ghi versionCode/versionName/applicationId và trạng thái test vào tài liệu, không chép raw dump/log có dữ liệu người dùng.

### 2. Build, xác minh APK và quyết định cài

```powershell
$env:JAVA_HOME = 'C:\Users\USER\.jdks\jbr-17.0.14'
.\gradlew.bat :app:assembleQa --offline --console=plain
Get-Content app/build/outputs/apk/qa/output-metadata.json
```

Kiểm tra `applicationId=com.iritech.android.irissample.qa`, versionCode2020127 và versionName2.1.0-qa trong metadata. Dùng `apksigner verify --print-certs` từ SDK build-tools đang cài để ghi certificate digest công khai; so với bản hiện có trước upgrade. QA hiện dùng signingConfig debug của project, không phải khóa release. APK chứa model174MB nên cần dung lượng trống cho APK/native/model cache; không coi lỗi thiếu chỗ là lý do xóa dữ liệu cũ.

Nếu QA package **chưa tồn tại**, sau người dùng kiểm tra và đồng ý có thể cài mới:

```powershell
& $adb -s '<SERIAL_A>' install 'app/build/outputs/apk/qa/app-qa.apk'
& $adb -s '<SERIAL_B>' install 'app/build/outputs/apk/qa/app-qa.apk'
```

Nếu đã tồn tại: backup, đối chiếu version/signature/schema trước; chỉ khi người dùng quyết định nâng cấp mới dùng tùy chọn upgrade phù hợp. Không dùng `-d`, uninstall hoặc clear để né kiểm tra. Release build/lint hiện bị guard `requireReleaseSigning` chặn; không dùng `-x` hay khóa debug để vượt guard.

Không cài instrumentation test APK hoặc chạy suite có xóa fixture trên mayA/mayB. Instrumentation của phiên trước dùng packageQA và Cv1TestContext cache riêng trên emulator tạm mới, không phải lệnh dùng mù cho thiết bị có dữ liệu.

### 3. Local Mode — phần có thể chuẩn bị độc lập

1. Dùng dữ liệu QA riêng, đăng nhập đúng Local account; xác minh role trước tạo/sửa/xóa. Không đổi Local→Server hoặc logout khi còn Outbox chưa xử lý mà không hiểu cảnh báo ứng dụng.
2. Chạy A01–A20 theo case; ảnh cũ phải có đúng một mặt và đủ5landmark. Model thiếu/lỗi hoặc ảnh không đủ điều kiện phải lỗi rõ; không chép MBF/192D thành R50. Không dùng ảnh cũ làm chứng cứ liveness mới.
3. Ưu tiên F01–F10: xung đột lịch giảng viên/sinh viên, sửa môn, batch rollback, tên tiếng Việt/Unicode/CSV/BOM/quotes. F11 kiểm đúng8dp giữa nút phân trang; không chỉ xem screenshot ở mật độ màn hình khác.
4. F14/F15/F24: Local Mode offline, dữ liệu MBF/192D cũ được bảo toàn và R50 reference được tái tạo hợp lệ; nếu thiếu ảnh phải yêu cầu cập nhật, không ép nhận diện. Checkin chỉ thành công sau đúng xác thực theo luồng đang dùng.
5. F17/F18/F23: phân biệt local-only backup/restore với phần sync cần Server. Kiểm dữ liệu read-only trong QA fixture, không export embedding/password vào report.

### 4. Server Mode và hai máy — hiện BLOCKED_PENDING_EXTERNAL_INFORMATION

Chỉ bắt đầu sau Phase3 xác nhận URL HTTPS chính thức, `/api/v1`, version đang deploy, quyền test, QA_SUPER/QA_ADMIN_1/QA_STUDENT_1, QA_COURSE_1 với lịch phù hợp, dữ liệu approved/pending/needs_update và Web QA. Không sửa `.ccom` thành `.com`, không gửi credentials/token/photo đến host chưa xác nhận.

1. mayA: SUPER_ADMIN cho cấp/khóa/mở account; Teacher phụ trách cho review/QR/identify/summary. mayB: Student của đúng môn. Kiểm role isolation B01–B20; token tạm chưa tạo session chính thức và /me chưa chạy trước face verification.
2. C01–C20: Student capture sau active+passive liveness → multipart photo →202/PENDING. Teacher xem JPEG preview đúng request_id, duyệt/reject; kiểm partial results từng ID. Preview sai MIME/quá5MiB phải báo lỗi và không cho coi ảnh chưa xem là hợp lệ. Giới hạn preview client5MiB cần đối chiếu Server transformed JPEG trong Phase3.
3. D01–D17: capability đầy đủ7field; Teacher mở phiên trong giờ; scan chỉ lấy ticket120s, chưa ghi attendance; capture phải cùng session/account và liveness hoàn tất. Không gửi embedding.
4. D18/D19:201created và200already_exists; mayB hiển thị đúng ngày/giờ cũ Server trả. mayA count/recent refresh theo refresh_in chính thức; payload thiếu count/timing không được tự hiển thị0 hoặc suy lịch quay QR.
5. D12/D13/D23: hết TTL/đóng session/sai session/account phải từ chối ticket. Không đổi giờ máy để giả expiry; chờ thời gian thật trong fixture QA và ghi elapsed time.
6. D24–D32: mất mạng,503,timeout,hai request đồng thời/callbackmuộn. Sau upload chưa rõ kết quả, kiểm history/reconcile trước retry; không báo thành công hoặc ghi local giả.
7. E01–E07: Teacher Identify không chọn Student, gửi subject_id/image; sử dụng student_id/full_name/time Server. QR→Identify và Identify→QR cùng ngày/môn vẫn một attendance; concurrent hai máy không đổi giờ cũ.
8. E08–E13: date filters/nullable rate/sĩ số chính thức/unenroll204. Student không còn trong current enrollment/summary theo Server nhưng history cũ giữ nguyên; môn khác và hồ sơ toàn hệ thống không bị xóa.
9. F16–F18 và Web: Android→Web,Web→Android; đối chiếu cùng account/course/date. Không ép Web0 thành Android0 khi contract Androidnull; ghi rõ Web không hỗ trợ overnight theo DOCX, chuyển Nhóm5/1 quyết định thay vì tự sửa Android hoặc Web.

### 5. Camera/liveness và giới hạn emulator

Mã hiện tại giữ StreamSecurityHelper và active/passive gates. Emulator camera ảo/virtual scene, ảnh tĩnh hoặc video tổng hợp không chứng minh người thật, không dùng làm kết quả acceptance. Nếu gate chặn emulator hoặc camera không đáp ứng challenge, ghi BLOCKED và dùng thiết bị vật lý được phép; không tắt policy, thay threshold, gắn RESULT_LIVENESS_FAILED=false ngoài unittest hoặc bỏ bước xác thực.

Những case cần camera/người thật để nghiệm thu: B06/B09/B10/B11 (staff two-step và lifecycle); C02,C06–C10,C16/C17 phần capture/quality; D14/D15/D20/D30/D31; E01–E07 phần capture/identity/duplicates thật; A05/A11/A12/A16 và F24 phần real-face/legacy-photo correctness. Các phần HTTP/DTO/synthetic của những case này có evidence riêng, không thay camera acceptance. Kiểm mở/đóng/cancel/background/foreground/rotation nhiều lần và memory trend trên thiết bị mục tiêu;500 inference không chứng minh camera leak-free.

### 6. Thu bằng chứng và báo lỗi

Mỗi case ghi ID, priority, app version/variant/certificate digest, serial/API, mode/role QA label, elapsed time, steps, expected/actual, HTTP status/code đã lọc và owner. Screenshot chỉ phần không nhạy cảm; tôn trọng FLAG_SECURE, không tìm cách chụp màn password/face preview bị bảo vệ.

Có thể thu log tag hẹp sau khi kiểm tra nội dung không có PII:

```powershell
& $adb -s '<SERIAL_A>' logcat -d -v threadtime -s 'AndroidRuntime:E' 'R50_CONTRACT:I' '*:S'
```

Không đính kèm raw Authorization, refresh/temporary token, ticket/QR raw code, temporary_password, ảnh mặt, vector, DB hoặc CSV credential. Mọi artifact nhạy cảm dùng kênh QA được nhóm quản lý, không PR hoặc báo cáo này. File report/log dùng mã QA thay identity thật. Nếu lỗi có thể tái hiện, ghi minimal steps và phần dữ liệu đã che; không đổi trạng thái thành PASS chỉ vì retry thành công.
