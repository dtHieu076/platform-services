import { ChangeDetectionStrategy, Component, OnInit, OnDestroy, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { Store } from '@ngrx/store';
import { Subject } from 'rxjs';
import { debounceTime, takeUntil } from 'rxjs/operators';

import { ConfirmDialogService } from '../../../../share/ui/confirm-dialog/confirm-dialog.service';
import { DateRelativePipe } from '../../../../share/pipes/date-relative.pipe';

import { WebhookEndpointResponse, WebhookProvider } from '../../models';
import { InboundWebhookListActions } from '../store/inbound-webhook-list.action';
import { selectInboundWebhookListState } from '../store/inbound-webhook-list.reducer';

@Component({
  selector: 'app-inbound-webhook-endpoint-list',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, DateRelativePipe],
  templateUrl: './endpoint-list.component.html',
  styleUrl: './endpoint-list.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class EndpointListComponent implements OnInit, OnDestroy {
  private readonly store = inject(Store);
  private readonly router = inject(Router);
  private readonly confirm = inject(ConfirmDialogService);

  private readonly destroy$ = new Subject<void>();
  private readonly searchDebounce$ = new Subject<string>();

  private readonly state = this.store.selectSignal(selectInboundWebhookListState);

  protected readonly items = computed<readonly WebhookEndpointResponse[]>(() => this.state()?.items ?? []);
  protected readonly status = computed(() => this.state()?.status ?? 'idle');
  protected readonly error = computed(() => this.state()?.error ?? null);
  protected readonly pagination = computed(() => this.state()?.pagination ?? null);
  protected readonly filter = computed(() => this.state()?.filter);
  protected readonly rowActionStatus = computed(() => this.state()?.rowActionStatus ?? {});

  protected readonly searchTerm = signal('');
  protected readonly providerFilter = signal<WebhookProvider | ''>('');
  protected readonly enabledFilter = signal<'all' | 'enabled' | 'disabled'>('all');

  ngOnInit(): void {
    this.searchDebounce$
      .pipe(debounceTime(300), takeUntil(this.destroy$))
      .subscribe((value) => this.applyFilter({ search: value, page: 1 }));

    this.reload();
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
    this.store.dispatch(InboundWebhookListActions.reset());
  }

  // ============================================================
  // Filters + pagination
  // ============================================================

  protected onSearchInput(event: Event): void {
    const value = (event.target as HTMLInputElement).value;
    this.searchTerm.set(value);
    this.searchDebounce$.next(value);
  }

  protected onProviderChange(value: WebhookProvider | ''): void {
    this.providerFilter.set(value);
    this.applyFilter({ provider: value || undefined, page: 1 });
  }

  protected onEnabledChange(value: 'all' | 'enabled' | 'disabled'): void {
    this.enabledFilter.set(value);
    const enabled = value === 'all' ? undefined : value === 'enabled';
    this.applyFilter({ enabled, page: 1 });
  }

  protected onPageChange(page: number): void {
    const p = this.pagination();
    if (!p || page < 1 || page > (p.totalPages ?? 1)) return;
    this.applyFilter({ page });
  }

  protected onPageSizeChange(size: number): void {
    this.applyFilter({ pageSize: size, page: 1 });
  }

  protected onRefresh(): void {
    this.store.dispatch(InboundWebhookListActions.refresh());
  }

  protected onClearFilters(): void {
    this.searchTerm.set('');
    this.providerFilter.set('');
    this.enabledFilter.set('all');
    this.applyFilter({
      search: undefined,
      provider: undefined,
      enabled: undefined,
      page: 1,
    });
  }

  private applyFilter(
    overrides: Partial<{ search: string; provider: string; enabled: boolean; page: number; pageSize: number }>,
  ): void {
    const patch: Record<string, unknown> = {};
    for (const [k, v] of Object.entries(overrides)) {
      if (v !== undefined) patch[k] = v;
      else if (k === 'search' || k === 'provider' || k === 'enabled') patch[k] = undefined;
    }
    this.store.dispatch(InboundWebhookListActions.loadList({ filter: patch as never }));
  }

  private reload(): void {
    // ✅ fix: bổ sung { filter: {} }
    this.store.dispatch(InboundWebhookListActions.loadList({ filter: {} }));
  }

  // ============================================================
  // Row actions
  // ============================================================

  protected onCreate(): void {
    void this.router.navigate(['/inbound-webhooks/new']);
  }

  protected onViewDetail(endpoint: WebhookEndpointResponse): void {
    void this.router.navigate(['/inbound-webhooks', endpoint.id]);
  }

  protected async onEnable(endpoint: WebhookEndpointResponse): Promise<void> {
    this.store.dispatch(InboundWebhookListActions.enableEndpoint({ id: endpoint.id }));
  }

  protected async onDisable(endpoint: WebhookEndpointResponse): Promise<void> {
    const ok = await this.confirm
      .confirm({
        title: 'Tắt webhook endpoint?',
        message: `Endpoint "${endpoint.name}" sẽ ngừng nhận webhook. Bên thứ 3 gửi tới sẽ nhận HTTP 403.`,
        confirmLabel: 'Tắt',
      })
      .toPromise();
    if (!ok) return;
    this.store.dispatch(InboundWebhookListActions.disableEndpoint({ id: endpoint.id }));
  }

  protected async onDelete(endpoint: WebhookEndpointResponse): Promise<void> {
    const ok = await this.confirm
      .confirm({
        title: 'Xóa webhook endpoint?',
        message: `Endpoint "${endpoint.name}" sẽ bị xóa mềm. URL public sẽ trả 404. Event logs cũ vẫn được giữ lại.`,
        confirmLabel: 'Xóa',
      })
      .toPromise();
    if (!ok) return;
    this.store.dispatch(InboundWebhookListActions.deleteEndpoint({ id: endpoint.id }));
  }

  protected async onRotateSecret(endpoint: WebhookEndpointResponse): Promise<void> {
    const ok = await this.confirm
      .confirm({
        title: 'Rotate Checksum Key?',
        message:
          `Checksum key mới sẽ được sinh và hiển thị DUY NHẤT một lần. ` +
          `Bạn phải cập nhật key mới vào dashboard ${endpoint.provider} ngay. ` +
          `Trong lúc chờ cập nhật, webhook sẽ verify thất bại.`,
        confirmLabel: 'Rotate',
      })
      .toPromise();
    if (!ok) return;
    void this.router.navigate(['/inbound-webhooks', endpoint.id], {
      queryParams: { rotate: '1' },
    });
  }

  // ============================================================
  // Template helpers
  // ============================================================

  protected actionLoading(id: string): boolean {
    return this.rowActionStatus()[id] === 'loading';
  }

  protected getProviderLabel(provider: WebhookProvider): string {
    switch (provider) {
      case 'payos':
        return 'PayOS';
      case 'stripe':
        return 'Stripe';
      default:
        return 'Generic';
    }
  }

  protected getActionLabel(actionType: string): string {
    switch (actionType) {
      case 'start_process':
        return 'Start Process';
      case 'correlate_message':
        return 'Correlate Message';
      case 'broadcast_signal':
        return 'Broadcast Signal';
      default:
        return actionType;
    }
  }

  protected getProviderBadgeClass(provider: WebhookProvider): string {
    return `badge-provider badge-provider--${provider}`;
  }
}
