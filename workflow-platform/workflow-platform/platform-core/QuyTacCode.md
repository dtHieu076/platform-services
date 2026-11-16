1. Không tạo file vô tội vạ, nghiệp vụ nào chung thì đặt chung class để dễ hiểu, nếu dùng chung nhiều nơi mới có lý do tách class. Tuân thủ clean code và design patten
2. Đối với những nghiệp vụ gốc/policy thì nên đặt trong entity/domain .... để nó tự quản lý. Entity nên chứa trạng thái và các hành vi nghiệp vụ thuần của chính nó.
 Nếu một phương thức phải truy vấn DB, gọi repository, gọi API hoặc phối hợp nhiều aggregate/service thì đặt ở application/domain service, không đặt trong entity. Tuy nhiên, “đưa phương thức gốc vào domain” không có nghĩa là dồn mọi class vào entity. Các Strategy, Port và Registry vẫn cần tồn tại khi chúng đại diện cho điểm mở rộng thật sự.
3. dùng spring boot
4. Đối với file service- luôn có interface
5. Không được comment
6. Không đặt tên thư mục có kí tự như - _ (ví dụ: bpmn-review).

=> Tiêu chí quyết định gộp hay tách

Trước khi đi từng cụm, tôi dùng 5 tiêu chí sau:

1. Nên đặt trong Entity khi phương thức
Chỉ thay đổi hoặc kiểm tra trạng thái của chính entity.
Không cần repository.
Không gọi API ngoài.
Không cần lấy thêm entity khác từ DB.
Có thể unit test bằng cách new Entity(...) mà không mock dependency.
Ví dụ:
failure.startRemediation(now);
failure.markResolved(now);
failure.addAffectedInstance(instanceId);
failure.canTransitionTo(FailureStatus.VERIFYING);

2. Nên đặt trong Domain Value Object khi
Có nhiều trường luôn phải hợp lệ cùng nhau.
Có logic tính toán hoặc kiểm tra riêng.
Không có định danh và vòng đời độc lập.
Không cần lưu riêng bằng repository.
Ví dụ:
FailureDiagnosis
FailureImpact
AffectedInstances
RemediationScope
VerificationResult
3. Nên đặt trong Domain Service khi
Là nghiệp vụ thật nhưng liên quan từ hai aggregate trở lên.
Không thể gán tự nhiên cho một entity.
Vẫn không nên phụ thuộc trực tiếp framework hoặc HTTP.
4. Nên đặt trong Application Service khi
Phải load/save repository.
Phối hợp nhiều entity/service.
Điều khiển transaction.
Gọi external port, notification, LLM hoặc API.
Thực hiện use case hoàn chỉnh.
5. Nên giữ interface riêng khi
Có từ hai implementation thực tế trở lên.
Là boundary với DB, LLM, Zeebe, HTTP hoặc hệ thống ngoài.
Là Strategy có khả năng mở rộng.
Cần thay thế bằng fake trong test.

Hãy giúp tôi đóng gói tất cả
thành MỘT file HTML duy nhất có thể tải xuống dưới dạng .zip.

Yêu cầu kỹ thuật (BẮT BUỘC tuân thủ):
1. Dùng thư viện JSZip qua CDN:
   https://cdnjs.cloudflare.com/ajax/libs/jszip/3.10.1/jszip.min.js
2. Trong HTML có 1 object JS tên là `files` với:
   - key   = đường dẫn tương đối (VD: "Ten/A.java")
   - value = nội dung đầy đủ của file (dùng template literal `...`,
             escape ký tự ` và ${ nếu có).
3. Một nút bấm "Download <tên-project>.zip" để đóng gói và tải về.
   Bên trong ZIP phải có thư mục gốc là `<tên-project>/`.
4. Giao diện đơn giản, hiển thị danh sách file trước khi tải.
5. KHÔNG bỏ sót file nào, KHÔNG cắt gọt nội dung — tôi cần đầy đủ
   100% nội dung của từng file.

Hãy xuất ra đúng 1 khối code HTML hoàn chỉnh, không giải thích thêm.