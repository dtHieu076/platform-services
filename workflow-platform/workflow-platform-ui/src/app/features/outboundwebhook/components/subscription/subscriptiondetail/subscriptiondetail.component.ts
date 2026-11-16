import { ChangeDetectionStrategy, Component, OnInit, inject } from '@angular/core';
import { DatePipe } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Store } from '@ngrx/store';
import { SharedCacheService } from '../../../../../core/cache/shared-cache.service';
import { ConfirmDialogService } from '../../../../../share/ui/confirm-dialog/confirm-dialog.service';
import { OutboundWebhookActions } from '../../../store/outboundwebhook.actions';
import { selectSubscriptionDetailViewModel } from '../../../store/outboundwebhook.selectors';
import { EndpointStatusComponent } from '../../shared/endpointstatus/endpointstatus.component';
import { buildOutboundWebhookRuleSummary } from '../../shared/outboundwebhook.util';
@Component({
  selector: 'app-outboundwebhook-subscriptiondetail',
  standalone: true,
  imports: [DatePipe, RouterLink, EndpointStatusComponent],
  templateUrl: './subscriptiondetail.component.html',
  styleUrl: './subscriptiondetail.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SubscriptionDetailComponent implements OnInit {
  private readonly store = inject(Store);
  private readonly route = inject(ActivatedRoute);
  private readonly confirm = inject(ConfirmDialogService);
  protected readonly cache = inject(SharedCacheService);
  readonly vm = this.store.selectSignal(selectSubscriptionDetailViewModel);
  ngOnInit(): void {
    // Nạp cache danh sách nhóm để hiển thị tên team thay vì UUID
    this.cache.ensureTeams().subscribe();
    this.loadData();
  }
  refresh(): void {
    this.loadData();
  }
  summary() {
    const subscription = this.vm().subscription;
    if (!subscription) {
      return null;
    }
    return buildOutboundWebhookRuleSummary(
      subscription.eventTypes,
      subscription.filter,
      subscription.trigger,
      subscription.deliveryPolicy,
      this.vm().eventTypes,
    );
  }
  getTeamName(teamId: string): string {
    if (!teamId) return '—';
    const team = this.cache.teams().find((t) => t.id === teamId);
    return team?.displayName || team?.name || teamId;
  }
  pause(): void {
    const subscriptionId = this.id();
    if (subscriptionId) {
      this.store.dispatch(OutboundWebhookActions.pauseSubscription({ subscriptionId }));
    }
  }
  activate(): void {
    const subscriptionId = this.id();
    if (subscriptionId) {
      this.store.dispatch(OutboundWebhookActions.activateSubscription({ subscriptionId }));
    }
  }
  async delete(): Promise<void> {
    const subscriptionId = this.id();
    if (!subscriptionId) return;
    const ok = await this.confirm
      .confirm({
        title: 'Xóa quy tắc gửi?',
        message: `Quy tắc "${this.vm().subscription?.name}" sẽ bị xóa. Hệ thống sẽ ngừng phát dữ liệu sự kiện cho quy tắc này.`,
        confirmLabel: 'Xóa quy tắc',
      })
      .toPromise();
    if (!ok) return;
    this.store.dispatch(OutboundWebhookActions.deleteSubscription({ subscriptionId }));
  }
  private loadData(): void {
    const subscriptionId = this.id();
    if (!subscriptionId) return;
    this.store.dispatch(OutboundWebhookActions.loadSubscription({ subscriptionId }));
    this.store.dispatch(
      OutboundWebhookActions.loadEndpoints({
        query: { page: 0, size: 100, search: null, status: null },
      }),
    );
    this.store.dispatch(OutboundWebhookActions.loadEventTypes());
  }
  private id(): string {
    return this.route.snapshot.paramMap.get('subscriptionId') ?? '';
  }
}
