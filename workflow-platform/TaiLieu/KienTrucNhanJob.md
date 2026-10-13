# Đề xuất giải pháp & Định hình tư tưởng nghiệp vụ

## 🎯 Phần 1: Tư tưởng nghiệp vụ cốt lõi (Business Philosophy)

Trước khi đi vào giải pháp kỹ thuật, cần định hình **8 nguyên tắc** làm kim chỉ nam cho toàn bộ thiết kế job receiving:

### Nguyên tắc 1: "Zero Silent Drop" — Không bao giờ bỏ rơi job im lặng

> **Mọi job nhận từ Zeebe phải có 1 trong 3 kết cục: dispatched, queued, hoặc failed-explicit.**

Hiện tại `TopicStream.onJob()` đang `return` im lặng → job rơi vào "limbo" 5 phút. Đây là **anti-pattern**. Nếu không dispatch được ngay, phải đưa vào queue hoặc fail explicit để Zeebe biết mà redeliver.

### Nguyên tắc 2: "Bounded Everything" — Mọi buffer phải có giới hạn

> **Không có unbounded queue. Khi đầy → backpressure, không phải drop.**

Queue không giới hạn = OOM khi traffic tăng đột biến. Nhưng queue có giới hạn phải có cơ chế xử lý khi đầy: chặn upstream (Zeebe) thay vì drop.

### Nguyên tắc 3: "Lock is Lease, not Ownership" — Lock là hợp đồng thuê ngắn hạn

> **Lock 5 phút không có nghĩa là "yên tâm 5 phút". Phải renew trước khi hết hạn.**

Job nằm trong queue phải được **extend lock định kỳ** để không bị Zeebe thu hồi. Chỉ release lock khi đã gửi xuống SDK hoặc fail explicit.

### Nguyên tắc 4: "Push What You Pull" — Capacity phải do worker báo

> **Core không đoán capacity. SDK phải báo `availableSlots` chủ động.**

Capacity của SDK có thể thay đổi theo thời gian (thread pool, memory). Core phải reactive theo tín hiệu từ SDK, không dùng hằng số cứng (`DEFAULT_MAX_JOBS = 10`).

### Nguyên tắc 5: "Least-Loaded First" — Phân phối công bằng

> **Job luôn đi tới session ít việc nhất, tránh 1 worker bị dồn trong khi worker khác rảnh.**

Đã có trong `selectForDispatch()` nhưng cần mở rộng: khi 1 session full, không drop mà chờ session khác có slot.

### Nguyên tắc 6: "Fast Path cho Common Case" — Đường nhanh cho case phổ biến

> **95% trường hợp: có slot → dispatch ngay. Chỉ 5% phức tạp mới vào queue.**

Không được hy sinh performance của fast path để phục vụ slow path. Queue chỉ là fallback.

### Nguyên tắc 7: "Observable at Every Step" — Mỗi job có trace

> **Từ Zeebe → Core → SDK → reply, mọi bước đều phải có metric/log để debug.**

Không có observability = mù khi production có sự cố.

### Nguyên tắc 8: "Throughput = f(Capacity, Latency, Queue Depth)"

> **Throughput tối đa khi: capacity khớp với workload, dispatch latency thấp, queue depth = 0.**

Nếu queue depth > 0 liên tục → capacity không đủ. Nếu queue depth = 0 nhưng latency cao → lock timeout quá dài.

---

## 🏗️ Phần 2: Kiến trúc mục tiêu

```
┌─────────────────────────────────────────────────────────────────────┐
│  ZEEBE BROKER                                                       │
│  Stream push với buffer = TỔNG CAPACITY THỰC (không + slack)       │
└──────────────────────────┬──────────────────────────────────────────┘
                           │ gRPC server-stream
                           ▼
┌─────────────────────────────────────────────────────────────────────┐
│  ZeebeJobStreamAdapter.consumer()                                   │
│  → Không block, đẩy job vào IngestBuffer ngay                       │
└──────────────────────────┬──────────────────────────────────────────┘
                           │
                           ▼
┌─────────────────────────────────────────────────────────────────────┐
│  PendingJobQueue (NEW - per topic, bounded)                         │
│  ┌─────────────────────────────────────────────────────────────┐    │
│  │  • Bounded size (configurable, VD: 10,000)                  │    │
│  │  • LockExtender: renew lock mỗi 60s cho job trong queue     │    │
│  │  • Backpressure: khi đầy → throttle Zeebe stream            │    │
│  └─────────────────────────────────────────────────────────────┘    │
└──────────────────────────┬──────────────────────────────────────────┘
                           │
                           ▼
┌─────────────────────────────────────────────────────────────────────┐
│  JobDispatcher (NEW - trigger event-driven)                         │
│  • onJobFinished() → trigger dispatch ngay                          │
│  • onJobArrived() → dispatch ngay nếu có slot                       │
│  • Không batch, không poll                                          │
└──────────────────────────┬──────────────────────────────────────────┘
                           │
                           ▼
┌─────────────────────────────────────────────────────────────────────┐
│  WorkerSessionRegistry.selectForDispatch()                          │
│  • Least-loaded session có slot                                     │
│  • Nếu không có → job ở lại queue                                   │
└──────────────────────────┬──────────────────────────────────────────┘
                           │
                           ▼
┌─────────────────────────────────────────────────────────────────────┐
│  WorkerSession.tryAcceptJob() → WebSocket send → SDK                │
└─────────────────────────────────────────────────────────────────────┘
```

---

## 🎯 Phần 3: Tóm tắt tư tưởng nghiệp vụ hoàn chỉnh

### Công thức Throughput tối đa

```
Throughput = min(Worker_Capacity, Zeebe_Push_Rate, Core_Dispatch_Rate)

Trong đó:
  Worker_Capacity    = Σ(maxJobsActive) của tất cả session
  Zeebe_Push_Rate    = f(buffer_size, network_latency)
  Core_Dispatch_Rate = f(thread_pool, queue_processing_speed)
```

### Để tối đa hóa:

1. **Worker_Capacity**: SDK báo `maxJobsActive` chính xác, Core không giới hạn cứng.
2. **Zeebe_Push_Rate**: Buffer = capacity thực + slack nhỏ, không over-push.
3. **Core_Dispatch_Rate**: Fast path cho common case, queue cho slow path, event-driven trigger.

### Nguyên tắc vàng

> **"Core không bao giờ nói KHÔNG với job. Core chỉ nói ĐƯỢC (dispatch ngay) hoặc CHỜ (queue)."**

> **"Mọi job trong hệ thống phải có đường đi rõ ràng: Zeebe → Core → SDK → reply. Không có nhánh 'return im lặng'."**

> **"Capacity là hợp đồng giữa Core và SDK, không phải con số cứng trong code."**

> **"Lock là lease. Phải renew khi job chưa được xử lý."**

> **"Observability là điều kiện tiên quyết cho throughput — không đo được thì không tối ưu được."**

---

## 📌 Kết luận

Để xử lý nhiều job với tốc độ tối đa, cần chuyển từ mô hình **"drop when full"** sang **"queue + backpressure + lock management"**. Cụ thể:

1. **Không bao giờ drop** — queue hoặc fail explicit.
2. **Buffer khớp capacity** — không over-push.
3. **Event-driven dispatch** — không chờ, không poll.
4. **Lock renewal** — không để lock expire.
5. **Capacity từ SDK** — không hard-code.
6. **Metrics đầy đủ** — biết mình đang ở đâu.

Với kiến trúc này, Core có thể xử lý **hàng nghìn job/giây** mà không rớt job nào, miễn là worker SDK báo capacity chính xác và Core queue có đủ chỗ.
