# BÁO CÁO KIẾN TRÚC SIDEBAR

## Nexura Workflow Platform

**Phiên bản:** 2.0
**Loại tài liệu:** Architecture Declaration & Extensibility Vision
**Phạm vi:** Cấu trúc điều hướng (Sidebar), governance, và khả năng mở rộng dài hạn

---

## 1. TÓM TẮT KIẾN TRÚC

Sidebar của Nexura Workflow Platform được tổ chức theo **mô hình 7 tầng (Section-based IA)** với **persona ownership** và **data-driven configuration**. Mỗi section phục vụ một nhóm người dùng cụ thể, tuân thủ bộ quy tắc tổ chức được định nghĩa chính thức trong `DESIGN_SYSTEM.md` §17.

Menu được khai báo tập trung tại `sidebar.menu.config.ts` (không hardcode trong component), cho phép:

- Filter theo role và feature flag ngay ở client.
- Reorder không cần sửa component.
- Mở rộng mà không cần đụng vào logic sidebar.

Cấu trúc này được thiết kế để **ổn định trong 12–18 tháng** mà không phải tái cấu trúc, kể cả khi số lượng feature tăng gấp đôi.

---

## 2. TRIẾT LÝ THIẾT KẾ

Sidebar của Nexura tuân theo 4 nguyên tắc gốc:

1. **Persona-first, not feature-first** — Menu được nhóm theo **ai dùng**, không theo **feature ra đời khi nào**.
2. **Separation of concerns** — Design-time, run-time, governance, và administration là bốn không gian nhận thức riêng biệt, không được trộn.
3. **Configuration over implementation** — Menu là data, không phải code. Thay đổi menu không cần rebuild logic.
4. **Rules before items** — Mọi item mới phải qua bộ quy tắc R1–R10 trước khi được thêm vào config. Không có ngoại lệ.

Triết lý này đảm bảo sidebar **không tích tụ lộn xộn theo thời gian** — vấn đề phổ biến nhất của các nền tảng quản trị lớn khi số lượng feature tăng.

---

## 3. CẤU TRÚC HIỆN TẠI

### 3.1. Sơ đồ tầng

```
🏠 Dashboard                          [Top-level]

📐 Design                             [Designer]
   ├─ Process Definitions
   └─ Topics

⚙️ Operations                         [Operator / DevOps]
   ├─ Process Instances
   ├─ Incidents
   └─ Jobs

🔌 Services & Integration             [Operator / DevOps]
   ├─ Services
   ├─ Workers
   ├─ Inbound Webhooks
   └─ Outbound Webhooks

🤖 Self-healing                       [Operator]
   ├─ Failures
   ├─ Approvals
   ├─ Process Map
   ├─ Error Catalog
   └─ Analytics

📊 Governance                         [Auditor / Analyst]
   ├─ Reports
   └─ Audit Logs

⚙️ Administration                     [Admin only]
   ├─ Organization
   ├─ Users
   ├─ Teams
   ├─ Environments
   ├─ Authentication & SSO
   ├─ Alerting
   ├─ Self-healing Config
   ├─ System Settings
   └─ System Logs
```

### 3.2. Nguyên tắc phân bổ

| Section                          | Phạm vi nhận thức                        | Ví dụ tiêu biểu                          |
| -------------------------------- | ------------------------------------------- | -------------------------------------------- |
| **Design**                 | Artifact design-time: BPMN, topic contract  | Process Definitions, Topics                  |
| **Operations**             | Runtime artifact: instance, incident, job   | Process Instances, Incidents, Jobs           |
| **Services & Integration** | External boundary: service, worker, webhook | Services, Workers, Inbound/Outbound Webhooks |
| **Self-healing**           | Automated remediation workflow              | Failures, Approvals, Analytics               |
| **Governance**             | Compliance, audit, reporting                | Reports, Audit Logs                          |
| **Administration**         | Platform-level configuration, RBAC          | Users, Environments, System Settings         |

Mỗi section có **một persona chính** và **không quá 5–7 items** — đảm bảo scan-friendly và cognitive load thấp.

### 3.3. Đối xứng URL ↔ Menu

Toàn bộ URL hiện tại phản chiếu chính xác cấu trúc menu:

| Menu path                                   | URL                        |
| ------------------------------------------- | -------------------------- |
| Design › Process Definitions               | `/process-definitions`   |
| Operations › Process Instances             | `/process-instances`     |
| Services & Integration › Services          | `/services`              |
| Services & Integration › Workers           | `/services/workers`      |
| Services & Integration › Inbound Webhooks  | `/inbound-webhooks`      |
| Services & Integration › Outbound Webhooks | `/outbound-webhooks`     |
| Self-healing › Failures                    | `/selfhealing`           |
| Self-healing › Analytics                   | `/selfhealing/analytics` |
| Governance › Reports                       | `/reports`               |
| Governance › Audit Logs                    | `/audit-logs`            |
| Administration › Teams                     | `/teams`                 |
| Administration › Self-healing Config       | `/settings/selfhealing`  |

Đối xứng này đảm bảo: **người dùng có thể đoán URL từ vị trí menu** và ngược lại — điều kiện tiên quyết cho deep-link, bookmark, và documentation tự sinh.

---

## 4. QUY TẮC TỔ CHỨC — GOVERNANCE R1–R10

Bộ quy tắc dưới đây là **luật chính thức** của kiến trúc, được ghi trong `DESIGN_SYSTEM.md` §17.1. Mọi thay đổi menu phải tuân thủ.

| Mã           | Quy tắc                                                                                                                                                            | Mục đích                            |
| ------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------- | -------------------------------------- |
| **R1**  | Mỗi section gắn với một persona chính. Hai persona khác nhau → hai section khác nhau.                                                                       | Ngăn trộn lẫn mục đích sử dụng |
| **R2**  | Mỗi section tối đa 5–7 mục con. Vượt ngưỡng → tách section mới.                                                                                         | Giữ cognitive load thấp              |
| **R3**  | Tổng số section tối đa 7 (không tính Dashboard).                                                                                                              | Tuân thủ Miller's Law                |
| **R4**  | Tên section là **danh từ**, không phải động từ hay giai đoạn.                                                                                       | Ổn định theo thời gian             |
| **R5**  | Admin items luôn đặt cuối cùng, tách tuyệt đối khỏi operational.                                                                                          | Tách biệt mental mode                |
| **R6**  | Entity dùng chung session → cùng section.                                                                                                                        | Nhất quán ngữ cảnh                 |
| **R7**  | URL phản chiếu menu.                                                                                                                                              | Deep-link + predict URL                |
| **R8**  | Item bắt buộc khai báo `id`, `labelKey`, `route`, `icon`, `matchMode`. `roles` và `featureFlag` là tuỳ chọn.                                   | Data-driven + RBAC                     |
| **R9**  | Trước khi thêm item, phải trả lời được 3 câu: (1) Sibling của item nào? (2) Persona nào dùng? (3) Thuộc design-time / run-time / governance / admin? | Ngăn quyết định cảm tính         |
| **R10** | Độ sâu menu tối đa 3 cấp.                                                                                                                                     | Giới hạn phức tạp                  |

Các quy tắc này **không phải guideline** mà là **invariant của kiến trúc** — vi phạm bất kỳ quy tắc nào cũng phải qua review kiến trúc trước khi merge.

---

## 5. MÔ HÌNH DỮ LIỆU MENU

Menu được mô hình hoá thành **dữ liệu tĩnh (static data)** trong `sidebar.menu.config.ts` với schema:

| Trường        | Vai trò                                                            | Bắt buộc        |
| --------------- | ------------------------------------------------------------------- | ----------------- |
| `id`          | Định danh ổn định, track state, không đổi khi i18n đổi    | ✅                |
| `labelKey`    | i18n key                                                            | ✅                |
| `route`       | URL đích                                                          | ✅ (trừ section) |
| `icon`        | Icon name tra từ `APP_ICONS`                                     | ✅                |
| `matchMode`   | `exact` / `prefix` / `auto` — quyết định routerLinkActive | ✅                |
| `roles`       | Danh sách role được thấy                                       | Tuỳ chọn        |
| `featureFlag` | Key trong `FEATURE_FLAGS`                                         | Tuỳ chọn        |
| `children`    | Submenu (đệ quy)                                                  | Tuỳ chọn        |

### 5.1. Lợi ích kiến trúc

| Đặc tính               | Hệ quả                                                               |
| ------------------------- | ---------------------------------------------------------------------- |
| **Data-driven**     | Thêm feature = sửa 1 dòng trong config, không đụng component     |
| **RBAC khai báo**  | Ẩn/hiện theo role chỉ cần khai báo `roles`                      |
| **Feature flag**    | A/B test, gradual rollout, kill-switch ở cấp menu item               |
| **Stable identity** | `id` không đổi theo i18n → track state, expand/collapse an toàn |
| **Testable**        | Config là data tĩnh → snapshot test dễ                             |
| **Auditable**       | Toàn bộ IA nằm ở 1 file, review diff dễ                           |

### 5.2. Cơ chế match route

`matchMode` quyết định `routerLinkActiveOptions`:

| `matchMode` | Hành vi                                             | Dùng khi                                                            |
| ------------- | ---------------------------------------------------- | -------------------------------------------------------------------- |
| `exact`     | Chỉ active khi URL khớp chính xác                | Item có sibling là prefix (`/services` vs `/services/workers`) |
| `prefix`    | Active cả ở trang con (`/process-instances/123`) | Hầu hết item có detail page                                       |
| `auto`      | Angular tự quyết                                   | Route đặc biệt                                                    |

Cơ chế này đảm bảo: **detail page luôn giữ active menu cha**, nhưng **sibling item không bị highlight nhầm**.

---

## 6. BẢN ĐỒ PERSONA

| Section                | Persona chính    | Tần suất sử dụng      | Đặc điểm                       |
| ---------------------- | ----------------- | ------------------------- | ---------------------------------- |
| Dashboard              | Tất cả          | Hàng ngày               | Entry point chung                  |
| Design                 | Designer          | Khi build/sửa quy trình | Artifact design-time               |
| Operations             | Operator / DevOps | Hàng ngày, realtime     | Runtime monitoring                 |
| Services & Integration | Operator / DevOps | Hàng ngày               | Service lifecycle, worker, webhook |
| Self-healing           | Operator          | Hàng ngày               | Xử lý sự cố tự động         |
| Governance             | Auditor / Analyst | Định kỳ (tuần/tháng) | Compliance, reporting              |
| Administration         | Admin             | Định kỳ (tháng/quý)  | Platform config, RBAC              |

Bản đồ này là **hợp đồng (contract)** với team product: khi feature mới xuất hiện, persona owner quyết định vị trí — không phải dev tự chọn.

---

## 7. VIỄN CẢNH MỞ RỘNG

### 7.1. Khả năng chứa hiện tại

| Section                | Đang có | Ngưỡng R2                               | Dung lượng còn lại |
| ---------------------- | --------- | ----------------------------------------- | ---------------------- |
| Design                 | 2         | 7                                         | **+5**           |
| Operations             | 3         | 7                                         | **+4**           |
| Services & Integration | 4         | 7                                         | **+3**           |
| Self-healing           | 5         | 7                                         | **+2**           |
| Governance             | 2         | 7                                         | **+5**           |
| Administration         | 9         | — (đặc biệt, không giới hạn cứng) | Linh hoạt             |

Tổng **dung lượng mở rộng** hiện tại: **~19 items** trước khi chạm ngưỡng R2 (chưa tính tách section mới).

### 7.2. Đường mở rộng khi chạm ngưỡng

Khi một section chạm 7 items, có 3 hướng đi theo thứ tự ưu tiên:

**Hướng 1 — Tách subsection (ưu tiên)**
Nếu 2 nhóm item phục vụ 2 persona khác nhau trong cùng section → tách thành section mới (R1).

**Hướng 2 — Di chuyển sang section chịu tải thấp hơn**
Nếu item có thể thuộc 2 section → chọn section có dung lượng còn lại lớn hơn.

**Hướng 3 — Sub-navigation trong section**
Nếu item cùng persona, cùng phạm vi nhận thức nhưng vượt ngưỡng → dùng tab/sub-nav trong section (giữ menu depth ≤ 3 theo R10).

### 7.3. Ví dụ mở rộng cụ thể

| Feature mới dự kiến                 | Section đích         | Lý do (theo R9)                                   |
| -------------------------------------- | ---------------------- | -------------------------------------------------- |
| **Compliance Reports**           | Governance             | Sibling với Reports; cùng persona Auditor        |
| **Outbound Webhooks** (đã có) | Services & Integration | Sibling với Inbound Webhooks; R6                  |
| **Scheduled Tasks**              | Operations             | Runtime scheduling; sibling với Jobs              |
| **Vulnerability Scan**           | Governance             | Compliance audit                                   |
| **API Keys Management**          | Services & Integration | Gắn với Service lifecycle; sibling với Services |
| **Backup & Restore**             | Administration         | Platform-level operation                           |
| **Feature Flags**                | Administration         | Platform config                                    |
| **Cost Analytics**               | Governance             | Reporting persona                                  |
| **Multi-tenant Settings**        | Administration         | RBAC / Org settings                                |
| **Bulk Operations**              | Operations             | Runtime batch                                      |

Mỗi quyết định đều trace được về R1, R6, và câu hỏi (1)(2)(3) ở R9.

### 7.4. Kịch bản 12–18 tháng

Nếu số feature tăng **gấp đôi** (khoảng 30 items hiện tại → 60 items):

- **Design**: 2 → 4 (thêm Process Templates, BPMN Library)
- **Operations**: 3 → 6 (thêm Scheduled Tasks, Bulk Ops, Timeline)
- **Services & Integration**: 4 → 6 (thêm API Keys, Service Versions)
- **Self-healing**: 5 → 7 (thêm Playbooks, Simulation)
- **Governance**: 2 → 5 (thêm Compliance, Cost, Data Retention)
- **Administration**: 9 → 12 (thêm Feature Flags, Audit Config, Tenant Mgmt)

**Section mới tiềm năng** khi vượt R3 (7 sections):

- Tách **Developer** (API docs, SDK, Webhook debugger) khỏi Services nếu đủ lớn.
- Tách **AI & Automation** khỏi Self-healing nếu module AI mở rộng.

Kiến trúc hiện tại **chứa được kịch bản này mà không cần refactor** — chỉ cần thêm item vào config và (nếu cần) tách section mới.

---

## 8. CHECKLIST KHI THÊM MENU ITEM

Đây là checklist bắt buộc — bất kỳ PR nào thêm/sửa menu item đều phải pass:

- [ ] Trả lời được 3 câu hỏi ở R9.
- [ ] Item có `id` ổn định, không đổi khi i18n đổi.
- [ ] Item có `matchMode` đúng ngữ cảnh.
- [ ] Nếu admin-only: khai báo `roles: ['platform_admin']`.
- [ ] Nếu gate bởi feature flag: khai báo `featureFlag`.
- [ ] i18n key có mặt ở **cả** `vi.json` và `en.json`.
- [ ] Không vượt R2 (7 items/section) và R3 (7 sections).
- [ ] URL phản chiếu menu (R7).
- [ ] Nếu là route mới: thêm guard phù hợp (`authGuard` và role guard nếu cần).
- [ ] Nếu move item: thêm redirect từ URL cũ để giữ bookmark.
- [ ] Cập nhật bảng "Khả năng chứa" trong tài liệu kiến trúc nếu thay đổi đáng kể.

---

## 9. TỔNG KẾT

Sidebar của Nexura Workflow Platform là một **kiến trúc data-driven có governance**, không phải một tập hợp các link được thêm dần theo cảm tính. Ba trụ cột của kiến trúc:

1. **Cấu trúc phân tầng theo persona** — 7 section, mỗi section một persona, tối đa 7 items.
2. **Bộ quy tắc R1–R10** — không phải guideline, mà là invariant phải được enforce ở review gate.
3. **Menu là data, không phải code** — khai báo tập trung trong `sidebar.menu.config.ts`, filter bởi role và feature flag.

Kiến trúc này **chứa được ~19 items mới** trước khi phải tách section — tương đương **12–18 tháng mở rộng** ở tốc độ feature hiện tại. Khi chạm ngưỡng, có **3 hướng mở rộng có kỷ luật** (tách subsection, di chuyển, sub-navigation) thay vì thêm item cảm tính.

Đây là nền tảng để Nexura trở thành nền tảng quản trị quốc tế — nơi URL có thể đoán được, menu có thể maintain được, và governance có thể audit được.

---

*Hết báo cáo.*
