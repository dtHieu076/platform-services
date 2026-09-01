
1. Mô hình xử lý của RedisRateLimitAdapter

```
┌─────────────────────────────────────────────────────────────────┐
│                        Bắt đầu evaluate()                       │
└───────────────────────────────┬─────────────────────────────────┘
                                │
                                ▼
┌─────────────────────────────────────────────────────────────────┐
│ 1. Validate input:                                              │
│    - key  → RedisRateLimitKey.of(key)  (thêm namespace)         │
│    - limit → requireLimit(limit)        (phải > 0)              │
│    - window → requireWindow(window)     (Duration dương)         │
│    - windowMillis = positiveMillis(window)                      │
└───────────────────────────────┬─────────────────────────────────┘
                                │
                                ▼
┌─────────────────────────────────────────────────────────────────┐
│ 2. Thực thi Lua script (nguyên tử trên Redis):                  │
│    KEYS[1] = redisKey, ARGV[1] = windowMillis                   │
│                                                                 │
│    +-------------------------+                                   │
│    │  local count = INCR     │  ← tăng count lên 1              │
│    │  if count == 1 then     │                                   │
│    │     PEXPIRE key, ttl    │  ← lần đầu, đặt TTL              │
│    │  end                    │                                   │
│    │  local ttl = PTTL key   │  ← lấy TTL còn lại (ms)          │
│    │  return {count, ttl}    │                                   │
│    +-------------------------+                                   │
└───────────────────────────────┬─────────────────────────────────┘
                                │
                                ▼
┌─────────────────────────────────────────────────────────────────┐
│ 3. Kiểm tra kết quả script:                                     │
│    - result phải có ≥ 2 phần tử                                  │
│    - TTL < 0 → ném IllegalStateException                        │
│    - Đọc count, ttlMillis từ result                             │
└───────────────────────────────┬─────────────────────────────────┘
                                │
                                ▼
┌─────────────────────────────────────────────────────────────────┐
│ 4. Tính resetAt = now + ttlMillis                               │
│    (chuyển TTL tương đối thành thời điểm tuyệt đối)              │
└───────────────────────────────┬─────────────────────────────────┘
                                │
                                ▼
                         ┌──────┴──────┐
                         │ count <=    │
                         │ requiredLimit?│
                         └──────┬──────┘
                         Có    │     Không
                ┌──────────────▼──┐  ┌─────────────────────────────┐
                │ 5. ALLOWED      │  │ 6. DENIED                   │
                │ remaining =     │  │ retryAfter = ttlMillis      │
                │ limit - count   │  │ (thời gian chờ đến hết TTL) │
                │ (≥ 0)           │  │                             │
                └─────────────────┘  └─────────────────────────────┘
```

### Giải thích ngắn gọn từng bước:

1. **Validate input**

   - Chuyển `key` thành Redis key có namespace để tránh xung đột.
   - Kiểm tra `limit` và `window` hợp lệ.
   - Chuyển `window` sang millisecond (phải ≥ 1 ms).
2. **Thực thi Lua script**

   - Script chạy nguyên tử trên Redis:
     - `INCR` tăng count lên 1.
     - Nếu đây là lần đầu (`count == 1`), đặt TTL cho key bằng `windowMillis`.
     - `PTTL` lấy TTL còn lại (ms).
   - Trả về mảng `[count, ttl]`.
   - Việc dùng Lua đảm bảo không có race condition giữa các request cùng key.
3. **Kiểm tra kết quả**

   - Đảm bảo script trả về đầy đủ dữ liệu.
   - TTL âm (ví dụ key không tồn tại) được coi là lỗi.
4. **Tính resetAt**

   - `resetAt = now + ttlMillis`: thời điểm key hết hạn (khi window kết thúc).
   - Dùng `clock` để test dễ dàng.
5. **Ra quyết định ALLOWED**

   - Khi `count ≤ limit`: còn `remaining = limit - count` lượt.
   - Trả về `RateLimitDecision.allowed(...)`.
6. **Ra quyết định DENIED**

   - Khi `count > limit`: từ chối.
   - `retryAfter = ttlMillis` (ms còn lại của window hiện tại).
   - Trả về `RateLimitDecision.denied(...)`.

Sơ đồ trên thể hiện đầy đủ luồng xử lý của adapter, nhấn mạnh tính nguyên tử của Lua script và cách chuyển đổi giữa TTL tương đối và thời điểm reset tuyệt đối.
