# Hướng dẫn test thủ công · Iris Attendance · Tuần 8 TV7

## Galaxy A54, bản c4f3535 và server ngày 16/12/2026

1. Mở **Iris Attendance QA**. Với Server Mode, vào **Cấu hình máy chủ**, chọn **Chế độ máy chủ**, nhập URL của lượt 16/12 và bấm **Kiểm tra kết nối**. Khi hiện HTTP 200, dùng tài khoản QA được cấp và đồng bộ. [Server QA Cloudflare](https://mysql-bare-storage-mpegs.trycloudflare.com/)
2. Trong **Sinh viên**, dùng một mã QA mới và ảnh một khuôn mặt đã được phép dùng. Đăng ký vào lớp `TV7QADEC16` rồi xác nhận mở lại hồ sơ đúng mã và đúng lớp. Thử mã trùng. Dùng một mã khác và ảnh thứ hai của cùng người để kiểm ca trùng khuôn mặt. Kỳ vọng server trả cảnh báo và hồ sơ trùng không xuất hiện.
3. Với Technical Note 01, dùng hồ sơ QA có ảnh trên server nhưng chưa có vector trên thiết bị. Ghi trạng thái trước Pull, đồng bộ ảnh, kiểm tra Room bằng Database Inspector để xác nhận ảnh đúng mã, vector đủ 512 số float32 và nguồn ảnh tương ứng. Sau đó chọn **Chế độ độc lập**, tắt Wi-Fi và dữ liệu di động, điểm danh bằng người phù hợp, rồi thử lại cùng lớp và ngày. Kỳ vọng giữ một lượt và đúng giờ đầu khi mở lại app.
4. Trên Server Mode, kiểm tra cùng mã sinh viên trong danh sách điểm danh, API và PostgreSQL. Ghi mã môn, ngày, giờ và số dòng. Trên Standalone, mở lại app sau lượt thử để xác nhận bản ghi còn trong SQLite. Ghi kết quả và đường dẫn bằng chứng vào Excel Quy trình Test.

Mục điểm danh, liveness và vector đã PASS theo xác nhận kiểm thử riêng của người dùng. Các bước trên dùng để bổ sung bằng chứng tích hợp cho đúng bản Android và server của lượt 16/12.

## Hướng dẫn theo baseline trước

Áp dụng cho 39 ca được gửi, trên baseline `6e029fe` / `2.1.0` / `2020127`. Mỗi ca bên dưới có thao tác và kết quả cần kiểm tra.

## Chuẩn bị một lần

1. Cài APK QA trên emulator hoặc điện thoại. Nếu cần tự build, mở PowerShell ở gốc repo và chạy `.\gradlew.bat :app:assembleQa`. File APK nằm trong `app/build/outputs/apk/qa/`.
2. Chuẩn bị một Super Admin, hai Admin QA cho ca phân công, sinh viên và lớp có mã riêng. Dùng emulator sạch cho **RETEST-008/009** và một bản cài hoặc DB QA riêng cho **MAN-007**. Case camera thực tế dùng điện thoại thật và người thử đã đồng ý.
3. Trong **Cấu hình máy chủ**, **Chế độ độc lập (Standalone - SQLite)** là Local Mode, **Chế độ máy chủ (Server - PostgreSQL qua API)** là Server Mode. Khi test đồng bộ, chọn Server Mode, **Kiểm tra kết nối → Lưu cấu hình → Đồng bộ ngay**. Nút **Đồng bộ ngay** xử lý cả Push và Pull. Tắt **Tự động đồng bộ định kỳ** nếu cần quan sát từng mốc. Dùng Docker QA của nhóm. Với Docker trên máy chạy Android Emulator, URL thường là `http://10.0.2.2:5000/`. Với điện thoại nối USB có thể dùng `adb reverse tcp:5000 tcp:5000` và URL `http://127.0.0.1:5000/`. Khi test mất mạng, ngắt cả USB nếu đang dùng ADB reverse.
4. Với mỗi ca camera, chuẩn bị lớp QA đã ghi danh sinh viên. Để đo từng điều kiện độc lập, đổi lớp hoặc dùng bộ dữ liệu QA đã chuẩn bị để sinh viên chưa có lượt trong ngày ở mỗi lần thử. Giữ nguyên lớp và ngày riêng khi kiểm tra chống trùng. Mỗi lần thử ghi mode, điều kiện, thông báo và số lượt trước/sau.

**Thứ tự dễ chạy** · Nếu chỉ có emulator, bắt đầu với MAN-001 đến MAN-008 và các retest nhập liệu, hồ sơ, khởi động. Nếu đã có điện thoại và dữ liệu QA, ưu tiên nhóm ATT và CAM. Dùng từng dòng hướng dẫn cho các mode áp dụng trong sheet, ghi kết quả theo mode thực tế.

## Điểm danh MBF512

### W8-TV7-512-ATT-001 · Pull ảnh rồi điểm danh offline

1. Trên bản cài QA, đăng ký `SV-QA-LOCAL` cùng ảnh của người đối chứng. Trên Docker QA, chuẩn bị `SV-QA-PULL` có ảnh được phép sử dụng và đã ghi danh vào lớp QA. Trước Pull, kiểm tra Room để xác nhận bản cài chưa có MBF512 cho `SV-QA-PULL`.
2. Bật Server Mode → **Đồng bộ ngay**. Kiểm tra ảnh của `SV-QA-PULL` xuất hiện, đối chiếu ảnh Pull và bản ghi Room như ca SYNC-002. Dùng **Android Studio → App Inspection → Database Inspector** nếu build và thiết bị hỗ trợ. Nên ghi lại ảnh nguồn, log tái tạo sau Pull và số chiều. Nếu nhóm QA đã có bằng chứng SYNC-002 cho đúng bản cài và fixture, dùng lại bằng chứng đó.
3. Chuyển Local Mode, tắt Wi-Fi và dữ liệu di động, ngắt USB nếu đang reverse. Vào **Môn học → lớp QA → Điểm danh khuôn mặt**, làm theo hướng dẫn camera với người thật của `SV-QA-PULL`. Sau lượt hợp lệ, thử người đối chứng ngoài lớp hoặc thử với danh tính mục tiêu nếu UI yêu cầu chọn sinh viên. Sau đó thử lại đúng người cùng ngày.
4. Mở **Xem chi tiết**, kiểm tra đúng mã sinh viên, lớp, ngày và giờ lượt đầu. Đóng/mở app rồi kiểm tra lại. Dùng Room và log định tuyến hoặc access log Docker để đối chiếu.

**Đạt khi** ảnh Pull tạo được MBF512 cục bộ, người đúng có đúng một lượt và dữ liệu còn sau khi mở lại. Người đối chứng bị từ chối, thời gian lượt đầu giữ nguyên và không phát sinh gọi API điểm danh Server. **BLOCKED** nếu thiếu ảnh, hai người QA, điện thoại thật hoặc chưa thể xác minh điều kiện SYNC-002.

Truy vấn chỉ đọc tham khảo trên Room. Cột BLOB MBF512 có 2.048 byte khi lưu đủ 512 số float32. Dùng log và mã nguồn ảnh để xác minh vector được tái tạo từ ảnh Pull.

```sql
SELECT student_id, length(embedding_512) AS mbf512_bytes,
       embedding_512_source_sha IS NOT NULL AS has_source_sha
FROM students
WHERE student_id = 'SV-QA-PULL';
```

### W8-TV7-512-ATT-002 · Giữ lượt điểm danh đầu tiên

Trong lớp QA ở Local Mode, tạo hoặc mở một lượt hợp lệ của sinh viên trong ngày. Vào **Xem chi tiết**, ghi thời điểm lượt đầu và số lượt ở **Tổng quan**. Chờ thời điểm hiển thị có thể phân biệt rồi điểm danh lại cùng người, lớp, ngày. Mở lại **Chi tiết** và **Tổng quan**. **Đạt khi** vẫn có một lượt hợp lệ, giờ đầu không đổi và thống kê không tăng. Nếu cần chạy lại automation, lớp kiểm thử là `LocalAttendanceRegressionRobolectricTest`; cột Manual điền theo lần thao tác trên bản QA.

### W8-TV7-512-ATT-003 · Server Mode qua API

Xác nhận backend QA đã cấu hình model và ngưỡng 512D, sinh viên có template Server 512D và đã ghi danh vào lớp. Bật Server Mode, vào **Môn học → lớp QA → Điểm danh khuôn mặt** và thử đúng người. Đối chiếu `POST /api/v1/attendance/face`, bản ghi PostgreSQL và **Xem chi tiết**. Thử lại cùng ngày rồi thử người đối chứng. **Đạt khi** API và DB lưu đúng một lượt của đúng người/lớp/ngày, lần lặp không tạo thêm lượt và không ghi nhầm người. **BLOCKED** nếu thiếu template hoặc backend 512D đã duyệt. Snapshot Docker trong repo đang ở cấu hình mặc định 192D.

## Camera và liveness

| Test Case ID | Thao tác | Kết quả cần kiểm tra |
| --- | --- | --- |
| W8-TV7-512-CAM-001 | Vào **Cài đặt Android → Ứng dụng → Iris Attendance QA → Quyền → Camera → Không cho phép**. Trong **Sinh viên → Thêm sinh viên**, chạm vùng ảnh, chọn chụp bằng camera và từ chối quyền khi được hỏi. Cấp lại quyền trong cài đặt Android. Mở camera, nhấn Back trước khi chụp, rồi mở camera lại và chụp thử. | Phản hồi quyền rõ ràng. Back trả về form và giữ ảnh cũ hoặc placeholder. Camera chụp được sau khi cấp lại. |
| W8-TV7-512-CAM-002 | Vào **Môn học → lớp QA → Điểm danh khuôn mặt**. Cùng một người thử lần lượt ánh sáng bình thường, yếu và ngược sáng. Mỗi lần dùng lượt mới, làm theo hướng dẫn camera và ghi phản hồi. | Ca ánh sáng bình thường là đối chứng. Với từng điều kiện, ghi liveness đạt, bị từ chối hoặc hết thời gian và bản ghi tương ứng. Ca thất bại không tạo lượt. Theo dõi crash và trường hợp nhận nhầm. |
| W8-TV7-512-CAM-003 | Lấy chính diện làm đối chứng. Thử nghiêng trái/phải, cúi/ngẩng, gần/vừa/xa, đổi biểu cảm, đeo kính và che một phần mặt. Mỗi lần đổi một yếu tố và bắt đầu lượt độc lập. | Ghi kết quả cho từng yếu tố và thông báo khi bị từ chối. Mọi lượt thành công phải đúng sinh viên. |
| W8-TV7-512-CAM-004 | Trong **Điểm danh khuôn mặt**, thử khung trống, hai người trong khung, rồi từng fixture QA đã được phép gồm ảnh in, ảnh hiển thị và video. Kiểm tra **Xem chi tiết** sau mỗi mẫu. | Ghi rõ phản hồi từng ca. Khi liveness không đạt, số lượt giữ nguyên. Ghi lỗi nếu ảnh hoặc video được chấp nhận như người thật, có lượt sai hoặc app crash. |
| W8-TV7-512-CAM-005 | Mở/thoát camera từ Môn học nhiều lần. Khi camera đang chạy, nhấn Home rồi quay lại. Lặp sau khi đóng app khỏi Recent Apps và sau khi khởi động lại điện thoại. Kiểm tra logcat và danh sách điểm danh. | Camera mở lại và tiếp tục được luồng kiểm tra. Không treo, crash, ANR hoặc sinh lượt ngoài ý muốn. |

## Hồi quy trên thiết bị

| Test Case ID | Thao tác | Kết quả cần kiểm tra |
| --- | --- | --- |
| W8-TV7-MAN-001 | Đăng nhập bằng Email/Mật khẩu với Super Admin, ghi các mục **Môn học**, **Quản lý Admin**, **Sinh viên**, **Điểm danh thử**. Mở hồ sơ/menu → **Đăng xuất**, nhấn Back kiểm tra phiên, rồi lặp bằng Admin. | Menu và quyền đúng role. **Quản lý Admin** dành cho Super Admin. Sau đăng xuất về màn đăng nhập và Back không đưa vào phiên cũ. |
| W8-TV7-MAN-002 | Super Admin → **Quản lý Admin → Thêm quản trị viên**, tạo admin QA rồi mở chi tiết. Sửa một trường được phép, lưu và mở lại. Sau đó mở hồ sơ của chính mình, đổi ngày sinh và **Lưu thay đổi**. | Admin tạo đúng, thông tin chỉnh sửa còn khi mở lại và ngày sinh hồ sơ cá nhân đúng. |
| W8-TV7-MAN-003 | Super Admin → **Môn học**, tạo hoặc sửa môn QA, chọn Admin A phụ trách và lưu. Đăng nhập riêng A và B, mở danh sách môn và thử mở lớp. | A thấy và truy cập lớp được giao. B tuân theo phạm vi hiển thị và thao tác của role. |
| W8-TV7-MAN-004 | **Sinh viên → Thêm sinh viên**. Nhập mã mới, tên, email và ảnh QA nếu có, bấm **Lưu sinh viên**. Mở lại, sửa tên hoặc ảnh rồi lưu. **Môn học → lớp QA → Thêm sinh viên**, chọn đúng mã. | Tên và avatar mới còn khi mở lại. Danh sách lớp chứa đúng mã đã ghi danh. |
| W8-TV7-MAN-005 | Dùng các tệp mẫu ở gốc repo cho **Sinh viên → Import CSV** và **Môn học → Import CSV**. Đổi mã mẫu trong bản sao nếu đã trùng. Thử bản UTF-8 có tên tiếng Việt và bản riêng có dòng lỗi, ví dụ thiếu mã. Chọn tệp trong picker rồi kiểm tra kết quả và danh sách. Thử mở hướng dẫn/mẫu nếu có trong màn import. | Tên tiếng Việt giữ nguyên, dòng hợp lệ được nhập đúng, dòng sai được báo theo chính sách import và không sinh bản ghi sai. Ghi riêng hành vi picker với XLSX theo hỗ trợ thực tế. |
| W8-TV7-MAN-006 | Chuẩn bị lớp QA có ca đúng giờ, muộn, vắng. **Môn học → lớp QA → Xem chi tiết**, đổi ngày hoặc khoảng ngày, xem **Tổng quan** và **Chi tiết**. Chọn **Xuất dữ liệu → Xuất tệp CSV** và chọn cùng phạm vi. | Ngày, số lượt theo trạng thái và dữ liệu CSV khớp với phạm vi đã chọn. Đếm dòng dữ liệu riêng với tiêu đề. Thử điểm danh trùng để xác nhận tổng không tăng. |
| W8-TV7-MAN-007 | Super Admin trên DB QA riêng → **Sao lưu và phục hồi → Tạo bản sao lưu**, nhập mật khẩu Super Admin QA khi được hỏi, dùng picker chọn nơi lưu và kiểm tra tệp. Ghi một vài mã có trong bản sao. Tạo thêm một bản ghi QA sau khi sao lưu. Thử **Phục hồi dữ liệu → Back** ở picker, kiểm tra dữ liệu hiện tại. Chọn đúng tệp QA và nhập mật khẩu đã dùng khi tạo bản sao. | Tệp được tạo. Hủy picker giữ dữ liệu. Sau phục hồi, danh sách sinh viên/lớp khớp bản sao và bản ghi tạo sau backup không còn trong DB Local. |
| W8-TV7-MAN-008 | **Sinh viên → Chi tiết/Chỉnh sửa**, mở bàn phím, nhập thử dữ liệu, xoay rồi nhấn Home và mở lại. Kiểm tra Back trong dialog và ở màn chi tiết. Chạm nhanh vài lần để mở form rồi chỉ bấm lưu một lần. | Màn hình đọc được, điều hướng đúng, không mở nhiều form, không lưu lặp hoặc báo toast sai. |
| W8-TV7-MAN-009 | Tài khoản QA đã ghi danh và thiết bị Iris có license. Tại màn đăng nhập, chọn **Đăng nhập bằng mống mắt** và thử đăng nhập thành công. Đăng xuất, mở lại luồng Iris, hủy rồi đăng nhập bằng email/mật khẩu. | Đúng tài khoản ở mỗi phương thức. Hủy trở về màn đăng nhập hợp lệ. Thiếu đầu đọc/license thì ghi **BLOCKED** cho luồng Iris. |
| W8-TV7-MAN-010 | **Cấu hình máy chủ → Server Mode → Đồng bộ ngay**. Ghi mã sinh viên/lớp QA đã hiển thị. Chuyển Local Mode, tắt mạng rồi mở lại **Sinh viên** và **Môn học**. Bật mạng, về Server Mode và đồng bộ lại. | Local mở được dữ liệu đã tải khi mất mạng. Sau đồng bộ lại, dữ liệu khớp với Docker QA và không mất bản ghi đã có. |
| W8-TV7-MAN-011 | Cài cùng APK trên hai điện thoại Android QA. Lặp đăng nhập, quản lý sinh viên, đồng bộ và điều hướng. Ghi model, Android, build và log crash/ANR riêng từng máy. | Luồng chính hoạt động ở cả hai máy. Ghi khác biệt theo từng máy. Thiếu điện thoại thật thứ hai thì ghi **BLOCKED** cho phép so sánh hai thiết bị và lưu kết quả đã chạy trên máy thứ nhất. |

## Tích hợp E2E

| Test Case ID | Thao tác | Kết quả cần kiểm tra |
| --- | --- | --- |
| W8-TV7-E2E-001 | Dùng điện thoại thật, Docker QA và ảnh đã được phép. Tạo môn và sinh viên QA có khuôn mặt tham chiếu, ghi danh qua **Môn học**, xác minh quan hệ sinh viên–môn trên backend. Điểm danh một lượt qua camera. Đồng bộ khi cần rồi mở **Xem chi tiết**, xuất CSV và đối chiếu PostgreSQL, Room, CSV. | Một lượt khớp mã sinh viên, mã môn, ngày và trạng thái giữa các nguồn. Thiếu fixture hoặc thiết bị thì ghi **BLOCKED** cho E2E điểm danh thật. |
| W8-TV7-E2E-002 | Dùng hai bản cài với DB độc lập. A tạo sinh viên và lớp mới, chạy **Đồng bộ ngay** với Docker QA. B đồng bộ, xác nhận thấy dữ liệu. Chuyển B sang Local, ngắt mạng và sửa tên sinh viên thành giá trị dễ nhận biết. Đóng/mở B, xác nhận tên mới còn trong Local, trong khi A và PostgreSQL vẫn có giá trị cũ. B bật mạng, vào Server Mode và đồng bộ. Sau đó A đồng bộ. | A, B và PostgreSQL đều có đúng giá trị cập nhật của B. Vẫn một bản ghi cho cùng sinh viên và lớp, kể cả sau khi đồng bộ thêm lần nữa. |
| W8-TV7-E2E-003 | Chuẩn bị bộ ảnh được phép, hai thiết bị và số liệu TV3/TV5/TV4/TV6. Ghi model AI, thiết bị, build, cỡ danh sách 1–N, số warm-up, số mẫu và đơn vị. Thu thời gian trích xuất, ghi/đọc, 1–1, 1–N, liveness và điểm danh, cùng CPU/RAM mỗi máy. Lưu log và ghi P50/P95 theo từng điều kiện. | Mỗi số đo truy ngược được thiết bị, build, cỡ mẫu và log. Ghi **BLOCKED** nếu thiếu bộ ảnh/thiết bị để chạy. Ghi rõ phần số liệu nhóm khác còn chờ. |

## Retest theo Bug ID

Đối chiếu điều kiện tái hiện trong Bug Report trước khi chạy. Dùng mã QA mới nếu mã mẫu đã tồn tại. Ghi kết quả theo chính Bug ID bên dưới.

| Test Case ID · Bug ID | Thao tác | Kết quả cần kiểm tra |
| --- | --- | --- |
| W8-TV7-RETEST-001 · MOD04-FUNCT-020 | Admin → **Sinh viên → Thêm sinh viên**. Nhập mã mới, tên `Test Email`, email `emailkhonghople` và các trường bắt buộc còn lại hợp lệ. Bấm lưu và tìm lại mã. Sửa email thành địa chỉ QA hợp lệ rồi lưu đối chứng. | Email sai bị báo lỗi và mã chưa xuất hiện. Email hợp lệ cho phép lưu. |
| W8-TV7-RETEST-002 · MOD04-FUNCT-021 | Thêm sinh viên với tên `Test Phone`, mã mới và dán `abc123xyz` vào SĐT. Ghi nếu bàn phím/form đã chặn ký tự. Thử lưu khi SĐT sai còn trong form. Sau đó import tệp UTF-8 có SĐT sai theo mẫu dưới bảng. | Dữ liệu sai không lưu được ở cả hai luồng. Ghi phản hồi UI và phản hồi import. Nếu UI lọc ký tự khi dán, ghi giá trị thực tế trước khi lưu. |
| W8-TV7-RETEST-003 · MOD04-FUNCT-057 | **Sinh viên → Import CSV**, chọn tệp UTF-8 có tên `"Nguyễn, Văn An"` theo mẫu dưới bảng rồi xác nhận. Tìm mã vừa nhập và mở chi tiết. | Họ tên giữ cả dấu phẩy và dấu tiếng Việt. SĐT và email vẫn nằm đúng cột. |
| W8-TV7-RETEST-004 · MOD04-FUNCT-064 | Local Mode, tạo hoặc sửa sinh viên QA với mật khẩu điểm danh thử. Mở Database Inspector và chạy truy vấn dưới bảng cho đúng mã QA, thay chuỗi ví dụ bằng giá trị đã nhập. | Mật khẩu đã lưu, giá trị lưu khác văn bản đã nhập và có định dạng hash theo triển khai. Bằng chứng chỉ cần trạng thái kiểm tra, che giá trị lưu. |
| W8-TV7-RETEST-005 · MOD02-FUNCT-NEW-001 | Super Admin → hồ sơ của mình → **Cập nhật thông tin**. Kiểm tra Họ tên, Email, SĐT, Ngày sinh, Giới tính. Đổi các trường được phép, mở bộ chọn ngày và giới tính, lưu rồi rời màn hình và mở lại. Thử một giá trị sai ở trường được phép. | Trường cho sửa lưu đúng, bộ chọn hoạt động, dữ liệu sai có báo lỗi và không lưu. Email theo quy định hồ sơ cá nhân, thể hiện chỉ đọc rõ ràng nếu bị khóa. |
| W8-TV7-RETEST-006 · MOD02-FUNCT-NEW-002 | Super Admin → **Quản lý Admin → Chi tiết Admin → Chỉnh sửa**. Ghi email cũ, thử chạm/xóa/nhập email. Đổi họ tên, SĐT, ngày sinh, giới tính, mô tả rồi **Cập nhật** và mở lại. | Email thể hiện chỉ đọc, không nhận nhập và giữ nguyên sau cập nhật. Các trường còn lại lưu đúng giá trị mới. |
| W8-TV7-RETEST-007 · MOD01-FUNCT-01 | Mở phương thức sinh trắc học thực sự có trên màn đăng nhập QA. Chuẩn bị điều kiện thử thất bại theo Bug Report, quan sát thông báo và thử quay về Email/Mật khẩu rồi đăng nhập. Ghi rõ phương thức đang chạy. | Lỗi khớp với phương thức sinh trắc học và có đường quay về đăng nhập dự phòng. Nếu build chỉ có mống mắt hoặc thiếu thiết bị để tái hiện đúng phương thức, ghi rõ phạm vi đã test và **BLOCKED** cho phần còn thiếu. |
| W8-TV7-RETEST-008 · MOD01-FUNCT-02 | Bản cài QA sạch, Local Mode, chưa có Super Admin. Tại **Đăng ký Super Admin**, điền các trường hợp lệ, trùng mật khẩu xác nhận và email `super@`; thử thêm `super@.` để kiểm tra cả hai giá trị được nêu trong ca. Bấm **Đăng ký**. | Có lỗi định dạng, vẫn ở luồng đăng ký và tài khoản sai chưa được tạo. |
| W8-TV7-RETEST-009 · MOD01-FUNCT-03 | Bản cài QA sạch và chưa có Super Admin. Xác nhận thấy màn **Đăng ký Super Admin**. Để trống, nhấn Home, vuốt app khỏi Recent Apps rồi mở lại. Có thể làm đối chứng bằng cách đăng ký hợp lệ rồi mở app trong trạng thái đã đăng xuất. | Khi chưa có tài khoản, mở lại vẫn thấy màn đăng ký. Khi đã có Super Admin và đã đăng xuất, mở lại thấy màn đăng nhập. |
| W8-TV7-RETEST-010 · MOD02-FUNCT-022 | Super Admin → **Quản lý Admin → Chi tiết Admin → Chỉnh sửa**. Chọn admin đã có ngày sinh, nhấn trường **Ngày sinh**, chọn ngày khác, lưu rồi mở lại. | Date Picker mở và ngày mới lưu đúng. Nếu tài liệu nghiệp vụ đã xác nhận trường chỉ đọc, kiểm tra màn hình thể hiện rõ giới hạn đó. |
| W8-TV7-RETEST-011 · MOD02-FUNCT-018 | Super Admin → **Quản lý Admin → Thêm quản trị viên**, điền các trường bắt buộc hợp lệ, nhập email `admin@` rồi lưu. Tìm tài khoản trong danh sách. | Báo email không hợp lệ, không tạo hoặc hiển thị tài khoản sai. |
| W8-TV7-RETEST-012 · MOD02-FUNCT-027 | Super Admin → **Quản lý Admin → Thêm quản trị viên**. Điền thông tin, kéo đến **Đăng nhập nhanh (tùy chọn)** và bấm **Ghi danh mống mắt**. Thử trên thiết bị Iris QA đã kết nối và kiểm tra phản hồi khi thiếu thiết bị nếu có điều kiện. | Có thiết bị/license thì mở luồng ghi danh. Thiếu thiết bị thì có thông báo nguyên nhân. Nếu chỉ test được phản hồi khi thiếu thiết bị, ghi kết quả đó và giữ **BLOCKED** cho luồng ghi danh thật. |
| W8-TV7-RETEST-013 · MOD02-GUI-044 | Admin → menu → **Hồ sơ cá nhân → Ghi danh mống mắt**. Nhấn và quan sát trên thiết bị hỗ trợ hoặc khi đầu đọc chưa kết nối. | Mở luồng khi đủ điều kiện hoặc báo rõ nguyên nhân khi thiếu. Thiếu đầu đọc/license thì phần ghi danh thật vẫn **BLOCKED**. |
| W8-TV7-RETEST-014 · MOD02-GUI-045 | Đăng nhập tài khoản QA đã ghi danh mống mắt → **Hồ sơ cá nhân → Xác thực mống mắt**. Kiểm tra trạng thái, mở ghi danh lại và hoàn tất với đầu đọc hỗ trợ. | Trạng thái ghi danh chính xác, mở được luồng ghi danh lại. Nếu thiếu dữ liệu ghi danh trước, đầu đọc hoặc license, ghi **BLOCKED**. |
| W8-TV7-RETEST-015 · MOD04-FUNCT-065 | **Sinh viên → Thêm sinh viên**. Kiểm tra nhãn Mã sinh viên, Họ và tên, Email, SĐT và Mật khẩu điểm danh. Lần lượt bỏ trống trường có dấu sao, điền các trường bắt buộc còn lại và thử lưu. | Dấu sao đỏ nằm cạnh nhãn trường bắt buộc. Dấu sao và hành vi validation thống nhất với yêu cầu của form. |
| W8-TV7-RETEST-016 · MOD06 - FUNCT - 021 | **Môn học → lớp QA → Xem chi tiết hoặc danh sách sinh viên của lớp → Xuất dữ liệu**. Mở phần người nhận email, nhập `qa-nhan@example.com`, bấm **Thêm vào danh sách** hai lần với cùng địa chỉ. | So danh sách và số người nhận sau mỗi lần. Baseline automation tính một người nhận duy nhất. Workbook gốc còn yêu cầu xác nhận quy tắc với nhóm hoặc mentor, nên ghi Actual theo UI và ghi rõ nếu tiêu chí chưa được chốt. |
| W8-TV7-RETEST-017 · TC05-FAC-003 | Chuẩn bị sinh viên QA đã ghi danh vào lớp và có mật khẩu hợp lệ nhưng chưa có ảnh hay embedding tham chiếu. Trong luồng điểm danh, chọn sinh viên, nhập mật khẩu và thử mở camera nếu UI cho tiếp tục. Kiểm tra **Xem chi tiết**. | App từ chối điểm danh vì thiếu tham chiếu, hướng dẫn đăng ký khuôn mặt riêng và không tạo lượt. |

### Dữ liệu mẫu cho retest CSV và Room

Lưu hai tệp CSV riêng ở định dạng UTF-8. Đuôi dấu phẩy là cột `photo_path` để trống. Đổi mã nếu đã dùng.

```csv
student_id,full_name,phone,email,photo_path
TV7RT002,Test Phone,abc123xyz,tv7rt002@example.com,
```

```csv
student_id,full_name,phone,email,photo_path
TV7RT003,"Nguyễn, Văn An",0901234567,tv7rt003@example.com,
```

```sql
SELECT student_id,
       coalesce(length(checkin_password), 0) > 0 AS has_stored_value,
       checkin_password = 'matkhau123' AS equals_plaintext,
       checkin_password GLOB '$checkin$1$600000$*$*' AS has_local_hash_format
FROM students
WHERE student_id = 'TV7RT004';
```

Với RETEST-004, chọn `attendance.db` của tiến trình QA. Sau khi lưu trực tiếp ở Local Mode, mong đợi có bản ghi với `has_stored_value = 1`, `equals_plaintext = 0` và `has_local_hash_format = 1`. Cột cuối kiểm tra mẫu định dạng PBKDF2-HMAC-SHA256 của phiên bản này.

## Ghi kết quả vào sheet

Điền **Manual Actual Result**, **Manual Status**, **Thiết bị / Môi trường**, **Git Commit / Build**, **Ngày kiểm thử**, **Người kiểm thử** và **Bằng chứng manual** cho lần chạy. Chụp thông báo kèm màn hình dữ liệu trước/sau nếu tiêu chí có lưu hoặc chống trùng. Che thông tin tài khoản, ảnh sinh trắc học và hash trong bằng chứng chia sẻ.

- **PASS** khi đã thao tác và đối chiếu đủ tiêu chí. Automation PASS có cột riêng.
- **FAIL** khi đã tái hiện và có sai lệch so với kỳ vọng. Ghi bước, giá trị nhập, thông báo và Bug ID nếu có.
- **BLOCKED** khi có điều kiện cụ thể ngăn chạy hoặc ngăn xác minh kết quả, ví dụ thiếu đầu đọc, fixture, thiết bị thứ hai hoặc quyền xem DB. Ghi phần đã làm và điều kiện còn thiếu.
- **NOT RUN** khi chưa thực hiện.

Mẫu Actual cho ATT-002 · `Local | TV7-QA-L01 | SV-QA-01 | Chi tiết trước/sau đều 08:01 | Tổng quan 1 → 1 | ảnh before/after`.
