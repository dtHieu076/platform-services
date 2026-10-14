
Để bắt đầu với PayOS, bạn cần thực hiện theo một quy trình gồm 3 giai đoạn chính: **Tạo tài khoản**, **Xác thực tổ chức/cá nhân**, và **Liên kết ngân hàng để nhận thanh toán**. Dưới đây là hướng dẫn chi tiết từng bước.

### 🚀 Bước 1: Tạo tài khoản PayOS

1. **Truy cập trang đăng ký**: Mở trình duyệt và vào địa chỉ `https://my.payos.vn/login`.
2. **Điền thông tin**: Tại trang đăng nhập, chọn **"Đăng ký"** và điền đầy đủ các thông tin được yêu cầu (Email, mật khẩu, thông tin cá nhân/doanh nghiệp cơ bản).
3. **Xác thực Email**: Sau khi bấm **"Tạo tài khoản"**, PayOS sẽ gửi một email xác thực đến địa chỉ bạn đã đăng ký. Bạn cần mở email và bấm vào link **"Xác thực"** để kích hoạt tài khoản.

### 🛡️ Bước 2: Xác thực Tổ chức/Cá nhân

Sau khi có tài khoản, bạn cần xác thực danh tính để PayOS đảm bảo tính hợp lệ. PayOS gọi chung mọi đối tượng (cá nhân, hộ kinh doanh, doanh nghiệp) là "Tổ chức". Tùy vào loại hình của bạn, quy trình sẽ khác nhau:

* **Đối với Cá nhân/Hộ kinh doanh**: Bạn cần chuẩn bị **số CCCD/CMND** để thực hiện xác thực.
* **Đối với Doanh nghiệp (có pháp nhân)**: Bạn cần chuẩn bị **Mã số thuế (MST)** hoặc Giấy phép kinh doanh (GPKD).

**Các bước xác thực chung:**

1. Đăng nhập vào tài khoản PayOS.
2. Chọn đúng loại hình tổ chức của bạn (Doanh nghiệp hoặc Cá nhân/Hộ kinh doanh).
3. Điền các thông tin định danh (MST hoặc số CCCD) và làm theo hướng dẫn trên màn hình.
4. PayOS sẽ yêu cầu bạn thực hiện một giao dịch chuyển khoản nhỏ để xác thực. Bạn hãy quét mã QR được cung cấp và chuyển khoản từ **tài khoản ngân hàng trùng tên với tổ chức đã đăng ký**.

> **Lưu ý**: Nếu hệ thống không tìm thấy thông tin CCCD/MST, bạn có thể phải thực hiện xác thực thủ công bằng cách gửi ảnh chụp CCCD và giấy phép kinh doanh đến email `verify@payos.vn`.

### 🏦 Bước 3: Liên kết Tài khoản Ngân hàng

Đây là bước quan trọng nhất để bạn có thể nhận tiền thanh toán. PayOS hỗ trợ liên kết với nhiều ngân hàng, nhưng danh sách này khác nhau giữa cá nhân và doanh nghiệp:

| Đối tượng           | Ngân hàng được hỗ trợ                   |
| :---------------------- | :--------------------------------------------- |
| **Cá nhân**     | MB, OCB, KienlongBank, ACB, BIDV               |
| **Doanh nghiệp** | MB, KienlongBank, OCB, BIDV, Shinhan Bank, ACB |

**Quy trình liên kết:**

1. Trong giao diện quản lý của PayOS, chọn mục **"Ngân hàng"** hoặc **"Kênh thanh toán"**.
2. Chọn ngân hàng bạn muốn liên kết và bấm **"Tiếp tục"**.
3. Hệ thống sẽ hiển thị một mã QR. Bạn có thể dùng ứng dụng của ngân hàng (hoặc ứng dụng Cas) để quét mã và thực hiện kết nối. Hoặc bạn có thể chọn "Kết nối trước - Cas sau" và nhập thông tin số tài khoản, tên chủ tài khoản để kiểm tra.
4. Hoàn tất xác thực OTP (nếu có) để liên kết thành công.

> **Lưu ý quan trọng cho Doanh nghiệp**: Khi liên kết với các ngân hàng **BIDV, OCB, Shinhan Bank và ACB**, doanh nghiệp có thể cần thực hiện thêm thủ tục ký kết với ngân hàng để sử dụng tài khoản định danh (VA) trên PayOS. Thời gian triển khai có thể khác nhau tùy quy trình của mỗi ngân hàng.

### 🔑 Bước 4: Lấy thông tin tích hợp (API Key)

Sau khi liên kết ngân hàng thành công, hệ thống sẽ cấp cho bạn 3 thông số quan trọng để kết nối hệ thống của bạn với PayOS:

* **Client ID**
* **API Key**
* **Checksum Key**

Bạn có thể tìm thấy các thông số này trong phần **Thiết lập (Settings)** hoặc **Kênh thanh toán** trên dashboard PayOS. Hãy lưu trữ chúng cẩn thận và bảo mật.

### 🔗 Bước 5: Thiết lập Webhook trên PayOS

Để hệ thống của bạn (Workflow Platform) nhận được thông báo khi có thanh toán, bạn cần cấu hình URL webhook trên PayOS:

1. Trong dashboard PayOS, vào mục **"Kênh thanh toán"** (hoặc "Thiết lập").
2. Chọn kênh thanh toán bạn muốn cấu hình và tìm mục **Webhook URL**.
3. Dán **URL Webhook Inbound** mà bạn đã tạo trên Workflow Platform (ví dụ: `https://platform.example.com/api/v1/hooks/whep_.../...`) vào đây.
4. Lưu lại. PayOS sẽ tự động gửi một request kiểm tra (test webhook) đến URL của bạn để xác nhận kết nối.

### 💎 Tóm tắt & Gợi ý

Quy trình có thể tóm gọn trong 5 bước: **Tạo tài khoản → Xác thực KYC → Liên kết ngân hàng → Lấy API Key → Cấu hình Webhook**. Toàn bộ thủ tục được thiết kế để có thể hoàn thành trực tuyến trong khoảng 5-15 phút, đặc biệt với cá nhân chỉ cần CCCD.

Để thuận tiện cho việc phát triển, bạn có thể tạo hai tài khoản PayOS riêng biệt: một dùng cho môi trường **development/test** (có thể dùng tài khoản cá nhân) và một dùng cho **production** (tài khoản doanh nghiệp). Điều này giúp bạn thử nghiệm luồng webhook mà không ảnh hưởng đến giao dịch thật.

Bạn đã sẵn sàng để bắt đầu tạo tài khoản PayOS đầu tiên chưa, hay cần mình hướng dẫn thêm về cách xử lý payload webhook mẫu từ PayOS?
