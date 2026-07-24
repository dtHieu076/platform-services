# Instructions

- Following Playwright test failed.
- Explain why, be concise, respect Playwright best practices.
- Provide a snippet of code with the fix, if possible.

# Test info

- Name: ep001\us-007-archive.spec.ts >> US-007 Archive Definition >> TC-007-02 Archive reason được lưu đúng theo input (không hard-code)
- Location: tests\ep001\us-007-archive.spec.ts:58:9

# Error details

```
Error: expect(received).toBe(expected) // Object.is equality

Expected: "Custom archive reason 1783772071458"
Received: null
```

# Test source

```ts
  1   | // tests/ep001/us-007-archive.spec.ts
  2   | // -----------------------------------------------------------------------------
  3   | // US-007: Archive + Force Archive. Cover 11 TC.
  4   | // -----------------------------------------------------------------------------
  5   | 
  6   | import { test, expect } from '../helpers/ep001-fixtures';
  7   | import {
  8   |     archiveProcess,
  9   |     getProcessById,
  10  |     listTeamIds,
  11  |     safeCleanupProcess,
  12  |     seedProcess,
  13  |     listProcesses,
  14  | } from '../helpers/api-helper';
  15  | import { openDetailPage } from '../helpers/detail-page-helper';
  16  | import { openArchiveModal, submitArchive } from '../helpers/lifecycle-modal-helper';
  17  | import { writeStep, writeAssert } from '../helpers/test-log-writer';
  18  | 
  19  | const createdIds: string[] = [];
  20  | 
  21  | test.afterEach(async ({ request, adminToken, correlationId, apiEnv }) => {
  22  |     const opts = { token: adminToken, correlationId, environment: apiEnv };
  23  |     while (createdIds.length) {
  24  |         const id = createdIds.pop()!;
  25  |         await safeCleanupProcess(request, id, opts);
  26  |     }
  27  | });
  28  | 
  29  | test.describe('US-007 Archive Definition', () => {
  30  |     // =========================================================================
  31  |     // TC-007-01: Archive thành công qua API
  32  |     // =========================================================================
  33  |     test('TC-007-01 Archive process không có instance → status=archived', async ({
  34  |         request,
  35  |         adminToken,
  36  |         correlationId,
  37  |         apiEnv,
  38  |     }) => {
  39  |         const opts = { token: adminToken, correlationId, environment: apiEnv };
  40  |         const teams = await listTeamIds(request, opts);
  41  |         expect(teams.length).toBeGreaterThan(0);
  42  | 
  43  |         const seeded = await seedProcess(request, { keyPrefix: 'qa-tc007-01', ownerTeamId: teams[0] }, opts);
  44  |         // Không push createdIds vì sẽ archive
  45  |         const status = await archiveProcess(request, seeded.id, 'End of life 2026', false, opts);
  46  |         expect(status).toBe(200);
  47  | 
  48  |         const detail = await getProcessById(request, seeded.id, opts);
  49  |         expect(detail.body?.data?.status).toBe('archived');
  50  |         expect(detail.body?.data?.archivedAt).toBeTruthy();
  51  |         expect(detail.body?.data?.archivedReason).toContain('End of life');
  52  |         writeAssert('Process status=archived, archivedAt set, reason đúng', true);
  53  |     });
  54  | 
  55  |     // =========================================================================
  56  |     // TC-007-02: Reason động — verify được truyền vào backend
  57  |     // =========================================================================
  58  |     test('TC-007-02 Archive reason được lưu đúng theo input (không hard-code)', async ({
  59  |         request,
  60  |         adminToken,
  61  |         correlationId,
  62  |         apiEnv,
  63  |     }) => {
  64  |         const opts = { token: adminToken, correlationId, environment: apiEnv };
  65  |         const teams = await listTeamIds(request, opts);
  66  |         expect(teams.length).toBeGreaterThan(0);
  67  | 
  68  |         const seeded = await seedProcess(request, { keyPrefix: 'qa-tc007-02', ownerTeamId: teams[0] }, opts);
  69  |         const customReason = `Custom archive reason ${Date.now()}`;
  70  |         await archiveProcess(request, seeded.id, customReason, false, opts);
  71  | 
  72  |         const detail = await getProcessById(request, seeded.id, opts);
> 73  |         expect(detail.body?.data?.archivedReason).toBe(customReason);
      |                                                   ^ Error: expect(received).toBe(expected) // Object.is equality
  74  |         writeAssert('archivedReason = reason từ request (không hard-code)', true);
  75  |     });
  76  | 
  77  |     // =========================================================================
  78  |     // TC-007-03: UI submit modal archive
  79  |     // =========================================================================
  80  |     test('TC-007-03 UI submit archive modal thành công', async ({
  81  |         loggedInPage,
  82  |         request,
  83  |         adminToken,
  84  |         correlationId,
  85  |         apiEnv,
  86  |     }) => {
  87  |         const opts = { token: adminToken, correlationId, environment: apiEnv };
  88  |         const teams = await listTeamIds(request, opts);
  89  |         expect(teams.length).toBeGreaterThan(0);
  90  | 
  91  |         const seeded = await seedProcess(request, { keyPrefix: 'qa-tc007-03', ownerTeamId: teams[0] }, opts);
  92  |         // Sẽ archive → không add createdIds
  93  | 
  94  |         await openDetailPage(loggedInPage, seeded.id);
  95  |         await openArchiveModal(loggedInPage);
  96  |         const reason = `UI archive reason ${Date.now()}`;
  97  |         await submitArchive(loggedInPage, reason);
  98  | 
  99  |         // Đợi backend + refresh
  100 |         await loggedInPage.waitForTimeout(1000);
  101 | 
  102 |         const detail = await getProcessById(request, seeded.id, opts);
  103 |         expect(detail.body?.data?.status).toBe('archived');
  104 |         expect(detail.body?.data?.archivedReason).toBe(reason);
  105 |         writeAssert('UI archive OK, reason động', true);
  106 |     });
  107 | 
  108 |     // =========================================================================
  109 |     // TC-007-04: Reason < 10 ký tự → 400
  110 |     // =========================================================================
  111 |     test('TC-007-04 Archive reason < 10 ký tự → 400', async ({
  112 |         request,
  113 |         adminToken,
  114 |         correlationId,
  115 |         apiEnv,
  116 |     }) => {
  117 |         const opts = { token: adminToken, correlationId, environment: apiEnv };
  118 |         const teams = await listTeamIds(request, opts);
  119 |         expect(teams.length).toBeGreaterThan(0);
  120 | 
  121 |         const seeded = await seedProcess(request, { keyPrefix: 'qa-tc007-04', ownerTeamId: teams[0] }, opts);
  122 |         createdIds.push(seeded.id);
  123 | 
  124 |         const status = await archiveProcess(request, seeded.id, 'short', false, opts);
  125 |         expect(status).toBe(400);
  126 |         writeAssert('Response 400 khi reason < 10 ký tự', true);
  127 |     });
  128 | 
  129 |     // =========================================================================
  130 |     // TC-007-05: force=true chấp nhận (khi có/không running đều nên chạy được)
  131 |     // =========================================================================
  132 |     test('TC-007-05 Archive force=true chấp nhận', async ({
  133 |         request,
  134 |         adminToken,
  135 |         correlationId,
  136 |         apiEnv,
  137 |     }) => {
  138 |         const opts = { token: adminToken, correlationId, environment: apiEnv };
  139 |         const teams = await listTeamIds(request, opts);
  140 |         expect(teams.length).toBeGreaterThan(0);
  141 | 
  142 |         const seeded = await seedProcess(request, { keyPrefix: 'qa-tc007-05', ownerTeamId: teams[0] }, opts);
  143 |         const status = await archiveProcess(request, seeded.id, 'Force archive test 20+ chars OK', true, opts);
  144 |         expect(status).toBe(200);
  145 |         writeAssert('force=true archive OK', true);
  146 |     });
  147 | 
  148 |     // =========================================================================
  149 |     // TC-007-06: SKIP — case sensitive strict chỉ ràng buộc ở UI Force Archive Modal
  150 |     // =========================================================================
  151 |     test('TC-007-06 Force Archive UI check case sensitive (SKIP - cần instance running)', async () => {
  152 |         test.skip(true, 'Force Archive modal chỉ mở khi có runningCount > 0');
  153 |     });
  154 | 
  155 |     // =========================================================================
  156 |     // TC-007-07: SKIP tương tự
  157 |     // =========================================================================
  158 |     test('TC-007-07 Force Archive reason < 20 ký tự (SKIP)', async () => {
  159 |         test.skip(true, 'Force Archive modal chỉ mở khi có runningCount > 0');
  160 |     });
  161 | 
  162 |     // =========================================================================
  163 |     // TC-007-08: SKIP tương tự
  164 |     // =========================================================================
  165 |     test('TC-007-08 Force Archive thiếu confirm checkbox (SKIP)', async () => {
  166 |         test.skip(true, 'Force Archive modal chỉ mở khi có runningCount > 0');
  167 |     });
  168 | 
  169 |     // =========================================================================
  170 |     // TC-007-09: Soft delete — bản ghi vẫn tồn tại
  171 |     // =========================================================================
  172 |     test('TC-007-09 Archive là soft delete — GET detail vẫn trả về', async ({
  173 |         request,
```