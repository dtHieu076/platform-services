
# Kiến trúc Zeebe Export Ingestion Pipeline

## Báo cáo kỹ thuật

---

## Tóm tắt

Báo cáo này trình bày kiến trúc của **Zeebe Export Ingestion Pipeline** — hệ thống tiếp nhận, lưu trữ và xử lý luồng sự kiện do Zeebe Exporter phát ra trong Workflow Platform. Kiến trúc được thiết kế để đảm bảo ba thuộc tính cốt lõi của một hệ thống stream processing: **durability** (bền vững), **ordering per-instance** (thứ tự theo từng instance), và **effectively-once semantics** (hiệu ứng đúng một lần) — đồng thời duy trì **bounded memory** (bộ nhớ có chặn) và khả năng **backpressure** (điều áp) dưới tải cao.

Kiến trúc được tổ chức thành năm tầng độc lập, mỗi tầng chịu trách nhiệm một khía cạnh riêng của bài toán, cho phép tiến hóa và tối ưu cục bộ mà không ảnh hưởng đến các tầng khác.

---

## 1. Đặt vấn đề

### 1.1. Bối cảnh

Trong Workflow Platform, mọi sự kiện phát sinh từ Zeebe — khởi động instance, kích hoạt element, hoàn thành job, mở incident, cập nhật biến, tạo user task — đều được Exporter đẩy về Core thông qua HTTP endpoint. Core có trách nhiệm chuyển các sự kiện này thành mô hình đọc (read model) lưu trong PostgreSQL, phục vụ cho:

- Màn hình giám sát vận hành theo thời gian thực
- Tra cứu lịch sử và audit
- Phân tích hiệu năng quy trình (process mining)
- Dashboard KPI và báo cáo

### 1.2. Các bất biến kiến trúc phải thỏa mãn

| Ký hiệu    | Bất biến            | Ý nghĩa nghiệp vụ                                                                                                |
| ------------ | --------------------- | -------------------------------------------------------------------------------------------------------------------- |
| **I1** | Ordering per-instance | Mọi sự kiện của cùng một process instance phải được áp dụng theo đúng thứ tự do Zeebe phát ra       |
| **I2** | Effectively-once      | Hiệu ứng của mỗi sự kiện được quan sát đúng một lần, kể cả khi Core restart hoặc mạng gián đoạn |
| **I3** | Durability            | Sự kiện đã được Core xác nhận phải tồn tại qua mọi sự cố crash                                        |
| **I4** | Bounded memory        | Bộ nhớ tiêu thụ có chặn trên, độc lập với tốc độ đầu vào                                            |
| **I5** | Backpressure          | Khi quá tải, Core từ chối tường minh thay vì bỏ rơi im lặng                                                |
| **I6** | Liveness              | Khi đầu vào dưới ngưỡng, mọi sự kiện được xử lý trong thời gian hữu hạn                            |

---

## 2. Kiến trúc tổng thể

### 2.1. Sơ đồ tầng

```
┌──────────────────────────────────────────────────────────────────────┐
│                     ZEEBE EXPORTER (external)                        │
│              HTTP POST /api/v1/ingest  với batch JSON                │
└──────────────────────────────┬───────────────────────────────────────┘
                               │ HMAC-SHA256 signature
                               ▼
┌──────────────────────────────────────────────────────────────────────┐
│  LAYER 1 — INGEST                                                     │
│  ┌────────────────────────────────────────────────────────────────┐  │
│  │  • Xác thực HMAC signature                                     │  │
│  │  • Kiểm tra backpressure gate                                  │  │
│  │  • Parse JSON batch thành domain record                        │  │
│  │  • Lọc theo valueType được hỗ trợ                              │  │
│  └───────────────────────────┬────────────────────────────────────┘  │
└──────────────────────────────┼───────────────────────────────────────┘
                               │
                               ▼
┌──────────────────────────────────────────────────────────────────────┐
│  LAYER 2 — DURABLE LOG (Write-Ahead Log)                              │
│  ┌────────────────────────────────────────────────────────────────┐  │
│  │  • Append-only segment files, memory-mapped                    │  │
│  │  • Gán sequence đơn điệu tăng cho mỗi entry                    │  │
│  │  • Group-commit fsync theo chu kỳ                              │  │
│  │  • HTTP ACK chỉ trả sau khi entry đã durable                   │  │
│  └───────────────────────────┬────────────────────────────────────┘  │
└──────────────────────────────┼───────────────────────────────────────┘
                               │
                               ▼
┌──────────────────────────────────────────────────────────────────────┐
│  LAYER 3 — PARTITION ROUTER                                           │
│  ┌────────────────────────────────────────────────────────────────┐  │
│  │  • Hash processInstanceKey → virtual shard                     │  │
│  │  • Map virtual shard → physical shard                          │  │
│  │  • Cân bằng tải, di chuyển tối thiểu khi resize                │  │
│  └───────────────────────────┬────────────────────────────────────┘  │
└──────────────────────────────┼───────────────────────────────────────┘
                               │
        ┌──────────────────────┼──────────────────────┐
        ▼                      ▼                      ▼
   ┌─────────┐            ┌─────────┐            ┌─────────┐
   │ Queue 0 │            │ Queue 1 │   ...      │ Queue N │
   └────┬────┘            └────┬────┘            └────┬────┘
        │                      │                      │
        ▼                      ▼                      ▼
┌──────────────────────────────────────────────────────────────────────┐
│  LAYER 4 — BATCH PIPELINE                                             │
│  ┌────────────────────────────────────────────────────────────────┐  │
│  │  • Gom record thành micro-batch                                │  │
│  │  • Kiểm tra dedup theo lô                                      │  │
│  │  • Áp dụng trong một transaction duy nhất                      │  │
│  │  • Cập nhật checkpoint sau commit                              │  │
│  └───────────────────────────┬────────────────────────────────────┘  │
└──────────────────────────────┼───────────────────────────────────────┘
                               │
                               ▼
┌──────────────────────────────────────────────────────────────────────┐
│  LAYER 5 — HANDLERS                                                   │
│  ┌────────────────────────────────────────────────────────────────┐  │
│  │  Reducer cho từng valueType:                                   │  │
│  │   • Process Instance Reducer                                   │  │
│  │   • Job Reducer                                                 │  │
│  │   • Incident Reducer                                            │  │
│  │   • User Task Reducer                                          │  │
│  └────────────────────────────────────────────────────────────────┘  │
└──────────────────────────────────────────────────────────────────────┘

┌──────────────────────────────────────────────────────────────────────┐
│  CROSS-CUTTING — OBSERVABILITY & RECOVERY                             │
│  • Metrics: throughput, latency, backlog, dedup hit ratio             │
│  • Health indicator: WAL lag, checkpoint lag                          │
│  • Recovery: replay từ checkpoint khi khởi động                       │
│  • Dead letter: persist record lỗi để replay thủ công                 │
└──────────────────────────────────────────────────────────────────────┘
```

### 2.2. Nguyên tắc thiết kế

Ba nguyên tắc xuyên suốt kiến trúc:

**Nguyên tắc 1 — Log là nguồn sự thật duy nhất.** Mọi record được ghi vào Write-Ahead Log trước khi bất kỳ xử lý nào diễn ra. WAL là bản ghi có thẩm quyền cao nhất; mọi tầng phía sau có thể tái tạo trạng thái hoàn toàn từ WAL.

**Nguyên tắc 2 — Phân vùng theo instance.** Record của cùng một process instance luôn đi vào cùng một physical shard, đảm bảo thứ tự per-instance mà không cần khóa hay phối hợp giữa các shard.

**Nguyên tắc 3 — Idempotency ở tầng lưu trữ.** Ghi xuống cơ sở dữ liệu phải idempotent (upsert theo khóa tự nhiên). Dedup chỉ là tối ưu hiệu năng, không phải rào cản đúng đắn.

---

## 3. Tầng Ingest

### 3.1. Trách nhiệm

Tầng Ingest là điểm vào duy nhất của luồng sự kiện. Nó chịu trách nhiệm:

- Xác thực tính toàn vẹn của batch đến từ Exporter
- Kiểm soát admission (chấp nhận hoặc từ chối dựa trên tải hệ thống)
- Chuyển đổi payload JSON thành domain record

### 3.2. Luồng xử lý

```
┌────────────────────────────────────────────────────────────────┐
│                    INGEST REQUEST LIFECYCLE                     │
└────────────────────────────────────────────────────────────────┘

  ① HTTP POST
       │
       ▼
  ② Verify HMAC ─────────► invalid ─► HTTP 400 (rejected)
       │
       ▼
  ③ Parse JSON ──────────► malformed ─► HTTP 500 (rejected)
       │
       ▼
  ④ Filter valueType ────► no match ─► HTTP 200 (no-op)
       │
       ▼
  ⑤ Backpressure check ──► over limit ─► HTTP 503 (retry later)
       │
       ▼
  ⑥ Hand off to Layer 2
       │
       ▼
  ⑦ Await durability
       │
       ▼
  ⑧ HTTP 200 (acknowledged)
```

### 3.3. Backpressure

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
   │   Max         │  ───► Từ chối batch mới (HTTP 503)
   │   ───────     │
   └───────────────┘
```

Khi inflight vượt ngưỡng, Core trả về **HTTP 503 Service Unavailable** kèm header `Retry-After`. Exporter framework của Zeebe tự động retry theo exponential backoff. Đây là giao thức chuẩn của HTTP — không cần thỏa thuận đặc biệt giữa hai bên.

---

## 4. Tầng Durable Log — Write-Ahead Log

### 4.1. Vai trò

Write-Ahead Log là **trái tim của durability**. Mọi record đã được ACK với Exporter đều tồn tại trong WAL dưới dạng đã fsync xuống đĩa. WAL là append-only — không có update, không có delete (trừ khi segment hết hạn retention).

### 4.2. Cấu trúc segment

WAL được chia thành các **segment file** có kích thước cố định (mặc định 64 MB). Khi segment hiện tại đầy, nó được đánh dấu "sealed" và một segment mới được mở.

```
   WAL Directory
   ─────────────────────────────────────────────────────────

   segment-0000000000000001.wal   [sealed, 64 MB]
   segment-0000000000000002.wal   [sealed, 64 MB]
   segment-0000000000000003.wal   [sealed, 64 MB]
   segment-0000000000000004.wal   [active, 23 MB]  ◄── current

   ─────────────────────────────────────────────────────────
```

Mỗi segment là một file memory-mapped — hệ điều hành chịu trách nhiệm paging giữa RAM và đĩa. Điều này mang lại hai lợi ích:

- **Zero-copy append**: ghi vào vùng nhớ đã map, không cần syscall write
- **Read không tốn RAM**: các segment cũ được OS evict khỏi page cache khi cần

### 4.3. Sequence — định danh duy nhất

Mỗi entry trong WAL được gán một **sequence** — số nguyên dương, đơn điệu tăng, bắt đầu từ 1. Sequence này là:

- **Khóa chính của checkpoint**: mỗi physical shard lưu sequence cuối cùng đã xử lý
- **Khóa phục hồi**: khi restart, Core đọc checkpoint và replay từ sequence kế tiếp
- **Khóa idempotency**: record replay sẽ được nhận diện thông qua sequence

```
   Sequence assignment
   ────────────────────────────────────────────────

   WAL entries:   seq=1001  seq=1002  seq=1003  seq=1004  ...
                     │         │         │         │
                     └─────────┴─────────┴─────────┘
                              │
                     Đơn điệu tăng toàn cục
                     Không tái sử dụng
                     Không nhảy cóc (trừ khi có corruption)
```

### 4.4. Group-commit fsync

`fsync` là syscall đắt đỏ — mỗi lần gọi mất vài mili-giây. Nếu gọi sau mỗi append, throughput bị chặn ở mức vài trăm record/giây. Giải pháp là **group-commit**:

```
   Group-commit cycle (5 ms)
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

Với fsync interval 5 ms, throughput tăng từ ~200 record/giây lên trên 10.000 record/giây — amortized cost giảm theo bậc độ lớn.

### 4.5. Chính sách fsync

Ba chính sách có sẵn, chọn theo profile môi trường:

| Chính sách  | Khi nào dùng                   | Đặc điểm                                                                       |
| ------------- | -------------------------------- | ---------------------------------------------------------------------------------- |
| `always`    | Môi trường tài chính, y tế | Force sau mỗi append, latency cao, không mất dữ liệu                          |
| `batch-Nms` | Mặc định, cân bằng          | Group-commit theo chu kỳ N ms, mất tối đa N ms dữ liệu khi crash đột ngột |
| `never`     | Test, benchmark                  | Không force, mất toàn bộ buffer khi crash                                      |

---

## 5. Tầng Partition Router

### 5.1. Bài toán phân vùng

Có hai yêu cầu đối kháng:

- **Song song hóa**: nhiều record được xử lý đồng thời để đạt throughput cao
- **Bảo toàn thứ tự**: record của cùng một instance phải xử lý tuần tự

Giải pháp là **phân vùng theo instance** — chia không gian instance thành các shard rời nhau, mỗi shard xử lý tuần tự, các shard xử lý song song.

```
   Parallelism vs Ordering
   ────────────────────────────────────────────────────────

   Không phân vùng (naive):

      Instance A records ──►  ┌─────┐
      Instance B records ──►  │Queue│ ──► Worker pool (N threads)
      Instance C records ──►  └─────┘     ▲
                                          │
                              Race condition, mất ordering

   ────────────────────────────────────────────────────────

   Có phân vùng (sharded):

      Instance A ──┐
      Instance D ──┼──► Shard 0 ──► Worker 0 ──► ordered
      Instance G ──┘

      Instance B ──┐
      Instance E ──┼──► Shard 1 ──► Worker 1 ──► ordered
      Instance H ──┘

      Instance C ──┐
      Instance F ──┼──► Shard 2 ──► Worker 2 ──► ordered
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
   vShard[2]    ────┼──► pShard[0] ──► Worker thread 0
   ...              │
   vShard[63]   ────┘

   vShard[64]   ────┐
   vShard[65]   ────┤
   vShard[66]   ────┼──► pShard[1] ──► Worker thread 1
   ...              │
   vShard[127]  ────┘

   ...

   vShard[960]  ────┐
   ...              ├──► pShard[15] ──► Worker thread 15
   vShard[1023] ────┘
```

**Virtual shard** là khe cắm cố định — số lượng không đổi trong suốt vòng đời hệ thống. Mỗi instance được hash vào đúng một virtual shard, và hash này không bao giờ thay đổi.

**Physical shard** là worker thật — số lượng có thể thay đổi runtime. Mỗi physical shard consume một tập virtual shard.

### 5.3. Lợi ích của cấu trúc hai cấp

Việc tách virtual shard khỏi physical shard giải quyết một vấn đề tinh tế:

- Nếu chỉ có một cấp (hash thẳng vào physical), khi tăng số physical shard từ P lên P', hash function thay đổi, **toàn bộ instance phải chuyển shard** → vi phạm ordering.
- Với hai cấp, hash của instance vào virtual shard không đổi. Chỉ có assignment virtual → physical thay đổi. Việc chuyển này có thể được thực hiện qua một barrier ngắn, bảo toàn ordering.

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

   Số instance chuyển shard ≈ 50%
   Ordering được giữ vì hash của instance vào virtual shard không đổi.
```

### 5.4. Hàm băm

Kiến trúc sử dụng **Jump Consistent Hash** — thuật toán băm nhất quán của Lamping và Veach (Google). Đặc tính:

- Không cần ring hay virtual node
- Bộ nhớ hằng số
- Load balancing tốt (bucket size lệch dưới 1%)
- Khi tăng số bucket từ N lên N+1, chỉ khoảng 1/(N+1) key di chuyển

Đây là lựa chọn phù hợp cho hệ thống một-node vì vừa đơn giản vừa hiệu quả, đồng thời không đòi hỏi hạ tầng phối hợp như các thuật toán phân tán.

---

## 6. Tầng Batch Pipeline

### 6.1. Micro-batch — amortization chi phí

Mỗi transaction cơ sở dữ liệu có chi phí cố định: mở connection, bắt đầu transaction, commit, đóng connection. Chi phí này dao động từ vài mili-giây đến vài chục mili-giây tùy tải. Nếu xử lý một record một transaction, throughput bị chặn ở mức rất thấp.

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
```

### 6.2. Batch accumulation

Record được gom lại từ nhiều virtual shard thuộc cùng một physical shard:

```
   Batch accumulator (P-shard 0)
   ────────────────────────────────────────────────────────

   vShard[0]  ──┐
   vShard[8]  ──┤
   vShard[16] ──┼──► drain không chờ ──┐
   ...        ──┤                     │
   vShard[248]──┘                     │
                                       ▼
                              ┌─────────────────┐
                              │  Batch buffer   │
                              │  size ≤ 100     │
                              │  bytes ≤ 256 KB │
                              └────────┬────────┘
                                       │
                              nếu chưa đầy batch,
                              chờ thêm linger (5 ms)
                                       │
                                       ▼
                              ┌─────────────────┐
                              │  Ready batch    │
                              └─────────────────┘
```

Có hai chiến lược gom:

- **Fast path**: khi có nhiều record sẵn trong queue, drain ngay lập tức để lấp đầy batch
- **Linger path**: khi queue tương đối rỗng, chờ thêm một khoảng ngắn (linger time) để tích lũy thêm record trước khi xử lý

Tham số linger cân bằng giữa **latency** (chờ lâu → độ trễ cao) và **throughput** (chờ ngắn → batch nhỏ, chi phí cao).

### 6.3. Chu trình xử lý batch

```
   Batch lifecycle
   ────────────────────────────────────────────────────────

   ① Batch sẵn sàng
        │
        ▼
   ② Batch dedup check (MGET Redis)
        │
        ▼
   ③ Lọc record mới (chưa xử lý)
        │
        ▼
   ④ Group theo valueType
        │
        ▼
   ⑤ ┌─────────────────────────────────────┐
      │  BEGIN TRANSACTION                   │
      │                                     │
      │  ├─ Áp dụng Process Instance group  │
      │  ├─ Áp dụng Job group               │
      │  ├─ Áp dụng Incident group          │
      │  ├─ Áp dụng User Task group         │
      │  └─ Cập nhật checkpoint              │
      │                                     │
      │  COMMIT                             │
      └─────────────────────────────────────┘
        │
        ▼
   ⑥ Mark dedup (pipeline SET) — sau commit
        │
        ▼
   ⑦ Release backpressure slot
        │
        ▼
   ⑧ Batch hoàn thành
```

### 6.4. Tối ưu dedup

Kiểm tra dedup sử dụng hai kỹ thuật:

**Batch MGET**: thay vì N lệnh GET cho N record, gửi một lệnh MGET cho toàn bộ danh sách key. Round-trip giảm từ N xuống 1.

**Pipeline SET**: thay vì N lệnh SET, gửi N lệnh trong một pipeline — server nhận tất cả, xử lý, trả về một lần. Round-trip giảm từ N xuống 1.

```
   Dedup round-trips cho batch 100 records
   ────────────────────────────────────────────────────────

   Tuần tự:
     GET #1 ──► GET #2 ──► ... ──► GET #100     (100 round-trips)
     SET #1 ──► SET #2 ──► ... ──► SET #100     (100 round-trips)
     Tổng: 200 round-trips

   ────────────────────────────────────────────────────────

   Batch:
     MGET [key1..key100]                        (1 round-trip)
     PIPELINE SET [key1..key100]                (1 round-trip)
     Tổng: 2 round-trips
```

---

## 7. Tầng Handlers — Reducers

### 7.1. Mô hình Reducer

Mỗi loại valueType có một **reducer** — thành phần chuyển đổi một chuỗi sự kiện thành trạng thái mới của read model. Đây là mô hình event sourcing thu nhỏ: state không được mutate trực tiếp, mà được dẫn xuất từ luồng sự kiện.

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
```

### 7.2. Idempotency

Mỗi reducer phải thỏa mãn **idempotency**: áp dụng cùng một sự kiện nhiều lần cho cùng kết quả như áp dụng một lần.

Điều này đạt được bằng cách sử dụng **upsert theo khóa tự nhiên** ở tầng lưu trữ. Ví dụ, cập nhật trạng thái job sử dụng `zeebe_job_key` làm khóa duy nhất — nếu record đã tồn tại, UPDATE; nếu chưa, INSERT.

```
   Idempotent upsert
   ────────────────────────────────────────────────────────

   Lần 1:
     UPSERT job (zeebe_job_key=123, status='completed')
     → INSERT (vì chưa tồn tại)

   Lần 2 (replay):
     UPSERT job (zeebe_job_key=123, status='completed')
     → UPDATE (vì đã tồn tại, giá trị không đổi)

   Kết quả cuối cùng giống nhau.
```

### 7.3. Xử lý theo batch

Mỗi reducer cung cấp hai entry point:

- **Xử lý đơn**: nhận một record, áp dụng, trả về.
- **Xử lý lô**: nhận danh sách record, áp dụng tuần tự.

Mặc định, xử lý lô được triển khai bằng cách gọi xử lý đơn cho từng record. Các reducer có thể override để tận dụng tối ưu hóa batch (ví dụ: JDBC batch insert, batch lookup).

```
   Batch handler dispatch
   ────────────────────────────────────────────────────────

   Batch gồm 100 records:

     ┌────────────────────────────────────────────┐
     │  Group theo valueType                       │
     │                                             │
     │  PROCESS_INSTANCE: 40 records               │
     │  JOB:              35 records               │
     │  INCIDENT:         20 records               │
     │  VARIABLE:          5 records               │
     └────────────────────────────────────────────┘
                        │
                        ▼
     ┌────────────────────────────────────────────┐
     │  Dispatch theo group:                       │
     │                                             │
     │  → Process Instance Reducer.handleBatch(40) │
     │  → Job Reducer.handleBatch(35)              │
     │  → Incident Reducer.handleBatch(20)         │
     │  → Variable Reducer.handleBatch(5)          │
     └────────────────────────────────────────────┘
```

---

## 8. Cơ chế phục hồi

### 8.1. Checkpoint

Checkpoint là cơ chế ghi nhớ **vị trí đã xử lý thành công** trong WAL cho mỗi physical shard. Checkpoint được lưu trong bảng `zeebe_export_checkpoints`, một hàng cho mỗi partition.

```
   Checkpoint state
   ────────────────────────────────────────────────────────

   ┌──────────────────────────────────────────────────┐
   │  zeebe_export_checkpoints                        │
   ├──────────────┬───────────────────┬───────────────┤
   │ partition_id │ last_wal_sequence │ last_processed│
   ├──────────────┼───────────────────┼───────────────┤
   │ 0            │ 15234             │ 12:45:32      │
   │ 1            │ 15198             │ 12:45:32      │
   │ 2            │ 15250             │ 12:45:32      │
   │ ...          │ ...               │ ...           │
   └──────────────┴───────────────────┴───────────────┘
```

Checkpoint được cập nhật **trong cùng transaction** với việc áp dụng record. Điều này đảm bảo tính nguyên tử: hoặc cả apply và checkpoint cùng commit, hoặc cả hai cùng rollback.

### 8.2. Khởi động và phục hồi

```
   Recovery on startup
   ────────────────────────────────────────────────────────

   ① Ứng dụng khởi động
        │
        ▼
   ② WAL scan — đọc tất cả segment files
        │
        ▼
   ③ Rebuild index: sequence → (segmentId, offset)
        │
        ▼
   ④ Phát hiện corruption (nếu có)
        │
        ▼
   ⑤ Trim tail bị corrupt — giữ prefix liên tục
        │
        ▼
   ⑥ Load checkpoint từ DB
        │
        ▼
   ⑦ So sánh: last WAL sequence vs last checkpoint sequence
        │
        ├──► Bằng nhau: không có gì để phục hồi
        │
        └──► WAL > checkpoint: có record chưa xử lý
                │
                ▼
             ⑧ Replay từ checkpoint + 1
                │
                ▼
             ⑨ Áp dụng idempotent — không tạo duplicate
                │
                ▼
             ⑩ Resume xử lý bình thường
```

### 8.3. Crash safety

Xét kịch bản crash giữa chừng:

```
   Crash mid-batch
   ────────────────────────────────────────────────────────

   Timeline:

   t0: BEGIN transaction
   t1: apply records 100..150
   t2: update checkpoint → 150
   t3: crash ←

   ────────────────────────────────────────────────────────

   Sau restart:

   - Transaction chưa commit → rollback tự động bởi DB
   - Checkpoint trong DB vẫn là 99
   - WAL vẫn có record 100..150 (đã durable trước đó)
   - Replay từ 100 → dedup check → apply lại (idempotent)
   - Kết quả cuối: state nhất quán, không mất mát, không trùng lặp
```

### 8.4. Dead letter

Record không xử lý được (do lỗi handler, lỗi parse, lỗi DB tạm thời) được đưa vào bảng dead letter thay vì bị bỏ. Dead letter lưu giữ:

- Sequence gốc trong WAL
- Value type và intent
- Payload đầy đủ
- Lý do thất bại
- Số lần retry

Admin có thể xem dead letter, sửa lỗi logic, và replay sau khi fix — đảm bảo không có record nào bị bỏ rơi im lặng.

---

## 9. Observability

### 9.1. Metrics chính

Hệ thống xuất các chỉ số sau qua Micrometer:

**Ingest layer:**

- Số batch nhận từ Exporter
- Số record accepted / rejected
- Latency của một ingest request

**WAL layer:**

- Sequence cuối đã append
- Sequence cuối đã durable
- Khoảng cách giữa appended và durable (lag)
- Số segment đang mở

**Partition layer:**

- Backlog mỗi virtual shard
- Số record đã xử lý mỗi physical shard
- Số batch failed mỗi physical shard

**Batch layer:**

- Kích thước batch (phân vị p50, p95, p99)
- Latency của một batch
- Tỉ lệ dedup hit

**Handler layer:**

- Latency theo valueType
- Số record đã apply theo valueType

**Backpressure:**

- Inflight records hiện tại
- Max inflight
- Số lần reject do backpressure

### 9.2. Health indicator

```
   Pipeline health
   ────────────────────────────────────────────────────────

   Component: zeebeExportPipeline

   Status: UP / DEGRADED / DOWN

   Chi tiết:
   ├─ wal.lastAppendedSequence:      15,234
   ├─ wal.lastDurableSequence:       15,230
   ├─ wal.durableLag:                4 records
   ├─ checkpoint.partitionCount:     16
   └─ checkpoint.maxLag:             12 records

   ────────────────────────────────────────────────────────

   Ngưỡng:
   ├─ lag < 1,000 records:     UP
   ├─ 1,000 ≤ lag < 100,000:   DEGRADED
   └─ lag ≥ 100,000:           DOWN
```

### 9.3. Traces

Mỗi batch sinh một trace với các span con:

```
   Trace: batch processing
   ────────────────────────────────────────────────────────

   [ingest-batch]                          (parent)
    ├─ [verify-signature]
    ├─ [parse-records]
    ├─ [wal-append]
    ├─ [await-durable]
    └─ [route-partition]

   [consume-batch]                         (parent)
    ├─ [dedup-check]
    ├─ [handler-dispatch valueType=JOB]
    ├─ [db-upsert-batch]
    └─ [checkpoint-update]
```

Nhờ traces, có thể thấy chính xác phase nào đang chậm khi có sự cố về latency.

---

## 10. Mô hình đảm bảo

### 10.1. Bảng đối chiếu bất biến và cơ chế

| Bất biến                            | Cơ chế đảm bảo                                                                                        |
| ------------------------------------- | ---------------------------------------------------------------------------------------------------------- |
| **I1** — Ordering per-instance | Routing theo processInstanceKey vào virtual shard; mỗi virtual shard chỉ do một physical shard consume |
| **I2** — Effectively-once      | Idempotent upsert ở DB + dedup barrier tại Redis; dedup là tối ưu, idempotency là đảm bảo         |
| **I3** — Durability            | Ghi WAL trước khi ACK; group-commit fsync                                                                |
| **I4** — Bounded memory        | Virtual shard có queue capacity cố định; backpressure chặn khi đầy                                  |
| **I5** — Backpressure          | Backpressure gate theo inflight; HTTP 503 với Retry-After                                                 |
| **I6** — Liveness              | Worker chạy liên tục, không có deadlock; batch luôn hoàn thành trong thời gian hữu hạn          |

### 10.2. Failure modes và xử lý

```
   Failure mode analysis
   ────────────────────────────────────────────────────────

   Failure                 │ Xử lý
   ─────────────────────────┼────────────────────────────────
   Exporter gửi sai sig    │ HTTP 400, không retry
   Exporter gửi sai schema │ HTTP 500, log error, không retry
   Core quá tải            │ HTTP 503, Exporter retry
   Core crash              │ Restart, replay từ checkpoint
   WAL corrupt             │ Trim tail, log warn, tiếp tục
   Redis down              │ Fallback tuần tự (degrade)
   Postgres down           │ Batch fail, retry với backoff
   Handler throw           │ Dead letter, không chặn batch
   ────────────────────────────────────────────────────────
```

---

## 11. Cân bằng tham số

### 11.1. Các tham số chính

| Tham số             | Mặc định | Ảnh hưởng                                              |
| -------------------- | ----------- | --------------------------------------------------------- |
| Số virtual shard    | 1024        | Cố định; quyết định độ granularity của routing   |
| Số physical shard   | 16          | Số worker song song; cần ≤ số connection pool của DB |
| Kích thước batch  | 100         | Số record mỗi transaction                               |
| Linger time          | 5 ms        | Thời gian chờ gom batch                                 |
| Max batch bytes      | 256 KB      | Chặn trên kích thước batch                           |
| Fsync interval       | 5 ms        | Chu kỳ group-commit                                      |
| Max inflight records | 50,000      | Ngưỡng backpressure                                     |
| Retention WAL        | 72 giờ     | Thời gian giữ segment trước khi xóa                  |

### 11.2. Tương tác giữa các tham số

```
   Interdependency
   ────────────────────────────────────────────────────────

   Physical shards ──► DB connections
        │                    │
        │                    └──► Nếu P > DB pool, worker chờ connection
        │
        └──► CPU cores
             │
             └──► P ≈ 2 × CPU cores là hợp lý cho I/O bound

   Batch size ──► Memory
        │            │
        │            └──► Total memory = P × B × avg_record_size
        │
        └──► Latency
             │
             └──► B càng lớn, latency tích lũy càng cao

   Linger time ──► Throughput vs Latency trade-off
        │
        └──► L càng lớn, batch càng đầy (throughput cao), nhưng latency tăng
```

---

## 12. Tổng kết

Kiến trúc Zeebe Export Ingestion Pipeline được thiết kế để đảm bảo sáu bất biến của một hệ thống stream processing nghiêm túc, đồng thời giữ được tính đơn giản trong vận hành và khả năng tiến hóa cục bộ.

Ba trụ cột:

- **Write-Ahead Log** đảm bảo durability và là nguồn sự thật duy nhất, cho phép recovery chính xác sau mọi sự cố
- **Phân vùng hai cấp** cho phép song song hóa mà không vi phạm ordering per-instance, đồng thời cho phép thay đổi mức song song runtime
- **Idempotency + dedup** đảm bảo effectively-once mà không cần giao thức phân tán phức tạp

Hệ thống không phụ thuộc vào Kafka hoặc bất kỳ message broker ngoài nào — thay vào đó tái hiện các abstraction cốt lõi của message broker ở tầng ứng dụng, với chi phí vận hành thấp hơn và khả năng kiểm soát cao hơn.

Kiến trúc này đáp ứng yêu cầu của một hệ thống observability cho quy trình nghiệp vụ quy mô lớn, sẵn sàng cho các nghiên cứu sâu hơn về process mining, phân tích hiệu năng, và tối ưu hóa vận hành.
