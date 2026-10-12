import { ChangeDetectionStrategy, Component, computed, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { DateRelativePipe } from '../../../../../share/pipes/date-relative.pipe';
import { HealthCheckResponse, ServiceCredentialListItemResponse, WorkerResponse } from '../../../models';
import { WorkerSnapshot } from '../../../worker-status.store';
import { WorkerLiveDetailPanelComponent } from '../worker-live-detail-panel/worker-live-detail-panel.component';

export interface SidebarWorkerItem {
  readonly workerId: string;
  readonly lastHeartbeat: string | null;
}

@Component({
  selector: 'app-service-sidebar',
  standalone: true,
  imports: [CommonModule, DateRelativePipe, WorkerLiveDetailPanelComponent],
  templateUrl: './service-sidebar.component.html',
  styleUrl: './service-sidebar.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ServiceSidebarComponent {
  readonly credentials = input<ServiceCredentialListItemResponse[]>([]);
  readonly workers = input<SidebarWorkerItem[]>([]);
  readonly healthChecks = input<HealthCheckResponse[]>([]);
  readonly selectedWorker = input<WorkerSnapshot | null>(null);

  readonly viewAllCredentials = output<void>();
  readonly viewWorker = output<string>();
  readonly viewAllWorkers = output<void>();
  readonly closeWorkerPanel = output<void>();

  protected readonly activeCredentials = computed(() => this.credentials().filter((c) => !c.revokedAt));
  protected readonly topCredentials = computed(() => this.activeCredentials().slice(0, 3));

  protected readonly expiringSoon = computed(() => {
    const now = Date.now();
    const sevenDays = 7 * 24 * 60 * 60 * 1000;
    return this.activeCredentials().filter((c) => {
      if (!c.expiresAt) return false;
      const t = new Date(c.expiresAt).getTime();
      return t > now && t - now < sevenDays;
    });
  });

  protected readonly topWorkers = computed(() => this.workers().slice(0, 5));

  protected readonly recentHealthChecks = computed(() => this.healthChecks().slice(0, 5));

  protected readonly healthTrend = computed(() => {
    const list = this.recentHealthChecks();
    if (list.length === 0) return [];
    return [...list].reverse().map((h) => ({
      height: Math.min(100, Math.max(10, (h.latencyMs ?? 100) / 10)),
      status: h.status,
    }));
  });
}
