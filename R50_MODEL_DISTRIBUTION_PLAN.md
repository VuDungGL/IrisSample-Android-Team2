# Phương án phân phối R50 — đề xuất, chưa triển khai

Ngày kiểm tra:2026-12-27. Asset local `app/src/main/assets/w600k_r50.onnx`: **174383860bytes,166.305MiB**, SHA-256 **4c06341c33c2ca1f86781dab0e829f88ad5b64be9fba56e56bc9ebdefc619e43**. Hash được đọc lại Phase2, không đổi weights. `git check-attr` hiện chỉ `text:auto`; chưa có LFS. Model chưa stage.

Ordinary Git trên GitHub chặn file lớn hơn100MiB; model này cần phương án khác trước khi bàn giao clone/build tái lập. [GitHub: large files](https://docs.github.com/en/repositories/working-with-files/managing-large-files/about-large-files-on-github).

## Quyền sử dụng và provenance — chưa đủ bằng chứng

Inventory bốn ZIP bàn giao không tìm thấy LICENSE/COPYING/NOTICE dành cho weights; `LicenseCheckHelper.java` chỉ là code kiểm license của app, không phải giấy phép model. Chưa có nguồn gốc download/phiên bản/đơn vị sở hữu/quyền tái phân phối gắn với đúng hash này. Không mặc định được phép public upload vì Nhóm3 đưa file.

Upstream InsightFace phân biệt license MIT của code với pretrained models dành cho nghiên cứu phi thương mại. Điều này là tín hiệu phải kiểm chứng, **không phải kết luận pháp lý tự gán cho file local chỉ từ tên w600k_r50**. Nhóm3 phải xác nhận provenance của đúng hash và điều khoản áp dụng, bao gồm quyền chia sẻ nội bộ, đưa vào APK, CI và phát hành. [InsightFace official license statement](https://github.com/deepinsight/insightface/tree/master/python-package#license).

Model distribution/release hiện **NO-GO_PENDING_LICENSE_AND_OWNER_DECISION**. Giữ file local phục vụ QA đã được yêu cầu; không upload hoặc gửi weights qua tool.

## So sánh phương án

| Tiêu chí | A: Git LFS | B: Private release asset + tải tường minh | C: Artifact repository nhóm |
|---|---|---|---|
| Version/hash | LFS pointer chứa SHA/size; review cả pointer và model manifest | Pin release/tag **và asset identity + SHA**, vì asset/tag có thể bị thay thế | Immutable version/object + SHA/size manifest |
| Clone/build | Mỗi thành viên/CI cần LFS và quyền repo; pointer chưa phải ONNX | Clone source nhẹ; bước chuẩn bị tải model riêng trước build | Thành viên/CI cần account/scope và công cụ client |
| Offline | Build khi object đã có; thiếu phải fail rõ | Dùng cache đã verify; không mạng thì fail nếu thiếu | Tương tự; phải có cache/retention policy |
| Quyền riêng tư | Repo/object phải có quyền phân phối tương ứng | Release private không thay thế giấy phép; token qua credential store/CI secret | ACL theo nhóm, TLS mặc định, retention/access log do owner quản lý |
| Chi phí/quota | Storage/bandwidth phụ thuộc plan và lịch sử các version | Kiểm tra giới hạn asset và quyền release hiện tại | Chưa có nhà cung cấp/giá/availability được xác nhận |
| CI | LFS fetch và kiểm checksum, tránh chỉ checkout pointer | Tải riêng trước Gradle; checksum trước khi chép asset | Tương tự bằng workload credentials được owner cấp |
| Thay đổi cần duyệt | Cài LFS/.gitattributes/tracking và hướng dẫn team | Script chuẩn bị model, manifest, pipeline nguồn tin cậy | Chọn kho, ACL, version retention, tải/verify/pipeline |

Theo tài liệu GitHub tại thời điểm kiểm tra, LFS giới hạn mỗi file2GB với Free/Pro,4GB Team,5GB Enterprise Cloud; asset hiện tại nhỏ hơn các mức này. [GitHub LFS limits](https://docs.github.com/en/repositories/working-with-files/managing-large-files/about-git-large-file-storage).

Quota gồm Free/Pro10GiB storage và10GiB download bandwidth; Team/Enterprise Cloud250GiB mỗi loại theo bảng hiện hành. Quota thực tế/chi phí/phần dùng còn lại của repo chưa biết; mỗi version thay đổi toàn file và các lượt clone/CI tải mới có thể tiêu thụ thêm. Cần owner xem usage/budget trước chọn A. [GitHub LFS billing](https://docs.github.com/en/billing/concepts/product-billing/git-lfs).

GitHub cũng hỗ trợ binary qua release; trang large-files hiện mô tả giới hạn file theo plan và không giới hạn tổng binary/bandwidth release. Cần kiểm lại quyền repo và điều khoản trước dùng; không chọn host công khai làm cách né license. [GitHub distributing binaries](https://docs.github.com/en/repositories/working-with-files/managing-large-files/about-large-files-on-github#distributing-large-binaries).

## Đề xuất có điều kiện

Nếu Nhóm3 xác nhận quyền và repo owner cho phép, ưu tiên **B: private versioned release asset + bước chuẩn bị model tường minh** cho nhóm nhỏ: source vẫn nhẹ, không bắt tất cả thành viên cài LFS. Chọn A nếu owner đã có LFS/quota/CI chuẩn hóa. Chọn C nếu tổ chức đã có artifact service được quản trị; không mở dịch vụ mới chỉ để giải quyết một file mà chưa đánh giá chi phí/quyền.

Tất cả lựa chọn phải tái lập cùng hash/174383860bytes và giữ nguyên đường dẫn runtime được app sử dụng. Không đổi model, normalization hay threshold0.40 để giảm kích thước.

## Hướng thực hiện sau quyết định — không thực thi trong Phase2

1. Nhóm3 cung cấp nguồn model, version, license/attribution và quyền sử dụng/phân phối bằng văn bản gắn hash.
2. Owner chọn A/B/C, private ACL, quota/budget và người chịu trách nhiệm vận hành. Xác nhận build trên máy thành viên/CI chưa có cache.
3. Tạo manifest model chỉ chứa artifact identity/version/size/SHA, metadata input/output, preprocessing và license reference; không chứa token.
4. Bước tải dùng HTTPS + xác thực mặc định; credentials qua OS credential store hoặc CI secret, không querystring/log/source. Không dùng URL guessed/tạm thời hoặc mirror không được duyệt.
5. Tải vào file tạm ngoài asset cuối; kiểm size/hash; chỉ atomic replace sau verify. Không dùng file tải dở, LFS pointer, HTML login/error page hoặc model khác.
6. Gradle build offline với model đã verify; thiếu/sai model phải fail rõ, không tự fallback tải unpinned hoặc đổi model. Thử clean clone/cache miss, không mạng, checksum mismatch, denied access và CI retention.
7. Chỉ sau review mới thay .gitattributes/.gitignore/script/pipeline và stage theo quyền riêng của người dùng. Model local hiện tại không xóa trong quá trình đó.

Trong Phase2 **không cài/chạy tracking LFS, không sửa attributes/ignore/pipeline, không upload, không xóa/stage weights**. Chưa có quyết định của owner; không có claim mọi thành viên đã build được từ clone mới.
