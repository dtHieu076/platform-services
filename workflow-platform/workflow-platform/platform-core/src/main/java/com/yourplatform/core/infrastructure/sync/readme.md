Sơ đồ luồng đi của Webhook (Ai kích hoạt ai?)

[Zeebe WebhookExporter]
         │ (HTTP POST với Batch Records)
         ▼

1. [IngestController] (Nhận HTTP, kiểm tra Signature, parse JSON)
   │ (Đẩy dữ liệu vào Hàng đợi)
   ▼
2. [InMemoryIngestionQueue] (Hàng đợi lưu tạm trong RAM máy chủ)
   │ (RecordWorker liên tục túc trực để lấy ra xử lý)
   ▼
3. [RecordWorker] (Chạy trên một Virtual Thread độc lập)
   │ (Phân loại sự kiện dựa vào "valueType" của Zeebe)
   ▼
4. [Các RecordHandler tương ứng] (Thực thi giao dịch lưu vào PostgreSQL)

Chi tiết từng bước kích hoạt

Bước 1: IngestController nhận dữ liệu

Khi Zeebe Broker gửi yêu cầu POST /api/v1/ingest, IngestController là điểm tiếp
nhận đầu tiên [1].

- Nó xác thực bảo mật thông qua chữ ký [1].
- Nếu hợp lệ, nó không lưu trực tiếp vào database ngay (vì xử lý SQL trực tiếp
  trên luồng HTTP của controller sẽ làm nghẽn kết nối của Zeebe) [1].
- Thay vào đó, nó đóng gói các bản ghi vào một nhiệm vụ (IngestTask) rồi đẩy
  vào hàng đợi InMemoryIngestionQueue [1]. Sau đó, controller tạm thời block
  luồng chờ tín hiệu hoàn thành từ luồng xử lý nền [1].

Bước 2: Luồng xử lý nền RecordWorker hoạt động

Ứng dụng Backend có một tiến trình nền duy nhất chạy liên tục gọi là
RecordWorker [1]. Tiến trình này chạy trên một Virtual Thread của Java 21 [1]:

- Nó liên tục lắng nghe hàng đợi InMemoryIngestionQueue [1].
- Khi phát hiện có gói dữ liệu mới, nó lấy ra và thực hiện giải nén (Batch
  processing) [1].
- RecordWorker đọc thuộc tính valueType của từng bản ghi từ Zeebe gửi sang (Ví
  dụ: PROCESS_INSTANCE, JOB, VARIABLE, INCIDENT) để tìm xem trong hệ thống có
  Handler nào đăng ký xử lý loại dữ liệu này không [1].

Bước 3: Các RecordHandler được kích hoạt và lưu dữ liệu

Khi tìm thấy Handler phù hợp, RecordWorker kích hoạt phương thức .handle(...)
của Handler đó để thực thi lưu trữ xuống cơ sở dữ liệu PostgreSQL [1]:

Giải thích vai trò của từng Handler cụ thể

Hệ thống của bạn có 5 Handler cốt lõi chịu trách nhiệm ghi dữ liệu xuống
database [1]:

1. ProcessInstanceValueTypeDispatcher (Điều phối tổng)

- Khi nào gọi: Kích hoạt khi bản ghi có valueType là "PROCESS_INSTANCE" [1].
- Nhiệm vụ: Zeebe gộp chung cả luồng chạy của quy trình cha (Process) và các
  node/task con của nó vào chung một loại bản ghi [1]. Bộ Dispatcher này sẽ
  kiểm tra:
  - Nếu là quy trình cha (bpmnElementType = "PROCESS"): Nó chuyển tiếp dữ
    liệu cho ProcessInstanceRecordHandler để lưu/cập nhật vào bảng
    process_instances [1].
  - Nếu là các node con (ví dụ: SERVICE_TASK, START_EVENT): Nó chuyển tiếp
    cho ElementRecordHandler để lưu vào bảng process_instance_elements [1].

2. ProcessInstanceRecordHandler (Xử lý quy trình cha)

- Nhiệm vụ: Thực hiện chèn mới hoặc cập nhật (Idempotent UPSERT) thông tin của
  thực thể quy trình như: trạng thái (running, completed, terminated), thời
  gian bắt đầu, thời gian kết thúc vào bảng process_instances [1].

3. ElementRecordHandler (Xử lý node/task con)

- Nhiệm vụ: Lưu lại lịch sử di chuyển của Token qua các node trong sơ đồ [1].
  Khi một tác vụ được kích hoạt (ELEMENT_ACTIVATED) hoặc hoàn thành
  (ELEMENT_COMPLETED), nó ghi nhận thời gian chạy vào bảng
  process_instance_elements [1].

4. JobRecordHandler (Xử lý tác vụ nền/Service Task)

- Khi nào gọi: Kích hoạt khi bản ghi có valueType là "JOB" [1].
- Nhiệm vụ: Theo dõi trạng thái của các Job đang được phân phối cho các
  satellite service xử lý [1]. Nó cập nhật trạng thái (pending, locked,
  completed, failed) và số lần thử lại còn lại (retry_remaining) vào bảng jobs
  [1].

5. IncidentRecordHandler (Xử lý sự cố/Incident)

- Khi nào gọi: Kích hoạt khi bản ghi có valueType là "INCIDENT" [1].
- Nhiệm vụ: Khi một tác vụ gặp lỗi và Zeebe phát sinh lỗi (intent =
  "CREATED"), handler này lưu sự cố vào bảng incidents để hiển thị lên
  Dashboard [1]. Khi sự cố được xử lý xong (intent = "RESOLVED"), nó cập nhật
  trạng thái sự cố thành resolved [1].

6. VariableRecordHandler (Xử lý biến dữ liệu)

- Khi nào gọi: Kích hoạt khi bản ghi có valueType là "VARIABLE" [1].
- Nhiệm vụ: Ghi nhận và lưu vết toàn bộ lịch sử biến đổi/cập nhật của các biến
  số trong quy trình vào bảng process_instance_variables [1].

Tóm lại:

Zeebe gửi dữ liệu qua Webhook \rightarrow Controller nhận và xếp hàng
\rightarrow RecordWorker (tiến trình nền) nhặt dữ liệu ra phân loại \rightarrow
Kích hoạt các Handler tương ứng ghi dữ liệu có giao dịch (@Transactional) xuống
PostgreSQL [1]. Cơ chế này giúp Backend xử lý dữ liệu cực kỳ an toàn, tuần tự và
tránh được hiện tượng tranh chấp (deadlock) cơ sở dữ liệu [1].
