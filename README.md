# IrisSample — IriAegis 26T

Ứng dụng Android hỗ trợ quản lý sinh viên, môn học và điểm danh bằng nhận diện khuôn mặt.

> **Phạm vi nhánh `feature/room-check-duplicate-face`:** chuẩn hóa lưu trữ embedding khuôn mặt bằng Room và kiểm tra khuôn mặt trùng lặp khi đăng ký sinh viên hoặc quản trị viên.

## Tổng quan

IrisSample cung cấp các công cụ quản lý lớp học và điểm danh trên thiết bị Android. Ứng dụng lưu dữ liệu nghiệp vụ cục bộ, sử dụng camera và mô hình nhận diện khuôn mặt để hỗ trợ đăng ký khuôn mặt và check-in.

## Chức năng

- Quản lý tài khoản quản trị và phân quyền.
- Thêm, chỉnh sửa, tìm kiếm sinh viên; hỗ trợ nhập danh sách CSV.
- Quản lý môn học và danh sách sinh viên theo môn.
- Ghi nhận và xem lịch sử điểm danh; xuất báo cáo CSV và gửi email.
- Chụp và đăng ký khuôn mặt; kiểm tra khuôn mặt tương tự đã đăng ký.
- Sao lưu và khôi phục dữ liệu.

## Điểm chính của nhánh

- Lưu embedding khuôn mặt bằng **Room** trong cơ sở dữ liệu ứng dụng.
- So khớp embedding bằng **cosine similarity**, tách riêng phép tính và logic chọn kết quả để dễ kiểm thử.
- Kiểm tra trùng lặp giữa các hồ sơ sinh viên và quản trị viên trước khi lưu khuôn mặt.
- Dùng giao dịch và khóa đăng ký để giảm nguy cơ ghi dữ liệu không nhất quán khi có nhiều yêu cầu đồng thời.
- Có unit tests và instrumented tests cho so khớp khuôn mặt, lưu dữ liệu và các trường hợp trùng lặp.

## Công nghệ

- Android, Java 17, AndroidX
- SQLite và Android Room
- ML Kit Face Detection
- TensorFlow Lite / LiteRT
- Gradle Wrapper

## Yêu cầu

- Android Studio và JDK 17
- Android SDK 36
- Thiết bị hoặc emulator Android 6.0 (API 23) trở lên

## Build và kiểm thử

Trên Windows PowerShell, chạy tại thư mục dự án:

```powershell
.\gradlew.bat assembleDebug
```

Chạy unit tests:

```powershell
.\gradlew.bat test
```

Chạy instrumented tests trên thiết bị hoặc emulator:

```powershell
.\gradlew.bat connectedAndroidTest
```

APK debug được tạo tại `app\build\outputs\apk\debug\app-debug.apk`.

## Cấu trúc chính

```text
app/src/main/java/com/iritech/irissample/
├── database/          # Repository và dữ liệu sinh viên
│   └── face/          # Room, embedding và kiểm tra trùng khuôn mặt
├── *Activity.java     # Các màn hình ứng dụng
└── res/               # Giao diện và tài nguyên Android
```

## Lưu ý

Ứng dụng cần quyền camera cho các chức năng chụp và điểm danh bằng khuôn mặt. Dữ liệu được lưu trên thiết bị; hãy sao lưu phù hợp trước khi xóa dữ liệu ứng dụng hoặc gỡ cài đặt.
