import {
    ChangeDetectionStrategy,
    Component,
    EventEmitter,
    HostListener,
    Input,
    Output,
    computed,
    signal
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { WorkerResponse } from '../../../../../core/api';
import { DateRelativePipe } from '../../../../../share/pipes/date-relative.pipe';

/**
 * Nhóm workers theo version — dùng khi groupByVersion = true.
 * Mỗi group render 1 section collapsible riêng.
 */
interface VersionGroup {
    version: string;
    workers: WorkerResponse[];
    count: number;
    isCollapsed: boolean;
}

/**
 * Presentational component hiển thị bảng workers.
 *
 * Không phụ thuộc vào NgRx store hoặc API service — chỉ nhận data qua Input
 * và emit event ra Output. Dùng chung cho 2 màn hình:
 *  - Tab Workers trong Service Detail (showServiceColumn = false)
 *  - Trang Workers cross-service /services/workers (showServiceColumn = true)
 *
 * US-029 Scenario 1 (bảng workers), US-076 tất cả scenarios (cross-service).
 */
@Component({
    selector: 'app-worker-table',
    standalone: true,
    imports: [CommonModule, RouterLink, DateRelativePipe],
    templateUrl: './worker-table.component.html',
    styleUrl: './worker-table.component.scss',
    changeDetection: ChangeDetectionStrategy.OnPush
})
export class WorkerTableComponent {
    // ----------------------------------------------------------------------
    // Inputs
    // ----------------------------------------------------------------------
    @Input({ required: true }) workers: WorkerResponse[] = [];

    /** Ẩn/hiện cột Service. False khi dùng trong Service Detail. */
    @Input() showServiceColumn: boolean = false;

    /** Hiện skeleton khi đang tải data. */
    @Input() loading: boolean = false;

    /** Ngưỡng heartbeat coi là stale (BR-060 Redis TTL 60s). */
    @Input() staleThresholdSec: number = 60;

    /** Nhóm workers theo version (US-076 Scenario 5). */
    @Input() groupByVersion: boolean = false;

    // ----------------------------------------------------------------------
    // Outputs
    // ----------------------------------------------------------------------
    @Output() refresh = new EventEmitter<void>();
    @Output() workerClick = new EventEmitter<WorkerResponse>();
    @Output() viewJobs = new EventEmitter<string>();

    // ----------------------------------------------------------------------
    // Drawer state (side drawer trượt từ phải khi click row)
    // ----------------------------------------------------------------------
    protected readonly selectedWorker = signal<WorkerResponse | null>(null);
    protected readonly drawerOpen = signal(false);

    /** Set các version đang bị collapse trong group view. */
    protected readonly collapsedVersions = signal<Set<string>>(new Set());

    // ----------------------------------------------------------------------
    // Computed metrics — hiển thị summary bar
    // ----------------------------------------------------------------------
    protected readonly totalWorkers = computed(() => this.workers?.length ?? 0);

    protected readonly distinctVersions = computed(() => {
        const set = new Set<string>();
        (this.workers ?? []).forEach(w => set.add(this.getVersion(w)));
        return set.size;
    });

    protected readonly distinctZones = computed(() => {
        const set = new Set<string>();
        (this.workers ?? []).forEach(w => {
            const z = this.getZone(w);
            if (z && z !== 'default') set.add(z);
        });
        return set.size;
    });

    /**
     * Nhóm workers theo version, sort giảm dần theo số lượng pods
     * (stable version thường có nhiều pods hơn canary).
     */
    protected readonly versionGroups = computed<VersionGroup[]>(() => {
        if (!this.groupByVersion) return [];

        const map = new Map<string, WorkerResponse[]>();
        (this.workers ?? []).forEach(w => {
            const version = this.getVersion(w);
            if (!map.has(version)) map.set(version, []);
            map.get(version)!.push(w);
        });

        const collapsed = this.collapsedVersions();
        return Array.from(map.entries())
            .map(([version, workers]) => ({
                version,
                workers,
                count: workers.length,
                isCollapsed: collapsed.has(version)
            }))
            .sort((a, b) => b.count - a.count);
    });

    // ----------------------------------------------------------------------
    // Field accessors — bọc truy cập metadata để dễ maintain nếu API đổi shape
    // ----------------------------------------------------------------------
    protected getWorkerId(w: WorkerResponse): string {
        return (w as any).workerId ?? '';
    }

    protected getServiceId(w: WorkerResponse): string {
        return (w as any).serviceId ?? '';
    }

    protected getServiceName(w: WorkerResponse): string {
        return (w as any).serviceName ?? '—';
    }

    protected getGrantedTopics(w: WorkerResponse): string[] {
        return (w as any).grantedTopics ?? [];
    }

    protected getMaxJobs(w: WorkerResponse): number | null {
        return (w as any).maxJobs ?? null;
    }

    protected getJobTimeoutMs(w: WorkerResponse): number | null {
        return (w as any).jobTimeoutMs ?? null;
    }

    protected getRegisteredAt(w: WorkerResponse): string | null {
        return (w as any).registeredAt ?? null;
    }

    protected getLastHeartbeat(w: WorkerResponse): string | null {
        return (w as any).lastHeartbeat ?? null;
    }

    protected getPodName(w: WorkerResponse): string {
        return (w as any).metadata?.podName ?? '—';
    }

    protected getVersion(w: WorkerResponse): string {
        return (w as any).metadata?.version ?? 'unknown';
    }

    protected getZone(w: WorkerResponse): string {
        return (w as any).metadata?.zone ?? 'default';
    }

    protected getStartedAt(w: WorkerResponse): string | null {
        return (w as any).metadata?.startedAt ?? null;
    }

    protected getSdkVersion(w: WorkerResponse): string {
        return (w as any).metadata?.sdkVersion ?? 'unknown';
    }

    // ----------------------------------------------------------------------
    // Worker ID display — cắt còn 20+8 ký tự cho gọn (US-076 UX)
    // ----------------------------------------------------------------------
    protected truncateWorkerId(id: string | undefined): string {
        if (!id) return '—';
        if (id.length <= 32) return id;
        return `${id.substring(0, 20)}...${id.substring(id.length - 8)}`;
    }

    // ----------------------------------------------------------------------
    // Heartbeat classification (US-076 Scenario 9)
    //  - < 30s   : hb-fresh (xanh)
    //  - 30-60s  : hb-warn  (vàng)
    //  - > 60s   : hb-stale (đỏ) + badge STALE
    // ----------------------------------------------------------------------
    protected getHeartbeatClass(w: WorkerResponse): string {
        const hb = this.getLastHeartbeat(w);
        if (!hb) return 'hb-unknown';

        const seconds = this.secondsSince(hb);
        if (seconds < 30) return 'hb-fresh';
        if (seconds < this.staleThresholdSec) return 'hb-warn';
        return 'hb-stale';
    }

    protected isStale(w: WorkerResponse): boolean {
        const hb = this.getLastHeartbeat(w);
        if (!hb) return false;
        return this.secondsSince(hb) > this.staleThresholdSec;
    }

    protected getStaleTooltip(w: WorkerResponse): string {
        const hb = this.getLastHeartbeat(w);
        if (!hb) return '';
        const seconds = this.secondsSince(hb);
        const remaining = this.staleThresholdSec - seconds;
        if (remaining <= 0) {
            return `Redis TTL đã hết hạn ${Math.abs(remaining)}s trước — Worker có thể đã chết`;
        }
        return `Redis TTL sẽ expire trong ~${remaining} giây`;
    }

    private secondsSince(isoTimestamp: string): number {
        const now = Date.now();
        const ts = new Date(isoTimestamp).getTime();
        return Math.floor((now - ts) / 1000);
    }

    // ----------------------------------------------------------------------
    // Version badge màu — hash-based cho consistency giữa các lần render
    //  (cùng 1 version luôn ra cùng 1 màu, đảm bảo UX ổn định)
    // ----------------------------------------------------------------------
    protected getVersionBadgeClass(version: string): string {
        if (!version || version === 'unknown') return 'version-unknown';
        let hash = 0;
        for (let i = 0; i < version.length; i++) {
            hash = ((hash << 5) - hash + version.charCodeAt(i)) | 0;
        }
        const paletteIndex = Math.abs(hash) % 6;
        return `version-palette-${paletteIndex}`;
    }

    // ----------------------------------------------------------------------
    // Row click → mở side drawer
    // ----------------------------------------------------------------------
    protected onRowClick(worker: WorkerResponse): void {
        this.selectedWorker.set(worker);
        this.drawerOpen.set(true);
        this.workerClick.emit(worker);
    }

    protected closeDrawer(): void {
        this.drawerOpen.set(false);
        // Delay clear selection để animation slide-out không mất data
        setTimeout(() => this.selectedWorker.set(null), 300);
    }

    /** Đóng drawer khi user nhấn Esc. */
    @HostListener('document:keydown.escape')
    protected onEscape(): void {
        if (this.drawerOpen()) this.closeDrawer();
    }

    // ----------------------------------------------------------------------
    // Drawer action handlers
    // ----------------------------------------------------------------------
    protected onCopyWorkerId(id: string | undefined): void {
        if (!id) return;
        navigator.clipboard.writeText(id).catch(() => {
            // Silently ignore — permission có thể bị block trên non-HTTPS
        });
    }

    protected onViewJobsClick(id: string | undefined): void {
        if (!id) return;
        this.viewJobs.emit(id);
    }

    // ----------------------------------------------------------------------
    // Group collapse toggle
    // ----------------------------------------------------------------------
    protected toggleGroup(version: string): void {
        this.collapsedVersions.update(prev => {
            const next = new Set(prev);
            if (next.has(version)) next.delete(version);
            else next.add(version);
            return next;
        });
    }

    // ----------------------------------------------------------------------
    // Refresh button → emit event ra container
    // ----------------------------------------------------------------------
    protected onRefresh(): void {
        this.refresh.emit();
    }

    // ----------------------------------------------------------------------
    // TrackBy — cho smooth update khi auto-refresh (US-076 Scenario 8)
    // ----------------------------------------------------------------------
    protected trackByWorkerId = (_: number, w: WorkerResponse): string => {
        return this.getWorkerId(w);
    };
}