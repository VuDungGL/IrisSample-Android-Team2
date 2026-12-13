# Báo cáo kiểm thử tuần 8 · TV7

**Baseline** test/week8-tv7-integration-regression · 6e029fe95cb3b9739bbcd5f667cd97d1104f9738 · app 2.1.0 / build 2020127.

Ngày 12/12/2026 (UTC+7). Người phụ trách manual là Nguyễn Ngọc Thanh Nhi. Automation và báo cáo bằng chứng do TV7/Codex thực hiện.

## Kết luận

**Chưa đủ điều kiện nghiệm thu.** Hai sai lệch contract của API tạo sinh viên còn mở. Ca ưu tiên W8-TV7-512-ATT-001 cần ảnh khuôn mặt QA được phép để chứng minh nguồn vector và cần vòng điểm danh offline do Thanh Nhi thực hiện trên điện thoại thật. Docker local dùng cấu hình Server 192D.

## Môi trường và phạm vi

- Windows 11, Microsoft JDK 17.0.20.1, Gradle Wrapper 9.1.0, SDK 36. Build từ snapshot commit đã nêu. Lần offline thiếu material:1.12.0. Lần chạy lại đã build Debug, QA và QA AndroidTest thành công.
- Samsung SM-A546E (Android thiết bị báo 17/API 37), SoC s5e8835, ARM64, MemTotal 7.613.960 kB. Thiết bị thứ hai cho automation là emulator. Bản QA dùng hậu tố .qa.
- Docker Engine 29.9.3, project độc lập irisweek8tv7qa, API loopback 127.0.0.1:15081, PostgreSQL/pgvector, Redis, API và worker. Migration hiện có chỉ chạy trên database QA mới. Kết quả xác nhận bản local của backend.
- RTM đối chiếu OpenAPI 1.2.1 với app. OpenAPI còn mô tả Local 192D. Ca nghiệm thu Android dùng yêu cầu MBF512 trong Technical Note. Luồng đặt lại mật khẩu có route hiện hành và alias legacy cần đối chiếu theo bản triển khai Nhóm 1.

## Kết quả

Tổng 95 Test Case. 67 Automation, 13 Manual, 15 Hybrid.

| Giai đoạn | PASS | FAIL | BLOCKED | NOT RUN | N/A | Tỷ lệ thực thi | Tỷ lệ PASS |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Automation | 69 | 4 | 11 | 1 | 10 | 85,9% | 94,5% |
| Manual | 3 | 0 | 4 | 21 | 67 | 10,7% | 100,0% |
| Final | 58 | 4 | 15 | 18 | 0 | 65,3% | 93,5% |

RTM có 29/29 yêu cầu đã xác định được gắn Test Case. 18 yêu cầu có lượt thực thi PASS hoặc FAIL ở một giai đoạn. 9 có ít nhất một ca đạt trạng thái Final PASS hoặc FAIL. Workbook lưu 3 ca Manual PASS. Kết quả instrumentation bổ sung được lưu trong cột Automation và Retest History.

| Phạm vi | Tổng ca | Final PASS | Final FAIL | Final BLOCKED | Final NOT RUN |
| --- | ---: | ---: | ---: | ---: | ---: |
| Technical Note 01 | 25 | 12 | 0 | 6 | 7 |
| MBF512 | 25 | 12 | 0 | 6 | 7 |
| TV1 | 16 | 11 | 2 | 3 | 0 |
| TV2 | 21 | 17 | 0 | 3 | 1 |
| Local Mode | 78 | 46 | 2 | 12 | 18 |
| Server Mode | 90 | 54 | 4 | 14 | 18 |
| Regression | 47 | 25 | 2 | 4 | 16 |
| End-to-End | 18 | 8 | 0 | 5 | 5 |
| Retest | 17 | 5 | 2 | 3 | 7 |

Các nhóm phạm vi có thể dùng chung Test Case. Mẫu số tỷ lệ thực thi loại ca N/A. Mẫu số tỷ lệ PASS gồm các ca PASS và FAIL.

### Automation đã chạy

- JVM Android có 47 test đạt ở lượt ưu tiên MBF512/ảnh. Lượt đầy đủ có 443 test đạt thuộc 81 lớp. Hai lượt dùng chung một số test. [JUnit lượt đầy đủ](../evidence/build/W8-TV7-BUILD-003_run02_junit.json)
- Instrumentation trên Galaxy A54 có một test native MBF512 và 20 test cho persistence, migration, chuẩn hóa tên và backup đạt. [Native MBF512](../evidence/logcat/W8-TV7-512-BASE-001_run01_native.txt) · [Bộ test thiết bị](../evidence/logcat/W8-TV7_REG_run01_device.txt)
- Docker backend có 108 test đạt ở đợt đầu. Đợt bổ sung có 32 test đạt, một ca inference thật skip do thiếu ảnh và hai ca TV5 gặp điều kiện tên database. Đã tạo database QA riêng có tên phù hợp và cả bốn test TV5 đạt khi chạy lại. Đợt contract/Flask 512D có 15 test đạt và một ca inference thật skip. [Backend đợt 1](../evidence/api/W8-TV7_DOCKER_run01_pytest.txt) · [Đợt 2](../evidence/api/W8-TV7_DOCKER_run02_pytest.txt) · [TV5](../evidence/api/W8-TV7_DOCKER_run03_tv5.txt) · [Flask 512D](../evidence/api/W8-TV7_DOCKER_run04_contract.txt)
- Instrumentation UI trên emulator ghi nhận 4 ca riêng. PASS emptyStudentIdShowsInlineErrorAndValidIdSaves, PASS emptyStudentIdShowsInlineErrorInServerMode, PASS profileKeepsLeapDayAfterSaveAndReopen, PASS demoKeepsFirstCheckinAndReportCountsLegacyDuplicatesOnce. [Nhật ký UI](../evidence/logcat/W8-TV7_REG_run02_ui.txt)

### TV1, TV2 và MBF512

- **TV1.** Docker trả 200 cho health, login, me và refresh. JSON đăng ký QA trả 201 và lưu đúng một bản ghi. Hai sai lệch contract được ghi bên dưới. Đường gửi thư thành công, nội dung thư và tệp đính kèm còn chờ cấu hình hộp thư QA.
- **TV2.** 7 lượt instrumentation qua API thật. A tạo, sửa metadata, thay và xóa ảnh. B đọc đúng trạng thái mỗi lượt. Ảnh màu và vector fixture dùng để kiểm tra truyền dữ liệu, vòng đời ảnh và dữ liệu lưu. [Nhật ký tích hợp ảnh](../evidence/logcat/W8-TV7-512-SYNC-001_run02_two_devices.txt)
- **E2E API và Outbox.** Đăng nhập và CRUD đồng bộ qua HTTP thật giữa hai database Android QA. [Nhật ký instrumentation](../evidence/logcat/W8-TV7-E2E-002_run01_device_http.txt)
- **Room.** Điện thoại thật đã chạy ONNX MBF512 trên bitmap fixture và đọc lại vector hợp lệ 512D từ Room. Robolectric kiểm tra hàng chờ tái tạo, retry, dữ liệu sai và 192D legacy. Cần ảnh QA được phép để xác minh vector của đúng sinh viên được sinh từ ảnh Pull.
- **PostgreSQL.** Truy vấn chỉ đọc xác nhận student_faces_512.embedding là vector(512). Ca Flask dùng model fixture xác nhận template 512 phần tử được lưu cho sinh viên thử. Đăng ký JSON metadata qua HTTP thật lưu một sinh viên. Ca đăng ký metadata có 0 template 512D. Backend Docker chưa cấu hình TFLite 512D và ngưỡng.

## Bug và retest

| Bug ID | Test Case ID | Actual | Expected | Đối ứng |
| --- | --- | --- | --- | --- |
| MOD04-FUNCT-NEW-001 | W8-TV7-REGAPI-002 | 409 STUDENT_EXISTS | 409 STUDENT_CONFLICT | Nhóm 1 |
| MOD04-FUNCT-NEW-002 | W8-TV7-REGAPI-003 | 400 VALIDATION_ERROR | 422 VALIDATION_ERROR | Nhóm 1 |

Cả hai bug là Major / Medium / Open theo mẫu. Hai lỗi được quan sát trên Docker QA, với hợp đồng OpenAPI 1.2.1 của baseline. [HTTP và PostgreSQL](../evidence/database/W8-TV7-512-SYNC-010_run03_postgresql.json)

Trạng thái gốc của 17 bug lịch sử được giữ nguyên. RETEST HISTORY ghi các kiểm tra thành phần đã chạy. Các ca cần thiết bị Iris hoặc thao tác hồ sơ đầy đủ vẫn chờ điều kiện tương ứng.

## Benchmark

JVM microbenchmark cosine 192D trên Windows 11/JDK 17 thử hai nhóm vector tổng hợp. Mỗi nhóm có 1.000 lượt làm nóng và 6.000 mẫu.

| Nhóm | P50 (µs) | P95 (µs) | Min (µs) | Max (µs) |
| --- | ---: | ---: | ---: | ---: |
| Cùng hướng | 1.000 | 4.300 | 0.900 | 290.100 |
| Trực giao | 1.000 | 1.200 | 0.800 | 22.500 |

[Nhật ký microbenchmark](../evidence/build/W8-TV7_BENCH_run01_jvm_cosine.txt)

Chờ dữ liệu TV3/TV5 về trích xuất 192D/512D, lưu/đọc, 1–1, 1–N, CPU/RAM, liveness và thời gian điểm danh trên hai thiết bị. Chờ TV4 về độ chính xác, Face Alignment, tỷ lệ nhận nhầm và từ chối nhầm, cùng ngưỡng đã duyệt. Chờ kết quả thiết bị từ TV6. Chưa đủ số đo để so sánh hai model hoặc hai thiết bị.

## Bàn giao Final Manual và retest

1. Mở sheet FINAL MANUAL TEST và bắt đầu bằng W8-TV7-512-ATT-001 khi đã có ảnh và hai sinh viên QA riêng. Xác nhận SV-QA-PULL chưa có vector, Pull ảnh trên Server Mode và kiểm tra Room trước khi chuyển Local.
2. Trên điện thoại thật, tắt Wi-Fi và dữ liệu di động, điểm danh đúng người, thử người đối chứng và thử trùng. Đối chiếu số bản ghi điểm danh. Ghi Actual Result, trạng thái, commit đầy đủ, thiết bị và bằng chứng đã che dữ liệu.
3. Chạy ca camera/liveness, đổi mode, phân quyền, ghi danh, import, báo cáo và retest. Thiết lập kết nối Docker loopback bằng ADB reverse trên bản QA nếu cần. Khi nhận bản tích hợp mới, đối chiếu commit, chạy smoke, retest hai Bug ID và chạy lại phạm vi chịu ảnh hưởng.

## Hồ sơ bàn giao

- [Quy trình Test và RTM](../testcases/QUY%20TR%C3%8CNH%20TEST%20%E2%80%93%20TU%E1%BA%A6N%208%20%E2%80%93%20TV7.xlsx)
- [Bug Report tuần 8](../bug-reports/BUG%20REPORT%20%E2%80%93%20IRITECH%20FACE%20ATTENDANCE%20%E2%80%93%20TU%E1%BA%A6N%208%20%E2%80%93%20TV7.xlsx)
- [Script đối chiếu HTTP/PostgreSQL Docker local](../automation/verify_docker_qa.py)
- [Bằng chứng build và JUnit](../evidence/build/) · [API](../evidence/api/) · [Database](../evidence/database/) · [Thiết bị](../evidence/logcat/)
- Hồ sơ tạo mới thuộc thư mục QA tuần 8. Git branch, commit và diff nguồn được kiểm tra trước và sau khi chạy.

## Automation bổ sung trên emulator và Galaxy A54

Đã cập nhật 18 ca trong ba nhóm Hồi quy trên thiết bị, Tích hợp nghiệp vụ và Retest. 11 ca được chuyển sang Automation. Instrumentation cho các lượt dùng làm bằng chứng ghi nhận 35 PASS, 4 FAIL và 0 SKIPPED. Một bài instrumentation có thể xác minh nhiều Test Case.

[Ma trận kết quả và nhật ký từng thiết bị](../evidence/logcat/TV7_FOLLOWUP_matrix.json)

| Test Case | Phương thức | Automation | Thiết bị | Kết quả |
| --- | --- | --- | --- | --- |
| W8-TV7-MAN-004 | Hybrid | PASS | Galaxy A54 / Emulator QA | Form lưu sinh viên và test SQLite kiểm tra metadata, hash, vector và ghi danh. Còn vòng sửa ảnh thao tác trên UI. |
| W8-TV7-MAN-005 | Hybrid | PASS | Galaxy A54 / Emulator QA | Picker được cấp fixture và màn import từ chối CSV có số điện thoại chứa chữ. Ca CSV dấu phẩy ghi riêng ở RETEST-003. Hỗ trợ XLSX còn chờ. |
| W8-TV7-MAN-006 | Automation | PASS | Galaxy A54 / Emulator QA | Instrumentation kiểm tra số đúng giờ, muộn, vắng, các tab báo cáo và CSV. Bản ghi trùng không làm tăng lượt. |
| W8-TV7-MAN-007 | Automation | PASS | Galaxy A54 / Emulator QA | Backup mã hóa và phục hồi DB QA cô lập đạt. Instrumentation cấp kết quả hủy picker và xác nhận tài khoản QA còn nguyên. |
| W8-TV7-MAN-008 | Hybrid | PASS | Galaxy A54 / Emulator QA | Tạo lại Activity giữ mã và tên sinh viên, không lưu draft. Chờ vòng back/background và thao tác nhanh trực tiếp. |
| W8-TV7-MAN-010 | Hybrid | PASS | Galaxy A54 / Emulator QA | Hai DB Android QA và Docker thật hội tụ sau Local Mode → Server Mode. Còn thao tác Cấu hình máy chủ và tắt mạng trực tiếp trên UI. |
| W8-TV7-MAN-011 | Automation | PASS | Galaxy A54 / Emulator QA | Cùng bộ hồi quy QA và đồng bộ Docker chạy đạt trên emulator và Galaxy A54 theo phạm vi bổ sung. |
| W8-TV7-E2E-002 | Automation | PASS | Galaxy A54 / Emulator QA | A tạo sinh viên, lớp và ghi danh rồi Push. B Pull, đổi Local Mode và sửa dữ liệu. A chưa thấy thay đổi khi B còn Local. Sau khi B bật Server Mode, hai DB hội tụ và outbox trống. |
| W8-TV7-RETEST-001 | Automation | PASS | Galaxy A54 / Emulator QA | Form báo lỗi email sai và SQLite không có bản ghi fixture. |
| W8-TV7-RETEST-002 | Automation | PASS | Galaxy A54 / Emulator QA | Form và luồng CSV qua picker fixture từ chối số chứa chữ. SQLite không phát sinh bản ghi cho hai luồng. |
| W8-TV7-RETEST-003 | Automation | FAIL | Galaxy A54 / Emulator QA | CSV được import, số điện thoại và email đúng. Họ tên lưu thành Nguyễn Văn An thay vì Nguyễn, Văn An như Bug Report yêu cầu. |
| W8-TV7-RETEST-004 | Automation | PASS | Galaxy A54 / Emulator QA | Lưu qua form rồi đọc riêng bản ghi QA: mật khẩu điểm danh có định dạng hash và xác minh đúng. Nhật ký không chứa giá trị hash. |
| W8-TV7-RETEST-005 | Hybrid | PASS | Galaxy A54 / Emulator QA | Bài kiểm tra hồ sơ xác nhận ngày 29/02 lưu và mở lại đúng. Các trường cá nhân còn lại chưa được đóng retest. |
| W8-TV7-RETEST-006 | Automation | FAIL | Galaxy A54 / Emulator QA | Email chỉ đọc khi xem chi tiết. Khi bấm Chỉnh sửa, trường Email bật nhập liệu, trái với kỳ vọng chỉ đọc trong Bug Report gốc. |
| W8-TV7-RETEST-008 | Automation | PASS | Emulator QA | Form đăng ký Super Admin đầu tiên báo lỗi email sai và không ghi tài khoản vào DB QA mới. |
| W8-TV7-RETEST-009 | Automation | PASS | Emulator QA | Đóng form đăng ký ban đầu chưa hoàn tất và khởi động lại trên emulator QA mới. App vẫn mở Đăng ký Super Admin. |
| W8-TV7-RETEST-010 | Hybrid | PASS | Galaxy A54 / Emulator QA | Màn Chi tiết Admin mở Date Picker và hiển thị ngày nhuận đã chọn. Chờ xác nhận lưu qua xác thực thiết bị. |
| W8-TV7-RETEST-011 | Hybrid | PASS | Galaxy A54 / Emulator QA | Lớp lưu Admin trên thiết bị từ chối email sai, SQLite không có bản ghi. Chờ xác nhận thông báo UI sau xác thực thiết bị. |

Các ca Iris còn cần đầu đọc và license. Các ca nghiệm thu nhận diện hoặc benchmark bằng ảnh thật còn cần dữ liệu QA được phép. Các ca Hybrid còn lại ghi rõ phần chờ trên workbook.
