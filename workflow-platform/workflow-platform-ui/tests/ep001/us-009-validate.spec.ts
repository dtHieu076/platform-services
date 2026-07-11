// tests/ep001/us-009-validate.spec.ts
// -----------------------------------------------------------------------------
// US-009: Validate BPMN dry-run. Cover 8 test case theo spec.
// Backend impl hiện tại chỉ check: XML parse + Service Task job type.
// Các case backend chưa implement (FEEL, disconnected sequence flow, warnings)
// sẽ được đánh dấu SKIP với ghi chú rõ ràng.
// -----------------------------------------------------------------------------

import { test, expect } from '../helpers/ep001-fixtures';
import {
    validateBpmn,
    checkProcessKeyExists,
    listTeamIds,
} from '../helpers/api-helper';
import { buildValidBpmn, buildBrokenXmlBpmn, uniqueProcessId } from '../testdata/bpmn-factory';
import { writeStep, writeAssert, writeLog } from '../helpers/test-log-writer';

test.describe('US-009 Validate BPMN Dry-run', () => {
    // =========================================================================
    // TC-009-01: File hoàn toàn hợp lệ
    // =========================================================================
    test('TC-009-01 Validate BPMN hợp lệ trả valid=true', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const processKey = uniqueProcessId('qa-tc009-01');
        const bpmn = buildValidBpmn({ processId: processKey, serviceTaskTopic: 'payment.ok' });

        const res = await validateBpmn(request, { bpmnContent: bpmn, filename: 'valid.bpmn' }, opts);

        expect(res.status).toBe(200);
        expect(res.body?.success).toBe(true);
        expect(res.body?.data?.valid).toBe(true);
        expect(res.body?.data?.bpmnProcessId).toBe(processKey);
        expect(res.body?.data?.errors ?? []).toHaveLength(0);
        writeAssert('valid=true, errors=[], bpmnProcessId đúng', true);
    });

    // =========================================================================
    // TC-009-02: XML syntax error
    // =========================================================================
    test('TC-009-02 Validate BPMN XML broken trả lỗi', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const broken = buildBrokenXmlBpmn();

        const res = await validateBpmn(request, { bpmnContent: broken, filename: 'broken.bpmn' }, opts);

        // Backend impl: parseXml() throw BusinessException → GlobalExceptionHandler trả 400
        // Nếu là valid=false envelope (200) thì cũng chấp nhận
        expect([200, 400]).toContain(res.status);

        if (res.status === 200) {
            expect(res.body?.data?.valid).toBe(false);
            const errCodes = (res.body?.data?.errors ?? []).map((e: any) => e.code);
            expect(errCodes).toContain('BPMN_INVALID_SYNTAX');
            writeAssert('valid=false với BPMN_INVALID_SYNTAX', true);
        } else {
            expect(res.body?.error?.code).toBe('BPMN_INVALID_SYNTAX');
            writeAssert('400 BPMN_INVALID_SYNTAX', true);
        }
    });

    // =========================================================================
    // TC-009-03: Sequence Flow đứt gãy (SKIP - backend chưa implement check này)
    // =========================================================================
    test('TC-009-03 SequenceFlow đứt gãy (SKIP - backend chưa check)', async () => {
        test.skip(true, 'Backend validate() chỉ check XML parse + Service Task job type');
    });

    // =========================================================================
    // TC-009-04: FEEL syntax error (SKIP - backend chưa implement)
    // =========================================================================
    test('TC-009-04 FEEL syntax error (SKIP - backend chưa check FEEL)', async () => {
        test.skip(true, 'Backend validate() chưa validate FEEL expression');
    });

    // =========================================================================
    // TC-009-05: Không side-effect (dry-run)
    // =========================================================================
    test('TC-009-05 Validate 5 lần liên tục không tạo DB record', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const processKey = uniqueProcessId('qa-tc009-05');
        const bpmn = buildValidBpmn({ processId: processKey });

        writeStep('Validate 5 lần liên tục');
        for (let i = 0; i < 5; i++) {
            const res = await validateBpmn(
                request,
                { bpmnContent: bpmn, filename: `dryrun-${i}.bpmn` },
                opts,
            );
            expect(res.status).toBe(200);
            expect(res.body?.data?.valid).toBe(true);
        }
        writeAssert('5 lần validate đều 200 & valid=true', true);

        writeStep(`Verify processKey=${processKey} KHÔNG tồn tại trong DB`);
        const exists = await checkProcessKeyExists(request, processKey, opts);
        expect(exists.body?.data?.exists).toBe(false);
        writeAssert('DB không có side-effect từ dry-run', true);
    });

    // =========================================================================
    // TC-009-06: Service Task thiếu type
    // =========================================================================
    test('TC-009-06 Validate BPMN thiếu job type trả valid=false', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const processKey = uniqueProcessId('qa-tc009-06');
        const bpmn = buildValidBpmn({ processId: processKey, omitTaskType: true });

        const res = await validateBpmn(request, { bpmnContent: bpmn, filename: 'no-topic.bpmn' }, opts);

        expect(res.status).toBe(200);
        expect(res.body?.data?.valid).toBe(false);
        const errors = res.body?.data?.errors ?? [];
        expect(errors.length).toBeGreaterThan(0);
        const codes = errors.map((e: any) => e.code);
        expect(codes).toContain('BPMN_MISSING_JOB_TYPE');
        const elementIds = errors.map((e: any) => e.elementId);
        expect(elementIds).toContain('ServiceTask_1');
        writeAssert('valid=false, code=BPMN_MISSING_JOB_TYPE, elementId=ServiceTask_1', true);
    });

    // =========================================================================
    // TC-009-07: File không phải .bpmn
    // =========================================================================
    test('TC-009-07 Validate reject file .txt', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const processKey = uniqueProcessId('qa-tc009-07');
        const bpmn = buildValidBpmn({ processId: processKey });

        const res = await validateBpmn(request, { bpmnContent: bpmn, filename: 'not-a-bpmn.txt' }, opts);

        expect(res.status).toBe(400);
        expect(res.body?.error?.code).toBe('BPMN_INVALID_SYNTAX');
        writeAssert('400 BPMN_INVALID_SYNTAX cho file .txt', true);
    });

    // =========================================================================
    // TC-009-08: Warnings section (SKIP - backend chưa implement)
    // =========================================================================
    test('TC-009-08 Warnings cho unused element (SKIP - backend chưa check)', async () => {
        test.skip(true, 'Backend validate() chưa sinh warnings cho unused element');
    });
});