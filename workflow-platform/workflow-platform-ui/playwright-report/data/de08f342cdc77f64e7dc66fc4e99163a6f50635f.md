# Instructions

- Following Playwright test failed.
- Explain why, be concise, respect Playwright best practices.
- Provide a snippet of code with the fix, if possible.

# Test info

- Name: ep001\us-007-archive.spec.ts >> US-007 Archive Definition >> TC-007-03 UI submit archive modal thành công
- Location: tests\ep001\us-007-archive.spec.ts:80:9

# Error details

```
Error: expect(locator).toBeVisible() failed

Locator:  locator('pd-archive-modal')
Expected: visible
Received: hidden
Timeout:  5000ms

Call log:
  - Expect "toBeVisible" with timeout 5000ms
  - waiting for locator('pd-archive-modal')
    13 × locator resolved to <pd-archive-modal _nghost-ng-c602754687="" _ngcontent-ng-c2594987728="">…</pd-archive-modal>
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
  - heading "QA seed qa-tc007-03-1783772075485-l3u5um" [level=1]
  - text: 🟢 Đang hoạt động
  - paragraph:
    - text: "BPMN Process ID:"
    - code: qa-tc007-03-1783772075485-l3u5um
  - button "Triển khai version mới"
  - button "Tạm ngưng"
  - button "Lưu trữ"
  - button "⋯ Thêm"
  - text: Đang chạy 0 Tạm ngưng 0 Sự cố 0 Hoàn tất 0
  - heading "Thông tin quy trình" [level=3]
  - text: Process ID 0c680227-eef5-48f1-b5da-4cf74211788d BPMN Process ID qa-tc007-03-1783772075485-l3u5um Phiên bản mới nhất v1 Team sở hữu Đội ngũ Nhân sự Ngày tạo 11/07/2026 19:14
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
  - dialog "Lưu trữ quy trình nghiệp vụ":
    - heading "Lưu trữ quy trình nghiệp vụ" [level=2]
    - button "Đóng": ×
    - paragraph: Hành động này sẽ ẩn quy trình khỏi danh sách hoạt động chính. Toàn bộ lịch sử instance vẫn được bảo toàn để phục vụ truy vấn báo cáo.
    - text: Lý do lưu trữ *
    - textbox "Nhập lý do lưu trữ (tối thiểu 10 ký tự)..."
    - button "Hủy"
    - button "Xác nhận lưu trữ" [disabled]
```

# Test source

```ts
  1   | // tests/helpers/lifecycle-modal-helper.ts
  2   | // -----------------------------------------------------------------------------
  3   | // UI helper cho các modal lifecycle: suspend / archive / force archive / unarchive.
  4   | // -----------------------------------------------------------------------------
  5   | 
  6   | import { Page, expect } from '@playwright/test';
  7   | import { writeStep } from './test-log-writer';
  8   | 
  9   | // ============ SUSPEND ============
  10  | 
  11  | export async function openSuspendModal(page: Page): Promise<void> {
  12  |     writeStep('Bấm nút Tạm ngưng');
  13  |     await page.getByRole('button', { name: /^Tạm ngưng$|^Suspend$/i }).click();
  14  |     await expect(page.locator('pd-suspend-modal')).toBeVisible({ timeout: 5_000 });
  15  | }
  16  | 
  17  | export async function submitSuspend(
  18  |     page: Page,
  19  |     input: { reason: string; suspendRunning?: boolean },
  20  | ): Promise<void> {
  21  |     const modal = page.locator('pd-suspend-modal');
  22  |     writeStep(`Điền reason: "${input.reason}"`);
  23  |     await modal.locator('textarea[formControlName="reason"]').fill(input.reason);
  24  | 
  25  |     if (input.suspendRunning) {
  26  |         writeStep('Tick checkbox "Tạm ngưng cả instances đang chạy"');
  27  |         await modal.locator('input[formControlName="suspendRunningInstances"]').check();
  28  |     }
  29  | 
  30  |     writeStep('Bấm Xác nhận tạm dừng');
  31  |     await modal.getByRole('button', { name: /Xác nhận tạm dừng|Confirm suspension/i }).click();
  32  | }
  33  | 
  34  | // ============ ARCHIVE (thường) ============
  35  | 
  36  | export async function openArchiveModal(page: Page): Promise<void> {
  37  |     writeStep('Bấm nút Lưu trữ');
  38  |     await page.getByRole('button', { name: /^Lưu trữ$|^Archive$/i }).click();
> 39  |     await expect(page.locator('pd-archive-modal')).toBeVisible({ timeout: 5_000 });
      |                                                    ^ Error: expect(locator).toBeVisible() failed
  40  | }
  41  | 
  42  | export async function submitArchive(page: Page, reason: string): Promise<void> {
  43  |     const modal = page.locator('pd-archive-modal');
  44  |     writeStep(`Điền reason: "${reason}"`);
  45  |     await modal.locator('textarea[formControlName="reason"]').fill(reason);
  46  | 
  47  |     writeStep('Bấm Xác nhận lưu trữ');
  48  |     await modal.getByRole('button', { name: /Xác nhận lưu trữ|Confirm archive/i }).click();
  49  | }
  50  | 
  51  | // ============ FORCE ARCHIVE ============
  52  | 
  53  | export async function openForceArchiveModal(page: Page): Promise<void> {
  54  |     writeStep('Bấm nút Lưu trữ (khi còn running → mở Force Archive)');
  55  |     await page.getByRole('button', { name: /^Lưu trữ$|^Archive$/i }).click();
  56  |     await expect(page.locator('pd-force-archive-modal')).toBeVisible({ timeout: 5_000 });
  57  | }
  58  | 
  59  | export async function submitForceArchive(
  60  |     page: Page,
  61  |     input: { bpmnProcessId: string; reason: string },
  62  | ): Promise<void> {
  63  |     const modal = page.locator('pd-force-archive-modal');
  64  |     writeStep(`Gõ lại bpmnProcessId="${input.bpmnProcessId}"`);
  65  |     await modal.locator('input[formControlName="bpmnProcessId"]').fill(input.bpmnProcessId);
  66  | 
  67  |     writeStep(`Điền reason`);
  68  |     await modal.locator('textarea[formControlName="reason"]').fill(input.reason);
  69  | 
  70  |     writeStep('Tick checkbox confirm');
  71  |     await modal.locator('input[formControlName="confirm"]').check();
  72  | 
  73  |     writeStep('Bấm nút Xác nhận ép buộc');
  74  |     await modal.getByRole('button', { name: /Xác nhận ép buộc|Confirm force archive/i }).click();
  75  | }
  76  | 
  77  | // ============ UNARCHIVE ============
  78  | 
  79  | export async function openUnarchiveModal(page: Page): Promise<void> {
  80  |     writeStep('Bấm nút Khôi phục quy trình');
  81  |     await page.getByRole('button', { name: /Khôi phục quy trình|Restore process/i }).click();
  82  |     await expect(page.locator('pd-unarchive-modal')).toBeVisible({ timeout: 5_000 });
  83  | }
  84  | 
  85  | export async function submitUnarchive(
  86  |     page: Page,
  87  |     input: { bpmnProcessId: string; reason: string },
  88  | ): Promise<void> {
  89  |     const modal = page.locator('pd-unarchive-modal');
  90  |     await modal.locator('input[formControlName="bpmnProcessId"]').fill(input.bpmnProcessId);
  91  |     await modal.locator('textarea[formControlName="reason"]').fill(input.reason);
  92  |     await modal.locator('input[formControlName="confirm"]').check();
  93  |     await modal.getByRole('button', { name: /Xác nhận khôi phục|Confirm restoration/i }).click();
  94  | }
  95  | 
  96  | // ============ DIFF MODAL ============
  97  | 
  98  | export async function openDiffModal(page: Page): Promise<void> {
  99  |     writeStep('Mở dropdown Thêm hành động');
  100 |     await page.getByRole('button', { name: /Thêm|More/i }).first().click();
  101 | 
  102 |     writeStep('Chọn "So sánh phiên bản"');
  103 |     await page.getByRole('button', { name: /So sánh phiên bản|Compare versions/i }).click();
  104 | 
  105 |     await expect(page.locator('pd-diff-modal')).toBeVisible({ timeout: 5_000 });
  106 | }
  107 | 
  108 | export async function submitDiff(page: Page, from: number, to: number): Promise<void> {
  109 |     const modal = page.locator('pd-diff-modal');
  110 |     writeStep(`Chọn from=v${from}, to=v${to}`);
  111 |     await modal.locator('select[formControlName="fromVersion"]').selectOption(String(from));
  112 |     await modal.locator('select[formControlName="toVersion"]').selectOption(String(to));
  113 | 
  114 |     writeStep('Bấm So sánh');
  115 |     await modal.getByRole('button', { name: /^So sánh$|^Compare$/i }).click();
  116 | }
  117 | 
  118 | // ============ OWNER MODAL ============
  119 | 
  120 | export async function openOwnerModal(page: Page): Promise<void> {
  121 |     writeStep('Mở dropdown Thêm hành động');
  122 |     await page.getByRole('button', { name: /Thêm|More/i }).first().click();
  123 | 
  124 |     writeStep('Chọn "Đổi team sở hữu"');
  125 |     await page.getByRole('button', { name: /Đổi team sở hữu|Change owner/i }).click();
  126 | 
  127 |     await expect(page.locator('pd-owner-modal')).toBeVisible({ timeout: 5_000 });
  128 | }
  129 | 
  130 | export async function submitOwner(page: Page, teamId: string): Promise<void> {
  131 |     const modal = page.locator('pd-owner-modal');
  132 |     writeStep(`Chọn ownerTeamId=${teamId}`);
  133 |     // pd-team-select là custom control có <select> bên trong
  134 |     await modal.locator('pd-team-select select').selectOption(teamId);
  135 | 
  136 |     writeStep('Bấm Xác nhận');
  137 |     await modal.getByRole('button', { name: /^Xác nhận$|^Confirm$/i }).click();
  138 | }
  139 | 
```