# Import danh sách sinh viên TV7

Chỉ dùng dữ liệu giả lập trong môi trường QA riêng. Tài khoản cần quyền quản trị toàn bộ danh sách khi import ở cấp ứng dụng. Tránh mở rồi lưu lại bằng Excel vì số điện thoại có số 0 đầu. Khi xem, nhập CSV theo UTF-8 và đặt cột phone thành Text.

| Tệp tổng | Số lớp | Sĩ số | Tệp nhập theo môn | Đối chứng |
|---|---:|---:|---|---|
| students_60.csv | 2 | 30 | Q60C01 tới Q60C02 | expected_60.csv |
| students_500.csv | 10 | 50 | Q500C01 tới Q500C10 | expected_500.csv |
| students_2000.csv | 20 | 100 | Q2000C01 tới Q2000C20 | expected_2000.csv |
| students_5000.csv | 50 | 100 | Q5000C01 tới Q5000C50 | expected_5000.csv |

1. Kiểm tra số lượng ban đầu và các mã Q trong database. Mỗi bộ có tiền tố riêng. Chỉ đo thời gian thêm mới khi các mã của bộ chưa có.
2. Tạo các môn mang mã đúng bằng tên tệp trong 01_DATASETS/by_course, bỏ đuôi .csv. Mỗi môn đại diện một lớp kiểm thử. App không đọc cột lớp từ tệp sinh viên.
3. Mở danh sách tất cả sinh viên, chọn chức năng CSV, chọn tệp tổng trong 01_DATASETS, kiểm tra phần xem trước và xác nhận. Ghi thời gian đến khi lưu xong.
4. Trong từng môn, nhập đúng tệp con tương ứng. StudentImport giữ hồ sơ có sẵn và bổ sung quan hệ enrollment. Ghi thời gian riêng cho bước này.
5. Với Server Mode, dùng máy chủ QA, đồng bộ sau khi nhập, kiểm tra hàng đợi. Pull từ bản cài QA thứ hai chưa có các mã trên. Nếu còn trang, tiếp tục đồng bộ cho đến khi hết.
6. Xuất các cột student_id, full_name, phone, email và subject_id từ students nối trái enrollments theo student_id. Lọc hồ sơ còn hoạt động và đúng tiền tố Q{quy mô}S, so với 02_EXPECTED_RESULTS. Kiểm tra cả mã thừa, thiếu, trùng, sai lớp và sĩ số. Mở lại app rồi tìm mã và họ tên ở đầu, giữa, cuối.
7. Chạy riêng students_duplicate_id.csv, students_missing_fields.csv, students_invalid_email.csv và students_mixed_valid_invalid.csv. Dùng students_invalid_class.csv với mã môn NO_COURSE ở lớp xử lý import, vì giao diện chỉ cho chọn môn có sẵn. students_push.csv dành riêng cho kiểm tra Push 3 hồ sơ.

Các tệp dùng student_id,full_name,phone,email,photo_path theo sample_students_import.csv. Mã và tên bắt buộc. Email và điện thoại có thể trống. Nếu có, điện thoại phải về dạng 10 chữ số bắt đầu bằng 0 và email phải hợp lệ. Không có ảnh hoặc mật khẩu thật. Mã trùng trong tệp bị bỏ qua từ lần thứ hai, lỗi từng dòng không hủy các dòng hợp lệ.

Chạy Python 3 với tools/datasets.py để tái tạo bộ dữ liệu seed 71221. Kiểm tra mã SHA-256 theo 02_EXPECTED_RESULTS/dataset_checksums.txt trước khi dùng. Không nhập các tệp expected vào app.
