# Kiến trúc Zeebe Export Ingestion Pipeline

## Báo cáo kỹ thuật

---

## Tóm tắt

Báo cáo này trình bày kiến trúc của **Zeebe Export Ingestion Pipeline** — hệ thống tiếp nhận, lưu trữ và xử lý luồng sự kiện do Zeebe Exporter phát ra trong Workflow Platform. Kiến trúc được thiết kế để đảm bảo sáu thuộc tính cốt lõi của một hệ thống stream processing: **durability**, **ordering per-instance**, **effectively-once semantics**, **bounded memory**, **backpressure**, và **liveness** — đồng thời đạt được hiệu năng cao thông qua việc phân mảnh ghi, lưu trữ trạng thái cục bộ, và xử lý bất đồng bộ.

Hệ thống được tổ chức thành bảy tầng độc lập, mỗi tầng chịu trách nhiệm một khía cạnh riêng của bài toán, cho phép tiến hóa và tối ưu cục bộ mà không ảnh hưởng đến các tầng khác.

---

## 1. Đặt vấn đề

### 1.1. Bối cảnh

Trong Workflow Platform, mọi sự kiện phát sinh từ Zeebe — khởi động instance, kích hoạt element, hoàn thành job, mở incident, cập nhật biến, tạo user task — đều được Exporter đẩy về Core thông qua kênh truyền tải. Core chuyển các sự kiện này thành mô hình đọc (read model) phục vụ cho:

- Màn hình giám sát vận hành theo thời gian thực
- Tra cứu lịch sử và audit
- Phân tích hiệu năng quy trình (process mining)
- Dashboard KPI và báo cáo vận hành

### 1.2. Các bất biến kiến trúc phải thỏa mãn

| Ký hiệu    | Bất biến            | Ý nghĩa nghiệp vụ                                                                                                |
| ------------ | --------------------- | -------------------------------------------------------------------------------------------------------------------- |
| **I1** | Ordering per-instance | Mọi sự kiện của cùng một process instance phải được áp dụng theo đúng thứ tự do Zeebe phát ra       |
| **I2** | Effectively-once      | Hiệu ứng của mỗi sự kiện được quan sát đúng một lần, kể cả khi Core restart hoặc mạng gián đoạn |
| **I3** | Durability            | Sự kiện đã được Core xác nhận phải tồn tại qua mọi sự cố crash                                        |
| **I4** | Bounded memory        | Bộ nhớ tiêu thụ có chặn trên, độc lập với tốc độ đầu vào                                            |
| **I5** | Backpressure          | Khi quá tải, Core từ chối tường minh thay vì bỏ rơi im lặng                                                |
| **I6** | Liveness              | Khi đầu vào dưới ngưỡng, mọi sự kiện được xử lý trong thời gian hữu hạn                            |

### 1.3. Mục tiêu hiệu năng

Hệ thống được thiết kế để đạt các chỉ số sau ở trạng thái ổn định:

| Chỉ số                | Ngưỡng mục tiêu    |
| ----------------------- | ---------------------- |
| Ingest latency P99      | < 20 ms                |
| Batch latency P99       | < 10 ms                |
| Throughput ceiling      | > 150.000 record/giây |
| Recovery time sau crash | < 5 giây              |
| Projection lag          | < 500 ms               |

---

## 2. Kiến trúc tổng thể

### 2.1. Sơ đồ tầng

```
┌──────────────────────────────────────────────────────────────────────┐
│                     ZEEBE EXPORTER (external)                        │
│        gRPC streaming  ──  hoặc  ──  HTTP batch JSON                 │
└──────────────────────────────┬───────────────────────────────────────┘
                               │ HMAC-SHA256 signature
                               ▼
┌──────────────────────────────────────────────────────────────────────┐
│  TẦNG 1 — INGEST                                                      │
│  ┌────────────────────────────────────────────────────────────────┐  │
│  │  • Xác thực HMAC signature                                     │  │
│  │  • Parse payload thành domain record                           │  │
│  │  • Lọc theo valueType được hỗ trợ                              │  │
│  │  • Kiểm tra backpressure gate                                  │  │
│  └───────────────────────────┬────────────────────────────────────┘  │
└──────────────────────────────┼───────────────────────────────────────┘
                               │
                               ▼
┌──────────────────────────────────────────────────────────────────────┐
│  TẦNG 2 — DURABLE LOG (WAL phân mảnh theo pShard)                     │
│  ┌────────────────────────────────────────────────────────────────┐  │
│  │  • Coalescing appender — gom nhiều request thành một lần ghi   │  │
│  │  • Một WAL độc lập cho mỗi physical shard                      │  │
│  │  • Segment memory-mapped, append-only                          │  │
│  │  • Group-commit fsync theo chu kỳ                              │  │
│  │  • Gán sequence đơn điệu tăng cho mỗi entry                    │  │
│  └───────────────────────────┬────────────────────────────────────┘  │
└──────────────────────────────┼───────────────────────────────────────┘
                               │
                               ▼
┌──────────────────────────────────────────────────────────────────────┐
│  TẦNG 3 — PARTITION ROUTER                                            │
│  ┌────────────────────────────────────────────────────────────────┐  │
│  │  • Hash processInstanceKey → virtual shard                     │  │
│  │  • Map virtual shard → physical shard                          │  │
│  │  • Jump Consistent Hash — di chuyển tối thiểu khi resize       │  │
│  └───────────────────────────┬────────────────────────────────────┘  │
└──────────────────────────────┼───────────────────────────────────────┘
                               │
        ┌──────────────────────┼──────────────────────┐
        ▼                      ▼                      ▼
   ┌─────────┐            ┌─────────┐            ┌─────────┐
   │Queue v0 │            │Queue v1 │   ...      │Queue vN │
   │(lock-   │            │(lock-   │            │(lock-   │
   │ free)   │            │ free)   │            │ free)   │
   └────┬────┘            └────┬────┘            └────┬────┘
        │                      │                      │
        ▼                      ▼                      ▼
┌──────────────────────────────────────────────────────────────────────┐
│  TẦNG 4 — BATCH PIPELINE (actor per physical shard)                   │
│  ┌────────────────────────────────────────────────────────────────┐  │
│  │  • Gom record thành micro-batch                                │  │
│  │  • Kiểm tra dedup theo lô                                      │  │
│  │  • Reduce vào WriteBatch duy nhất                              │  │
│  │  • Cập nhật checkpoint — cùng transaction với state            │  │
│  │  • Commit nguyên tử                                            │  │
│  └───────────────────────────┬────────────────────────────────────┘  │
└──────────────────────────────┼───────────────────────────────────────┘
                               │
                               ▼
┌──────────────────────────────────────────────────────────────────────┐
│  TẦNG 5 — STATE STORE (RocksDB per physical shard)                    │
│  ┌────────────────────────────────────────────────────────────────┐  │
│  │  • Column family riêng cho mỗi loại state                      │  │
│  │  • State cache in-process — giảm đọc đĩa                       │  │
│  │  • Checkpoint per-virtual-shard                                │  │
│  │  • WriteBatch nguyên tử qua WAL nội bộ                         │  │
│  └───────────────────────────┬────────────────────────────────────┘  │
└──────────────────────────────┼───────────────────────────────────────┘
                               │
                               ▼
┌──────────────────────────────────────────────────────────────────────┐
│  TẦNG 6 — REDUCERS                                                     │
│  ┌────────────────────────────────────────────────────────────────┐  │
│  │  • Chuyển chuỗi sự kiện thành trạng thái mới                   │  │
│  │  • Một reducer cho mỗi valueType                               │  │
│  │  • Idempotent — áp dụng nhiều lần cho cùng kết quả             │  │
│  └────────────────────────────────────────────────────────────────┘  │
└──────────────────────────────────────────────────────────────────────┘

┌──────────────────────────────────────────────────────────────────────┐
│  TẦNG 7 — PROJECTION (PostgreSQL read model)                          │
│  ┌────────────────────────────────────────────────────────────────┐  │
│  │  • Outbox buffer — tách write path khỏi read path              │  │
│  │  • Worker bất đồng bộ drain và UPSERT                          │  │
│  │  • Không nằm trong critical path                               │  │
│  └────────────────────────────────────────────────────────────────┘  │
└──────────────────────────────────────────────────────────────────────┘

┌──────────────────────────────────────────────────────────────────────┐
│  CROSS-CUTTING — OBSERVABILITY & RECOVERY                             │
│  • Metrics theo từng pha                                              │
│  • Health indicator cho WAL và checkpoint                             │
│  • Recovery replay từ checkpoint khi khởi động                        │
│  • Dead letter persist record lỗi để xử lý thủ công                   │
└──────────────────────────────────────────────────────────────────────┘
```

### 2.2. Nguyên tắc thiết kế

Ba nguyên tắc xuyên suốt kiến trúc:

**Nguyên tắc 1 — Log là nguồn sự thật duy nhất.** Mọi record được ghi vào Write-Ahead Log trước khi bất kỳ xử lý nào diễn ra. WAL là bản ghi có thẩm quyền cao nhất; mọi tầng phía sau có thể tái tạo trạng thái hoàn toàn từ WAL.

**Nguyên tắc 2 — Phân vùng theo instance.** Record của cùng một process instance luôn đi vào cùng một physical shard, đảm bảo thứ tự per-instance mà không cần khóa hay phối hợp giữa các shard.

**Nguyên tắc 3 — Idempotency ở tầng lưu trữ.** Mọi phép ghi xuống state store và read model đều idempotent. Dedup chỉ là tối ưu hiệu năng, không phải rào cản đúng đắn.

---

## 3. Tầng 1 — Ingest

### 3.1. Trách nhiệm

Tầng Ingest là điểm vào của luồng sự kiện. Nó chịu trách nhiệm:

- Xác thực tính toàn vẹn của batch đến từ Exporter
- Kiểm soát admission (chấp nhận hoặc từ chối dựa trên tải hệ thống)
- Chuyển đổi payload thành domain record
- Phân loại record theo physical shard đích

### 3.2. Giao thức

Hệ thống hỗ trợ hai giao thức song song:

**gRPC streaming.** Exporter mở một kênh HTTP/2 kéo dài, đẩy liên tục các batch và nhận receipt. Giao thức này loại bỏ chi phí bắt tay per-request, tận dụng multiplexing tự nhiên của HTTP/2, và cho phép server chủ động điều tiết nhịp độ.

**HTTP batch JSON.** Endpoint HTTP truyền thống với payload JSON và signature HMAC. Giao thức này giữ lại để đảm bảo tương thích với Exporter phiên bản cũ và đơn giản hóa việc tích hợp.

Cả hai giao thức cùng chia sẻ logic xử lý phía sau — sự khác biệt chỉ nằm ở tầng vận chuyển.

### 3.3. Chu trình xử lý request

```
┌────────────────────────────────────────────────────────────────┐
│                    INGEST REQUEST LIFECYCLE                     │
└────────────────────────────────────────────────────────────────┘

  ① Nhận payload
       │
       ▼
  ② Verify HMAC ─────────► invalid ─► từ chối (400)
       │
       ▼
  ③ Parse + phân loại valueType
       │
       ▼
  ④ Filter valueType không hỗ trợ ─► no-op
       │
       ▼
  ⑤ Backpressure check ──► vượt ngưỡng ─► từ chối (503)
       │
       ▼
  ⑥ Chuyển sang tầng WAL
       │
       ▼
  ⑦ Trả receipt (không chờ durable với chính sách batch)
```

### 3.4. Backpressure

Cơ chế điều áp dựa trên **số record đang trong hệ thống** (inflight records) — đã nhận từ Exporter nhưng chưa được checkpoint.

```
   Inflight Counter
   ─────────────────
   │               │
   │   0           │  ───► Trạng thái bình thường: nhận mọi batch
   │               │
   │   ───────     │
   │   Threshold   │  ───► Bắt đầu chú ý
   │   ───────     │
   │               │
   │   ───────     │
   │   Max         │  ───► Từ chối batch mới
   │   ───────     │
   └───────────────┘
```

Khi inflight vượt ngưỡng, Core trả về HTTP 503 hoặc gRPC rejection với enum `BACKPRESSURE`. Exporter framework của Zeebe tự động retry theo exponential backoff. Đây là giao thức chuẩn của HTTP/gRPC — không cần thỏa thuận đặc biệt giữa hai bên.

Hai chính sách được hỗ trợ:

- **Reject (mặc định):** từ chối ngay khi vượt ngưỡng — giữ latency thấp cho các request đang chạy.
- **Block:** chờ tối đa một khoảng thời gian để có slot — hữu ích khi tải có tính burst.

---

## 4. Tầng 2 — Durable Log

### 4.1. Vai trò

Write-Ahead Log là **trái tim của durability**. Mọi record đã được ACK với Exporter đều tồn tại trong WAL dưới dạng đã fsync hoặc sẽ được fsync trong chu kỳ group-commit tiếp theo. WAL là append-only — không có update, không có delete trừ khi segment hết hạn retention.

### 4.2. Phân mảnh theo physical shard

Điểm khác biệt cốt lõi so với mô hình WAL đơn: **mỗi physical shard sở hữu một WAL độc lập**, nằm trong thư mục con riêng. Điều này loại bỏ hoàn toàn contention trên lock ghi giữa các shard.

```
   WAL Directory
   ─────────────────────────────────────────────────────────

   wal/
     pShard-0/
       segment-0000000000000001.wal   [sealed]
       segment-0000000000000002.wal   [active]
     pShard-1/
       segment-0000000000000001.wal   [sealed]
       segment-0000000000000002.wal   [active]
     pShard-2/
       ...
     pShard-15/
       segment-0000000000000001.wal   [active]

   ─────────────────────────────────────────────────────────
```

Mỗi WAL phân mảnh vận hành độc lập về sequence, fsync, và retention. Sequence không còn đơn điệu toàn cục mà chỉ đơn điệu trong phạm vi một physical shard — điều này chấp nhận được vì checkpoint cũng được quản lý theo physical shard.

### 4.3. Cấu trúc segment

Mỗi WAL phân mảnh được chia thành các **segment file** có kích thước cố định. Khi segment hiện tại đầy, nó được đánh dấu "sealed" và một segment mới được mở.

```
   Segment lifecycle
   ────────────────────────────────────────────────────────

   segment-0000000000000001.wal  [sealed, 64 MB]  ──┐
   segment-0000000000000002.wal  [sealed, 64 MB]    │
   segment-0000000000000003.wal  [sealed, 64 MB]    │  read-only,
   segment-0000000000000004.wal  [sealed, 64 MB]    │  retention
   segment-0000000000000005.wal  [active, 23 MB]  ◄─┘  + active

   ────────────────────────────────────────────────────────
```

Mỗi segment là một file memory-mapped — hệ điều hành chịu trách nhiệm paging giữa RAM và đĩa. Lợi ích:

- **Zero-copy append**: ghi vào vùng nhớ đã map, không cần syscall write
- **Read không tốn RAM**: các segment cũ được OS evict khỏi page cache khi cần
- **Durability OS-level**: msync đảm bảo dữ liệu xuống stable storage

### 4.4. Sequence

Mỗi entry trong WAL phân mảnh được gán một **sequence** — số nguyên dương, đơn điệu tăng trong phạm vi shard, bắt đầu từ 1. Sequence này là:

- **Khóa checkpoint**: mỗi physical shard lưu sequence cuối cùng đã xử lý cho từng virtual shard
- **Khóa phục hồi**: khi restart, Core đọc checkpoint và replay từ sequence kế tiếp
- **Khóa định danh nội bộ**: record được tham chiếu trong toàn bộ pipeline qua sequence

### 4.5. Định dạng entry

Mỗi entry được mã hóa nhị phân với cấu trúc tự mô tả: magic number, version, sequence, timestamp, các key liên quan, độ dài payload, payload, và checksum CRC32. Magic number và version cho phép forward-compatibility; CRC32 phát hiện corruption vật lý.

### 4.6. Coalescing appender

Điểm tối ưu quan trọng: thay vì mỗi request ghi thẳng vào WAL, các request được **gom lại** qua một bộ đệm coalescing. Bộ đệm này có:

- Queue lock-free cho submission
- Một thread appender duy nhất drain queue
- Cửa sổ thời gian gom batch (window)
- Kích thước batch tối đa

```
   Coalescing cycle
   ────────────────────────────────────────────────────────

   t=0µs    request A submit ─┐
   t=50µs   request B submit ─┤
   t=120µs  request C submit ─┼──► queue
   t=180µs  request D submit ─┤
   t=200µs  window closes ────┘
            │
            ▼
            appender drain 4 request
            │
            ▼
            WAL append một lần duy nhất
            │
            ▼
            fan-out kết quả cho 4 future
   ────────────────────────────────────────────────────────
```

Cơ chế này biến N lần ghi WAL thành một lần ghi duy nhất khi tải cao. Ở tải thấp, chi phí thêm chỉ là vài chục micro-giây. Ở tải cao, throughput tăng theo cấp số nhân với số request được gom.

### 4.7. Group-commit fsync

`fsync` là syscall đắt đỏ — mỗi lần gọi mất vài mili-giây. Nếu gọi sau mỗi append, throughput bị chặn ở mức vài trăm record/giây. Giải pháp là **group-commit**:

```
   Group-commit cycle
   ────────────────────────────────────────────────────────

   t=0ms    append A ─┐
   t=1ms    append B ─┤
   t=2ms    append C ─┼──► buffer trong page cache
   t=3ms    append D ─┤
   t=4ms    append E ─┘
   t=5ms    fsync ────────► cả 5 record durable cùng lúc
            │
            ▼
            ACK cho cả 5 batch

   ────────────────────────────────────────────────────────
```

Với fsync interval ngắn, throughput tăng theo bậc độ lớn so với fsync-per-append.

### 4.8. Chính sách fsync

Ba chính sách có sẵn:

| Chính sách                  | Đặc điểm                                                                                     |
| ----------------------------- | ------------------------------------------------------------------------------------------------ |
| **always**              | Force sau mỗi append, latency cao, zero data loss, phù hợp môi trường tài chính          |
| **batch** (mặc định) | Group-commit theo chu kỳ, mất tối đa một chu kỳ dữ liệu khi máy mất điện đột ngột |
| **never**               | Không force, dùng cho test và benchmark                                                       |

Với chính sách `batch`, ACK trả về ngay sau khi entry nằm trong page cache của OS — không chờ fsync. Điều này giữ ingest latency rất thấp trong khi vẫn đảm bảo durability ở mức OS.

### 4.9. Recovery scan

Khi khởi động, một dịch vụ recovery quét toàn bộ segment của mỗi shard để:

- Liệt kê segment, sắp xếp theo segment ID
- Rebuild index in-memory (sequence → vị trí vật lý)
- Phát hiện và cắt bỏ tail bị corruption do crash giữa chừng
- Xác định sequence cuối cùng hợp lệ

Chiến lược là **prefix recovery**: chỉ giữ lại phần prefix liên tục của log. Khi gặp corruption, cắt về offset cuối cùng hợp lệ và xóa các segment sau đó.

### 4.10. Retention

Segment được xóa theo chính sách dựa trên checkpoint. Một segment chỉ bị xóa khi mọi record trong đó đã được checkpoint bởi tất cả các shard có liên quan, với một biên an toàn. Điều này đảm bảo không có record nào bị xóa trước khi được xử lý thành công.

---

## 5. Tầng 3 — Partition Router

### 5.1. Bài toán phân vùng

Có hai yêu cầu đối kháng:

- **Song song hóa**: nhiều record được xử lý đồng thời để đạt throughput cao
- **Bảo toàn thứ tự**: record của cùng một instance phải xử lý tuần tự

Giải pháp là **phân vùng theo instance** — chia không gian instance thành các shard rời nhau, mỗi shard xử lý tuần tự, các shard xử lý song song.

```
   Parallelism vs Ordering
   ────────────────────────────────────────────────────────

   Có phân vùng (sharded):

      Instance A ──┐
      Instance D ──┼──► Shard 0 ──► Actor 0 ──► ordered
      Instance G ──┘

      Instance B ──┐
      Instance E ──┼──► Shard 1 ──► Actor 1 ──► ordered
      Instance H ──┘

      Instance C ──┐
      Instance F ──┼──► Shard 2 ──► Actor 2 ──► ordered
      Instance I ──┘

   ────────────────────────────────────────────────────────
```

### 5.2. Virtual shard và Physical shard

Kiến trúc sử dụng **hai cấp shard**:

```
   Virtual shard (V = 1024)              Physical shard (P = 16)
   ────────────────────                  ────────────────────────

   vShard[0]    ────┐
   vShard[1]    ────┤
   vShard[2]    ────┼──► pShard[0] ──► Actor 0
   ...              │
   vShard[63]   ────┘

   vShard[64]   ────┐
   vShard[65]   ────┤
   vShard[66]   ────┼──► pShard[1] ──► Actor 1
   ...              │
   vShard[127]  ────┘

   ...

   vShard[960]  ────┐
   ...              ├──► pShard[15] ──► Actor 15
   vShard[1023] ────┘
```

**Virtual shard** là khe cắm cố định — số lượng không đổi trong suốt vòng đời hệ thống. Mỗi instance được hash vào đúng một virtual shard, và hash này không bao giờ thay đổi.

**Physical shard** là actor thật — số lượng có thể thay đổi runtime. Mỗi physical shard consume một tập virtual shard.

### 5.3. Lợi ích của cấu trúc hai cấp

Việc tách virtual shard khỏi physical shard giải quyết một vấn đề tinh tế: nếu chỉ có một cấp (hash thẳng vào physical), khi tăng số physical shard, hash function thay đổi, **toàn bộ instance phải chuyển shard** → vi phạm ordering. Với hai cấp, hash của instance vào virtual shard không đổi; chỉ có assignment virtual → physical thay đổi. Việc chuyển này được thực hiện qua một barrier ngắn, bảo toàn ordering.

```
   Resize từ P=4 lên P=8
   ────────────────────────────────────────────────────────

   Trước resize:
   vShard[0..255]   ──► pShard[0]
   vShard[256..511] ──► pShard[1]
   vShard[512..767] ──► pShard[2]
   vShard[768..1023]──► pShard[3]

   Sau resize (một số vShard di chuyển):
   vShard[0..127]   ──► pShard[0]
   vShard[128..255] ──► pShard[4]  ◄── di chuyển
   vShard[256..383] ──► pShard[1]
   vShard[384..511] ──► pShard[5]  ◄── di chuyển
   ...

   Ordering được giữ vì hash của instance vào virtual shard không đổi.
   ────────────────────────────────────────────────────────
```

### 5.4. Hàm băm

Kiến trúc sử dụng **Jump Consistent Hash** — thuật toán băm nhất quán của Lamping và Veach (Google). Đặc tính:

- Không cần ring hay virtual node
- Bộ nhớ hằng số
- Load balancing tốt (bucket size lệch dưới 1%)
- Khi tăng số bucket từ N lên N+1, chỉ khoảng 1/(N+1) key di chuyển

Đây là lựa chọn phù hợp cho hệ thống một-node vì vừa đơn giản vừa hiệu quả, đồng thời không đòi hỏi hạ tầng phối hợp như các thuật toán phân tán.

### 5.5. Khóa định tuyến

Record được route theo một khóa có tính chất **pure function của record** — không phụ thuộc trạng thái ngoài. Khóa ưu tiên là process instance key; fallback là record key; fallback cuối cùng là hash của định danh nội bộ.

Điều này đảm bảo mọi record của cùng một process instance — bất kể loại sự kiện — đều vào cùng một virtual shard. Đây là điều kiện tiên quyết để bảo toàn ordering per-instance.

### 5.6. Resize runtime

Số physical shard có thể thay đổi runtime qua admin API. Giao thức resize:

```
   Resize protocol
   ────────────────────────────────────────────────────────

   ① Acquire exclusive lock — chặn consumer đọc assignment
   ② Signal pause — mọi actor hoàn thành batch hiện tại rồi dừng
   ③ Chờ tất cả batch kết thúc (drain timeout)
   ④ Tính assignment mới qua Jump Consistent Hash
   ⑤ Di chuyển vShard giữa các pShard — chỉ swap reference
   ⑥ Signal resume — actor bắt đầu lại vòng lặp consume
   ⑦ Release lock

   Thời gian pause: xấp xỉ 1 batch.
   ────────────────────────────────────────────────────────
```

Trong suốt quá trình pause, không record nào được xử lý. Sau khi resume, mỗi virtual shard vẫn do đúng một physical shard consume — ordering per-vShard được giữ nguyên.

---

## 6. Tầng 4 — Batch Pipeline

### 6.1. Mô hình actor per shard

Mỗi physical shard được vận hành bởi **một actor duy nhất** — một virtual thread chạy vòng lặp consume. Actor này:

- Sở hữu một tập virtual shard cố định tại mỗi thời điểm
- Poll record từ các queue của virtual shard đó
- Gom thành micro-batch
- Reduce và commit
- Không chia sẻ state với actor khác

Mô hình này loại bỏ hoàn toàn lock contention giữa các shard. Mỗi actor chạy độc lập, không cần phối hợp với actor khác ngoại trừ những barrier ngắn khi resize.

### 6.2. Micro-batch — amortization chi phí

Mỗi transaction ghi xuống state store có chi phí cố định: chuẩn bị WriteBatch, ghi WAL nội bộ, cập nhật index. Chi phí này dao động từ vài chục đến vài trăm micro-giây. Nếu xử lý một record một transaction, throughput bị chặn ở mức rất thấp.

Giải pháp là **gom nhiều record vào một transaction**:

```
   Single-record processing
   ────────────────────────────────────────────────────────

   Record A ──► [transaction 1] ──► commit   ┐
   Record B ──► [transaction 2] ──► commit   │  Chi phí × N
   Record C ──► [transaction 3] ──► commit   │
   ...                                        ┘

   ────────────────────────────────────────────────────────

   Micro-batch processing
   ────────────────────────────────────────────────────────

                    ┌─ Record A ─┐
   Poll batch ──────┼─ Record B ─┼──► [single transaction] ──► commit
                    ├─ Record C ─┤
                    └─ ...       ┘

   Chi phí cố định chỉ trả một lần cho cả batch.
   ────────────────────────────────────────────────────────
```

### 6.3. Batch accumulation

Record được gom lại từ nhiều virtual shard thuộc cùng một physical shard:

```
   Batch accumulator (pShard 0)
   ────────────────────────────────────────────────────────

   vShard[0]  ──┐
   vShard[8]  ──┤
   vShard[16] ──┼──► drain không chờ ──┐
   ...        ──┤                     │
   vShard[248]──┘                     │
                                       ▼
                              ┌─────────────────┐
                              │  Batch buffer   │
                              │  size ≤ target  │
                              │  bytes ≤ max    │
                              └────────┬────────┘
                                       │
                              nếu chưa đầy batch,
                              chờ thêm linger
                                       │
                                       ▼
                              ┌─────────────────┐
                              │  Ready batch    │
                              └─────────────────┘
```

Hai chiến lược gom:

- **Fast path**: khi queue đã có sẵn record, drain ngay lập tức để lấp đầy batch
- **Linger path**: khi queue rỗng, chờ thêm một khoảng ngắn (linger time) để tích lũy thêm record trước khi xử lý

Tham số linger cân bằng giữa **latency** (chờ lâu → độ trễ cao) và **throughput** (chờ ngắn → batch nhỏ, chi phí cao).

### 6.4. Queue lock-free

Bộ đệm giữa ingest và actor là các **MPSC (multi-producer single-consumer) lock-free queue**. Nhiều thread ingest có thể offer đồng thời mà không tranh chấp; một actor duy nhất của shard poll.

Đặc tính:

- Offer không khóa — giảm latency submit xuống mức nano-giây
- Consumer có thể park khi queue rỗng — tiết kiệm CPU
- Capacity là lũy thừa của 2 — bitmask thay modulo
- Cache-line padded head/tail — tránh false sharing

### 6.5. Chu trình xử lý batch

```
   Batch lifecycle
   ────────────────────────────────────────────────────────

   ① Batch sẵn sàng từ accumulator
        │
        ▼
   ② Kiểm tra dedup theo lô
        │
        ▼
   ③ Phân loại: fresh cần reduce, còn lại chỉ checkpoint
        │
        ▼
   ④ ┌─────────────────────────────────────────────┐
      │  BEGIN WriteBatch                            │
      │                                             │
      │  ├─ Reduce từng record theo valueType       │
      │  ├─ Cập nhật state vào batch                │
      │  └─ Advance checkpoint per-vShard           │
      │                                             │
      │  COMMIT                                     │
      └─────────────────────────────────────────────┘
        │
        ▼
   ⑤ Mark dedup
        │
        ▼
   ⑥ Push vào projection outbox
        │
        ▼
   ⑦ Release backpressure slot
        │
        ▼
   ⑧ Batch hoàn thành
   ────────────────────────────────────────────────────────
```

Toàn bộ quá trình reduce và checkpoint nằm trong **một WriteBatch duy nhất** — tính nguyên tử được đảm bảo bởi RocksDB WAL nội bộ. Nếu commit fail, cả state và checkpoint cùng rollback.

### 6.6. Tối ưu dedup

Kiểm tra dedup sử dụng hai kỹ thuật:

**Batch lookup.** Thay vì N lệnh kiểm tra cho N record, gửi một lệnh lookup cho toàn bộ danh sách key. Round-trip giảm từ N xuống 1.

**Pipeline mark.** Thay vì N lệnh mark, gửi N lệnh trong một pipeline — server nhận tất cả, xử lý, trả về một lần.

Ngoài ra, dedup có **hai tầng cache**:

```
   Dedup cache hierarchy
   ────────────────────────────────────────────────────────

   Request dedup check
        │
        ▼
   ┌─────────────────┐
   │  L1: in-process │  ~85–90% hit
   │  (Caffeine)     │  latency ~200ns
   └────────┬────────┘
            │ miss
            ▼
   ┌─────────────────┐
   │  L2: distributed│  ~10–15% miss
   │  (Redis)        │  latency ~1–3ms
   └─────────────────┘
   ────────────────────────────────────────────────────────
```

Kết quả: hơn 85% dedup check không cần chạm Redis, giảm tải và round-trip đáng kể.

### 6.7. Failure handling

Khi một reducer throw exception, record đó được đẩy vào **dead letter** và không được đánh dấu thành công. Checkpoint sẽ dừng ngay trước sequence của record đó — đảm bảo rằng khi recovery, record sẽ được replay. Admin có thể sửa logic và replay từ dead letter, hoặc chờ recovery tự động sau khi bug được fix.

Batch fail ở tầng commit (khác với record-level failure) kích hoạt backoff động: actor chờ một khoảng tăng dần theo số lần fail liên tiếp, tránh busy-loop khi state store có sự cố tạm thời.

---

## 7. Tầng 5 — State Store

### 7.1. Vai trò

State store là nơi lưu **trạng thái đã reduce** của mọi entity trong hệ thống: process instance, job, variable, incident, user task. Đây là **write model** — phục vụ cho reducer tiếp theo và cho recovery.

State store không phục vụ query UI trực tiếp. Query UI đi qua read model (PostgreSQL) như mô tả ở tầng 7.

### 7.2. RocksDB per physical shard

Mỗi physical shard sở hữu một **RocksDB instance độc lập**, nằm trong thư mục riêng. RocksDB là một LSM-tree key-value store được tối ưu cho ghi:

- Write amplification thấp nhờ cấu trúc LSM
- Đọc nhanh nhờ bloom filter và block cache
- Nén tự động — LZ4 cho state lớn, không nén cho checkpoint nhỏ
- WAL nội bộ đảm bảo durability
- Snapshot và flush theo lô

Đặc tính quan trọng: RocksDB chạy **trong cùng process** với actor — không có network round-trip. Đây là yếu tố quyết định đưa latency ghi xuống micro-giây thay vì mili-giây.

### 7.3. Column family

State được chia thành các **column family** theo domain:

```
   Column families
   ────────────────────────────────────────────────────────

   ┌──────────────┬───────────────────────────────────────┐
   │  CF name     │  Nội dung                              │
   ├──────────────┼───────────────────────────────────────┤
   │  PROCESS_    │  State của process instance            │
   │  INSTANCE    │                                       │
   ├──────────────┼───────────────────────────────────────┤
   │  VARIABLE    │  Biến của process instance             │
   ├──────────────┼───────────────────────────────────────┤
   │  JOB         │  State của job                         │
   ├──────────────┼───────────────────────────────────────┤
   │  INCIDENT    │  State của incident                    │
   ├──────────────┼───────────────────────────────────────┤
   │  USER_TASK   │  State của user task                   │
   ├──────────────┼───────────────────────────────────────┤
   │  ELEMENT_    │  State của element instance            │
   │  INSTANCE    │                                       │
   ├──────────────┼───────────────────────────────────────┤
   │  CHECKPOINT  │  Checkpoint sequence per-vShard        │
   └──────────────┴───────────────────────────────────────┘
   ────────────────────────────────────────────────────────
```

Ưu điểm của việc tách column family:

- Scan độc lập (query list process instance không đọc job)
- Compaction policy riêng theo đặc tính dữ liệu
- Prefix bloom filter chính xác theo domain
- Checkpoint dùng compression policy khác (không nén vì nhỏ và ghi nhiều)

### 7.4. Định dạng khóa

Khóa là **8-byte big-endian long** — Zeebe key của entity. Định dạng cố định cho phép so sánh theo thứ tự lexicographic trùng với thứ tự số, hữu ích cho range scan.

Checkpoint dùng khóa **4-byte big-endian int** — virtual shard ID.

### 7.5. Định dạng giá trị

Giá trị được serialize thành JSON. Đây là lựa chọn cân bằng giữa:

- Khả năng đọc/debug thủ công
- Tương thích với Jackson có sẵn
- Kích thước chấp nhận được (JSON có overhead nhưng không đáng kể so với network round-trip đã loại bỏ)

### 7.6. State cache

Để giảm đọc RocksDB trong critical path, mỗi shard có một **in-process cache** (Caffeine) cho hot state:

- Bounded theo cả số entry và tổng byte
- TTL ngắn (mặc định 10 phút) — state ít được touch sẽ tự rời cache
- Write-through: khi reducer ghi state, cache được update đồng thời với WriteBatch
- Read-aside: khi reducer đọc state, cache được populate từ RocksDB nếu miss

Cache mang lại hai tác dụng:

- Giảm read latency từ ~30–80 µs xuống ~200 ns cho hot key
- Giảm tải đọc trên RocksDB — block cache tự nhiên sạch hơn

**Coherency** được đảm bảo qua cơ chế invalidate on failure: nếu batch commit fail, cache của shard bị xóa sạch. Lần sau reducer phải đọc lại từ RocksDB — chậm hơn nhưng đúng.

### 7.7. Atomic WriteBatch

Mọi thay đổi của một batch — state của nhiều record và checkpoint của nhiều vShard — được gom vào **một WriteBatch duy nhất** rồi commit. Đây là điểm thay thế transaction SQL: tính nguyên tử được RocksDB WAL nội bộ đảm bảo, với chi phí gần như bằng 0.

```
   Atomicity boundary
   ────────────────────────────────────────────────────────

   ┌───────────────────────────────────────────────────┐
   │  WriteBatch                                       │
   │                                                   │
   │   put(JOB,        key=123, value=...)             │
   │   put(JOB,        key=124, value=...)             │
   │   put(PROCESS_    key=1001, value=...)            │
   │    INSTANCE,                                      │
   │   put(CHECKPOINT, key=vShard-5, value=10001)      │
   │   put(CHECKPOINT, key=vShard-7, value=10002)      │
   │                                                   │
   └───────────────────────┬───────────────────────────┘
                           │
                           ▼
                    db.write(batch)
                           │
                           ▼
              ┌──────────────────────────┐
              │  All-or-nothing          │
              │  qua RocksDB WAL nội bộ  │
              └──────────────────────────┘
   ────────────────────────────────────────────────────────
```

### 7.8. Crash safety

RocksDB có WAL nội bộ với TTL cấu hình. Khi process crash, RocksDB tự replay WAL khi khởi động lại để khôi phục memtable chưa flush. Kết hợp với checkpoint per-vShard của pipeline, hệ thống đạt được hai tầng bảo vệ:

- **Tầng 1**: RocksDB WAL nội bộ đảm bảo state store tự phục hồi tới trạng thái commit cuối cùng
- **Tầng 2**: Pipeline checkpoint đảm bảo record trong WAL chưa xử lý sẽ được replay đúng vị trí

---

## 8. Tầng 6 — Reducers

### 8.1. Mô hình reducer

Mỗi loại valueType có một **reducer** — thành phần chuyển đổi một chuỗi sự kiện thành trạng thái mới của state store. Đây là mô hình event sourcing thu nhỏ: state không được mutate trực tiếp, mà được dẫn xuất từ luồng sự kiện.

```
   Reducer model
   ────────────────────────────────────────────────────────

   Sự kiện cho Process Instance:

      ELEMENT_ACTIVATED ──┐
      VARIABLE_UPDATED  ──┼──► Process Instance Reducer ──► State
      ELEMENT_COMPLETED ──┘

   Sự kiện cho Job:

      CREATED    ──┐
      ACTIVATED  ──┼──► Job Reducer ──► State
      COMPLETED  ──┤
      FAILED     ──┘

   Sự kiện cho Incident:

      CREATED  ──┐
      RESOLVED ──┼──► Incident Reducer ──► State
      ...      ──┘
   ────────────────────────────────────────────────────────
```

### 8.2. Đọc trước ghi

Reducer thực hiện **read-before-write** để check idempotency: đọc state hiện tại từ store (cache hoặc RocksDB), tính state mới, và chỉ ghi nếu state thực sự thay đổi.

Kỹ thuật này có hai tác dụng:

- **Idempotency tự nhiên** — record được replay cho cùng kết quả
- **Giảm write amplification** — không ghi thừa entry vào LSM tree, giảm compaction đáng kể

### 8.3. Immutable state

State được biểu diễn dưới dạng record bất biến. Mỗi sự kiện tạo ra một instance state mới từ instance cũ; không có mutation tại chỗ.

Đặc tính bất biến cho phép:

- So sánh `equals` để phát hiện thay đổi — cơ sở cho read-before-write
- Chia sẻ an toàn giữa các thread (không cần defensive copy)
- Serialization đơn giản, không có vòng lặp tham chiếu

### 8.4. Idempotency

Mỗi reducer phải thỏa mãn **idempotency**: áp dụng cùng một sự kiện nhiều lần cho cùng kết quả như áp dụng một lần.

```
   Idempotent reduce
   ────────────────────────────────────────────────────────

   Lần 1:
     state cũ = null
     state mới = reduce(null, COMPLETED)
     ghi (status = "completed", ...)

   Lần 2 (replay):
     state cũ = (status = "completed", ...)
     state mới = reduce(state cũ, COMPLETED)
     state mới.equals(state cũ) == true
     → KHÔNG ghi

   Kết quả cuối cùng giống nhau.
   ────────────────────────────────────────────────────────
```

### 8.5. Enrichment

Một số sự kiện không mang đủ thông tin để tự dựng state. Ví dụ: sự kiện RETRIES_UPDATED cho job chỉ có retry count, không có thông tin về process context. Reducer giải quyết bằng cách **enrich từ state cũ**: giữ nguyên các field không được cập nhật, chỉ thay đổi field mà sự kiện mang theo.

### 8.6. Xử lý sự kiện không xác định

Reducer bỏ qua các intent không nằm trong danh sách đã biết, ghi log debug. Điều này cho phép Zeebe thêm intent mới mà không phá vỡ pipeline — reducer cũ vẫn an toàn, chỉ không xử lý intent mới.

### 8.7. Reducer bất đồng bộ theo valueType

Các reducer chạy **trong cùng một physical shard** nhưng không có ràng buộc thứ tự với nhau. Ví dụ: một record JOB được reduce bởi JobReducer, một record PROCESS_INSTANCE được reduce bởi ProcessInstanceReducer. Hai reducer này không chia sẻ state — mỗi reducer chỉ đọc/ghi column family của mình.

Khi một entity cần thông tin từ entity khác (ví dụ: ProcessInstance cần biết job đã completed chưa), reducer đọc trực tiếp từ column family tương ứng trong cùng store.

---

## 9. Tầng 7 — Projection

### 9.1. Vai trò

PostgreSQL trong kiến trúc này đảm nhận vai trò **read model** — phục vụ query, dashboard, audit, phân tích. Nó **không nằm trong write path** của pipeline; record đã được persist vào RocksDB và WAL trước khi bất kỳ thao tác nào chạm tới PostgreSQL.

### 9.2. Outbox pattern

Sau khi batch commit thành công vào RocksDB, các record đã xử lý được đẩy vào **outbox** — một buffer trong bộ nhớ. Một worker bất đồng bộ drain outbox theo chu kỳ và ghi vào PostgreSQL.

```
   Write path vs Read path
   ────────────────────────────────────────────────────────

   Write path (critical):

     Ingest ──► WAL ──► Reduce ──► RocksDB ──► ACK
                          │
                          │
                          ▼
                    push outbox
                    (non-blocking)

   ────────────────────────────────────────────────────────

   Read path (asynchronous):

     Outbox ──► Projection Worker ──► UPSERT ──► PostgreSQL
     (drain theo batch, chu kỳ ngắn)                │
                                                    │
                                                    ▼
                                              UI query

   ────────────────────────────────────────────────────────
```

Sự tách biệt này mang lại:

- **Latency pipeline không phụ thuộc PostgreSQL** — DB chậm không ảnh hưởng write path
- **Projection lag chấp nhận được** — UI thấy dữ liệu trễ vài trăm mili-giây
- **Khả năng chịu lỗi** — nếu worker crash, outbox có thể được phục hồi từ state store khi cần

### 9.3. Bounded outbox

Outbox có capacity cố định. Khi đầy, push sẽ fail — nhưng điều này **không** được phép làm hỏng write path. Outbox chỉ là best-effort buffer; nếu đầy, log cảnh báo và tiếp tục. Projection sẽ trễ nhưng không mất dữ liệu vì state store vẫn là nguồn sự thật.

### 9.4. UPSERT idempotent

Projection writer sử dụng **UPSERT** (INSERT ... ON CONFLICT DO UPDATE) với khóa tự nhiên là Zeebe key. Tính idempotent đảm bảo:

- Worker có thể retry một batch nhiều lần mà không tạo duplicate
- Nếu worker crash giữa chừng, batch tiếp theo sẽ ghi đè chính xác

### 9.5. Schema read model

Read model bao gồm các bảng projection — một bảng cho mỗi loại entity chính:

- **job_projection** — state của job cho UI job list và detail
- **process_instance_projection** — state của process instance
- **incident_projection** — state của incident
- **user_task_projection** — state của user task

Mỗi bảng có index phục vụ các query phổ biến: theo environment + status, theo process instance, theo thời gian. Schema được tối ưu cho đọc, không cho ghi — vì mọi ghi đi qua UPSERT theo khóa chính.

### 9.6. Bảng metadata

PostgreSQL còn đảm nhận vai trò lưu trữ **metadata** không thuộc pipeline:

- Cấu hình hệ thống (environment, feature flags)
- Identity & access (user, role, team scope)
- Service registry (service, credential, topic)
- Dead letter table — record lỗi để admin xử lý thủ công

Những bảng này không nằm trong critical path và có thể backup/restore độc lập.

---

## 10. Cơ chế phục hồi

### 10.1. Checkpoint per-virtual-shard

Checkpoint là cơ chế ghi nhớ **vị trí đã xử lý thành công** trong WAL cho mỗi virtual shard. Được lưu trong column family CHECKPOINT của RocksDB, key = virtual shard ID, value = sequence cuối cùng đã xử lý liên tục.

```
   Checkpoint state (per shard)
   ────────────────────────────────────────────────────────

   ┌──────────────────┬───────────────────────┐
   │  virtual_shard   │  last_wal_sequence    │
   ├──────────────────┼───────────────────────┤
   │  0               │  15234                │
   │  1               │  15198                │
   │  2               │  15250                │
   │  ...             │  ...                  │
   └──────────────────┴───────────────────────┘

   Checkpoint advance theo contiguous:
   - Chỉ advance qua sequence liên tiếp
   - Dừng ngay khi gặp hole (record fail)
   - Đảm bảo không bỏ sót record nào
   ────────────────────────────────────────────────────────
```

Checkpoint được cập nhật **trong cùng WriteBatch** với việc reduce record. Điều này đảm bảo tính nguyên tử: hoặc cả reduce và checkpoint cùng commit, hoặc cả hai cùng rollback.

### 10.2. Contiguous checkpoint semantics

Điểm quan trọng: checkpoint chỉ advance qua các sequence **liên tiếp**. Nếu một record bị fail (đẩy vào dead letter), checkpoint dừng ngay trước sequence của nó. Hệ quả:

- Record fail không bị "bỏ qua" khỏi trách nhiệm
- Khi recovery, WAL replay sẽ gặp lại record đó
- Admin có thể sửa logic rồi replay từ dead letter, hoặc để recovery tự động sau khi bug được fix

### 10.3. Recovery on startup

```
   Recovery sequence
   ────────────────────────────────────────────────────────

   ① Ứng dụng khởi động
        │
        ▼
   ② Mở RocksDB cho từng shard
        │
        ▼
   ③ RocksDB replay WAL nội bộ (state store tự phục hồi)
        │
        ▼
   ④ WAL scan — đọc segment files của từng shard
        │
        ▼
   ⑤ Rebuild index: sequence → (segmentId, offset)
        │
        ▼
   ⑥ Phát hiện corruption (nếu có), trim tail
        │
        ▼
   ⑦ Đọc checkpoint từ RocksDB của tất cả shard
        │
        ▼
   ⑧ Tính lowest checkpoint toàn cục
        │
        ├──► WAL ≤ checkpoint: không cần replay
        │
        └──► WAL > checkpoint: có record chưa xử lý
                │
                ▼
             ⑨ Replay từ lowest checkpoint + 1
                │
                ▼
             ⑩ Route record vào virtual shard tương ứng
                │
                ▼
             ⑪ Áp dụng idempotent — không tạo duplicate
                │
                ▼
             ⑫ Resume xử lý bình thường
   ────────────────────────────────────────────────────────
```

### 10.4. Crash safety

Xét kịch bản crash giữa chừng:

```
   Crash mid-batch
   ────────────────────────────────────────────────────────

   Timeline:

   t0: BEGIN WriteBatch
   t1: reduce records 100..150
   t2: advance checkpoint → 150
   t3: crash ← TRƯỚC KHI COMMIT

   ────────────────────────────────────────────────────────

   Sau restart:

   - WriteBatch chưa commit → RocksDB rollback tự động
   - Checkpoint trong RocksDB vẫn là 99
   - WAL vẫn có record 100..150 (đã durable trước đó)
   - Replay từ 100 → dedup check → reduce lại (idempotent)
   - Kết quả cuối: state nhất quán, không mất mát, không trùng lặp
   ────────────────────────────────────────────────────────
```

### 10.5. Dead letter

Record không xử lý được (lỗi reducer, lỗi parse, lỗi DB tạm thời) được đưa vào **dead letter table** thay vì bị bỏ. Dead letter lưu giữ:

- Sequence gốc trong WAL
- Value type và intent
- Payload đầy đủ
- Lý do thất bại
- Số lần retry

Admin có thể xem dead letter, sửa lỗi logic, và replay sau khi fix — đảm bảo không có record nào bị bỏ rơi im lặng.

### 10.6. Cache invalidation on failure

Khi batch commit fail, cache của shard được xóa sạch. Đây là biện pháp phòng ngừa: reducer có thể đã ghi state mới vào cache trước khi batch commit, nhưng RocksDB đã rollback. Nếu không xóa cache, lần sau reducer đọc sẽ thấy state sai.

Cơ chế này đảm bảo **correctness over performance** — cache là optimization, không phải nguồn sự thật. Khi nghi ngờ, xóa cache và để nó tự phục hồi từ RocksDB.

---

## 11. Observability

### 11.1. Metrics theo pha

Hệ thống xuất các chỉ số chi tiết theo từng pha của pipeline:

**Ingest layer:**

- Số batch nhận từ Exporter
- Số record accepted / rejected
- Latency của ingest request

**Coalescer layer:**

- Thời gian submit vào coalescer queue
- Kích thước batch trung bình sau coalescing
- Độ sâu queue

**WAL layer:**

- Sequence cuối đã append
- Sequence cuối đã durable
- Khoảng cách giữa append và durable
- Số segment đang mở

**Partition layer:**

- Backlog mỗi virtual shard
- Số record đã xử lý mỗi physical shard
- Số batch failed mỗi physical shard

**Batch layer:**

- Kích thước batch (p50, p95, p99)
- Latency từng pha: dedup check, reduce, checkpoint, commit
- Tỉ lệ dedup hit (L1 và L2)

**State cache:**

- Hit ratio
- Số entry hiện tại
- Số eviction

**Reducer layer:**

- Latency theo valueType
- Số record đã reduce theo valueType

**Projection layer:**

- Kích thước outbox
- Số record đã project
- Số record project fail

**Backpressure:**

- Inflight records hiện tại
- Max inflight
- Số lần reject do backpressure

### 11.2. Health indicator

```
   Pipeline health
   ────────────────────────────────────────────────────────

   Component: zeebeExportPipeline

   Status: UP / DEGRADED / DOWN

   Chi tiết:
   ├─ wal.lastAppendedSequence:   15,234
   ├─ wal.lastDurableSequence:    15,230
   ├─ wal.durableLag:             4 records
   ├─ checkpoint.shardCount:      16
   ├─ checkpoint.maxLag:          12 records
   ├─ state.cache.hitRatio:       0.87
   └─ projection.outboxSize:      342

   ────────────────────────────────────────────────────────

   Ngưỡng:
   ├─ lag < 1,000 records:     UP
   ├─ 1,000 ≤ lag < 100,000:   DEGRADED
   └─ lag ≥ 100,000:           DOWN
   ────────────────────────────────────────────────────────
```

### 11.3. Traces

Mỗi batch sinh một trace với các span con:

```
   Trace: ingest + batch processing
   ────────────────────────────────────────────────────────

   [ingest-request]                       (parent)
    ├─ [verify-signature]
    ├─ [parse-records]
    ├─ [coalescer-submit]
    │   └─ [wal-append]
    │       └─ [fsync-group]
    └─ [vshard-enqueue]

   [batch-consume]                        (parent)
    ├─ [batch-accumulate]
    ├─ [dedup-check]
    │   ├─ [l1-lookup]
    │   └─ [l2-lookup]
    ├─ [reduce-group JOB]
    │   └─ [rocksdb-write-batch]
    ├─ [checkpoint-advance]
    └─ [outbox-push]
   ────────────────────────────────────────────────────────
```

Nhờ traces, có thể thấy chính xác pha nào đang chậm khi có sự cố về latency.

---

## 12. Mô hình đảm bảo

### 12.1. Bảng đối chiếu bất biến và cơ chế

| Bất biến                            | Cơ chế đảm bảo                                                                                                      |
| ------------------------------------- | ------------------------------------------------------------------------------------------------------------------------ |
| **I1** — Ordering per-instance | Routing theo process instance key vào virtual shard; mỗi virtual shard chỉ do một physical shard consume; queue FIFO |
| **I2** — Effectively-once      | Idempotent reduce (read-before-write + equals check) + dedup hai tầng + checkpoint contiguous                           |
| **I3** — Durability            | Ghi WAL trước khi ACK; group-commit fsync; RocksDB WAL nội bộ cho state store                                        |
| **I4** — Bounded memory        | Virtual shard queue có capacity cố định; state cache bounded theo size và weight; outbox bounded                    |
| **I5** — Backpressure          | Gate theo inflight; HTTP 503 hoặc gRPC BACKPRESSURE; Exporter tự retry                                                 |
| **I6** — Liveness              | Actor chạy liên tục; batch luôn hoàn thành trong thời gian hữu hạn; backoff khi shard có sự cố               |

### 12.2. Failure mode analysis

```
   Failure mode analysis
   ────────────────────────────────────────────────────────

   Failure                 │ Xử lý
   ────────────────────────┼────────────────────────────────
   Exporter gửi sai sig    │ Từ chối, không retry
   Exporter gửi sai schema │ Từ chối, log error
   Core quá tải            │ Backpressure reject, Exporter retry
   Core crash              │ Restart, replay từ checkpoint
   WAL corrupt             │ Trim tail, log warn, tiếp tục
   RocksDB failure         │ Batch fail, backoff, retry
   Redis down              │ Fallback tuần tự (degrade)
   PostgreSQL down         │ Projection lag, write path không ảnh hưởng
   Reducer throw           │ Dead letter, không chặn batch
   Cache stale             │ Invalidate on failure, đọc lại từ RocksDB
   ────────────────────────────────────────────────────────
```

---

## 13. Cân bằng tham số

### 13.1. Các tham số chính

| Tham số                  | Mặc định     | Ảnh hưởng                                            |
| ------------------------- | --------------- | ------------------------------------------------------- |
| Số virtual shard         | 1024            | Cố định; quyết định độ granularity của routing |
| Số physical shard        | 16              | Số actor song song; giới hạn bởi CPU                |
| Kích thước batch       | 200             | Số record mỗi transaction                             |
| Linger time               | 3 ms            | Thời gian chờ gom batch                               |
| Max batch bytes           | 256 KB          | Chặn trên kích thước batch                         |
| Coalesce window           | 200 µs         | Cửa sổ gom request vào WAL                           |
| Coalesce max batch        | 500             | Số record tối đa một lần ghi WAL                   |
| Fsync interval            | 5 ms            | Chu kỳ group-commit                                    |
| Max inflight records      | 50,000          | Ngưỡng backpressure                                   |
| Queue capacity per vShard | 10,000          | Số record chờ tối đa trong queue                    |
| State cache size          | 200,000 entries | Kích thước cache state                               |
| State cache weight        | 256 MB          | Tổng byte tối đa                                     |
| Projection poll interval  | 500 ms          | Chu kỳ drain outbox                                    |
| Retention WAL             | 72 giờ         | Thời gian giữ segment trước khi xóa                |

### 13.2. Tương tác giữa các tham số

```
   Interdependency
   ────────────────────────────────────────────────────────

   Physical shards ──► CPU cores
        │
        └──► P ≈ số core khả dụng là hợp lý cho CPU-bound
             (RocksDB là I/O bound nhưng reduce là CPU bound)

   Batch size ──► Memory
        │            │
        │            └──► Total memory = P × B × avg_record_size
        │
        └──► Latency
             │
             └──► B càng lớn, latency tích lũy càng cao

   Coalesce window ──► Throughput vs Latency trade-off
        │
        └──► Window càng lớn, càng nhiều request được gom,
             nhưng submit latency càng cao

   State cache size ──► Hit ratio
        │
        └──► Cache quá nhỏ → miss nhiều → đọc RocksDB nhiều
             Cache quá lớn → chiếm heap, GC pressure

   Linger time ──► Throughput vs Latency trade-off
        │
        └──► L càng lớn, batch càng đầy (throughput cao),
             nhưng latency tăng
   ────────────────────────────────────────────────────────
```

### 13.3. Kích thước khuyến nghị theo tải

| Mức tải               | Physical shards | Batch size | Cache size        |
| ----------------------- | --------------- | ---------- | ----------------- |
| Nhỏ (< 5k/s)           | 4               | 100        | 50,000 entries    |
| Trung bình (5k–30k/s) | 8               | 200        | 200,000 entries   |
| Lớn (30k–100k/s)      | 16              | 200        | 500,000 entries   |
| Rất lớn (> 100k/s)    | 32              | 300        | 1,000,000 entries |

---

## 14. Tổng kết

Kiến trúc Zeebe Export Ingestion Pipeline được thiết kế để đảm bảo sáu bất biến của một hệ thống stream processing nghiêm túc, đồng thời đạt được hiệu năng cao thông qua ba trụ cột kỹ thuật:

**Trụ cột 1 — Log là nguồn sự thật duy nhất.** Write-Ahead Log phân mảnh theo physical shard là điểm ghi đầu tiên của mọi record. Durability được đảm bảo qua group-commit fsync; recovery chính xác qua checkpoint per-virtual-shard; retention tự động theo checkpoint.

**Trụ cột 2 — Phân vùng hai cấp.** Virtual shard cố định bảo toàn ordering per-instance; physical shard động cho phép song song hóa và resize runtime. Jump Consistent Hash đảm bảo di chuyển tối thiểu khi thay đổi số physical shard.

**Trụ cột 3 — State store cục bộ.** RocksDB chạy trong cùng process với actor, loại bỏ network round-trip khỏi critical path. Atomic WriteBatch thay thế transaction SQL. State cache in-process tăng tốc đọc hot state. Reducer idempotent đảm bảo correctness mà không cần distributed transaction.

Hệ thống không phụ thuộc vào Kafka hoặc bất kỳ message broker ngoài nào — thay vào đó tái hiện các abstraction cốt lõi của message broker ở tầng ứng dụng, với chi phí vận hành thấp hơn và khả năng kiểm soát cao hơn.

Các đặc tính hiệu năng đạt được:

- **Ingest latency thấp** nhờ coalescing appender và không chờ fsync trong chính sách batch
- **Batch latency thấp** nhờ reduce trong một WriteBatch duy nhất và state cache
- **Throughput cao** nhờ lock-free queue, actor per shard, và phân mảnh ghi
- **Recovery nhanh** nhờ checkpoint per-virtual-shard và WAL phân mảnh
- **Khả năng mở rộng** nhờ resize runtime không vi phạm ordering

Kiến trúc này đáp ứng yêu cầu của một hệ thống observability cho quy trình nghiệp vụ quy mô lớn, sẵn sàng cho các nghiên cứu sâu hơn về process mining, phân tích hiệu năng, và tối ưu hóa vận hành.
