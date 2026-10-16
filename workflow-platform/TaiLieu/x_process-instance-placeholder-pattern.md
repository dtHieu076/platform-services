# Vấn đề bất đồng bộ giữa REST Start và Zeebe Export

## Đặt vấn đề

Trong hệ thống, một process instance được ghi vào cơ sở dữ liệu từ hai con đường độc lập. Con đường thứ nhất là khi người dùng hoặc service gọi API để start instance — Core gọi Zeebe, nhận về định danh, rồi lưu bản ghi. Con đường thứ hai là khi Zeebe broker tự động phát ra các bản ghi sự kiện, một thành phần gọi là Exporter gom chúng lại và đẩy vào Core qua webhook.

Điều quan trọng cần hiểu ngay từ đầu: hai con đường này chạy song song, không có cơ chế phối hợp thứ tự, và mỗi bên có độ trễ riêng. Không bên nào biết bên kia đang ở giai đoạn nào.

## Vấn đề thực sự nằm ở đâu

Giả sử REST gọi Zeebe để start instance. Ngay khi Zeebe nhận lệnh, broker bắt đầu phát ra các bản ghi sự kiện — instance được tạo, element bắt đầu chạy, variable được set. Exporter nhận những bản ghi này và đẩy về Core rất nhanh, chỉ vài chục mili-giây sau đó.

Nhưng REST thì chậm hơn. Nó phải chờ Zeebe trả lời, rồi mới lưu instance vào DB. Khoảng trễ này có thể lên tới hàng trăm mili-giây khi hệ thống tải cao.

Kết quả là: khi Exporter đẩy bản ghi đầu tiên về, Core xử lý, cố tìm instance theo định danh Zeebe — nhưng không tìm thấy, vì REST chưa kịp lưu. Bản ghi đầu tiên bị mất, và timeline của instance bắt đầu từ giữa chừng, không có điểm khởi đầu rõ ràng.

Hình dung timeline:

```
REST:     [gọi Zeebe]──────────────────[nhận key]──[lưu DB]
                       │                             ▲
                       │                             │
Zeebe:                 ├──[emit record]──┐           │
                       │                 │           │
Exporter:              │                 └─[gửi]────┐│
                       │                            ▼│
Core:                  │                       [lookup instance]
                       │                       [KHÔNG TÌM THẤY]  ← vấn đề
                       │
                       └──────────────────────────────────────►
```

## Cách cũ và tại sao nó không ổn

Cách xử lý trước đây là chờ đợi và thử lại ngay trong luồng xử lý. Khi handler export không tìm thấy instance, nó không bỏ qua mà tạm dừng luồng, chờ vài trăm mili-giây, rồi thử tìm lại. Lặp lại vài lần cho tới khi tìm thấy hoặc hết số lần thử.

```
Handler nhận record
        │
        ▼
   Tìm instance ────[tìm thấy]────► Xử lý bình thường
        │
        │ [không tìm thấy]
        ▼
   Chờ 500ms  ◄─────────────┐
        │                   │
        ▼                   │
   Tìm lại ─────[thấy]──────┘
        │
        │ [vẫn không thấy]
        ▼
   Lặp lại (tối đa N lần)
        │
        │ [hết lượt]
        ▼
   BỎ QUA record (mất dữ liệu)
```

Cách này có năm hạn chế chí mạng.

Thứ nhất, nó chặn luồng xử lý. Bộ xử lý export chạy trên một luồng duy nhất, tuần tự. Khi một bản ghi bị chờ, mọi bản ghi phía sau trong hàng đợi đều phải chờ theo. Đây là hiện tượng nghẽn ở đầu hàng đợi làm tắc cả hàng.

Thứ hai, nó không giải quyết triệt để. Nếu REST mất nhiều hơn thời gian chờ tối đa — do DB chậm, GC pause, hoặc mạng có vấn đề — bản ghi vẫn bị mất. Tăng số lần thử chỉ đẩy vấn đề ra xa, không loại bỏ.

Thứ ba, nó lãng phí tài nguyên. Trong khoảng thời gian chờ, luồng xử lý không làm gì hữu ích. CPU bị treo ở trạng thái sleep.

Thứ tư, nó không chịu được restart. Nếu Core khởi động lại trong lúc một bản ghi đang trong vòng lặp chờ, bản ghi đó bị mất khỏi hàng đợi trong bộ nhớ và không bao giờ được xử lý lại.

Thứ năm, nó không scale. Không có cách nào tăng throughput ngoài việc tăng thời gian chờ. Không có van điều áp nào cho tải đột biến.

## Thiết kế mới — ý tưởng cốt lõi

Thay vì chờ REST hoàn tất, cho phép handler export tự tạo một bản ghi tạm gọi là placeholder khi phát hiện instance chưa tồn tại. Bản ghi tạm này có đủ thông tin tối thiểu để các bản ghi tiếp theo có thể bám vào. Khi REST hoàn tất, nó sẽ làm giàu placeholder bằng thông tin đầy đủ.

Nói cách khác, chuyển từ mô hình chờ đợi đồng bộ sang mô hình hòa giải bất đồng bộ. Hai bên cùng ghi vào một chỗ, và chấp nhận rằng trạng thái trung gian có thể tạm thời không đầy đủ.

Thiết kế mới đứng trên ba trụ cột.

**Trụ cột thứ nhất — cầu nối thông tin qua cache.** Để handler export có thể tạo placeholder, nó cần biết environmentId — thông tin mà chỉ REST biết. Giải pháp là REST chủ động đẩy thông tin này vào một cache tạm thời ngay sau khi Zeebe trả về định danh instance, trước khi REST lưu instance vào DB. Cache này hoạt động như một bảng tin tạm thời: REST ghi vào, Exporter đọc ra. TTL ngắn vài phút đủ để bắc cầu qua khoảng trễ.

**Trụ cột thứ hai — trạng thái placeholder.** Thêm một trạng thái mới vào vòng đời instance gọi là placeholder. Instance ở trạng thái này có định danh, môi trường, thời điểm bắt đầu, khung variables rỗng. Nó chưa có định nghĩa process, phiên bản, business key, thông tin actor khởi tạo. Placeholder là một hợp đồng giữa hai bên: Exporter cam kết sẽ tạo nếu cần, REST cam kết sẽ điền đầy đủ sau. Không bên nào giả định placeholder là trạng thái cuối cùng.

**Trụ cột thứ ba — cơ chế làm giàu.** Khi REST sẵn sàng lưu instance, nó kiểm tra trước xem instance đã tồn tại chưa. Nếu chưa thì tạo mới như bình thường. Nếu đã tồn tại và là placeholder thì gọi enrich để điền thông tin đầy đủ, chuyển trạng thái sang running. Nếu đã tồn tại và không phải placeholder thì đây là dấu hiệu bất thường — double start — và ghi log cảnh báo. Điểm mấu chốt: REST không bao giờ ghi đè instance đã có, chỉ điền vào chỗ trống của placeholder.

## Sơ đồ thiết kế mới

```
┌─────────────────────────────────────────────────────────────────┐
│                       REST START PATH                            │
│                                                                  │
│  User ──► API ──► Zeebe ──► nhận key ──► CACHE.put(env)         │
│                                  │         │                     │
│                                  │         ▼                     │
│                                  │    [instance tồn tại?]        │
│                                  │         │                     │
│                                  │    ┌────┴────┐                │
│                                  │    │         │                │
│                                  │   Có        Không             │
│                                  │    │         │                │
│                                  │    ▼         ▼                │
│                                  │  Enrich    Create              │
│                                  │  nếu       mới                 │
│                                  │  placeholder                   │
│                                  │         │                     │
│                                  └─────────┴──► DB ◄─────┐       │
│                                                          │       │
└──────────────────────────────────────────────────────────┼───────┘
                                                            │
┌──────────────────────────────────────────────────────────┼───────┐
│                    ZEEBE EXPORT PATH                      │       │
│                                                           │       │
│  Zeebe ──► Exporter ──► Webhook ──► Queue ──► Worker      │       │
│                                                  │        │       │
│                                                  ▼        │       │
│                                          [lookup instance]│       │
│                                                  │        │       │
│                                            ┌─────┴─────┐  │       │
│                                            │           │  │       │
│                                          Có          Không│       │
│                                            │           │  │       │
│                                            ▼           ▼  │       │
│                                       Xử lý      CACHE.get(env)    │
│                                       bình       │                 │
│                                       thường   ┌─┴─┐               │
│                                                │   │               │
│                                              Hit  Miss             │
│                                                │   │               │
│                                                ▼   ▼               │
│                                          Tạo    Skip               │
│                                       placeholder record           │
│                                                │                   │
│                                                └───► DB ◄──────────┘
│                                                                   │
└───────────────────────────────────────────────────────────────────┘
```

## Ba kịch bản hội tụ

Thiết kế mới đảm bảo mọi hướng đi đều hội tụ về cùng trạng thái cuối cùng.

**Kịch bản A — Export đến trước REST.** Exporter tạo placeholder. REST sau đó tìm thấy placeholder và enrich. Trạng thái cuối là instance đầy đủ, running. Đây là kịch bản race condition điển hình mà thiết kế mới nhắm tới.

**Kịch bản B — REST đến trước Export.** REST tạo instance đầy đủ. Exporter tìm thấy và cập nhật bình thường. Trạng thái cuối là instance đầy đủ, running. Đây là đường đi phổ biến nhất, không có placeholder nào được tạo.

**Kịch bản C — Cache miss.** Nếu Core restart giữa lúc REST gọi Zeebe và lúc put cache, cache sẽ rỗng khi Exporter đến. Exporter không thể tạo placeholder, bản ghi đầu tiên bị skip. REST sau đó tạo instance đầy đủ. Bản ghi tiếp theo của Exporter tìm thấy instance và xử lý bình thường.

Điểm chung của cả ba kịch bản: không kịch bản nào gây mất dữ liệu nghiêm trọng. Kịch bản C chỉ mất bản ghi đầu tiên, các bản ghi sau vẫn nguyên vẹn.

## Vòng đời trạng thái instance

```
                    ┌──────────────┐
                    │  (chưa tồn   │
                    │    tại)      │
                    └──────┬───────┘
                           │
              ┌────────────┴────────────┐
              │                         │
              ▼                         ▼
      ┌───────────────┐         ┌───────────────┐
      │  PLACEHOLDER  │         │    RUNNING    │
      │  (Exporter    │         │  (REST tạo    │
      │   tạo trước)  │         │   trực tiếp)  │
      └───────┬───────┘         └───────┬───────┘
              │                         │
              │  REST enrich            │
              └────────────┬────────────┘
                           │
                           ▼
                    ┌──────────────┐
                    │   RUNNING    │
                    │  (đầy đủ)    │
                    └──────┬───────┘
                           │
              ┌────────────┼────────────┐
              │            │            │
              ▼            ▼            ▼
       ┌───────────┐ ┌───────────┐ ┌───────────┐
       │ COMPLETED │ │TERMINATED │ │ SUSPENDED │
       └───────────┘ └───────────┘ └───────────┘
```

Placeholder chỉ là trạng thái trung gian. Nó không bao giờ là điểm kết thúc. Mọi placeholder đều phải được enrich thành running, hoặc bị cleanup nếu REST không bao giờ hoàn tất.

## Điểm mấu chốt cần nhớ

Thiết kế mới không block worker. Handler export không sleep, không retry. Nó chỉ tạo placeholder nếu có thể, hoặc skip nếu không.

Thiết kế mới không mất record. Nếu cache hit, placeholder được tạo. Nếu cache miss, chỉ mất record đầu tiên — chấp nhận được vì REST sẽ retry.

Thiết kế mới không làm nhiễu UI. Filter loại placeholder khỏi mọi query list mặc định. Người dùng chỉ thấy instance đã hoàn chỉnh.

Thiết kế mới idempotent. Cả hai hướng REST trước và Export trước đều hội tụ về cùng trạng thái cuối. Không có nhánh nào tạo ra kết quả khác biệt.

## Rủi ro cần theo dõi

Placeholder có thể tồn tại vĩnh viễn nếu REST không bao giờ hoàn tất vì một lý do nào đó. Cần một job định kỳ cleanup placeholder cũ hơn một ngưỡng thời gian.

Cache miss do Redis down sẽ khiến Exporter không tạo được placeholder và skip record. Cần fallback về hành vi cũ — skip — và theo dõi tần suất cache miss để phát hiện vấn đề.

Enrich gọi nhầm instance thật — double start — là bất thường nhưng không nguy hiểm. Code check isPlaceholder trước khi enrich, log warning nếu không phải. Không ghi đè dữ liệu.

## Việc cần làm tiếp

Cần một job định kỳ cleanup placeholder cũ hơn mười lăm phút, chạy mỗi năm phút. Cần metric đếm số placeholder được tạo, enrich, cleanup mỗi ngày. Cần alert khi cache miss rate vượt một phần trăm — dấu hiệu Redis có vấn đề. Cần test case cho ba kịch bản A, B, C ở tầng integration. Cần cập nhật API docs — endpoint list ghi rõ placeholder bị filter mặc định. Và cần xem xét áp dụng pattern tương tự cho các module khác nếu gặp race condition, ví dụ job, incident, user task export.
