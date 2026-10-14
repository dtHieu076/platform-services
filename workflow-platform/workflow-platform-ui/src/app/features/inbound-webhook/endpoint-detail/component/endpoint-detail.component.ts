import { ChangeDetectionStrategy, Component, OnDestroy, OnInit, computed, effect, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Store } from '@ngrx/store';

import { ConfirmDialogService } from '../../../../share/ui/confirm-dialog/confirm-dialog.service';
import { DateRelativePipe } from '../../../../share/pipes/date-relative.pipe';
import { ShowSecretModalComponent } from '../../share/show-secret-modal.component';

import { EndpointDetailActions } from '../store/endpoint-detail.action';
import { selectEndpointDetailState } from '../store/endpoint-detail.reducer';
import { EndpointDetailTab } from '../types/endpoint-detail.state';

import { ConfigTabComponent } from '../tabs/config-tab/config-tab.component';
import { EventLogTabComponent } from '../tabs/event-log-tab/event-log-tab.component';
import { TestTabComponent } from '../tabs/test-tab/test-tab.component';
import { RotateKeyModalComponent } from '../modal/rotate-key-modal.component';
import { EventDetailModalComponent } from '../modal/event-detail-modal.component';

interface TabMeta {
  readonly key: EndpointDetailTab;
  readonly label: string;
  readonly badge?: () => number | null;
}

@Component({
  selector: 'app-endpoint-detail',
  standalone: true,
  imports: [
    CommonModule,
    RouterLink,
    ShowSecretModalComponent,
    ConfigTabComponent,
    EventLogTabComponent,
    TestTabComponent,
    RotateKeyModalComponent,
    EventDetailModalComponent,
  ],
  templateUrl: './endpoint-detail.component.html',
  styleUrl: './endpoint-detail.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class EndpointDetailComponent implements OnInit, OnDestroy {
  private readonly store = inject(Store);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly confirm = inject(ConfirmDialogService);

  protected readonly state = this.store.selectSignal(selectEndpointDetailState);

  protected readonly endpoint = computed(() => this.state()?.load.endpoint ?? null);
  protected readonly loadStatus = computed(() => this.state()?.load.status ?? 'idle');
  protected readonly loadError = computed(() => this.state()?.load.error ?? null);
  protected readonly activeTab = computed<EndpointDetailTab>(() => this.state()?.activeTab ?? 'config');
  protected readonly toggleStatus = computed(() => this.state()?.toggleEnabled.status ?? 'idle');
  protected readonly deleteStatus = computed(() => this.state()?.delete.status ?? 'idle');
  protected readonly rotatedSecret = computed(() => this.state()?.rotatedSecret ?? null);
  protected readonly eventCount = computed(() => this.state()?.events.pagination?.totalItems ?? 0);

  protected readonly endpointId = signal<string>('');

  protected readonly tabs: readonly TabMeta[] = [
    { key: 'config', label: 'Cấu hình' },
    { key: 'events', label: 'Event Log', badge: () => this.eventCount() },
    { key: 'test', label: 'Test' },
  ];

  constructor() {
    // Auto-handle rotate query param điều hướng từ list
    effect(() => {
      const endpoint = this.endpoint();
      if (!endpoint) return;
      const shouldRotate = this.route.snapshot.queryParamMap.get('rotate') === '1';
      if (shouldRotate) {
        this.store.dispatch(EndpointDetailActions.openRotateKeyModal());
        void this.router.navigate([], {
          relativeTo: this.route,
          queryParams: { rotate: null },
          queryParamsHandling: 'merge',
          replaceUrl: true,
        });
      }
    });
  }

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id') ?? '';
    this.endpointId.set(id);
    if (id) {
      this.store.dispatch(EndpointDetailActions.loadDetail({ id }));
    }
  }

  ngOnDestroy(): void {
    this.store.dispatch(EndpointDetailActions.reset());
  }

  protected onSetTab(tab: EndpointDetailTab): void {
    this.store.dispatch(EndpointDetailActions.setActiveTab({ tab }));
  }

  protected onRefresh(): void {
    if (this.endpointId()) {
      this.store.dispatch(EndpointDetailActions.refreshDetail());
    }
  }

  // ============================================================
  // Toggle enable / disable
  // ============================================================
  protected async onToggleEnabled(): Promise<void> {
    const endpoint = this.endpoint();
    if (!endpoint) return;

    if (endpoint.enabled) {
      const ok = await this.confirm
        .confirm({
          title: 'Tắt webhook endpoint?',
          message: `Endpoint "${endpoint.name}" sẽ ngừng nhận webhook. Bên thứ 3 gửi tới sẽ nhận HTTP 403.`,
          confirmLabel: 'Tắt',
        })
        .toPromise();
      if (!ok) return;
      this.store.dispatch(EndpointDetailActions.disableEndpoint({ id: endpoint.id }));
    } else {
      this.store.dispatch(EndpointDetailActions.enableEndpoint({ id: endpoint.id }));
    }
  }

  // ============================================================
  // Delete
  // ============================================================
  protected async onDelete(): Promise<void> {
    const endpoint = this.endpoint();
    if (!endpoint) return;

    const ok = await this.confirm
      .confirm({
        title: 'Xóa webhook endpoint?',
        message: `Endpoint "${endpoint.name}" sẽ bị xóa mềm. URL public sẽ trả 404. Event logs cũ vẫn được giữ lại.`,
        confirmLabel: 'Xóa',
      })
      .toPromise();
    if (!ok) return;

    this.store.dispatch(EndpointDetailActions.deleteEndpoint({ id: endpoint.id }));
    setTimeout(() => void this.router.navigate(['/inbound-webhooks']), 400);
  }

  // ============================================================
  // Rotate key
  // ============================================================
  protected onOpenRotateKey(): void {
    this.store.dispatch(EndpointDetailActions.openRotateKeyModal());
  }

  protected onCloseRotateKey(): void {
    this.store.dispatch(EndpointDetailActions.closeRotateKeyModal());
  }

  protected onConfirmRotate(reason: string): void {
    if (!this.endpointId()) return;
    this.store.dispatch(EndpointDetailActions.rotateKey({ id: this.endpointId(), reason }));
  }

  protected onDismissRotatedSecret(): void {
    this.store.dispatch(EndpointDetailActions.dismissRotatedSecret());
  }

  // ============================================================
  // Modal event detail
  // ============================================================
  protected onCloseEventDetail(): void {
    this.store.dispatch(EndpointDetailActions.closeEventDetail());
  }

  // ============================================================
  // Helpers cho template
  // ============================================================
  protected getProviderLabel(provider: string | null | undefined): string {
    switch (provider) {
      case 'payos':
        return 'PayOS';
      case 'stripe':
        return 'Stripe';
      case 'generic':
        return 'Generic';
      default:
        return '—';
    }
  }

  protected getActionLabel(actionType: string | null | undefined): string {
    switch (actionType) {
      case 'start_process':
        return 'Start Process';
      case 'correlate_message':
        return 'Correlate Message';
      case 'broadcast_signal':
        return 'Broadcast Signal';
      default:
        return '—';
    }
  }
}
