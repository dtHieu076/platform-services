# Instructions

- Following Playwright test failed.
- Explain why, be concise, respect Playwright best practices.
- Provide a snippet of code with the fix, if possible.

# Test info

- Name: ep001\us-010-metadata.spec.ts >> US-010 Metadata & Tags >> TC-010-06 Modal metadata có textarea description + input tags CSV
- Location: tests\ep001\us-010-metadata.spec.ts:138:9

# Error details

```
Error: expect(locator).toBeVisible() failed

Locator:  locator('pd-metadata-modal')
Expected: visible
Received: hidden
Timeout:  5000ms

Call log:
  - Expect "toBeVisible" with timeout 5000ms
  - waiting for locator('pd-metadata-modal')
    13 × locator resolved to <pd-metadata-modal _nghost-ng-c3184884799="" _ngcontent-ng-c2594987728="">…</pd-metadata-modal>
       - unexpected value "hidden"

```

```yaml
- text: Workflow Suite
- button "Toggle Sidebar":
  - img
- navigation:
  - list:
    - listitem:
      - link "Tổng quan":
        - /url: /dashboard
        - img
        - text: Tổng quan
    - listitem:
      - button "Quản lý người dùng":
        - img
        - text: Quản lý người dùng
        - img
    - listitem:
      - button "Tích hợp":
        - img
        - text: Tích hợp
        - img
    - listitem:
      - button "Quy trình":
        - img
        - text: Quy trình
        - img
    - listitem:
      - button "Vận hành":
        - img
        - text: Vận hành
        - img
    - listitem:
      - button "Báo cáo & Nhật ký":
        - img
        - text: Báo cáo & Nhật ký
        - img
    - listitem:
      - button "Cài đặt":
        - img
        - text: Cài đặt
        - img
- main:
  - button "Tìm kiếm":
    - img
  - button "Notifications":
    - img
  - button "Tiếng Việt":
    - text: VI
    - img
  - text: A
  - button "Đăng xuất":
    - img
  - link "Quay lại danh sách":
    - /url: /process-definitions
  - heading "QA seed qa-tc010-06-1783772094895-6s30wz" [level=1]
  - text: 🟢 Đang hoạt động
  - paragraph:
    - text: "BPMN Process ID:"
    - code: qa-tc010-06-1783772094895-6s30wz
  - button "Triển khai version mới"
  - button "Tạm ngưng"
  - button "Lưu trữ"
  - button "⋯ Thêm"
  - text: Đang chạy 0 Tạm ngưng 0 Sự cố 0 Hoàn tất 0
  - heading "Thông tin quy trình" [level=3]
  - text: Process ID 68c2cd11-35b7-4ac7-84bc-9a629792832d BPMN Process ID qa-tc010-06-1783772094895-6s30wz Phiên bản mới nhất v1 Team sở hữu Đội ngũ Nhân sự Ngày tạo 11/07/2026 19:14
  - heading "Mô tả & Tags" [level=3]
  - paragraph: Chưa có mô tả
  - status:
    - heading "Chưa có phiên bản nào" [level=3]
    - paragraph: Chưa có phiên bản nào
  - heading "Sơ đồ quy trình (v1)" [level=3]
  - img
  - list
  - link "Powered by bpmn.io":
    - /url: http://bpmn.io
    - img
  - button "+"
  - button "−"
  - button "⤢"
  - button "Lịch sử phiên bản"
  - button "Topics được tham chiếu"
  - text: v1 Deploy bởi Platform Administrator
  - paragraph: "\"test setup\""
  - button "Xem trên sơ đồ"
  - dialog "Cập nhật mô tả & tags":
    - heading "Cập nhật mô tả & tags" [level=2]
    - button "Đóng": ×
    - text: Mô tả
    - textbox "Mô tả chức năng của quy trình..."
    - text: Tags (phân cách bằng dấu phẩy)
    - 'textbox "ví dụ: order, payment, urgent"'
    - button "Hủy"
    - button "Lưu"
```

# Test source

```ts
  1  | // tests/helpers/metadata-modal-helper.ts
  2  | // -----------------------------------------------------------------------------
  3  | // UI helper cho modal "Sửa metadata" ở trang chi tiết.
  4  | // Code FE thực tế dùng input CSV (không phải chip grid như spec v1.6 mô tả).
  5  | // -----------------------------------------------------------------------------
  6  | 
  7  | import { Page, expect } from '@playwright/test';
  8  | import { writeStep } from './test-log-writer';
  9  | 
  10 | export async function openMetadataModal(page: Page): Promise<void> {
  11 |     writeStep('Mở dropdown "Thêm hành động"');
  12 |     await page.getByRole('button', { name: /Thêm|More/i }).first().click();
  13 | 
  14 |     writeStep('Chọn "Sửa metadata"');
  15 |     await page.getByRole('button', { name: /Sửa metadata|Edit metadata/i }).click();
  16 | 
> 17 |     await expect(page.locator('pd-metadata-modal')).toBeVisible({ timeout: 5_000 });
     |                                                     ^ Error: expect(locator).toBeVisible() failed
  18 | }
  19 | 
  20 | export async function fillMetadata(
  21 |     page: Page,
  22 |     input: { description?: string; tagsCsv?: string },
  23 | ): Promise<void> {
  24 |     if (input.description !== undefined) {
  25 |         writeStep(`Điền mô tả: "${input.description}"`);
  26 |         const desc = page.locator('pd-metadata-modal textarea[formControlName="description"]');
  27 |         await desc.fill(input.description);
  28 |     }
  29 |     if (input.tagsCsv !== undefined) {
  30 |         writeStep(`Điền tags CSV: "${input.tagsCsv}"`);
  31 |         const tagsInput = page.locator('pd-metadata-modal input[formControlName="tags"]');
  32 |         await tagsInput.fill(input.tagsCsv);
  33 |     }
  34 | }
  35 | 
  36 | export async function submitMetadata(page: Page): Promise<void> {
  37 |     writeStep('Bấm nút Lưu');
  38 |     await page
  39 |         .locator('pd-metadata-modal')
  40 |         .getByRole('button', { name: /^Lưu$|^Save$/i })
  41 |         .click();
  42 | 
  43 |     // Đợi modal đóng (actionSuccess close hoặc user click X)
  44 |     await expect(page.locator('pd-metadata-modal')).toBeHidden({ timeout: 5_000 });
  45 | }
```