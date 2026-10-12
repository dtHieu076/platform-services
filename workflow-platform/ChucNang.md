
Dưới đây là cách phân loại theo hướng:

- **Chức năng căn bản**: tối thiểu để actor chính hoàn thành mục tiêu nghiệp vụ của nhóm đó.
- **Chức năng bổ trợ**: mở rộng, vòng đời nâng cao, tìm kiếm/lọc, bulk, audit, cấu hình, tiện ích vận hành, tích hợp nâng cao.

Một số chức năng có thể xếp ở ranh giới giữa căn bản/bổ trợ tùy góc nhìn sản phẩm; bảng dưới đây ưu tiên góc nhìn “vận hành tối thiểu”.

---

## 1. EP-001 — Quản lý Process Definition

| Loại               | Chức năng                                                                                                                                                                                                                                                                                                      |
| ------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Căn bản** | US-001 Triển khai BPMN mớiUS-002 Xem danh sách process definitionUS-003 Xem chi tiết process definitionUS-004 Triển khai phiên bản mớiUS-009 Kiểm tra hợp lệ BPMN trước khi triển khai                                                                                                             |
| **Bổ trợ**  | US-005 Tạm dừng quy trìnhUS-006 So sánh diff BPMNUS-007 Archive / soft deleteUS-008 Thay đổi team quản lýUS-010 Cập nhật metadata & tagsUS-011 Di trú instance sang phiên bản mớiUS-012 Kích hoạt lại quy trìnhUS-013 Phân tích topic ảnh hưởngUS-014 Khôi phục quy trình đã archive |

---

## 2. EP-002 — Quản lý Process Instance

| Loại               | Chức năng                                                                                                                                                                                                                                                    |
| ------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Căn bản** | US-015 Khởi tạo process instanceUS-016 Xem danh sách process instanceUS-017 Xem chi tiết process instanceUS-019 Hủy / terminate instance                                                                                                                  |
| **Bổ trợ**  | US-018 Suspend / Resume instanceUS-020 Bulk terminate theo filterUS-021 Xem lịch sử thực thi đầy đủUS-022 Sửa biến instanceUS-023 Di chuyển token thủ côngUS-024 Xuất / xem diagram BPMN kèm token overlayUS-025 Auto refresh chi tiết instance |

---

## 3. EP-003 — Quản lý Job & Incident

| Loại               | Chức năng                                                                                                                                  |
| ------------------- | -------------------------------------------------------------------------------------------------------------------------------------------- |
| **Căn bản** | US-026 Xem danh sách jobUS-027 Xem danh sách incidentUS-028 Xem chi tiết nguyên nhân lỗi incidentUS-029 Retry thủ công một incident |
| **Bổ trợ**  | US-030 Retry hàng loạt incidentUS-031 Resolve incident thủ côngUS-032 Cấu hình retry & timeout cho topic                               |

---

## 4. EP-004 — Quản lý Service vệ tinh

| Loại               | Chức năng                                                                                                                                                                                   |
| ------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Căn bản** | US-033 Đăng ký service mớiUS-034 Cấp credential cho serviceUS-035 Cấu hình topic service được phép xử lýUS-036 Xem danh sách service & trạng thái kết nối                   |
| **Bổ trợ**  | US-037 Health check chủ độngUS-038 Cấu hình giới hạn tảiUS-039 Tạm ngưng / kích hoạt lại serviceUS-040 Hủy đăng ký serviceUS-041 Xem tất cả worker instances cross-service |

---

## 5. EP-005 — Cấu hình hệ thống

| Loại               | Chức năng                                                                                                                                            |
| ------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------ |
| **Căn bản** | US-042 Cấu hình kết nối hạ tầng qua AdminUI                                                                                                      |
| **Bổ trợ**  | US-043 Backup / export cấu hìnhUS-044 Restore cấu hình từ backupUS-045 Xem log vận hành platformUS-046 Giám sát trạng thái Webhook Ingester |

---

## 6. EP-006 — Quản lý Người dùng & Phân quyền

| Loại               | Chức năng                                                                                                                                                                                   |
| ------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Căn bản** | US-047 Quản lý vòng đời tài khoản AdminUIUS-048 Gán vai trò RBACUS-049 Giới hạn phạm vi team cho userUS-052 Quản lý TeamUS-053 Đăng nhập nội bộUS-057 Refresh JWT & logout |
| **Bổ trợ**  | US-050 Xem audit logUS-051 Cấu hình SSO & test kết nốiUS-054 Xem / cập nhật hồ sơ cá nhânUS-055 Tự đổi mật khẩuUS-056 Admin reset mật khẩu user khác                        |

---

## 7. EP-007 — Giám sát & Báo cáo

| Loại               | Chức năng                                                                          |
| ------------------- | ------------------------------------------------------------------------------------ |
| **Căn bản** | US-058 Dashboard tổng quan thời gian thực                                         |
| **Bổ trợ**  | US-059 Cấu hình cảnh báo theo ngưỡngUS-060 Xuất báo cáo lịch sử thực thi |

---

## 8. EP-008 — Client SDK

| Loại               | Chức năng                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                    |
| ------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| **Căn bản** | US-061 Đăng ký worker lắng nghe topicUS-062 Nhận và thực thi jobUS-063 Báo cáo complete jobUS-064 Báo cáo fail jobUS-065 Báo cáo BPMN ErrorUS-066 Gửi heartbeat và gia hạn timeout                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                             |
| **Bổ trợ**  | US-067 Worker Builder APIUS-068 Handler annotation `@JobWorker`US-069 Truy xuất variables type-safe qua `Job`US-070 Exception dispatch tự độngUS-071 JobResult DSLUS-072 Fail-fast validation khi khởi động SDKUS-073 Idempotency helperUS-074 Spring Boot auto-configurationUS-075 Truy xuất variable qua `@Variable`US-076 Deserialize variables thành POJO qua `@Variables`US-077 Graceful shutdownUS-078 Circuit breaker & xử lý mất kết nốiUS-079 Client-side backpressureUS-080 Chuẩn hóa loggingUS-081 Correlation ID & distributed tracingUS-082 Test support cho developerUS-083 Khởi tạo process instance qua SDKUS-084 Publish messageUS-085 Broadcast signalUS-086 Cancel process instance qua SDKUS-087 Observability metadata cho worker registrationUS-088 JobSource strategy pattern |

---

## 9. EP-009 — Tích hợp hệ thống ngoài

| Loại               | Chức năng                                                                                                                                                                 |
| ------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Căn bản** | US-089 Đăng ký Webhook nhận thông báo sự kiện                                                                                                                       |
| **Bổ trợ**  | Trong US-089: cơ chế retry, ký HMAC-SHA256, lưu webhook delivery logs, quản lý nhiều loại event — đây là các phần kỹ thuật bổ trợ cho tích hợp webhook. |

---

## Tóm tắt nhanh theo nhóm

| Nhóm                | Chức năng căn bản chính                                                             |
| -------------------- | ---------------------------------------------------------------------------------------- |
| Process Definition   | Xem danh sách, xem chi tiết, deploy mới, deploy version mới, validate trước deploy |
| Process Instance     | Start, list, detail, terminate                                                           |
| Job & Incident       | Xem job, xem incident, xem chi tiết lỗi, retry đơn lẻ                               |
| Service vệ tinh     | Đăng ký service, cấp credential, cấu hình topic permission, xem danh sách service |
| System Config        | Cấu hình kết nối hạ tầng                                                           |
| User & Permission    | CRUD user, gán RBAC, team scope, quản lý team, login/logout                           |
| Monitoring & Report  | Dashboard realtime                                                                       |
| Client SDK           | Register worker, fetch/execute job, complete/fail/BPMN error, heartbeat                  |
| External Integration | Đăng ký webhook                                                                       |

Cách phân loại này giúp tách rõ **phần lõi để hệ thống chạy được** và **phần mở rộng để vận hành, quản trị, giám sát và tự động hóa tốt hơn**.
