// tests/ep001/us-e1-013-topics.spec.ts
// -----------------------------------------------------------------------------
// US-E1-013: Referenced Topics (Impact Analysis). Cover 7 TC.
// -----------------------------------------------------------------------------

import { test, expect } from '../helpers/ep001-fixtures';
import {
    listReferencedTopics,
    listTeamIds,
    safeCleanupProcess,
    seedProcess,
    deployProcess,
} from '../helpers/api-helper';
import { openDetailPage } from '../helpers/detail-page-helper';
import { buildValidBpmn, uniqueProcessId } from '../testdata/bpmn-factory';
import { writeStep, writeAssert } from '../helpers/test-log-writer';

const createdIds: string[] = [];

test.afterEach(async ({ request, adminToken, correlationId, apiEnv }) => {
    const opts = { token: adminToken, correlationId, environment: apiEnv };
    while (createdIds.length) {
        const id = createdIds.pop()!;
        await safeCleanupProcess(request, id, opts);
    }
});

test.describe('US-E1-013 Referenced Topics', () => {
    // =========================================================================
    // TC-E1-013-01: Topics đầy đủ metadata
    // =========================================================================
    test('TC-E1-013-01 GET /topics trả topic tham chiếu bởi BPMN', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        const uniqueTopic = `qa.topic.${Date.now()}`;
        const seeded = await seedProcess(
            request,
            { keyPrefix: 'qa-tce013-01', ownerTeamId: teams[0], serviceTaskTopic: uniqueTopic },
            opts,
        );
        createdIds.push(seeded.id);

        const res = await listReferencedTopics(request, seeded.id, opts);
        expect(res.status).toBe(200);
        expect(res.body?.success).toBe(true);
        expect(Array.isArray(res.body?.data)).toBe(true);

        // Phải chứa topic vừa deploy
        const topic = res.body.data.find((t: any) => t.topicName === uniqueTopic);
        expect(topic, `Không tìm thấy topic ${uniqueTopic} trong response`).toBeTruthy();
        expect(topic).toHaveProperty('serviceCount');
        expect(topic).toHaveProperty('onlineServiceCount');
        writeAssert(`Topic ${uniqueTopic} có serviceCount + onlineServiceCount`, true);
    });

    // =========================================================================
    // TC-E1-013-02: Topic chưa có service đăng ký → serviceCount=0
    // =========================================================================
    test('TC-E1-013-02 Topic mới không có service → count=0', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        const uniqueTopic = `qa.no-service.${Date.now()}`;
        const seeded = await seedProcess(
            request,
            { keyPrefix: 'qa-tce013-02', ownerTeamId: teams[0], serviceTaskTopic: uniqueTopic },
            opts,
        );
        createdIds.push(seeded.id);

        const res = await listReferencedTopics(request, seeded.id, opts);
        expect(res.status).toBe(200);

        const topic = res.body.data.find((t: any) => t.topicName === uniqueTopic);
        expect(topic).toBeTruthy();
        expect(topic.serviceCount ?? 0).toBe(0);
        expect(topic.onlineServiceCount ?? 0).toBe(0);
        writeAssert('serviceCount=0 và onlineServiceCount=0 cho topic mới', true);
    });

    // =========================================================================
    // TC-E1-013-03: Warning không online — SKIP (cần EP-004)
    // =========================================================================
    test('TC-E1-013-03 Warning topic không có worker online (SKIP - cần EP-004)', async () => {
        test.skip(true, 'Cần seed service + revoke worker online, thuộc EP-004');
    });

    // =========================================================================
    // TC-E1-013-04: Process không có Service Task → topics rỗng
    // =========================================================================
    test('TC-E1-013-04 Process chỉ có User Task/Gateway → topics=[]', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        // Sinh BPMN không có Service Task (chỉ Start → End)
        const processKey = uniqueProcessId('qa-tce013-04');
        const bpmnNoServiceTask = `<?xml version="1.0" encoding="UTF-8"?>
<bpmn:definitions xmlns:bpmn="http://www.omg.org/spec/BPMN/20100524/MODEL"
                  xmlns:zeebe="http://camunda.org/schema/zeebe/1.0"
                  id="Definitions_${processKey}"
                  targetNamespace="http://qa.test">
  <bpmn:process id="${processKey}" isExecutable="true">
    <bpmn:startEvent id="StartEvent_1"><bpmn:outgoing>Flow_1</bpmn:outgoing></bpmn:startEvent>
    <bpmn:endEvent id="EndEvent_1"><bpmn:incoming>Flow_1</bpmn:incoming></bpmn:endEvent>
    <bpmn:sequenceFlow id="Flow_1" sourceRef="StartEvent_1" targetRef="EndEvent_1" />
  </bpmn:process>
</bpmn:definitions>`;

        const deployed = await deployProcess(
            request,
            {
                bpmnContent: bpmnNoServiceTask,
                filename: `${processKey}.bpmn`,
                name: 'QA TC-E1-013-04 no service task',
                ownerTeamId: teams[0],
            },
            opts,
        );
        expect(deployed.status).toBe(201);
        const id = deployed.body.data.processDefinitionId;
        createdIds.push(id);

        const res = await listReferencedTopics(request, id, opts);
        expect(res.status).toBe(200);
        expect(res.body?.data ?? []).toEqual([]);
        writeAssert('Process không có Service Task → topics=[]', true);
    });

    // =========================================================================
    // TC-E1-013-05: Response < 3s (đọc từ shadow DB, không call Zeebe)
    // =========================================================================
    test('TC-E1-013-05 GET /topics response < 3s', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        const seeded = await seedProcess(request, { keyPrefix: 'qa-tce013-05', ownerTeamId: teams[0] }, opts);
        createdIds.push(seeded.id);

        const t0 = Date.now();
        const res = await listReferencedTopics(request, seeded.id, opts);
        const dt = Date.now() - t0;

        expect(res.status).toBe(200);
        expect(dt).toBeLessThan(3000);
        writeAssert(`Duration=${dt}ms < 3000ms`, true);
    });

    // =========================================================================
    // TC-E1-013-06: Chỉ đọc topic từ latest version
    // =========================================================================
    test('TC-E1-013-06 Chỉ đọc topics từ latest version', async ({
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        const uniqueV1Topic = `v1.only.${Date.now()}`;
        const uniqueV2Topic = `v2.only.${Date.now()}`;

        const seeded = await seedProcess(
            request,
            { keyPrefix: 'qa-tce013-06', ownerTeamId: teams[0], serviceTaskTopic: uniqueV1Topic },
            opts,
        );
        createdIds.push(seeded.id);

        writeStep('Deploy v2 với topic khác');
        const bpmnV2 = buildValidBpmn({
            processId: seeded.bpmnProcessId,
            serviceTaskTopic: uniqueV2Topic,
        });
        const r2 = await deployProcess(
            request,
            {
                bpmnContent: bpmnV2,
                filename: `${seeded.bpmnProcessId}.bpmn`,
                name: seeded.name,
                ownerTeamId: seeded.ownerTeamId,
                changeSummary: 'v2 different topic',
            },
            opts,
        );
        expect(r2.status).toBe(201);

        writeStep('GET /topics — chỉ có v2 topic, không có v1 topic');
        const res = await listReferencedTopics(request, seeded.id, opts);
        expect(res.status).toBe(200);
        const names = res.body.data.map((t: any) => t.topicName);

        expect(names).toContain(uniqueV2Topic);
        expect(names).not.toContain(uniqueV1Topic);
        writeAssert('Topics chỉ có v2, không có v1 (đọc latest version)', true);
    });

    // =========================================================================
    // TC-E1-013-07: UI hiển thị tab Topics
    // =========================================================================
    test('TC-E1-013-07 UI: tab Topics tham chiếu hiển thị', async ({
        loggedInPage,
        request,
        adminToken,
        correlationId,
        apiEnv,
    }) => {
        const opts = { token: adminToken, correlationId, environment: apiEnv };
        const teams = await listTeamIds(request, opts);
        expect(teams.length).toBeGreaterThan(0);

        const seeded = await seedProcess(request, { keyPrefix: 'qa-tce013-07', ownerTeamId: teams[0] }, opts);
        createdIds.push(seeded.id);

        await openDetailPage(loggedInPage, seeded.id);

        writeStep('Click tab Topics');
        await loggedInPage
            .getByRole('button', { name: /Topics được tham chiếu|Referenced topics/i })
            .first()
            .click();

        // Tab đã active
        const activeTab = loggedInPage.locator('.tab-btn.active');
        await expect(activeTab).toContainText(/Topics|Referenced/);
        writeAssert('Tab Topics active + có nội dung', true);
    });
});