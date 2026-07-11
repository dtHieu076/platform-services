// tests/helpers/api-helper.ts
// -----------------------------------------------------------------------------
// Wrapper API trực tiếp cho EP-001.
// Mọi hàm log request/response ra frontend-test-log.txt qua Correlation-ID
// truyền vào (để trace ↔ backend-test-log.txt).
// -----------------------------------------------------------------------------

import { APIRequestContext, expect } from '@playwright/test';
import { writeApiRequest, writeApiResponse, writeStep } from './test-log-writer';

const BE = 'http://localhost:8080';

export interface ApiOpts {
    token: string;
    correlationId: string;
    environment?: string; // mặc định "dev"
}

function baseHeaders(opts: ApiOpts, extra: Record<string, string> = {}): Record<string, string> {
    return {
        Authorization: `Bearer ${opts.token}`,
        'X-Environment': opts.environment ?? 'dev',
        'X-Correlation-ID': opts.correlationId,
        ...extra,
    };
}

async function logAndReturn(
    method: string,
    url: string,
    opts: ApiOpts,
    reqBody: string | undefined,
    res: import('@playwright/test').APIResponse,
): Promise<{ status: number; body: any; text: string }> {
    writeApiRequest({ method, url, correlationId: opts.correlationId, body: reqBody });
    const text = await res.text();
    writeApiResponse({ url, status: res.status(), correlationId: opts.correlationId, body: text });
    let body: any = null;
    try {
        body = JSON.parse(text);
    } catch {
        /* not JSON */
    }
    return { status: res.status(), body, text };
}

// ============================================================================
// TEAMS
// ============================================================================

/** Lấy danh sách team ID để chọn owner cho test. Trả về [] nếu chưa có team. */
export async function listTeamIds(
    request: APIRequestContext,
    opts: ApiOpts,
): Promise<string[]> {
    const url = `${BE}/api/v1/teams?page=1&pageSize=10`;
    const res = await request.get(url, { headers: baseHeaders(opts) });
    const { body } = await logAndReturn('GET', url, opts, undefined, res);
    const arr = (body?.data ?? []) as any[];
    return arr.map((t) => t.id).filter(Boolean);
}

// ============================================================================
// PROCESS DEFINITIONS
// ============================================================================

export interface DeployInput {
    bpmnContent: string;
    filename: string;
    name: string;
    ownerTeamId: string | null; // null → để test negative case thiếu team
    changeSummary?: string;
    migrationPolicy?: 'keep_old' | 'migrate';
}

/**
 * POST /api/v1/process-definitions/deploy — multipart.
 * Nếu ownerTeamId=null hoặc name="", KHÔNG gửi trường đó (test negative).
 */
export async function deployProcess(
    request: APIRequestContext,
    input: DeployInput,
    opts: ApiOpts,
): Promise<{ status: number; body: any }> {
    const url = `${BE}/api/v1/process-definitions/deploy`;

    const requestPart: Record<string, unknown> = {
        deploySource: 'manual',
        changeSummary: input.changeSummary ?? 'test setup',
    };
    if (input.name) requestPart.name = input.name;
    if (input.ownerTeamId) requestPart.ownerTeamId = input.ownerTeamId;
    if (input.migrationPolicy) requestPart.migrationPolicy = input.migrationPolicy;

    writeStep(`API deploy filename="${input.filename}" size=${input.bpmnContent.length} name="${input.name}"`);

    const res = await request.post(url, {
        headers: {
            Authorization: `Bearer ${opts.token}`,
            'X-Environment': opts.environment ?? 'dev',
            'X-Correlation-ID': opts.correlationId,
        },
        multipart: {
            file: {
                name: input.filename,
                mimeType: 'application/xml',
                buffer: Buffer.from(input.bpmnContent, 'utf-8'),
            },
            // Chuyển phần JSON metadata thành một object có chỉ định mimeType rõ ràng
            request: {
                name: 'request',
                mimeType: 'application/json',
                buffer: Buffer.from(JSON.stringify(requestPart), 'utf-8'),
            },
        },
    });

    const { status, body } = await logAndReturn('POST', url, opts, JSON.stringify(requestPart), res);
    return { status, body };
}

/** POST /api/v1/process-definitions/validate — multipart. */
export async function validateBpmn(
    request: APIRequestContext,
    input: { bpmnContent: string; filename: string },
    opts: ApiOpts,
): Promise<{ status: number; body: any }> {
    const url = `${BE}/api/v1/process-definitions/validate`;
    writeStep(`API validate filename="${input.filename}" size=${input.bpmnContent.length}`);

    const res = await request.post(url, {
        headers: {
            Authorization: `Bearer ${opts.token}`,
            'X-Environment': opts.environment ?? 'dev',
            'X-Correlation-ID': opts.correlationId,
        },
        multipart: {
            file: {
                name: input.filename,
                mimeType: 'application/xml',
                buffer: Buffer.from(input.bpmnContent, 'utf-8'),
            },
        },
    });

    const { status, body } = await logAndReturn('POST', url, opts, undefined, res);
    return { status, body };
}

/** GET /api/v1/process-definitions/{id}. */
export async function getProcessById(
    request: APIRequestContext,
    id: string,
    opts: ApiOpts,
): Promise<{ status: number; body: any }> {
    const url = `${BE}/api/v1/process-definitions/${id}?includeBpmn=false&includeVersions=true`;
    const res = await request.get(url, { headers: baseHeaders(opts) });
    return await logAndReturn('GET', url, opts, undefined, res);
}

/** GET /api/v1/exists?processKey=... — dùng để verify không side-effect. */
export async function checkProcessKeyExists(
    request: APIRequestContext,
    processKey: string,
    opts: ApiOpts,
): Promise<{ status: number; body: any }> {
    const url = `${BE}/api/v1/exists?processKey=${encodeURIComponent(processKey)}`;
    const res = await request.get(url, { headers: baseHeaders(opts) });
    return await logAndReturn('GET', url, opts, undefined, res);
}

/** POST /api/v1/process-definitions/{id}/archive — cleanup helper. */
export async function archiveProcess(
    request: APIRequestContext,
    id: string,
    reason: string,
    force: boolean,
    opts: ApiOpts,
): Promise<number> {
    const url = `${BE}/api/v1/process-definitions/${id}/archive`;
    const bodyStr = JSON.stringify({ reason, force });
    const res = await request.post(url, {
        headers: baseHeaders(opts, { 'Content-Type': 'application/json' }),
        data: bodyStr,
    });
    const { status } = await logAndReturn('POST', url, opts, bodyStr, res);
    return status;
}

/** Best-effort cleanup: thử archive thường trước, không được thì force. Không throw. */
export async function safeCleanupProcess(
    request: APIRequestContext,
    id: string,
    opts: ApiOpts,
): Promise<void> {
    try {
        await archiveProcess(request, id, 'test cleanup - auto', false, opts);
    } catch {
        /* ignore */
    }
    try {
        await archiveProcess(request, id, 'test cleanup - force', true, opts);
    } catch {
        /* ignore */
    }
}

// ============================================================================
// LIST (US-002) – bổ sung
// ============================================================================

export interface ListParams {
    page?: number;
    pageSize?: number;
    status?: string;
    teamId?: string;
    search?: string;
    tags?: string[];
    sortBy?: string;
    sortDir?: 'asc' | 'desc';
}

/** GET /api/v1/process-definitions với đầy đủ filter. */
export async function listProcesses(
    request: APIRequestContext,
    params: ListParams,
    opts: ApiOpts,
): Promise<{ status: number; body: any }> {
    const u = new URL(`${BE}/api/v1/process-definitions`);
    u.searchParams.set('page', String(params.page ?? 1));
    u.searchParams.set('pageSize', String(params.pageSize ?? 20));
    if (params.status) u.searchParams.set('status', params.status);
    if (params.teamId) u.searchParams.set('teamId', params.teamId);
    if (params.search) u.searchParams.set('search', params.search);
    if (params.tags?.length) params.tags.forEach((t) => u.searchParams.append('tags', t));
    if (params.sortBy) u.searchParams.set('sortBy', params.sortBy);
    if (params.sortDir) u.searchParams.set('sortDir', params.sortDir);

    const res = await request.get(u.toString(), { headers: baseHeaders(opts) });
    return await logAndReturn('GET', u.toString(), opts, undefined, res);
}

// ============================================================================
// METADATA (US-010)
// ============================================================================

export interface UpdateMetadataInput {
    description?: string;
    tags?: string[];
}

/** PUT /api/v1/process-definitions/{id}/metadata. */
export async function updateMetadata(
    request: APIRequestContext,
    id: string,
    input: UpdateMetadataInput,
    opts: ApiOpts,
): Promise<{ status: number; body: any }> {
    const url = `${BE}/api/v1/process-definitions/${id}/metadata`;
    const bodyStr = JSON.stringify(input);
    const res = await request.put(url, {
        headers: baseHeaders(opts, { 'Content-Type': 'application/json' }),
        data: bodyStr,
    });
    return await logAndReturn('PUT', url, opts, bodyStr, res);
}

/** GET /api/v1/tags-master. */
export async function listMasterTags(
    request: APIRequestContext,
    opts: ApiOpts,
): Promise<{ status: number; body: any }> {
    const url = `${BE}/api/v1/tags-master?page=1&pageSize=1000`;
    const res = await request.get(url, { headers: baseHeaders(opts) });
    return await logAndReturn('GET', url, opts, undefined, res);
}

// ============================================================================
// SEED HELPER: tạo nhanh 1 process qua API cho test setup
// ============================================================================

export interface SeedInput {
    keyPrefix: string;
    ownerTeamId: string;
    namePrefix?: string;
    serviceTaskTopic?: string;
    tags?: string[];
}

export interface SeededProcess {
    id: string;
    bpmnProcessId: string;
    name: string;
    ownerTeamId: string;
    versionNumber: number;
}

/**
 * Seed 1 process. Import bpmn-factory bên trong để tránh circular.
 * Trả về processDefinitionId + bpmnProcessId để test dùng.
 */
export async function seedProcess(
    request: APIRequestContext,
    input: SeedInput,
    opts: ApiOpts,
): Promise<SeededProcess> {
    const { buildValidBpmn, uniqueProcessId } = await import('../testdata/bpmn-factory');
    const key = uniqueProcessId(input.keyPrefix);
    const name = `${input.namePrefix ?? 'QA seed'} ${key}`;
    const bpmn = buildValidBpmn({
        processId: key,
        serviceTaskTopic: input.serviceTaskTopic ?? 'seed.topic',
    });

    const res = await deployProcess(
        request,
        { bpmnContent: bpmn, filename: `${key}.bpmn`, name, ownerTeamId: input.ownerTeamId },
        opts,
    );
    if (res.status !== 201) {
        throw new Error(`Seed process fail (${res.status}): ${JSON.stringify(res.body)}`);
    }
    const id = res.body?.data?.processDefinitionId;
    if (!id) throw new Error('Seed process: response thiếu processDefinitionId');

    // Set tags nếu có
    if (input.tags?.length) {
        await updateMetadata(request, id, { description: 'seeded', tags: input.tags }, opts);
    }

    return {
        id,
        bpmnProcessId: key,
        name,
        ownerTeamId: input.ownerTeamId,
        versionNumber: res.body.data.versionNumber ?? 1,
    };
}

// ============================================================================
// LIFECYCLE ACTIONS (US-004, US-005, US-007, US-E1-012, US-E1-014)
// ============================================================================

/** POST /suspend */
export async function suspendProcess(
    request: APIRequestContext,
    id: string,
    input: { reason: string; suspendRunningInstances?: boolean },
    opts: ApiOpts,
): Promise<{ status: number; body: any }> {
    const url = `${BE}/api/v1/process-definitions/${id}/suspend`;
    const bodyStr = JSON.stringify(input);
    const res = await request.post(url, {
        headers: baseHeaders(opts, { 'Content-Type': 'application/json' }),
        data: bodyStr,
    });
    return await logAndReturn('POST', url, opts, bodyStr, res);
}

/** POST /activate */
export async function activateProcess(
    request: APIRequestContext,
    id: string,
    opts: ApiOpts,
): Promise<{ status: number; body: any }> {
    const url = `${BE}/api/v1/process-definitions/${id}/activate`;
    const res = await request.post(url, {
        headers: baseHeaders(opts),
    });
    return await logAndReturn('POST', url, opts, undefined, res);
}

/** POST /unarchive */
export async function unarchiveProcess(
    request: APIRequestContext,
    id: string,
    input: { bpmnProcessId: string; reason: string; confirm: boolean },
    opts: ApiOpts,
): Promise<{ status: number; body: any }> {
    const url = `${BE}/api/v1/process-definitions/${id}/unarchive`;
    const bodyStr = JSON.stringify(input);
    const res = await request.post(url, {
        headers: baseHeaders(opts, { 'Content-Type': 'application/json' }),
        data: bodyStr,
    });
    return await logAndReturn('POST', url, opts, bodyStr, res);
}

// ============================================================================
// SEED HELPERS bổ sung
// ============================================================================

/** Seed rồi suspend ngay để test activate/verify. */
export async function seedAndSuspendProcess(
    request: APIRequestContext,
    input: SeedInput,
    opts: ApiOpts,
): Promise<SeededProcess> {
    const seeded = await seedProcess(request, input, opts);
    const susp = await suspendProcess(
        request,
        seeded.id,
        { reason: 'seeded then suspended for test' },
        opts,
    );
    if (susp.status !== 200) {
        throw new Error(`Suspend seed fail: ${susp.status} ${susp.text}`);
    }
    return seeded;
}

/** Seed rồi archive ngay (không force) để test unarchive. */
export async function seedAndArchiveProcess(
    request: APIRequestContext,
    input: SeedInput,
    opts: ApiOpts,
): Promise<SeededProcess> {
    const seeded = await seedProcess(request, input, opts);
    const arch = await archiveProcess(
        request,
        seeded.id,
        'seeded then archived for test',
        false,
        opts,
    );
    if (arch !== 200) {
        throw new Error(`Archive seed fail (status=${arch})`);
    }
    return seeded;
}

// ============================================================================
// DIFF + OWNER + MIGRATE + TOPICS (LƯỢT 5)
// ============================================================================

/** GET /versions/diff */
export async function diffVersions(
    request: APIRequestContext,
    id: string,
    fromVersion: number,
    toVersion: number,
    opts: ApiOpts,
): Promise<{ status: number; body: any }> {
    const url = `${BE}/api/v1/process-definitions/${id}/versions/diff?fromVersion=${fromVersion}&toVersion=${toVersion}`;
    const res = await request.get(url, { headers: baseHeaders(opts) });
    return await logAndReturn('GET', url, opts, undefined, res);
}

/** PUT /owner */
export async function changeOwner(
    request: APIRequestContext,
    id: string,
    ownerTeamId: string,
    opts: ApiOpts,
): Promise<{ status: number; body: any }> {
    const url = `${BE}/api/v1/process-definitions/${id}/owner`;
    const bodyStr = JSON.stringify({ ownerTeamId });
    const res = await request.put(url, {
        headers: baseHeaders(opts, { 'Content-Type': 'application/json' }),
        data: bodyStr,
    });
    return await logAndReturn('PUT', url, opts, bodyStr, res);
}

/** POST /migrate */
export async function migrateInstances(
    request: APIRequestContext,
    id: string,
    input: {
        targetVersion: number;
        elementMapping?: Array<{ fromElementId: string; toElementId: string }>;
    },
    opts: ApiOpts,
): Promise<{ status: number; body: any }> {
    const url = `${BE}/api/v1/process-definitions/${id}/migrate`;
    const bodyStr = JSON.stringify(input);
    const res = await request.post(url, {
        headers: baseHeaders(opts, { 'Content-Type': 'application/json' }),
        data: bodyStr,
    });
    return await logAndReturn('POST', url, opts, bodyStr, res);
}

/** GET /topics */
export async function listReferencedTopics(
    request: APIRequestContext,
    id: string,
    opts: ApiOpts,
): Promise<{ status: number; body: any }> {
    const url = `${BE}/api/v1/process-definitions/${id}/topics`;
    const res = await request.get(url, { headers: baseHeaders(opts) });
    return await logAndReturn('GET', url, opts, undefined, res);
}

// ============================================================================
// SEED bổ sung: seed process 2 version cho test diff/migration
// ============================================================================

export interface SeedTwoVersionsInput extends SeedInput {
    v2ServiceTaskTopic?: string;
    v2AddExtraElement?: boolean;
}

/** Seed process rồi deploy thêm v2 để có 2 version cho diff/migration. */
export async function seedProcessWithTwoVersions(
    request: APIRequestContext,
    input: SeedTwoVersionsInput,
    opts: ApiOpts,
): Promise<SeededProcess & { v2ProcessKey: string }> {
    const { buildValidBpmn } = await import('../testdata/bpmn-factory');

    // v1
    const seeded = await seedProcess(request, input, opts);

    // v2 với topic khác + tùy chọn thêm element
    const v2Bpmn = buildValidBpmn({
        processId: seeded.bpmnProcessId,
        serviceTaskTopic: input.v2ServiceTaskTopic ?? 'v2.topic',
    });

    const r2 = await deployProcess(
        request,
        {
            bpmnContent: v2Bpmn,
            filename: `${seeded.bpmnProcessId}.bpmn`,
            name: seeded.name,
            ownerTeamId: seeded.ownerTeamId,
            changeSummary: 'v2 for diff/migration test',
        },
        opts,
    );
    if (r2.status !== 201) {
        throw new Error(`Deploy v2 fail: ${r2.status}`);
    }

    return { ...seeded, versionNumber: 2, v2ProcessKey: seeded.bpmnProcessId };
}