# DESIGN_SYSTEM.md — Enterprise Dashboard (Indigo Light)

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

Nếu user yêu cầu style khác → **từ chối và chỉ ra section này**. Chỉ được thay đổi khi user sửa file này trước.

---

## 1. Philosophy — Enterprise Dashboard Indigo

**Reference trực tiếp:**

- **Linear** (light mode) — typography, spacing density, clean cards.
- **Vercel Dashboard** — hero card, meta chips, action buttons.
- **Grafana** — sidebar card stack, dense tables.
- **Stripe Dashboard** — form controls, status pill, modal.

**Cảm giác mục tiêu:**

- **Sáng, sạch, điềm tĩnh** — nền trắng/xám rất nhạt, không có dark mode.
- **Indigo là linh hồn** — `#4f46e5` xuất hiện ở primary button, active state, focus ring, avatar gradient. Nhưng **không tô khắp nơi**.
- **Card là đơn vị cơ bản** — mọi thứ bọc trong card trắng có `border 1px` + `soft shadow`.
- **Hero card là signature** — mỗi page bắt đầu bằng hero card có title + subtitle + meta chips + action buttons.
- **Dense nhưng thoáng** — body 13px, gap 16-20px, không phí pixel.
- **Soft & rounded** — radius 8-12px, shadow mềm, không có cạnh sắc.

**Câu thần chú:**

> *"Nếu Linear light mode + Vercel dashboard không làm vậy, mình cũng không làm."*

**Khi phân vân giữa 2 lựa chọn:** chọn cái **đơn giản hơn, ít màu hơn, ít decoration hơn**.

---

## 2. NEVER DO LIST — Anti-patterns tuyệt đối

Đây là danh sách AI hay mắc. **NEVER** làm:

| ❌ NEVER                                                                                      | ✅ Thay bằng                                                 |
| --------------------------------------------------------------------------------------------- | ------------------------------------------------------------- |
| Emoji trong UI (`🟢 Đang chạy`, `✅ Done`, `⚠️`)                                    | Status pill có dot:`<span class="dot"></span> Đang chạy` |
| Màu Indigo khác`#4f46e5` (VD: `#6366f1`, `#818cf8`, `#8b5cf6`) trừ gradient avatar | Dùng`--color-primary` token                                |
| Màu xanh/tím khác cho accent (xanh dương`#2563eb`, teal, violet)                       | Chỉ indigo                                                   |
| Dark mode / nền tối`#0f172a`, `#0B0C0E`                                                 | Nền sáng`#f5f6f8` hoặc trắng                            |
| `background: linear-gradient` trên button/badge/hero                                       | Solid color (chỉ avatar & loading bar được gradient)      |
| `border-left: 3px solid accent` cho active nav                                              | Đổi bg + text color                                         |
| `border-radius` > 12px cho card, > 8px cho button/input                                     | Card 10-12px, button/input 8px                                |
| `border-radius: 50%` cho avatar chữ cái                                                   | `border-radius: 10-12px` (rounded square)                   |
| `transform: scale()` khi hover                                                              | Chỉ dùng`translateY(-2px)` cho card + `box-shadow`      |
| `font-size: 14px` mặc định                                                               | Body =**13px**                                          |
| `font-weight: 600` cho mọi thứ                                                            | 400 (body), 500 (medium), 600 (semibold), 700 (bold title)    |
| `font-family` khác Inter                                                                   | `var(--font-sans)` hoặc `var(--font-mono)`               |
| Shadow đậm`rgba(0,0,0,0.2)` cho card thường                                             | Card shadow`rgba(15,23,42,0.04)` rất nhẹ                  |
| Nhiều màu border khác nhau cho card                                                        | `var(--color-gray-200)` cho mọi card                       |
| Emoji trong empty state (`📦`, `🔍`, `📋`)                                              | SVG icon trong khối indigo-soft                              |
| `outline: 2px solid blue` cho focus                                                         | `box-shadow: 0 0 0 3px rgba(79,70,229,0.22)`                |
| Modal ở giữa viewport trên mobile                                                          | Mobile → bottom sheet (align-items: flex-end)                |
| Table có zebra stripe                                                                        | Chỉ hover row                                                |
| Table header có nền đậm                                                                   | Nền`--color-gray-50` nhẹ                                  |
| Animation > 250ms                                                                             | `150ms ease` cho hầu hết                                  |
| Skeleton shimmer 3+ màu                                                                      | Shimmer 2 màu hoặc pulse                                    |
| Tooltip đen tuyền                                                                           | Tooltip nền`--color-gray-900` + text trắng, radius 6px    |
| Icon > 18px trong button                                                                      | Button icon 15px, sm button 13px                              |
| Mixed radius trong cùng 1 component                                                          | Nhất quán: card = 12px, con trong card = 8px                |

---

## 3. Design Tokens — Source of Truth

**Bắt buộc**: tất cả component dùng token từ `:root` này. Không hardcode hex/px trong component SCSS.

```scss
:root {
  /* ============================================================
     COLOR — INDIGO (accent duy nhất)
     ============================================================ */
  --color-primary:       #4f46e5;   /* indigo-600 */
  --color-primary-dark:  #4338ca;   /* indigo-700 — hover */
  --color-primary-soft:  #eef2ff;   /* indigo-50 — bg cho active/badge */
  --color-primary-border:#c7d2fe;   /* indigo-200 — border nhấn */
  --color-primary-light: #6366f1;   /* indigo-500 — gradient avatar */
  --color-primary-light-2:#8b5cf6;  /* violet-500 — gradient avatar */

  /* ============================================================
     COLOR — NEUTRAL (Tailwind gray scale)
     ============================================================ */
  --color-gray-50:  #f9fafb;
  --color-gray-100: #f3f4f6;
  --color-gray-200: #e5e7eb;   /* border mặc định */
  --color-gray-300: #d1d5db;   /* border button/input */
  --color-gray-400: #9ca3af;   /* placeholder, icon mờ */
  --color-gray-500: #6b7280;   /* text secondary */
  --color-gray-600: #4b5563;   /* text body */
  --color-gray-700: #374151;   /* text strong */
  --color-gray-800: #1f2937;
  --color-gray-900: #111827;   /* text primary */

  /* ============================================================
     COLOR — SEMANTIC (chỉ dùng cho status/alert)
     ============================================================ */
  --color-success:      #047857;
  --color-success-soft: #d1fae5;
  --color-success-border:#6ee7b7;

  --color-danger:       #b91c1c;
  --color-danger-hover: #991b1b;
  --color-danger-soft:  #fee2e2;
  --color-danger-border:#fecaca;

  --color-warning:      #92400e;
  --color-warning-soft: #fef3c7;
  --color-warning-border:#fde68a;

  --color-info:         #1e40af;
  --color-info-soft:    #dbeafe;
  --color-info-border:  #93c5fd;

  /* ============================================================
     BACKGROUND
     ============================================================ */
  --bg-app:       #f5f6f8;   /* nền toàn app */
  --bg-surface:   #ffffff;   /* card, panel, modal */
  --bg-hover:     #f9fafb;   /* hover row, list item */
  --bg-inset:     #f9fafb;   /* input nền nhạt */

  /* ============================================================
     FONTS
     ============================================================ */
  --font-sans: 'Inter', -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
  --font-mono: 'JetBrains Mono', 'SF Mono', 'Menlo', 'Consolas', monospace;

  /* ============================================================
     TYPE SCALE — body = 13px
     ============================================================ */
  --text-2xs:  10px;   /* uppercase label */
  --text-xs:   11px;   /* meta, badge, timestamp */
  --text-sm:   12px;   /* caption, help text */
  --text-base: 13px;   /* BODY MẶC ĐỊNH */
  --text-md:   14px;   /* row primary, form input */
  --text-lg:   15px;   /* card title */
  --text-xl:   17px;   /* modal title */
  --text-2xl:  22px;   /* page hero title */

  --weight-regular:  400;
  --weight-medium:   500;
  --weight-semibold: 600;
  --weight-bold:     700;

  --leading-tight:   1.2;
  --leading-snug:    1.35;
  --leading-normal:  1.5;
  --leading-relaxed: 1.6;

  --tracking-tight:  -0.02em;   /* cho title lớn */
  --tracking-normal: 0;
  --tracking-wide:   0.02em;
  --tracking-widest: 0.06em;   /* cho uppercase label */

  /* ============================================================
     SPACING — scale 4-based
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
  --space-10: 48px;

  /* ============================================================
     RADIUS — phân cấp rõ
     ============================================================ */
  --radius-xs:   4px;   /* tag siêu nhỏ */
  --radius-sm:   6px;   /* badge, chip, meta-chip */
  --radius-md:   8px;   /* button, input, select */
  --radius-lg:   10px;  /* card nhỏ, avatar */
  --radius-xl:   12px;  /* card chính, modal */
  --radius-pill: 999px; /* status pill, count badge */

  /* ============================================================
     SHADOW — mềm, nhẹ. Card thường CHỈ có shadow-sm.
     ============================================================ */
  --shadow-sm:    0 1px 2px rgba(15, 23, 42, 0.04);
  --shadow-md:    0 1px 3px rgba(15, 23, 42, 0.06),
                  0 1px 2px rgba(15, 23, 42, 0.04);
  --shadow-lg:    0 8px 28px rgba(15, 23, 42, 0.08);
  --shadow-hover: 0 8px 24px rgba(79, 70, 229, 0.12);   /* indigo tint khi hover card */
  --shadow-modal: 0 24px 60px rgba(15, 23, 42, 0.25);
  --shadow-focus: 0 0 0 3px rgba(79, 70, 229, 0.22);   /* focus ring */
  --shadow-focus-soft: 0 0 0 3px rgba(79, 70, 229, 0.12); /* focus input */

  /* ============================================================
     BORDER
     ============================================================ */
  --border-color:        #e5e7eb;   /* border card mặc định */
  --border-color-strong: #d1d5db;   /* border input/button */
  --border-color-subtle: #f3f4f6;   /* divider trong card */

  /* ============================================================
     MOTION
     ============================================================ */
  --duration-fast:   120ms;
  --duration-normal: 150ms;
  --duration-slow:   200ms;
  --easing-standard: cubic-bezier(0.16, 1, 0.3, 1); /* smooth out */
  --easing-in-out:   cubic-bezier(0.4, 0, 0.2, 1);

  /* ============================================================
     Z-INDEX
     ============================================================ */
  --z-dropdown: 100;
  --z-sticky:   200;
  --z-modal:    1000;
  --z-toast:    1100;
}

/* ============================================================
   GLOBAL RESET — bắt buộc
   ============================================================ */
*, *::before, *::after {
  box-sizing: border-box;
}

html {
  color-scheme: light;
}

body {
  margin: 0;
  font-family: var(--font-sans);
  font-size: var(--text-base);
  line-height: var(--leading-normal);
  color: var(--color-gray-900);
  background: var(--bg-app);
  -webkit-font-smoothing: antialiased;
  -moz-osx-font-smoothing: grayscale;
}

button, input, select, textarea {
  font-family: inherit;
}
```

---

## 4. Typography Rules

### 4.1 Bảng phân vai font

| Vai trò                  | Font           | Size                   | Weight | Color                | Ghi chú                                            |
| ------------------------- | -------------- | ---------------------- | ------ | -------------------- | --------------------------------------------------- |
| **Page hero title** | sans           | `--text-2xl` (22px)  | 700    | `--color-gray-900` | `letter-spacing: -0.02em`                         |
| **Modal title**     | sans           | `--text-xl` (17px)   | 700    | `--color-gray-900` |                                                     |
| **Card title**      | sans           | `--text-lg` (15px)   | 700    | `--color-gray-900` |                                                     |
| **Form label**      | sans           | `--text-sm` (12px)   | 600    | `--color-gray-700` |                                                     |
| **Uppercase label** | sans           | `--text-2xs` (10px)  | 700    | `--color-gray-500` | UPPERCASE +`letter-spacing: 0.06em`               |
| **Body**            | sans           | `--text-base` (13px) | 400    | `--color-gray-900` |                                                     |
| **Secondary text**  | sans           | `--text-sm` (12px)   | 400    | `--color-gray-500` |                                                     |
| **Meta label**      | sans           | `--text-xs` (11px)   | 500    | `--color-gray-500` |                                                     |
| **ID / key / slug** | **mono** | `--text-xs` (11px)   | 400    | `--color-gray-500` |                                                     |
| **Code inline**     | **mono** | `--text-sm` (12px)   | 400    | `--color-gray-700` | bg`--color-gray-100`, radius 4px, padding 1px 6px |
| **Metric value**    | **mono** | `--text-md` (14px)   | 600    | `--color-gray-900` | `font-variant-numeric: tabular-nums`              |
| **Button label**    | sans           | `--text-base` (13px) | 600    | tùy variant         |                                                     |

### 4.2 Signature move — Uppercase section label

Bất cứ khi nào có "label phụ" ở đầu section (VD: "TRẠNG THÁI", "SẮP XẾP"), dùng pattern này:

```scss
.section-label {
  font-size: var(--text-2xs);          // 10px
  font-weight: var(--weight-bold);     // 700
  text-transform: uppercase;
  letter-spacing: var(--tracking-widest); // 0.06em
  color: var(--color-gray-500);
}
```

### 4.3 Numbers & timestamps

**Mọi** số liệu, ID, timestamp, key → mono + tabular-nums:

```scss
.metric-value,
.meta-chip__value,
.meta-row__value {
  font-family: var(--font-mono);
  font-variant-numeric: tabular-nums;
  font-size: var(--text-xs);
}
```

---

## 5. Spacing Rules

| Ngữ cảnh                        | Giá trị                                     |
| --------------------------------- | --------------------------------------------- |
| Gap giữa các section trong page | `--space-7` (20px)                          |
| Padding page                      | `--space-8` (24px)                          |
| Padding card (nhỏ)               | `--space-6` (16px)                          |
| Padding card (chính)             | `--space-7` (20px)                          |
| Padding card hero                 | `20px 24px`                                 |
| Gap giữa các field trong form   | `--space-6` (16px)                          |
| Gap giữa button trong toolbar    | `--space-3` (6px) hoặc `--space-4` (8px) |
| Gap giữa meta chip               | `--space-3` (6px)                           |
| Gap giữa card trong grid         | `--space-6` (16px)                          |
| Row height table                  | 36-40px                                       |
| Button height                     | 36px (md), 30px (sm), 24px (xs)               |
| Input height                      | 36px (md), 34px (sm)                          |
| Search input height               | 38px                                          |

---

## 6. Radius Rules

| Component                            | Radius                                                              |
| ------------------------------------ | ------------------------------------------------------------------- |
| Page hero, card chính               | `--radius-xl` (12px)                                              |
| Card nhỏ trong grid                 | `--radius-xl` (12px)                                              |
| Toolbar card                         | `--radius-lg` (10px)                                              |
| **Avatar (kể cả chữ cái)** | `--radius-lg` (10px) — **KHÔNG dùng 50%**                |
| Button, input, select                | `--radius-md` (8px)                                               |
| Badge, meta chip                     | `--radius-sm` (6px)                                               |
| Status pill, count badge             | `--radius-pill` (999px)                                           |
| Code inline, tag nhỏ                | `--radius-xs` (4px)                                               |
| Modal                                | `--radius-xl` (12px) — mobile bottom sheet: chỉ bo 2 góc trên |
| Tooltip                              | `--radius-sm` (6px)                                               |

---

## 7. Shadow Rules

**Nguyên tắc**: shadow phải **rất nhẹ**, chỉ để gợi depth, không được làm card "nổi bồng bềnh".

| Component             | Shadow                           |
| --------------------- | -------------------------------- |
| Card thường (nghỉ) | `--shadow-sm`                  |
| Card hover            | `--shadow-hover` (indigo tint) |
| Toolbar card          | `--shadow-sm`                  |
| Modal                 | `--shadow-modal`               |
| Dropdown              | `--shadow-lg`                  |
| Focus ring button     | `--shadow-focus`               |
| Focus input           | `--shadow-focus-soft`          |
| Card đang loading    | `--shadow-sm` (không đổi)   |

**KHÔNG được:**

- Shadow đen đậm trên card thường.
- `box-shadow: 0 10px 15px -3px rgba(0,0,0,0.1)` kiểu Tailwind `shadow-lg` trên card.
- Nhiều lớp shadow chồng nhau.

---

## 8. Color Usage Rules

### 8.1 Indigo — dùng ở 5 chỗ, KHÔNG hơn

1. **Primary button** (bg solid `--color-primary`).
2. **Focus ring** (`box-shadow` với indigo).
3. **Active state** (bg `--color-primary-soft`, text `--color-primary-dark`).
4. **Avatar gradient** (`linear-gradient(135deg, #6366f1, #8b5cf6)` — **NGOẠI LỆ duy nhất được dùng gradient**).
5. **Count badge** (bg `--color-primary-soft`, text `--color-primary-dark`).

### 8.2 Semantic — CHỈ cho status/alert

`--color-success`, `--color-danger`, `--color-warning`, `--color-info` **chỉ được xuất hiện ở**:

- Status pill
- Error banner / alert
- Meta row danger (VD: "Đã xóa lúc ...")
- Validation error

**KHÔNG** dùng `--color-success` cho "positive button" → dùng primary indigo.

### 8.3 Status pill — DOT + TEXT pattern

**Đây là replacement cho mọi emoji status.** Không bao giờ dùng emoji để chỉ status.

```html
<span class="status-pill status-pill--active">
  <span class="status-pill__dot"></span>
  Đang hoạt động
</span>
```

```scss
.status-pill {
  display: inline-flex;
  align-items: center;
  gap: var(--space-3);               // 6px
  padding: 3px 9px 3px 8px;
  border-radius: var(--radius-pill);
  font-size: var(--text-xs);
  font-weight: var(--weight-semibold);
  line-height: 1.4;
  white-space: nowrap;

  &__dot {
    width: 6px;
    height: 6px;
    border-radius: 50%;
    background: currentColor;
    flex-shrink: 0;
  }

  &--active  { background: var(--color-success-soft); color: var(--color-success); }
  &--deleted { background: var(--color-danger-soft);  color: var(--color-danger); }
  &--warning { background: var(--color-warning-soft); color: var(--color-warning); }
  &--info    { background: var(--color-info-soft);    color: var(--color-info); }
  &--neutral { background: var(--color-gray-100);     color: var(--color-gray-600); }
}
```

**Mapping từ trạng thái → variant:**

| Trạng thái                                          | Variant       |
| ----------------------------------------------------- | ------------- |
| active, running, online, success, completed, resolved | `--active`  |
| deleted, terminated, failed, offline, error           | `--deleted` |
| pending, warning, suspended, degraded                 | `--warning` |
| processing, info, opened                              | `--info`    |
| idle, draft, unknown                                  | `--neutral` |

---

## 9. Component Recipes — Copy Y Nguyên

AI **PHẢI** copy-paste từ đây, không tự chế.

### 9.1 Page Hero (bắt buộc cho mỗi page)

**HTML:**

```html
<header class="page-hero">
  <div class="page-hero__main">
    <div class="page-hero__title-row">
      <h1 class="page-hero__title">Tên trang</h1>
      <span class="count-badge">42</span>
    </div>
    <p class="page-hero__subtitle">Mô tả ngắn về trang này</p>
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

**SCSS:** (đã có trong team-list, dùng chung)

```scss
.page-hero {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: var(--space-8);
  padding: var(--space-7) var(--space-8);
  background: var(--bg-surface);
  border: 1px solid var(--border-color);
  border-radius: var(--radius-xl);
  box-shadow: var(--shadow-sm);
  flex-wrap: wrap;
  min-width: 0;

  &__main { flex: 1 1 480px; min-width: 0; }

  &__title-row {
    display: flex;
    align-items: center;
    gap: var(--space-4);
    flex-wrap: wrap;
    margin-bottom: var(--space-2);
  }

  &__title {
    margin: 0;
    font-size: var(--text-2xl);
    font-weight: var(--weight-bold);
    letter-spacing: var(--tracking-tight);
    color: var(--color-gray-900);
  }

  &__subtitle {
    margin: 0 0 var(--space-5);
    font-size: var(--text-base);
    line-height: var(--leading-normal);
    color: var(--color-gray-500);
    max-width: 640px;
  }

  &__meta {
    display: flex;
    flex-wrap: wrap;
    gap: var(--space-3);
  }

  &__actions {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-4);
    flex-shrink: 0;
  }
}
```

### 9.2 Count Badge

```scss
.count-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 26px;
  height: 22px;
  padding: 0 9px;
  border-radius: var(--radius-pill);
  background: var(--color-primary-soft);
  color: var(--color-primary-dark);
  font-family: var(--font-mono);
  font-size: var(--text-xs);
  font-weight: var(--weight-bold);
  font-variant-numeric: tabular-nums;
}
```

### 9.3 Meta Chip

```html
<span class="meta-chip">
  <span class="meta-chip__label">Page size:</span>
  <span class="meta-chip__value">20</span>
</span>
```

```scss
.meta-chip {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-2) var(--space-4);
  background: var(--color-gray-50);
  border: 1px solid var(--color-gray-100);
  border-radius: var(--radius-sm);
  font-size: var(--text-xs);
  line-height: 1.4;

  &__label { color: var(--color-gray-500); font-weight: var(--weight-semibold); }
  &__value { color: var(--color-gray-900); font-family: var(--font-mono); font-weight: var(--weight-semibold); }
}
```

### 9.4 Button

```scss
.btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: var(--space-3);
  height: 36px;
  padding: 0 var(--space-6);            // 16px
  border: 1px solid transparent;
  border-radius: var(--radius-md);
  font: inherit;
  font-size: var(--text-base);          // 13px
  font-weight: var(--weight-semibold);
  line-height: 1;
  white-space: nowrap;
  cursor: pointer;
  transition:
    background-color var(--duration-normal) var(--easing-standard),
    border-color var(--duration-normal) var(--easing-standard),
    color var(--duration-normal) var(--easing-standard),
    box-shadow var(--duration-normal) var(--easing-standard);

  svg { width: 15px; height: 15px; flex-shrink: 0; }

  &:focus-visible {
    outline: none;
    box-shadow: var(--shadow-focus);
  }

  &:disabled {
    opacity: 0.5;
    cursor: not-allowed;
  }

  // ---- Variants ----
  &--primary {
    background: var(--color-primary);
    color: #ffffff;
    &:hover:not(:disabled) {
      background: var(--color-primary-dark);
      box-shadow: 0 4px 12px rgba(79, 70, 229, 0.24);
    }
  }

  &--secondary {
    background: #ffffff;
    color: var(--color-gray-700);
    border-color: var(--color-gray-300);
    &:hover:not(:disabled) {
      background: var(--color-gray-50);
      border-color: var(--color-gray-400);
    }
  }

  &--ghost {
    background: transparent;
    color: var(--color-gray-600);
    &:hover:not(:disabled) {
      background: var(--color-gray-100);
      color: var(--color-gray-900);
    }
  }

  &--danger {
    background: #ffffff;
    color: var(--color-danger);
    border-color: var(--color-danger-border);
    &:hover:not(:disabled) {
      background: var(--color-danger-soft);
    }
  }

  &--sm {
    height: 30px;
    padding: 0 var(--space-5);
    font-size: var(--text-sm);
    svg { width: 13px; height: 13px; }
  }
}
```

### 9.5 Toolbar Card (search + filter)

```scss
.toolbar-card {
  display: flex;
  align-items: flex-end;
  gap: var(--space-6);
  padding: 14px var(--space-7);
  background: var(--bg-surface);
  border: 1px solid var(--border-color);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-sm);
  flex-wrap: wrap;
  min-width: 0;
}
```

### 9.6 Search Field

```scss
.search-field {
  position: relative;
  flex: 1 1 320px;
  min-width: 0;
  display: flex;
  align-items: center;

  &__icon {
    position: absolute;
    left: 12px;
    width: 16px; height: 16px;
    color: var(--color-gray-400);
    pointer-events: none;
  }

  &__input {
    width: 100%;
    height: 38px;
    padding: 0 38px 0 38px;
    background: var(--color-gray-50);
    border: 1px solid var(--color-gray-200);
    border-radius: var(--radius-md);
    font: inherit;
    font-size: var(--text-base);
    color: var(--color-gray-900);
    outline: none;
    transition: all var(--duration-normal) var(--easing-standard);

    &::placeholder { color: var(--color-gray-400); }
    &:hover { border-color: var(--color-gray-300); }
    &:focus {
      background: #ffffff;
      border-color: var(--color-primary);
      box-shadow: var(--shadow-focus-soft);
    }
  }

  &__clear {
    position: absolute;
    right: 8px;
    display: grid; place-items: center;
    width: 24px; height: 24px;
    padding: 0;
    border: 0;
    border-radius: var(--radius-sm);
    background: transparent;
    color: var(--color-gray-400);
    font-size: 16px; line-height: 1;
    cursor: pointer;
    &:hover { background: var(--color-gray-100); color: var(--color-gray-700); }
  }
}
```

### 9.7 Form Field (input, textarea, select)

```scss
.form-field {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);

  &__label {
    font-size: var(--text-sm);
    font-weight: var(--weight-semibold);
    color: var(--color-gray-700);
  }

  &__required { color: var(--color-danger); margin-left: 2px; }

  &__input,
  &__textarea {
    width: 100%;
    padding: 9px 12px;
    background: #ffffff;
    border: 1px solid var(--color-gray-300);
    border-radius: var(--radius-md);
    font: inherit;
    font-size: var(--text-base);
    color: var(--color-gray-900);
    line-height: var(--leading-normal);
    outline: none;
    transition: all var(--duration-normal) var(--easing-standard);

    &::placeholder { color: var(--color-gray-400); }

    &:hover:not(:focus):not(:read-only) {
      border-color: var(--color-gray-400);
    }

    &:focus {
      border-color: var(--color-primary);
      box-shadow: var(--shadow-focus-soft);
    }

    &:read-only {
      background: var(--color-gray-50);
      color: var(--color-gray-500);
      cursor: wait;
    }

    &--invalid {
      border-color: var(--color-danger);
      background: #fef2f2;
      &:focus { box-shadow: 0 0 0 3px rgba(220, 38, 38, 0.12); }
    }

    &--mono {
      font-family: var(--font-mono);
      font-size: var(--text-sm);
    }
  }

  &__textarea { min-height: 96px; resize: vertical; }

  &__help {
    margin: 0;
    font-size: var(--text-xs);
    color: var(--color-gray-500);
  }

  &__error {
    margin: 0;
    font-size: var(--text-xs);
    color: var(--color-danger);
  }
}
```

### 9.8 Data Card (trong grid)

```scss
.data-card {
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
  padding: var(--space-6) var(--space-7);
  background: var(--bg-surface);
  border: 1px solid var(--border-color);
  border-radius: var(--radius-xl);
  box-shadow: var(--shadow-sm);
  transition:
    border-color var(--duration-normal) var(--easing-standard),
    box-shadow var(--duration-normal) var(--easing-standard),
    transform var(--duration-normal) var(--easing-standard);

  &:hover {
    border-color: var(--color-primary-border);
    box-shadow: var(--shadow-hover);
    transform: translateY(-2px);
  }

  &--danger {
    background: #fffafa;
    border-color: var(--color-danger-border);
  }

  &__header {
    display: flex;
    align-items: flex-start;
    gap: var(--space-5);
    min-width: 0;
  }

  &__title {
    margin: 0;
    font-size: var(--text-lg);
    font-weight: var(--weight-bold);
    line-height: var(--leading-snug);
    color: var(--color-gray-900);
  }

  &__footer {
    display: flex;
    flex-direction: column;
    gap: var(--space-3);
    padding-top: var(--space-5);
    margin-top: auto;
    border-top: 1px solid var(--color-gray-100);
  }
}
```

### 9.9 Avatar (rounded square, KHÔNG circle)

```scss
.avatar {
  display: grid;
  place-items: center;
  width: 44px;
  height: 44px;
  flex-shrink: 0;
  border-radius: var(--radius-lg);      // 10px — KHÔNG dùng 50%
  background: linear-gradient(135deg, #6366f1, #8b5cf6);  // NGOẠI LỆ duy nhất
  color: #ffffff;
  font-size: var(--text-xl);
  font-weight: var(--weight-bold);
  box-shadow: 0 4px 10px rgba(99, 102, 241, 0.25);

  &--muted {
    background: linear-gradient(135deg, #9ca3af, #6b7280);
    box-shadow: 0 4px 10px rgba(107, 114, 128, 0.20);
  }
}
```

### 9.10 Meta Row (dòng meta trong card)

```scss
.meta-row {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  font-size: var(--text-xs);
  color: var(--color-gray-500);
  min-width: 0;

  &__icon {
    width: 13px; height: 13px;
    flex-shrink: 0;
    color: var(--color-gray-400);
  }

  &__value {
    margin-left: auto;
    font-family: var(--font-mono);
    font-size: var(--text-xs);
    color: var(--color-gray-700);
    font-variant-numeric: tabular-nums;
  }

  &--danger {
    color: var(--color-danger);
    .meta-row__icon,
    .meta-row__value { color: var(--color-danger); }
  }
}
```

### 9.11 Empty State

```scss
.state-card--empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--space-5);
  padding: 60px var(--space-8);
  background: var(--bg-surface);
  border: 1px solid var(--border-color);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-sm);
  text-align: center;

  h3 {
    margin: 0;
    font-size: var(--text-lg);
    font-weight: var(--weight-semibold);
    color: var(--color-gray-800);
  }

  p {
    margin: 0 0 var(--space-4);
    font-size: var(--text-base);
    color: var(--color-gray-500);
    max-width: 400px;
  }
}

.empty-illustration {
  display: grid;
  place-items: center;
  width: 56px;
  height: 56px;
  border-radius: var(--radius-lg);
  background: var(--color-primary-soft);
  color: var(--color-primary);
  margin-bottom: var(--space-2);

  svg { width: 28px; height: 28px; }
}
```

### 9.12 Error State

```scss
.state-card--error {
  display: flex;
  align-items: center;
  gap: var(--space-5);
  padding: var(--space-7) var(--space-8);
  background: #fef2f2;
  border: 1px solid var(--color-danger-border);
  border-radius: var(--radius-lg);
  color: var(--color-danger);

  .state-card__icon { width: 22px; height: 22px; flex-shrink: 0; }
  strong { display: block; font-size: var(--text-base); }
  p { margin: 2px 0 0; font-size: var(--text-sm); color: #991b1b; }
}
```

### 9.13 Modal

```scss
.modal-overlay {
  position: fixed;
  inset: 0;
  z-index: var(--z-modal);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: var(--space-7);
  background: rgba(15, 23, 42, 0.5);
  backdrop-filter: blur(3px);
  animation: fade-in var(--duration-normal) ease-out;
}

.modal {
  width: min(100%, 620px);
  max-height: calc(100dvh - 40px);
  overflow: hidden;
  display: flex;
  flex-direction: column;
  background: var(--bg-surface);
  border: 1px solid var(--border-color);
  border-radius: var(--radius-xl);
  box-shadow: var(--shadow-modal);
  animation: modal-in var(--duration-slow) var(--easing-standard);

  &__header {
    display: flex;
    justify-content: space-between;
    align-items: flex-start;
    gap: var(--space-6);
    padding: var(--space-7) var(--space-8);
    border-bottom: 1px solid var(--color-gray-100);
    flex-shrink: 0;
  }

  &__title {
    margin: 0 0 var(--space-2);
    font-size: var(--text-xl);
    font-weight: var(--weight-bold);
    letter-spacing: var(--tracking-tight);
    color: var(--color-gray-900);
  }

  &__subtitle {
    margin: 0;
    font-size: var(--text-sm);
    color: var(--color-gray-500);
    line-height: var(--leading-normal);
  }

  &__close {
    display: grid; place-items: center;
    width: 30px; height: 30px;
    flex-shrink: 0;
    padding: 0;
    border: 0;
    border-radius: var(--radius-sm);
    background: transparent;
    color: var(--color-gray-500);
    font-size: 22px; line-height: 1;
    cursor: pointer;
    transition: all var(--duration-normal) var(--easing-standard);

    &:hover:not(:disabled) {
      background: var(--color-gray-100);
      color: var(--color-gray-800);
    }
    &:focus-visible {
      outline: none;
      box-shadow: var(--shadow-focus);
    }
  }

  &__form {
    display: flex;
    flex-direction: column;
    gap: var(--space-6);
    padding: var(--space-8);
    overflow-y: auto;
    flex: 1 1 auto;
    min-height: 0;
  }

  &__footer {
    display: flex;
    justify-content: flex-end;
    gap: var(--space-4);
    padding-top: var(--space-6);
    margin-top: var(--space-4);
    border-top: 1px solid var(--color-gray-100);
  }
}

@keyframes modal-in {
  from { opacity: 0; transform: translateY(12px) scale(0.98); }
  to   { opacity: 1; transform: translateY(0) scale(1); }
}
@keyframes fade-in {
  from { opacity: 0; }
  to   { opacity: 1; }
}
```

### 9.14 Pagination

```scss
.pagination {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: var(--space-5);
  flex-wrap: wrap;
  padding: var(--space-5) var(--space-7);
  background: var(--bg-surface);
  border: 1px solid var(--border-color);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-sm);

  &__info { font-size: var(--text-sm); color: var(--color-gray-500); }
  &__actions { display: flex; gap: var(--space-4); }
}
```

### 9.15 Data Table

```scss
.data-table {
  width: 100%;
  border-collapse: collapse;
  font-size: var(--text-sm);            // 12px — dense

  th {
    padding: var(--space-3) var(--space-5);
    text-align: left;
    font-size: var(--text-2xs);
    font-weight: var(--weight-bold);
    text-transform: uppercase;
    letter-spacing: var(--tracking-widest);
    color: var(--color-gray-500);
    background: var(--color-gray-50);
    border-bottom: 1px solid var(--color-gray-200);
    white-space: nowrap;
  }

  td {
    padding: var(--space-4) var(--space-5);
    color: var(--color-gray-700);
    border-bottom: 1px solid var(--color-gray-100);
    vertical-align: middle;
    height: 40px;
  }

  tbody tr {
    transition: background-color var(--duration-fast) var(--easing-standard);
    &:hover { background: var(--bg-hover); }
    &:last-child td { border-bottom: none; }
  }

  code {
    font-family: var(--font-mono);
    font-size: var(--text-xs);
    color: var(--color-gray-700);
    background: var(--color-gray-100);
    padding: 1px 6px;
    border-radius: var(--radius-xs);
  }

  .cell--mono {
    font-family: var(--font-mono);
    font-size: var(--text-xs);
    color: var(--color-gray-500);
  }
}
```

**KHÔNG có:**

- Zebra stripe.
- Header nền đậm.
- Row height > 44px.

### 9.16 Loading Bar (khi refetch với data cũ còn)

```scss
.loading-bar {
  height: 2px;
  background: var(--color-gray-100);
  border-radius: var(--radius-pill);
  overflow: hidden;

  &__fill {
    width: 40%;
    height: 100%;
    background: linear-gradient(90deg, var(--color-primary), #8b5cf6);
    border-radius: inherit;
    animation: loading-sweep 1.4s ease-in-out infinite;
  }
}

@keyframes loading-sweep {
  0%   { transform: translateX(-100%); }
  100% { transform: translateX(350%); }
}
```

### 9.17 Spinner

```scss
.spinner {
  width: 28px;
  height: 28px;
  border: 3px solid var(--color-gray-200);
  border-top-color: var(--color-primary);
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

@keyframes spin { to { transform: rotate(360deg); } }
```

---

## 10. Layout Patterns

### 10.1 Page Layout — BẮT BUỘC

Mọi page **PHẢI** có cấu trúc:

```
┌─────────────────────────────────────────────────┐
│  Page Hero (card trắng, radius 12)              │
├─────────────────────────────────────────────────┤
│  Toolbar Card (search + filters)                │
├─────────────────────────────────────────────────┤
│  State Card (loading | error | empty)           │
│  HOẶC                                           │
│  Grid / Table / List content                    │
├─────────────────────────────────────────────────┤
│  Pagination (nếu có)                            │
└─────────────────────────────────────────────────┘
```

Wrapper:

```scss
.page-container {
  display: flex;
  flex-direction: column;
  gap: var(--space-7);                   // 20px
  padding: var(--space-8);               // 24px
  max-width: 1440px;
  margin: 0 auto;
  min-width: 0;
  font-family: var(--font-sans);
  font-size: var(--text-base);
  color: var(--color-gray-900);
}
```

### 10.2 Grid Cards

```scss
.card-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: var(--space-6);
  min-width: 0;
}
```

### 10.3 Two-Column Detail

```scss
.detail-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 320px;
  gap: var(--space-7);
  align-items: start;

  @media (max-width: 1024px) {
    grid-template-columns: 1fr;
  }
}

.detail-sidebar {
  position: sticky;
  top: var(--space-8);
  min-width: 0;
}
```

### 10.4 Split View (master-detail)

```scss
.split-view {
  display: grid;
  grid-template-columns: 300px minmax(0, 1fr);
  min-height: 480px;
  max-height: 640px;

  @media (max-width: 768px) {
    grid-template-columns: 1fr;
    max-height: none;
  }
}
```

### 10.5 Form Layout trong modal

```scss
.form-stack {
  display: flex;
  flex-direction: column;
  gap: var(--space-6);
}

.form-grid-2 {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: var(--space-6);

  @media (max-width: 640px) {
    grid-template-columns: 1fr;
  }
}
```

---

## 11. Icon Rules

- **Bắt buộc dùng SVG stroke icon**, không emoji.
- Bộ icon khuyến nghị: **Lucide** hoặc **Heroicons outline**.
- Kích thước:
  - Button md: **15px**
  - Button sm: **13px**
  - Nav sidebar: **14px**
  - Meta row: **13px**
  - Empty state: **28px**
  - Hero illustration: **32px**
- `stroke-width: 2` cho icon ≤ 16px, `1.5` cho icon > 16px.
- `stroke-linecap: round`, `stroke-linejoin: round`.
- Color = `currentColor`.
- **Không** dùng icon > 18px trong bất kỳ button nào.

---

## 12. Motion Rules

| Hành động      | Duration   | Easing                            |
| ----------------- | ---------- | --------------------------------- |
| Hover button/card | `120ms`  | `ease`                          |
| Focus ring        | `120ms`  | `ease`                          |
| Modal vào        | `200ms`  | `cubic-bezier(0.16, 1, 0.3, 1)` |
| Dropdown vào     | `150ms`  | `ease-out`                      |
| Loading bar sweep | `1400ms` | `ease-in-out` infinite          |
| Spinner           | `800ms`  | linear infinite                   |
| Fade in backdrop  | `150ms`  | `ease-out`                      |

**KHÔNG:**

- `transform: scale()` khi hover card (chỉ translateY).
- `transform: rotate()` cho anything ngoài spinner.
- Animation > 300ms ngoài loading state.
- Bounce/spring easing.

---

## 13. Responsive Rules

Breakpoints (dùng đúng 3 mốc này, KHÔNG tự thêm):

```scss
$bp-tablet: 1024px;
$bp-mobile: 768px;
$bp-small: 600px;
```

| Mốc          | Thay đổi                                                              |
| ------------- | ----------------------------------------------------------------------- |
| `≤ 1024px` | 2-col detail → 1 col. Sidebar bỏ sticky.                              |
| `≤ 900px`  | Page hero stack dọc. Toolbar stack dọc. Grid → 2 cột.               |
| `≤ 768px`  | Split view → 1 col. Grid → 1 cột.                                    |
| `≤ 600px`  | Modal → bottom sheet. Button trong modal full width. Pagination stack. |

Modal mobile:

```scss
@media (max-width: 600px) {
  .modal-overlay {
    padding: 0;
    align-items: flex-end;
  }
  .modal {
    width: 100%;
    max-height: 92dvh;
    border-radius: var(--radius-xl) var(--radius-xl) 0 0;
  }
  .modal__footer .btn {
    flex: 1;
    justify-content: center;
  }
}
```

---

## 14. Migration Guide — Chuyển code cũ sang style này

### 14.1 Search-and-replace toàn repo

| Tìm                                                           | Thay                                                              |
| -------------------------------------------------------------- | ----------------------------------------------------------------- |
| `#4F46E5`, `#6366F1`, `#4338CA` (trong component)        | `var(--color-primary)` hoặc `var(--color-primary-dark)`      |
| `#8b5cf6`, `#818cf8`, `#a5b4fc` (ngoài avatar gradient) | **xóa** — chỉ dùng ở avatar gradient                   |
| `#2563eb`, `#3b82f6` (accent xanh dương)                 | `var(--color-primary)`                                          |
| `#f4f7fb`, `#f5f6f8`, `#f9fafb` (nền page)              | `var(--bg-app)`                                                 |
| `#ffffff`, `white` (cho card)                              | `var(--bg-surface)`                                             |
| `#111827`, `#0f172a`                                       | `var(--color-gray-900)`                                         |
| `#6b7280`, `#64748b`                                       | `var(--color-gray-500)`                                         |
| `#e5e7eb`, `#e2e8f0`                                       | `var(--border-color)`                                           |
| `border-radius: 999px` (không phải avatar/pill)            | `var(--radius-sm)` hoặc `var(--radius-md)`                   |
| `border-radius: 50%` (avatar chữ)                           | `var(--radius-lg)`                                              |
| `font-size: 14px`                                            | `var(--text-base)` (13px)                                       |
| `box-shadow: 0 1px 3px rgba(0,0,0,0.06)`                     | `var(--shadow-sm)`                                              |
| `transition: all 0.3s`                                       | `transition: all var(--duration-normal) var(--easing-standard)` |

### 14.2 Emoji removal — mapping

| Emoji                        | Thay bằng                                                                                          |
| ---------------------------- | --------------------------------------------------------------------------------------------------- |
| 🟢 ✅                        | `<span class="status-pill status-pill--active"><span class="status-pill__dot"></span>Text</span>` |
| 🔴 ❌ ⛔                     | `status-pill--deleted`                                                                            |
| 🟡 ⚠️                      | `status-pill--warning`                                                                            |
| 🔵 ℹ️                      | `status-pill--info`                                                                               |
| ⏸ ⚪                        | `status-pill--neutral`                                                                            |
| 📦 🔍 📋 (trong empty state) | SVG icon trong`.empty-illustration`                                                               |

### 14.3 Thứ tự refactor

1. **`src/styles.scss`** — thêm tokens `:root` + global reset + body base.
2. **`app.scss`, `app.html`** — nền `--bg-app`, layout container.
3. **`topbar`, `sidebar`, `tab-history`** — chrome xung quanh.
4. **Button/Badge/Status component dùng chung** — remove emoji toàn bộ.
5. **Màn hình dashboard, service-list, team-list, process-instance-list**.
6. **Modal, form, table** các trang còn lại.
7. **Component feature-specific** làm dần.

---

## 15. Checklist trước khi commit

Trước khi AI trả kết quả, **BẮT BUỘC** verify:

- [ ] Không hardcode hex color ngoài `:root` tokens.
- [ ] Không có emoji trong UI (kiểm tra cả template + TS string).
- [ ] Không có `linear-gradient` ngoài avatar + loading bar.
- [ ] Không có `border-left: Xpx solid accent`.
- [ ] Không có dark mode / nền tối.
- [ ] Mọi card dùng `border: 1px solid var(--border-color)` + `box-shadow: var(--shadow-sm)`.
- [ ] Mọi button/input dùng `border-radius: var(--radius-md)` (8px).
- [ ] Avatar dùng `border-radius: var(--radius-lg)` — **KHÔNG 50%**.
- [ ] Body font-size = 13px (`var(--text-base)`).
- [ ] ID, key, timestamp, số liệu dùng `var(--font-mono)` + `tabular-nums`.
- [ ] Status dùng pattern `dot + text` với `.status-pill`.
- [ ] Uppercase label (nếu có) dùng `text-transform + letter-spacing: 0.06em`.
- [ ] Focus state = `box-shadow: var(--shadow-focus)` (indigo ring), KHÔNG dùng outline mặc định.
- [ ] Hover button chỉ đổi bg + border, KHÔNG translateY/scale.
- [ ] Hover card có `translateY(-2px)` + `var(--shadow-hover)`.
- [ ] Transition duration 120-200ms, easing `cubic-bezier(0.16, 1, 0.3, 1)` hoặc `ease`.
- [ ] Layout tuân thủ page-hero → toolbar → content → pagination.
- [ ] Modal mobile → bottom sheet (`align-items: flex-end`).
- [ ] Không có scroll ngang (kiểm tra `100vw` → đổi thành `100%`).

---

## 16. Reference Implementation — Copy từ đâu

Các file **đã đúng chuẩn**, dùng làm mẫu:

| Loại                              | File tham khảo                                                                                       |
| ---------------------------------- | ----------------------------------------------------------------------------------------------------- |
| **Page list hoàn chỉnh**   | `src/app/features/user/team/component/team-list.component.{html,scss}`                              |
| **Page detail hoàn chỉnh** | `src/app/features/service/service-detail/component/service-detail.component.{html,scss}`            |
| **Hero component**           | `src/app/features/service/service-detail/component/service-hero/service-hero.component.{html,scss}` |
| **Split view master-detail** | `src/app/features/service/service-detail/component/process-picker-list/`                            |
| **Modal phức tạp**         | `src/app/features/process-definition/process-definition-detail/modals/pd-archive-modal/`            |

**Khi tạo file mới** → mở 1 trong các file trên, copy cấu trúc, đổi nội dung.

---

## 17. Khi nào được phép phá rule

Chỉ **3 trường hợp**, và phải comment rõ trong code `// EXCEPTION(design-system): lý do`:

1. **Data visualization** (chart, sparkline, topology graph, BPMN diagram) — được dùng màu rực, animation phức tạp, gradient. Tham khảo `service-live-monitor`.
2. **Avatar gradient** — ngoại lệ duy nhất được dùng `linear-gradient` trong UI thường.
3. **Loading bar fill** — ngoại lệ cho gradient tiến trình.

Ngoài 3 case trên → **KHÔNG phá rule**. Nếu thực sự cần → **sửa file này trước**, rồi mới code.

---

## 18. Tóm tắt 1 dòng cho AI nhớ

> **Indigo `#4f46e5` accent duy nhất. Light mode. Card trắng + border gray-200 + shadow-sm. Body 13px Inter. ID/số liệu mono. Avatar rounded-square 10px + gradient indigo→violet. Status = dot + text (KHÔNG emoji). Page = hero card → toolbar → content → pagination. Radius: card 12, button/input 8, badge 6, pill 999. Focus = indigo ring 3px. Hover card: translateY(-2px) + shadow-hover. Không dark mode, không gradient ngoài avatar, không emoji, không màu accent thứ 2.**

---

## 19. Cách dùng file này với AI

**Prompt mẫu khi thêm feature:**

> Đọc `DESIGN_SYSTEM.md` ở root trước. Tạo feature X theo đúng style đó.
> Copy recipe từ section 9, không tự chế. Chạy checklist section 15 trước khi trả kết quả.
> Nếu thấy code hiện tại vi phạm → coi là bug, fix luôn trong PR này.

**Prompt mẫu khi refactor:**

> Đọc `DESIGN_SYSTEM.md`. Refactor `<path>` theo section 14.3 mục <n></n>.
> Báo cáo lại những chỗ đã đổi token và những chỗ còn vi phạm chưa fix được.

**Prompt mẫu khi user muốn style khác:**

> Style đó không nằm trong `DESIGN_SYSTEM.md`. Bạn xác nhận muốn cập nhật file spec trước không?
> Nếu có → tôi sẽ sửa file trước, rồi mới code.

---

## 20. Khi phát hiện file này thiếu

Nếu gặp case chưa được define:

1. **Không tự quyết.** Chọn giải pháp gần nhất đã có trong file.
2. Comment trong code: `// TODO(design-system): chưa có rule cho <case>`
3. Báo user để bổ sung vào file.

**Không bao giờ** được tự sáng tạo pattern mới mà không update file này trước.
