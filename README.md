<div align="center">

# IriAegis 26T

**Ứng dụng Android quản lý lớp học, điểm danh sinh trắc học khuôn mặt (chống giả mạo) & mã QR**

[![Android CI/CD](https://github.com/VuDungGL/IrisSample-Android-Team2/actions/workflows/android-ci.yml/badge.svg?branch=main)](https://github.com/VuDungGL/IrisSample-Android-Team2/actions/workflows/android-ci.yml)
[![Backend Headless Checks](https://github.com/VuDungGL/IrisSample-Android-Team2/actions/workflows/backend-ci.yml/badge.svg?branch=main)](https://github.com/VuDungGL/IrisSample-Android-Team2/actions/workflows/backend-ci.yml)
![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)
![Java](https://img.shields.io/badge/Java-17-orange?logo=openjdk&logoColor=white)
![SDK](https://img.shields.io/badge/API-23%20--%2036-34A853)
![Version](https://img.shields.io/badge/Version-2.1.0-5865F2)

</div>

---

> [!IMPORTANT]
> **Bắt buộc tải mô hình AI qua Git LFS trước khi build:**
> ```bash
> git lfs install && git lfs pull
> ```
> Đảm bảo file `app/src/main/assets/w600k_r50.onnx` có kích thước **174.383.860 byte** (~166 MB). Nếu chỉ ~134 byte, file vẫn là con trỏ Git LFS chưa được tải về.

---

## Tổng quan

**IriAegis 26T** là ứng dụng di động Android phục vụ quản lý sinh viên, môn học, lịch giảng dạy và điểm danh thông minh. Hệ thống được thiết kế theo kiến trúc **Local-First**, cho phép vận hành độc lập không cần mạng hoặc đồng bộ hai chiều với máy chủ trung tâm ([Project_HKDN](https://github.com/trungkhanh253/Project_HKDN)).

| Chế độ | Mô tả |
| :--- | :--- |
| **Standalone (Offline)** | Lưu trữ và nhận diện trực tiếp trên thiết bị bằng SQLite + Room và mô hình AI cục bộ. |
| **Server Mode (Đồng bộ 2 chiều)** | Kết nối REST API (JWT Bearer + tự động refresh token), đồng bộ nền qua WorkManager (CDC/Outbox) và đối soát lịch chuyên cần giữa nhiều thiết bị. |

---

## Phân quyền & Tính năng chính

### Phân quyền 3 vai trò

| Vai trò | Phạm vi chức năng |
| :--- | :--- |
| **Super Admin** | Quản lý toàn bộ hệ thống, tài khoản Admin/Giảng viên, môn học, sinh viên, duyệt khuôn mặt, cấu hình gửi báo cáo email tự động, sao lưu/khôi phục database mã hóa và nhận nhắc sao lưu/đồng bộ ngoài màn hình điện thoại. |
| **Admin (Giảng viên)** | Quản lý môn học được phân công, ghi danh sinh viên, mở điểm danh khuôn mặt/QR (kèm thanh tiến độ trực tiếp ngoài màn hình khóa), duyệt khuôn mặt, vuốt đổi trạng thái điểm danh nhanh, theo dõi biểu đồ xu hướng, báo cáo bất thường và cảnh báo chuyên cần. |
| **Student (Sinh viên)** | Giao diện tự phục vụ với thanh đáy cân đối kèm nút tròn nổi **Quét QR** chính giữa (*Trang chủ · Môn học — Quét QR — Lịch sử · Cá nhân*), hỗ trợ xem lịch học offline (`StudentSelfCache`), nhận thông báo duyệt mặt/nhắc chuyên cần ngoài điện thoại, Widget màn hình chính và ô bấm nhanh Quick Settings. |

### Điểm nổi bật kỹ thuật

- **Nhận diện khuôn mặt & Chống giả mạo (Liveness):**
  - Phát hiện khuôn mặt bằng **ML Kit**, trích xuất đặc trưng với **MobileFaceNet (192D / 512D)** và **ResNet50 ONNX (`w600k_r50.onnx`)**, tự động phát hiện trùng lặp khuôn mặt khi đăng ký; hỗ trợ **CameraX** (`CameraXFaceController`), tải mô hình R50 theo yêu cầu (`R50ModelDownloader`) và script tối ưu FP16/INT8 (`tools/convert_r50_fp16.py`).
  - Chống giả mạo qua thử thách ánh sáng (flash challenge), kiểm tra ảnh thật, bảo vệ phiên camera khi chuyển ứng dụng và tổng hợp nhật ký trượt Liveness/Kiểm tra đột xuất tại **Báo cáo bất thường** (`AnomalyReportActivity`).
- **Điểm danh linh hoạt:**
  - Hỗ trợ điểm danh khuôn mặt, quét mã QR động (giảng viên có thanh thông báo tiến độ trực tiếp ngoài màn hình khóa, sinh viên có nút quét QR nhanh ngay giữa thanh đáy), kiểm tra đột xuất và nhiều ca học trong cùng một ngày.
- **Thông báo & Tiện ích ngoài màn hình điện thoại (phân vai):**
  - Hệ thống thông báo Android (`AppSystemNotifier` + `NotificationPollWorker` chạy nền qua WorkManager, chấm số **App Icon Badge**, cảnh báo chạm ngưỡng vắng 15%/20%, nhắc sao lưu offline cho Super Admin và nhắc đồng bộ khi có dữ liệu chờ).
  - **Quick Settings Tile** (`QuickActionTileService`) và **Widget màn hình chính** (`NextClassWidget`) tự đổi chức năng theo vai trò (Sinh viên: *Quét QR*; Giảng viên: *Mở lớp hiện tại*; Super Admin: *Quản trị*).
- **Đồng bộ 2 chiều tin cậy & Offline-first:**
  - Change Data Capture (CDC) bằng SQLite Triggers ghi nhận thay đổi vào `sync_outbox`, chống lặp bằng cờ `is_suppressed`, phân trang Push/Pull, three-way merge cho lịch chuyên cần và cache cục bộ cho màn Sinh viên khi mất mạng.
- **Báo cáo, CSV/PDF & Giao diện:**
  - Nhập/xuất CSV, xuất bảng điểm danh **PDF có chỗ ký kèm cột điểm chuyên cần thang 10 cấu hình theo môn** (`AttendanceScorePolicy`), thống kê chuyên cần bằng **PieChart + BarChart xu hướng theo buổi**, vuốt trái/phải đổi *Vắng mặt ↔ Vắng có phép* kèm *Hoàn tác (Undo)*, gửi email báo cáo tự động sau buổi học.
  - Hỗ trợ **Dark Mode** (`values-night`), **chuyển ngôn ngữ Tiếng Việt / English** (`AppLanguageHelper`), **khóa màn hình điểm danh an toàn** (`ScreenLockGuard`), **chuỗi đi học liên tiếp (Streak)** cho sinh viên, **CameraX** cho máy quét QR (`QrCamera`), phóng to chữ lên đến `1.4x` trên màn hình hẹp và hướng dẫn trực quan theo từng vai trò.

---

## Công nghệ sử dụng

| Tầng | Công nghệ |
| :--- | :--- |
| **Nền tảng & Ngôn ngữ** | Android (`minSdk 23`, `compileSdk / targetSdk 36`), Java 17 |
| **Giao diện (UI)** | AndroidX, AppCompat, Material Components, MPAndroidChart |
| **Lưu trữ cục bộ** | SQLite (Triggers + Outbox CDC), Android Room |
| **Mạng & Tác vụ nền** | Retrofit, OkHttp (`TokenAuthenticator`), Jetpack WorkManager |
| **AI & Thị giác máy tính** | ML Kit Face Detection, CameraX (`1.4.2`), TensorFlow Lite / LiteRT, ONNX Runtime |
| **Build & CI/CD** | Gradle Wrapper (AGP `9.0.1`), GitHub Actions |

---

## Cài đặt & Build

### Yêu cầu môi trường
- **Android Studio** hỗ trợ Android Gradle Plugin `9.0.1`
- **JDK 17** (khuyến nghị Eclipse Temurin 17)
- **Android SDK 36** & **Git LFS**
- Thiết bị hoặc Emulator chạy **Android 6.0 (API 23)** trở lên

### 1. Clone dự án & tải mô hình LFS
```bash
git clone https://github.com/VuDungGL/IrisSample-Android-Team2.git
cd IrisSample-Android-Team2
git lfs install
git lfs pull
```

### 2. Build APK

| Mục đích | Linux / macOS | Windows (PowerShell) |
| :--- | :--- | :--- |
| **APK Debug đầy đủ** *(Emulator + Máy thật)* | `./gradlew :app:assembleDebug` | `.\gradlew.bat :app:assembleDebug` |
| **APK gọn cho máy thật** *(chỉ `arm64-v8a`)* | `./gradlew :app:assembleDebug -PapkAbi=arm64-v8a` | `.\gradlew.bat :app:assembleDebug -PapkAbi=arm64-v8a` |
| **APK siêu gọn** *(bỏ `w600k_r50.onnx`, tải on-demand)* | `./gradlew :app:assembleDebug -PapkAbi=arm64-v8a -PexcludeR50Asset=true` | `.\gradlew.bat :app:assembleDebug -PapkAbi=arm64-v8a -PexcludeR50Asset=true` |

File APK sau khi build nằm tại:
```text
app/build/outputs/apk/debug/app-debug.apk
```

---

## Cấu trúc dự án

```text
IrisSample-Android-Team2/
├── .github/workflows/       # CI/CD: android-ci.yml, backend-ci.yml
├── app/
│   ├── schemas/             # Room database schema history
│   └── src/
│       ├── main/
│       │   ├── assets/      # Mô hình AI (MobileFaceNet, w600k_r50.onnx)
│       │   ├── java/        # Activity, Sync, Auth, Face AI, Database
│       │   └── res/         # Layout, Drawable, Dark Mode (values-night)
│       ├── test/            # Unit & Robolectric tests
│       └── androidTest/     # Instrumented tests
├── backend/                 # Kiểm thử headless phía server
└── tools/                   # Script tối ưu mô hình ONNX (FP16 / INT8)
```

---

## Kiểm thử & Chất lượng mã nguồn

```bash
# Chạy toàn bộ Unit Test & Robolectric Test
./gradlew :app:testDebugUnitTest

# Kiểm tra Android Lint
./gradlew :app:lintDebug

# Chạy Instrumented Test trên thiết bị/emulator đang kết nối ADB
./gradlew :app:connectedDebugAndroidTest
```

Mọi thay đổi push lên `main` hoặc mở Pull Request đều tự động chạy **Android CI/CD** (build Debug, unit tests, lint) và **Backend headless checks**.

---

## Bảo mật & Lưu ý triển khai

- **Bản Debug vs. Release:** Bản Debug cho phép HTTP cục bộ để thuận tiện kiểm thử LAN/Emulator; bản Release bắt buộc **HTTPS** và yêu cầu cấu hình khóa ký riêng (`signingConfig`).
- **Dữ liệu nhạy cảm:** Không commit mật khẩu thật, API key, khóa ký phát hành hay dữ liệu sinh viên thật lên repository công khai. Luôn sao lưu dữ liệu trước khi gỡ cài đặt ứng dụng ở chế độ Standalone.
