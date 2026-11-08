# DESIGN_SYSTEM.md — Nexura Restrained Workspace

> **File này là nguồn sự thật duy nhất (single source of truth) cho toàn bộ UI.**
> Đọc trước khi viết bất kỳ dòng CSS/SCSS/template nào.
> Nếu code hiện tại khác file này → coi code là sai, file này thắng.
> Nếu bạn là AI: **KHÔNG tự sáng tạo pattern mới.** Copy recipe ở section 9.

---

## 0. Cách dùng file này

Khi thêm feature / refactor UI, AI **MUST**:

1. Đọc **section 2 (NEVER DO)** trước.
2. Tra **section 3 (tokens)** — không tự bịa giá trị.
3. Chọn recipe ở **section 9** — copy y nguyên, không tự chế.
4. Tra layout pattern ở **section 10**.
5. Chạy **checklist section 15** trước khi trả kết quả.

---

## 1. Philosophy — Nexura Restrained Workspace

**Reference trực tiếp:**

- **Notion** (typography tinh tế, tối giản).
- **Linear** (spacing, mật độ thông tin).
- **Stripe / Vercel** (cấu trúc form, modal, bảng).

**Cảm giác mục tiêu:**

- **Thanh lịch, tĩnh lặng, thanh thoát** — Nền xám rất nhạt (`#f3f5f8`), bề mặt trắng (`#ffffff`).
- **Navy là linh hồn** — Xanh Navy đậm (`#14284b`) tạo cảm giác tin cậy, chuyên nghiệp. Điểm xuyết màu Cam cháy (`#f97316`) cho các dấu chấm trạng thái, điểm nhấn.
- **Border thay vì Shadow** — Giao diện phẳng (flat) nhưng được phân tách bằng đường viền xám nhạt (`1px solid #dce2e9`). Hạn chế tối đa `box-shadow`.
- **Typography là vua** — Tiêu đề lớn dùng font Serif (Playfair Display/Lora) tạo nét cổ điển sang trọng. Nội dung dùng font Sans (Be Vietnam Pro) hiện đại, dễ đọc.
- **Tối giản (Minimalist)** — Các huy hiệu (badge), nhãn (pill) bỏ nền màu, chỉ dùng text và dấu chấm. Không lạm dụng màu sắc.

**Câu thần chú:**

> *"Nếu Notion hay một trang tạp chí cao cấp không làm vậy, mình cũng không làm."*

---

## 2. NEVER DO LIST — Anti-patterns tuyệt đối

| ❌ NEVER                                                   | ✅ Thay bằng                                                                                                  |
| :--------------------------------------------------------- | :------------------------------------------------------------------------------------------------------------- |
| **SỬ DỤNG EMOJI TRONG UI** (🟢, ✅, ⚠️, 📦, 🔍)  | **TUYỆT ĐỐI CẤM**. Chỉ dùng SVG Icon hoặc Status dot (chấm tròn).                               |
| Màu Indigo, Xanh dương (`#4f46e5`, `#2563eb`)       | Dùng Navy `#14284b` hoặc Accent `#f97316`                                                                |
| `background: linear-gradient` (trừ Avatar)              | **Solid color** (Phẳng hoàn toàn)                                                                     |
| `box-shadow: 0 4px 12px...` đậm đà                   | Dùng `border: 1px solid #dce2e9` thay cho shadow. Hoặc shadow siêu nhẹ `0 1px 2px rgba(21,36,59,0.04)` |
| `border-radius: 50%` cho avatar chữ cái                | `border-radius: 7px` (Rounded square)                                                                        |
| `transform: scale()` hoặc `translateY` khi hover card | Chỉ đổi `border-color` hoặc `background`                                                               |
| Font `Inter` hoặc `Roboto`                            | ``Dùng `Be Vietnam Pro` (Sans) và `Playfair Display` (Serif)``                                               |
| Dùng font Mono cho mọi con số/ID                        | Dùng `Be Vietnam Pro` với `font-variant-numeric: tabular-nums`                                           |
| Status pill có nền màu mè (bg xanh lá, bg đỏ)       | **Không nền**. Chỉ có chấm màu (dot) + text màu tương ứng                                      |
| Card có viền và nền sặc sỡ                           | Card nền trắng, viền `#dce2e9`, chữ Navy `#15243b`                                                     |

---

## 3. Design Tokens — Source of Truth

```scss
:root {
  /* ============================================================
     COLOR — NEXURA PALETTE
     ============================================================ */
  --ink:          #15243b;   /* Text chính */
  --ink-strong:   #14284b;   /* Primary button, Avatar bg, Logo */
  --ink-dark:     #1b355d;   /* Hover cho Primary button */
  --muted:        #637083;   /* Text phụ, placeholder, icon mờ */
  
  --accent:       #f97316;   /* Màu cam - Dùng cho dot, highlight */
  --accent-ink:   #b6430e;   /* Cam đậm - Dùng cho link, hover text */

  --line:         #dce2e9;   /* Viền chính (card, input, button) */
  --line-soft:    #e9edf2;   /* Viền phụ, divider, border-top trong card */
  
  --bg-app:       #f3f5f8;   /* Nền toàn app */
  --surface:      #ffffff;   /* Card, Modal, Panel */
  --surface-soft: #f8fafc;   /* Nền bảng, hover row, input bg */
  --surface-hover:#f3f5f8;   /* Hover cho button secondary, icon btn */

  /* ============================================================
     COLOR — SEMANTIC (Chỉ dùng cho Status/Alert)
     ============================================================ */
  --success:      #047857;
  --danger:       #b91c1c;
  --danger-soft:  #fee2e2;
  --danger-border:#f0caca;
  --warning:      #92400e;

  /* ============================================================
     FONTS
     ============================================================ */
  --font-sans:    'Be Vietnam Pro', sans-serif;
  --font-display: 'Playfair Display', Georgia, serif;

  /* ============================================================
     TYPE SCALE
     ============================================================ */
  --text-2xs:  10px;   /* Label nhỏ, meta, badge */
  --text-xs:   11px;   /* Caption, help text */
  --text-sm:   12px;   /* Body, bảng, form, filter label */
  --text-base: 13px;   /* Text thông thường, subtitle */
  --text-lg:   15px;   /* Card title (sans 500) */
  --text-xl:   22px;   /* Modal title (Serif) */
  --text-2xl:  30px;   /* Page hero title (Serif) */
  --text-3xl:  34px;   /* Page hero title Desktop (Serif) */

  /* ============================================================
     RADIUS
     ============================================================ */
  --radius-sm:   4px;   /* Tag nhỏ, badge */
  --radius-md:   7px;   /* Button, Input, Select, Avatar */
  --radius-lg:   12px;  /* Empty state, Toolbar card */
  --radius-xl:   16px;  /* Page Hero, Card chính, Modal */
  --radius-pill: 999px; /* Pill (nếu có) */

  /* ============================================================
     SPACING
     ============================================================ */
  --space-1:  2px;
  --space-2:  4px;
  --space-3:  6px;
  --space-4:  8px;
  --space-5:  12px;
  --space-6:  16px;
  --space-7:  20px;
  --space-8:  24px;
  --space-9:  32px;
  --space-10: 60px;

  /* ============================================================
     MOTION
     ============================================================ */
  --easing:   cubic-bezier(0.16, 1, 0.3, 1);
  --duration: 150ms;
}

/* ============================================================
   GLOBAL RESET
   ============================================================ */
*, *::before, *::after { box-sizing: border-box; }

body {
  margin: 0;
  font-family: var(--font-sans);
  font-size: var(--text-base);
  line-height: 1.7;
  color: var(--ink);
  background: var(--bg-app);
  -webkit-font-smoothing: antialiased;
}

button, input, select, textarea { font-family: inherit; }
```

---

## 4. Typography Rules

### 4.1 Bảng phân vai font

| Vai trò                     | Font                      | Size     | Weight | Color       | Ghi chú                                       |
| :--------------------------- | :------------------------ | :------- | :----- | :---------- | :--------------------------------------------- |
| **Page Hero Title**    | **Display (Serif)** | `34px` | 500    | `--ink`   | Điểm nhấn thanh lịch.                      |
| **Modal Title**        | **Display (Serif)** | `22px` | 500    | `--ink`   |                                                |
| **Card Title**         | Sans                      | `15px` | 500    | `--ink`   | Không dùng weight 700 để tránh nặng nề. |
| **Section Label**      | Sans                      | `12px` | 500    | `--ink`   | Chữ thường, không viết hoa.               |
| **Body**               | Sans                      | `12px` | 400    | `--muted` | Màu xám dịu, dễ đọc.                     |
| **Meta / Table Cell**  | Sans                      | `12px` | 400    | `--muted` |                                                |
| **Metric / ID / Code** | Sans                      | `12px` | 500    | `--ink`   | Dùng `tabular-nums`.                        |

### 4.2 Lưu ý về Tiếng Việt

```
Nếu sử dụng font Serif (`Playfair Display`) cho tiêu đề, **bắt buộc** load subset `vietnamese` trong `index.html`
```

```html
<link href="https://fonts.googleapis.com/css2?family=Be+Vietnam+Pro:wght@400;500;600&family=Playfair+Display:wght@400;500;600&display=swap&subset=vietnamese" rel="stylesheet">
```

**Bắt buộc** thêm 2 thuộc tính sau vào CSS của tiêu đề để chống lỗi xô lệch dấu tiếng Việt:

text-rendering: optimizeSpeed;
letter-spacing: -0.02em; /* Kéo dấu thanh lại gần chữ */

---

## 5. Spacing & Layout

| Ngữ cảnh                 | Giá trị                                                 |
| :------------------------- | :-------------------------------------------------------- |
| Padding Page Wrapper       | `32px 60px 60px` (Desktop), `20px 20px 28px` (Mobile) |
| Gap giữa các Section     | `32px`                                                  |
| Padding Card chính / Hero | `24px`                                                  |
| Padding Table Row          | `16px`                                                  |
| Gap trong Grid             | `20px`                                                  |
| Button Height              | `40px` (min-height)                                     |
| Input Height               | `42px`                                                  |
| Icon size trong Button     | `14px`                                                  |

---

## 6. Radius Rules

| Component                          | Radius                                              |
| :--------------------------------- | :-------------------------------------------------- |
| Page Hero, Card chính, Modal      | `16px`                                            |
| Toolbar card, Empty state          | `12px`                                            |
| Button, Input, Select, Avatar, Tag | `7px`                                             |
| Badge nhỏ, Code inline            | `4px`                                             |
| Status Pill / Count Badge          | `6px` (Nếu dùng nền) hoặc `0` (Không nền) |

---

## 7. Shadow Rules

**Nguyên tắc:** Phẳng (Flat). Hạn chế tối đa shadow.

- **Card / Table / Toolbar:** `box-shadow: none;` (Chỉ dùng `border: 1px solid var(--line)`)
- **Modal:** `box-shadow: 0 24px 60px rgba(21, 36, 59, 0.15);`
- **Dropdown:** `box-shadow: 0 12px 32px rgba(21, 36, 59, 0.08);`
- **Focus:** Không dùng `box-shadow`. Dùng `outline: 2px solid var(--accent-ink); outline-offset: 3px;`

---

## 8. Color Usage Rules

1. **Navy (`#14284b`)**: Nền của Primary Button, Avatar (solid), Logo, Trạng thái Active của Menu/Chip.
2. **Accent (`#f97316` / `#b6430e`)**: Chấm tròn thông báo (Notification dot), Link hover, Icon hover, Focus Ring.
3. **Text (`#15243b` / `#637083`)**: Đen Navy cho tiêu đề, Xám cho text phụ.
4. **Semantic (`#047857`, `#b91c1c`)**: **Chỉ dùng cho Status dot & Alert/Error banner.**
5. **Status Pattern:**

   - **KHÔNG DÙNG NỀN MÀU CHO PILL.**
   - Cấu trúc: `<span class="dot"></span> Text`

   ```html
   <span class="status-pill status-pill--active">
     <span class="status-pill__dot"></span>
     Đang chạy
   </span>
   ```

---

## 9. Component Recipes — Copy Y Nguyên

### 9.1 Page Hero (Mở đầu mỗi trang)

```html
<header class="page-hero">
  <div class="page-hero__main">
    <div class="page-hero__title-row">
      <h1 class="page-hero__title">Tên trang</h1>
    </div>
    <p class="page-hero__subtitle">Mô tả ngắn gọn</p>
    <div class="page-hero__meta">
      <span class="meta-chip">
        <span class="meta-chip__label">Trạng thái:</span>
        <span class="meta-chip__value">Active</span>
      </span>
    </div>
  </div>
  <div class="page-hero__actions">
    <button class="btn btn--secondary">Làm mới</button>
    <button class="btn btn--primary">+ Tạo mới</button>
  </div>
</header>
```

```scss
.page-hero {
  display: flex; justify-content: space-between; align-items: flex-end; gap: 32px; flex-wrap: wrap;
  &__main { flex: 1 1 480px; min-width: 0; }
  &__title-row { display: flex; align-items: center; gap: 12px; margin-bottom: 12px; }
  &__title {
    margin: 0; font-family: var(--font-display); font-size: var(--text-3xl);
    font-weight: 500; line-height: 1.3; letter-spacing: 0; color: var(--ink);
  }
  &__subtitle { margin: 0 0 16px; font-size: 13px; line-height: 1.7; color: var(--muted); max-width: 640px; }
  &__meta { display: flex; flex-wrap: wrap; gap: 8px 20px; }
  &__actions { display: flex; flex-wrap: wrap; align-items: center; gap: 10px; flex-shrink: 0; }
}
```

### 9.2 Buttons

```scss
.btn {
  display: inline-flex; align-items: center; justify-content: center; gap: 6px;
  min-height: 40px; padding: 10px 20px;
  border: 1px solid transparent; border-radius: 7px;
  font-family: var(--font-sans); font-size: 12px; font-weight: 500; line-height: 1.7;
  white-space: nowrap; cursor: pointer;
  transition: all 150ms var(--easing);

  svg { width: 14px; height: 14px; flex-shrink: 0; }

  &:focus-visible { outline: 2px solid var(--accent-ink); outline-offset: 3px; }
  &:disabled { opacity: 0.5; cursor: not-allowed; }

  &--primary {
    background: var(--ink-strong); color: #ffffff;
    &:hover:not(:disabled) { background: var(--ink-dark); }
  }
  &--secondary {
    background: var(--surface); color: var(--ink); border-color: var(--line);
    &:hover:not(:disabled) { background: var(--surface-soft); border-color: #a8b4c4; }
  }
}
```

### 9.3 Form Field (Input, Select, Textarea)

```scss
.form-field {
  display: flex; flex-direction: column; gap: 8px;

  &__label { font-size: 12px; font-weight: 500; color: var(--ink); }
  &__input, &__textarea {
    width: 100%; height: 42px; padding: 0 14px;
    background: var(--surface); border: 1px solid var(--line); border-radius: 7px;
    font: 400 13px/1.7 var(--font-sans); color: var(--ink); outline: none;
    transition: all 150ms var(--easing);

    &::placeholder { color: #7b8798; opacity: 1; }
    &:hover:not(:focus) { border-color: #a8b4c4; }
    &:focus { border-color: #334b6b; box-shadow: 0 0 0 3px rgba(51, 75, 107, 0.1); }
  }
  &__textarea { height: auto; min-height: 96px; padding: 12px 14px; resize: vertical; }
}
```

### 9.4 Data Card (Team Card, Grid Card)

```scss
.team-card {
  display: flex; flex-direction: column; gap: 16px; padding: 24px;
  background: var(--surface); border: 1px solid var(--line); border-radius: 16px;
  transition: border-color 200ms var(--easing);

  &:hover { border-color: #a8b4c4; }

  &__avatar {
    display: grid; place-items: center; width: 44px; height: 44px;
    border-radius: 7px; background: var(--ink-strong); color: #ffffff;
    font-size: 16px; font-weight: 500;
  }
  &__name { margin: 0; font-size: 14px; font-weight: 500; color: var(--ink); }
  &__desc { margin: 0; font-size: 12px; line-height: 1.7; color: var(--muted); }
}
```

### 9.5 Data Table

```scss
.data-table {
  width: 100%; border-collapse: collapse; font-size: 13px; min-width: 1180px;

  th {
    padding: 16px; text-align: left; font-size: 10px; font-weight: 500; text-transform: none;
    color: var(--muted); background: var(--surface-soft); border-bottom: 1px solid var(--line);
  }
  td {
    padding: 16px; border-bottom: 1px solid var(--line-soft); color: var(--muted);
    vertical-align: middle; height: 64px;
  }
  tbody tr:hover { background: var(--surface-soft); }
}
```

### 9.6 Status Pill (Không nền)

```scss
.status-pill {
  display: inline-flex; align-items: center; gap: 6px;
  padding: 0; background: transparent;
  font-size: 11px; font-weight: 500; white-space: nowrap;

  &__dot { width: 5px; height: 5px; border-radius: 50%; background: currentColor; flex-shrink: 0; }
  &--active { color: var(--success); }
  &--deleted { color: var(--danger); }
  &--warning { color: var(--warning); }
}
```

### 9.7 Modal

```scss
.modal-overlay {
  position: fixed; inset: 0; z-index: 1000;
  display: flex; align-items: center; justify-content: center;
  background: rgba(21, 36, 59, 0.4); backdrop-filter: blur(2px);
}
.modal {
  width: min(100%, 620px); background: var(--surface);
  border: 1px solid var(--line); border-radius: 16px;
  box-shadow: 0 24px 60px rgba(21, 36, 59, 0.15);

  &__header { padding: 24px 28px; border-bottom: 1px solid var(--line-soft); }
  &__title { font-family: var(--font-display); font-size: 24px; font-weight: 500; color: var(--ink); }
  &__form { padding: 24px 28px; }
}
```

### 9.8 Empty State

```scss
.state-card--empty {
  display: flex; flex-direction: column; align-items: center; gap: 14px;
  padding: 80px 24px; text-align: center;
  background: var(--surface); border: 1px solid var(--line); border-radius: 16px;

  h3 { margin: 0; font-family: var(--font-display); font-size: 22px; font-weight: 500; color: var(--ink); }
  p { margin: 0 0 12px; font-size: 13px; color: var(--muted); }
}
.empty-illustration {
  display: grid; place-items: center; width: 56px; height: 56px;
  border-radius: 12px; background: var(--surface-hover); color: var(--muted);
}
```

---

## 10. Layout Patterns

### 10.1 Page Layout (Bắt buộc)

```
┌─────────────────────────────────────────────────┐
│  Page Hero (Không card nền, sát topbar 32px)    │
├─────────────────────────────────────────────────┤
│  Toolbar Card (search + filters)                │
├─────────────────────────────────────────────────┤
│  Content (Table / Grid / List)                  │
└─────────────────────────────────────────────────┘
```

Wrapper:

```scss
.page-container {
  display: flex; flex-direction: column; gap: 32px;
  padding: 32px 60px 60px; max-width: 1440px; margin: 0 auto;
}
```

---

## 11. Icon Rules

- **Bắt buộc dùng SVG stroke icon**, không emoji.
- Kích thước: Button `14px`, Icon trong bảng `12px`, Empty state `26px`.
- `stroke-width: 1.8` hoặc `2`.
- Color = `currentColor`.

---

## 12. Motion Rules

- **Hover:** `border-color` hoặc `background-color` đổi trong `150ms cubic-bezier(0.16, 1, 0.3, 1)`.
- **Focus:** `outline: 2px solid #b6430e; outline-offset: 3px;` (Không dùng box-shadow ring).
- **Không dùng** `transform: scale()` hay `translateY` cho hover card.

---

## 13. Responsive Rules

- **`≤ 1100px`**: Padding page giảm còn `24px 32px`. Các grid 3-4 cột giảm còn 2 cột.
- **`≤ 760px`**: Padding page `20px`. Page Hero stack dọc, Actions full width. Grid chuyển về 1 cột.
- **`≤ 480px`**: Font Page Hero giảm xuống `26px`.

---

## 14. Migration Guide

| Tìm                                    | Thay bằng                                            |
| :-------------------------------------- | :---------------------------------------------------- |
| `#4F46E5`, `#2563eb` (Xanh dương) | `#14284b` (Navy)                                    |
| `#f5f6f8`, `#f9fafb`                | `#f3f5f8` (bg-app) hoặc `#f8fafc` (surface-soft) |
| `#e5e7eb`                             | `#dce2e9` (line) hoặc `#e9edf2` (line-soft)      |
| `#111827`, `#0f172a`                | `#15243b` (ink)                                     |
| `#6b7280`, `#64748b`                | `#637083` (muted)                                   |
| `border-radius: 8px`                  | `border-radius: 7px`                                |
| `border-radius: 12px`                 | `border-radius: 16px`                               |
| `box-shadow: 0 4px...`                | `border: 1px solid #dce2e9; box-shadow: none;`      |
| `font-family: 'Inter'`                | `font-family: 'Be Vietnam Pro', sans-serif;`        |
| **Emoji Status** (🟢, 🔴)         | `<span class="status-pill__dot"></span> Text`       |

---

## 15. Checklist trước khi commit

- [ ] **KHÔNG CÓ EMOJI TRONG TEMPLATE HOẶC TS STRING.**
- [ ] Không hardcode hex color ngoài `:root` tokens.
- [ ] Không có `linear-gradient` (trừ Avatar nếu được duyệt).
- [ ] Mọi card dùng `border: 1px solid var(--line)` + `box-shadow: none`.
- [ ] Mọi button/input dùng `border-radius: 7px`.
- [ ] Avatar dùng `border-radius: 7px` — **KHÔNG 50%**, màu nền `#14284b`.
- [ ] Body font-size = 13px (`var(--text-base)`).
- [ ] Số liệu dùng `font-variant-numeric: tabular-nums`.
- [ ] Status dùng pattern `dot + text` không nền.
- [ ] Focus state = `outline: 2px solid #b6430e` (Cam đậm).
- [ ] Page layout tuân thủ: Page Hero → Toolbar → Content.

---

## 16. Tóm tắt 1 dòng cho AI nhớ

> ``Nexura: Be Vietnam Pro + Playfair Display. Primary Navy `#14284b`. Accent Cam `#f97316`. Nền `#f3f5f8`, Card phẳng `#ffffff` viền `#dce2e9`. Phẳng hoàn toàn, KHÔNG shadow đậm, KHÔNG gradient. Radius: Card 16px, Button/Input 7px. Focus ring viền Cam `#b6430e`. Status không nền, chỉ dot + text. TUYỆT ĐỐI KHÔNG EMOJI.``
