# Báo cáo sửa MOD4

Nhánh: `fix/android-navigation-performance`, baseline `2a2a16f`. Git sạch trước sửa.

## Mapping trước khi sửa

| Bug | Root cause đã xác nhận | File/hàm | Regression test dự kiến |
|---|---|---|---|
| MOD04-FUNCT-020 | Form/parser/repository không validate email | AddStudentActivity.saveStudent, StudentCsvParser.parse, StudentRepository.save | email thiếu @/domain, khoảng trắng, hợp lệ, optional; add/edit/import không ghi sai |
| MOD04-FUNCT-021 | Chỉ dùng bàn phím phone, không validate nội dung | Cùng luồng trên và StudentManagementActivity | abc123xyz bị chặn trên form/CSV/repository, mapping theo header |
| MOD04-FUNCT-057 | Quote cơ bản đã chạy đúng; khoảng trắng trước quote bị từ chối; không có thông tin dòng lỗi | StudentCsvParser.fields/parse, ImportCsvActivity | tên có dấu phẩy/escape, BOM, CRLF, reorder, space trước quote, malformed row |
| MOD04-FUNCT-064 | Lưu raw password, SQL so sánh trực tiếp, edit đưa password DB lên UI | StudentRepository.save, DatabaseHelper.verifyCheckinPassword, hai form edit, BackupRestoreHelper | salt/hash, đúng/sai, legacy lazy upgrade, edit giữ/đổi, backup/restore |
| MOD04-FUNCT-065 | Nhãn không đánh dấu required theo mode | activity_add_student.xml, AddStudentActivity | dấu * đỏ/accessibility, password optional khi edit |

## Luồng và chính sách

- Form → FaceRepository → StudentRepository → Room (`attendance.db`, schema 21).
- CSV → StudentCsvParser → FaceRepository → cùng repository; partial import từng bản ghi, lỗi một dòng không rollback các dòng hợp lệ trước đó.
- Điểm danh → DatabaseHelper.verifyCheckinPassword.
- Email/phone hiện là optional. Giữ optional; phone chỉ nhận chữ số ASCII, không áp giới hạn 10 số mới (test hiện có dùng 123/0123). Email trim đầu/cuối, không cho khoảng trắng ở giữa, phải có @ và domain có dấu chấm.
- CSV cũ không có password vẫn hợp lệ; màn AddStudentActivity tạo mới yêu cầu password. Dialog StudentManagementActivity trước đây cho phép password trống, tiếp tục giữ quy tắc này. Quoted newline tiếp tục không hỗ trợ và được báo lỗi theo dòng vật lý, giữ khả năng tiếp tục import sau dòng hỏng.

## Giải pháp và file thay đổi

### MOD04-FUNCT-020 và MOD04-FUNCT-021

Tái hiện: tạo/sửa sinh viên với email `emailkhonghople` hoặc phone `abc123xyz`, hoặc đưa các giá trị đó vào CSV. Trước sửa: các giá trị được nhận và ghi DB. Expected: chặn trước lưu, chỉ rõ trường/dòng sai.

- `StudentValidation`: quy tắc dùng chung cho cả hai form, CSV và repository. Trim đầu/cuối; email/phone trống vẫn hợp lệ. Không có bằng chứng nghiệp vụ buộc phone sinh viên đúng 10 số; giữ các độ dài chữ số hiện được test như `123`/`0123`. Không nhận dấu `+`, dấu gạch ngang hay khoảng trắng bên trong phone, vì chính sách được chọn là chỉ chữ số. Chính sách này không thay đổi validation phone của admin.
- `AddStudentActivity.saveStudent`: setError tại email/phone, focus trường lỗi và thông báo; kiểm tra trước prepareCommit ảnh, DB/enrollment.
- `StudentManagementActivity.showAddEditDialog`: cùng quy tắc, giữ dialog mở để sửa lỗi; password được che và không lưu vào instance state.
- `StudentRepository.save`: chốt validation ở biên persistence; tạo Entity lưu riêng, không biến password đầu vào thành hash trên Entity của caller.
- `StudentCsvParser.parse`, `ImportCsvActivity.importCsv`: báo dòng vật lý và lý do, giữ partial import hiện có. Lỗi ghi DB chỉ báo lý do chung, không đưa dữ liệu nhạy cảm/exception SQL vào hộp kết quả.

### MOD04-FUNCT-057

Tái hiện gốc: header `student_id,full_name,phone,email` và `SV300,"Nguyễn, Văn An",0912345678,an@gmail.com`.

**Không tái hiện lỗi quote cơ bản trên baseline:** probe biên dịch trực tiếp `StudentCsvParser.java` từ commit `2a2a16f` cho kết quả:

```text
original quoted comma imported=1
invalid phone/email incorrectly imported=1
space before quoted comma incorrectly skipped=1
```

Do đó không quy lỗi cho việc thiếu parser quote. Root cause còn chứng minh được là dấu cách trước opening quote bị từ chối; thêm vào đó validation và thông tin lỗi import chưa đủ. `fields()` giờ nhận khoảng trắng trước quoted field, vẫn hỗ trợ comma, escaped quote và khoảng trắng sau closing quote. Mapping theo header, BOM, CRLF đã có và được regression test. Không dùng split dấu phẩy. Newline trong quoted field vẫn **không hỗ trợ**; parser báo dòng lỗi và tiếp tục ở dòng vật lý sau. Đã có test giới hạn này, không tuyên bố RFC CSV multiline đầy đủ.

### MOD04-FUNCT-064

Tái hiện: tạo/cập nhật password rồi truy vấn cột `checkin_password`; baseline ghi plaintext, verify bằng SQL equality và đưa password DB lên ô edit. Expected: hash có salt, verify đúng/sai, edit trống giữ nguyên, dữ liệu cũ vẫn sử dụng được.

- `CheckinPassword`: format `pbkdf2_sha256$600000$base64salt$base64hash`, salt SecureRandom 16 byte, key 32 byte, MessageDigest.isEqual. Giới hạn iterations/kích thước khi đọc hash; hash hỏng/không hỗ trợ bị từ chối, không fallback thành plaintext.
- Android API 26+ dùng SecretKeyFactory; API 23–25 có fallback PBKDF2 theo RFC 8018 dựa trên HmacSHA256, đã so với JCE bằng password ASCII/Unicode và 4096 vòng. Không thêm dependency, không đổi minSdk/Gradle. Cần đo thời gian trên máy API 23 thật trước release.
- `StudentRepository.save`: mọi password mới được hash; edit trống giữ hash cũ; Entity đọc từ DB giữ đúng hash hiện có (đường đăng ký khuôn mặt), không double hash. Dữ liệu đầu vào CSV/form là password mới, không coi chuỗi hash nhập từ ngoài là quyền xác thực. Không thay đổi embedding/photo/enrollment transaction.
- `DatabaseHelper.verifyCheckinPassword`: query theo ID, verify trong Java. Legacy plaintext đúng password được lazy rehash, update có compare-and-swap tránh ghi đè password mới đồng thời. Password sai không đổi dữ liệu. Password trống/null không cho check-in.
- `CheckinPasswordVerifier` và hai màn điểm danh: chạy KDF ngoài UI thread, bỏ callback khi Activity đã đóng, kiểm tra lại quyền trước tiếp tục.
- Hai màn edit không điền credential từ DB; danh sách quản lý chỉ mang marker có/không có password thay vì đưa hash vào UI model. `AddStudentActivity` đổi inputType từ numberPassword sang textPassword để nhập được mật khẩu chữ như testcase.
- `CheckinPasswordMigration.upgrade`: giao dịch data-only, idempotent; không đổi schema 21, không DROP/migration phá hủy. Bật secure_delete khi thay legacy; lazy upgrade cũng bật secure_delete.
- `BackupRestoreHelper`: trước khi tạo ZIP backup tùy chỉnh, nâng cấp mọi legacy password và VACUUM để không copy vùng trống chứa credential đã thay. Restore v20/v21 nâng cấp trên DB staging trước khi thay file live; vẫn giữ cơ chế rollback/version/schema cũ. Không thay encryption format của archive.
- `AndroidManifest.xml`, `student_backup_rules.xml`, `student_data_extraction_rules.xml`: loại `attendance.db` và journal/WAL/SHM khỏi Auto Backup/device transfer để hệ thống không snapshot plaintext legacy còn chờ lazy upgrade. Dữ liệu điểm danh phải chuyển bằng chức năng backup/restore mã hóa trong ứng dụng; các domain backup khác giữ nguyên.

Tham chiếu lựa chọn kỹ thuật: [OWASP Password Storage](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html) khuyến nghị PBKDF2-HMAC-SHA256 600.000 vòng; [Android SecretKeyFactory](https://developer.android.com/reference/javax/crypto/SecretKeyFactory) ghi API 26+ cho PBKDF2withHmacSHA256.

### MOD04-FUNCT-065

Tái hiện: mở màn thêm sinh viên, nhãn không có dấu required. `activity_add_student.xml`, `RequiredStudentLabels`, resources `student_validation.xml` thêm dấu `*` đỏ cho ID/tên/password khi tạo mới; edit chỉ ID/tên required. Có labelFor, mô tả “bắt buộc” cho accessibility, màu đêm riêng và string resources. Password edit hiển thị gợi ý để trống giữ nguyên. Trường optional không đánh dấu.

## Kiểm thử

- `Mod4ValidationTest`: 5 test cho email/phone optional/invalid/whitespace, CSV mapping/BOM/CRLF/escaped quotes/khoảng trắng và giới hạn multiline.
- `Mod4PasswordRobolectricTest`: 5 test salt khác nhau, password đúng/sai, không xác thực bằng hash, blank edit/change, corrupt hash, fallback so JCE, nhãn required/mode/span/accessibility.
- `Mod4RepositoryRobolectricTest`: 4 test dùng Room/SQLite thật trong sandbox Robolectric: tạo/sửa/hash giữ/đổi, entity resave không double hash, contact invalid không insert/overwrite, legacy sai/đúng/lazy upgrade, migration idempotent giữ metadata. Test dùng DB của môi trường test, không reset DB người dùng.
- `ImportCsvActivityRobolectricTest`: thêm test end-to-end parser → UI import → repository → SQLite; partial import chặn 2 dòng invalid, lưu tên quoted và phone đúng, hash password, hiển thị dòng 3/4 và đóng hộp kết quả.
- Các test cũ tiếp tục chạy để phát hiện regression quyền/navigation/face matcher/vector/Room.

### Kết quả thực chạy

Lượt cuối ngày 13/11/2026, lệnh `gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:lintDebug`, dùng JDK đi kèm Android Studio tại `D:\App\Android\jbr`:

| Kiểm chứng | Kết quả thực chạy |
|---|---|
| Unit/Robolectric | 115 test, 0 failure, 0 error, 0 skipped; 26 suite |
| Test mới | 15 test thêm mới: 14 trong ba lớp Mod4 và 1 test import end-to-end |
| assembleDebug | Thành công, APK `app/build/outputs/apk/debug/app-debug.apk` |
| lintDebug | Thành công; 0 error, 569 warning; không tắt lint hay sửa Gradle để làm xanh |
| git diff --check | Thành công, không có whitespace error |
| connectedDebugAndroidTest | Không chạy vì không có device/emulator kết nối |
| Toàn bộ lệnh cuối | BUILD SUCCESSFUL, 50 giây; log `build/mod4-complete.log` |

Report XML test nằm ở `app/build/test-results/testDebugUnitTest/`, HTML ở `app/build/reports/tests/testDebugUnitTest/`; lint ở `app/build/reports/lint-results-debug.html`.

Lịch sử lỗi kiểm thử được giữ minh bạch: một lượt focused import có 1 failure do assertion kiểm tra finish trước khi MessageQueue thực thi listener nút AlertDialog. Bổ sung idle main looper, không bỏ assertion và không đổi production để che lỗi; lượt đầy đủ sau đó thành công. Lượt thêm secure_delete ban đầu phát hiện 2 failure SQLiteException vì PRAGMA trả kết quả nhưng gọi qua execSQL. Đã sửa production sang rawQuery có đóng Cursor và giữ nguyên test; lượt cuối cả hai test đã PASS. Lần chạy đầu không tìm được Java trên PATH; sau khi chọn JDK sẵn có và cho phép Gradle tải distribution/dependencies, các lệnh đã chạy thực tế. Không thay build config.

## Giới hạn và rủi ro cần retest

- Chọn lazy migration thay vì tăng schema: sinh viên legacy chưa check-in/chưa sửa và chưa chạy custom backup có thể vẫn có plaintext trong live DB. Custom backup nâng cấp toàn bộ; restore nâng cấp staging. Không tuyên bố toàn bộ DB legacy đã sạch ngay sau cập nhật. Để chuyển đổi toàn bộ mà không phải từng sinh viên check-in, Super Admin chạy backup tùy chỉnh một lần (thời gian phụ thuộc số sinh viên).
- Archive cũ đã tồn tại không được sửa/xóa tự động. Chỉ dùng restore trong ứng dụng để chuyển đổi; giữ file cũ theo chính sách quản lý backup của đơn vị. Không tuyên bố xóa dấu vết forensic trên backup cũ, flash storage hay snapshot bên ngoài ứng dụng.
- Chuỗi legacy bắt đầu `pbkdf2_` là trường hợp mơ hồ với hash hỏng và bị fail closed; cần quản trị viên đặt lại password qua form nếu dữ liệu cũ thực sự dùng chuỗi này. Hash hỏng cũng cần reset, không tự biến thành credential plaintext.
- Chưa có emulator/device kết nối (`adb devices` trả danh sách rỗng), nên chưa chạy connectedDebugAndroidTest/camera/ML Kit trên thiết bị, UI dark mode/font lớn/TalkBack thật hay mã hóa ZIP backup/restore xuyên thiết bị. Unit test mới kiểm tra hàm nâng cấp data dùng bởi backup/restore, **không phải** chứng minh end-to-end mã hóa/giải mã archive.
- Kiểm thử label là resource/logic Robolectric, chưa phải screenshot QA trên thiết bị. Không thay model/vector/role, nhưng chưa chứng minh face recognition thực tế trên camera bằng lượt chạy này.

## Hướng dẫn tester retest

1. Dùng thiết bị test và dữ liệu test đã backup; không clear data/uninstall để tạo điều kiện PASS. Cài APK debug cập nhật bằng `adb install -r app/build/outputs/apk/debug/app-debug.apk`.
2. Thêm SV103/Test Email, password test, email `emailkhonghople`, rồi email thiếu domain/thiếu @/có khoảng trắng bên trong: trường email báo lỗi, không có record/enrollment mới. Sửa thành email hợp lệ, thử trim đầu/cuối, rồi email trống optional. Lặp lại trên edit và dialog quản lý toàn bộ sinh viên.
3. Phone `abc123xyz`/ký tự lạ bị setError; chữ số hợp lệ và trống optional lưu được. Nhập CSV header đổi thứ tự để xác nhận không map theo vị trí.
4. Import CSV UTF-8 BOM/CRLF với `SV300,"Nguyễn, Văn An",0912345678,an@gmail.com` và header `student_id,full_name,phone,email`. Thử thêm dấu cách trước quote, escaped quote. Thêm một dòng bad phone và một dòng bad email: chỉ dòng hợp lệ được nhập; kết quả báo đúng số dòng lỗi. Không đưa newline trong quoted field vào expected thành công.
5. Tạo/cập nhật password, thử đúng/sai trên cả hai luồng điểm danh. Edit không hiển thị hash; để trống giữ credential, nhập mới đổi credential. Kiểm tra sinh viên legacy có sẵn: sai không thay đổi, đúng chuyển sang format hash và vẫn điểm danh được.
6. Nhãn ID/tên/password có `*` đỏ khi thêm; edit password không có `*`, email/phone không có. Test light/dark, font lớn, TalkBack.
7. Custom backup sau khi có legacy chưa check-in; restore trên thiết bị test thứ hai bằng chức năng ứng dụng. Đối chiếu số sinh viên/admin/môn/enrollment/history, embedding/photo và check-in đúng/sai. Test cả archive v20/v21 và backup sau sửa; không truy vấn hay log giá trị credential ra màn hình chia sẻ.
8. Kiểm tra quyền các role hiện có, import trùng ID/enrollment, đăng ký/nhận diện khuôn mặt, ảnh cũ và vector không bị mất.

SQL kiểm tra trạng thái (không xuất password/hash):

```sql
SELECT student_id, full_name,
       CASE WHEN checkin_password IS NULL OR checkin_password = '' THEN 'DISABLED'
            WHEN checkin_password LIKE 'pbkdf2_sha256$%' THEN 'HASHED'
            ELSE 'LEGACY_OR_INVALID' END AS credential_state
FROM students;
SELECT COUNT(*) AS remaining_legacy_or_invalid
FROM students
WHERE checkin_password IS NOT NULL AND checkin_password <> ''
  AND checkin_password NOT LIKE 'pbkdf2_sha256$%';
PRAGMA integrity_check;
PRAGMA foreign_key_check;
```

Prefix SQL chỉ kiểm tra hình dạng format, không chứng minh hash hợp lệ; test xác minh đúng/sai mới kiểm tra credential. Không commit tự động.

## Bổ sung theo yêu cầu: mở ba mục cho ADMIN

Người dùng đã xác nhận mở cả Quản lý Admin, Sinh viên toàn hệ thống và Mock Checkin cho role `ADMIN`. Đây là thay đổi quyền nghiệp vụ sau bản sửa MOD4 ban đầu.

- `AccessPolicy`: ADMIN được ADMIN_MANAGE, STUDENT_GLOBAL_VIEW, STUDENT_DELETE_GLOBAL, DEMO; cho phép sửa/import sinh viên ở luồng global không có subject_id. Các thao tác trong môn cụ thể vẫn kiểm tra môn phụ trách; BACKUP và EMAIL_SEND giữ quy tắc cũ.
- `MainActivity`: visibility và luồng xác thực/mở Quản lý Admin dùng chung AccessPolicy; vẫn yêu cầu xác thực khóa thiết bị. Không chỉ hiện thẻ rồi để màn đích từ chối.
- `MockCheckinActivity`: bỏ điều kiện hardcode chỉ SUPER_ADMIN sau khi đã kiểm tra policy/session. Vẫn yêu cầu xác nhận thao tác demo lên dữ liệu thật.
- `ImportPermissions`: nhập sinh viên global cho ADMIN; quyền nhập tài khoản Admin đi theo ADMIN_MANAGE. AdminDetail vẫn chỉ thao tác tài khoản đích role ADMIN, không cho sửa SUPER_ADMIN.
- Cập nhật test theo quyền mới đã được người dùng xác nhận; vẫn kiểm tra chặn tài khoản lạ/session giả, BACKUP và các môn không phụ trách. Bổ sung regression ADMIN mở Mock Checkin và xác thực khóa thiết bị để mở Quản lý Admin.

Trên emulator, đăng xuất/đăng nhập lại tài khoản ADMIN sau khi cập nhật APK. Với Quản lý Admin cần cấu hình PIN/Pattern/Password của thiết bị tại Android Settings → Security → Screen lock.

## Bổ sung: cả 5 trường bắt buộc khi thêm sinh viên

Theo xác nhận mới của người dùng, cả màn AddStudentActivity và dialog StudentManagementActivity yêu cầu đủ mã sinh viên, họ tên, email, điện thoại, mật khẩu khi **thêm mới**. Quy tắc này thay thế mô tả optional trên form tạo mới ở các phần lịch sử phía trên; edit và CSV vẫn giữ quy tắc cũ, ảnh đại diện vẫn optional.

- RequiredStudentLabels và resources bổ sung nhãn email/phone, dấu sao đỏ cho đủ 5 trường khi thêm mới, màu light/dark và accessibility. Dialog có nhãn cố định liên kết từng ô, không mất dấu sao khi nhập, và vùng cuộn cho màn hình nhỏ/font lớn.
- StudentFormValidation dùng chung hai form: báo lỗi từng ô trống/whitespace, kiểm tra email/phone, focus lỗi đầu tiên, xóa lỗi khi sửa đúng. Kiểm tra diễn ra trước ảnh/DB/enrollment; mã trống cũng được báo lỗi trước bước kiểm tra quyền sửa mã sinh viên.
- Edit chỉ bắt buộc mã/tên; password trống giữ nguyên. Không thay StudentValidation ở repository/parser, không đổi schema hay dữ liệu cũ.
- StudentRequiredFormRobolectricTest thêm 4 test: bỏ trống lần lượt cả 5 ô, đủ giá trị/sửa hết lỗi, edit giữ optional, email/phone invalid trong cả create/edit. Test nhãn hiện có được mở rộng kiểm tra 5 dấu sao và trạng thái edit.

Retest: ở cả hai form thêm, bỏ trống lần lượt từng ô phải bị chặn và có lỗi tại ô; đủ 5 giá trị hợp lệ lưu được. Email/phone sai định dạng vẫn bị chặn. Edit để trống email/phone/password vẫn đúng quy tắc cũ. Kiểm tra màu dấu sao trong light/dark, font lớn và nhãn accessibility.

Kết quả chạy cuối: `:app:testDebugUnitTest :app:assembleDebug :app:lintDebug` BUILD SUCCESSFUL trong 1 phút 4 giây; **121 test PASS, 0 failure/error/skipped**, lint **0 error, 570 warning**, `git diff --check` sạch. Log `build/student-required-final.log`, APK `app/build/outputs/apk/debug/app-debug.apk`. Test validation dùng helper production chung của hai form; nhãn kiểm chứng bằng Robolectric, chưa quan sát UI mới trên emulator. Không tự cài APK trong lượt này vì người dùng đã chọn chạy lại bằng Android Studio; nhấn Run để cập nhật bản mới, không clear data/uninstall.

Cập nhật triển khai ngày 13/11/2026: khi người dùng báo vẫn thiếu menu, emulator đang dùng bản cài lúc 12:47, trước APK mới build lúc 12:56. Đã cài APK mới bằng install -r thành công lúc 13:03:12, không clear data/uninstall. SHA-256 base.apk trên emulator khớp APK build trong workspace. Chưa quan sát trực tiếp UI sau đăng nhập; cần mở lại ứng dụng và đăng nhập ADMIN để retest ba menu.
