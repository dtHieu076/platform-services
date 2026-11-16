import { ChangeDetectionStrategy, Component, OnInit, computed, effect, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { Store } from '@ngrx/store';
import { SharedCacheService } from '../../../../../core/cache/shared-cache.service';
import {
  DEFAULT_OUTBOUND_WEBHOOK_DELIVERY_POLICY,
  DEFAULT_OUTBOUND_WEBHOOK_FILTER,
  DEFAULT_OUTBOUND_WEBHOOK_TRIGGER,
} from '../../../outboundwebhook.constants';
import {
  OutboundWebhookDeliveryPolicy,
  OutboundWebhookFilter,
  OutboundWebhookTrigger,
} from '../../../models/outboundwebhook.model';
import { OutboundWebhookActions } from '../../../store/outboundwebhook.actions';
import {
  selectEndpoints,
  selectEventTypes,
  selectSavingSubscription,
  selectSelectedSubscription,
} from '../../../store/outboundwebhook.selectors';
import { EndpointSelectorComponent } from '../../endpoint/endpointselector/endpointselector.component';
import { EventSelectorComponent } from '../eventselector/eventselector.component';
import { FilterBuilderComponent } from '../filterbuilder/filterbuilder.component';
import { TriggerFormComponent } from '../triggerform/triggerform.component';
import { DeliveryPolicyFormComponent } from '../deliverypolicyform/deliverypolicyform.component';
import { Actions, ofType } from '@ngrx/effects';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ToastService } from '../../../../../share/ui/toast/toast.service';
@Component({
  selector: 'app-outboundwebhook-subscriptionform',
  standalone: true,
  imports: [
    FormsModule,
    EndpointSelectorComponent,
    EventSelectorComponent,
    FilterBuilderComponent,
    TriggerFormComponent,
    DeliveryPolicyFormComponent,
  ],
  templateUrl: './subscriptionform.component.html',
  styleUrl: './subscriptionform.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SubscriptionFormComponent implements OnInit {
  private readonly store = inject(Store);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly actions$ = inject(Actions);
  private readonly toast = inject(ToastService);
  // Cache teams cho dropdown nhóm quản lý
  protected readonly cache = inject(SharedCacheService);
  readonly endpoints = this.store.selectSignal(selectEndpoints);
  readonly eventTypes = this.store.selectSignal(selectEventTypes);
  readonly catalog = this.eventTypes;
  readonly saving = this.store.selectSignal(selectSavingSubscription);
  readonly selected = this.store.selectSignal(selectSelectedSubscription);
  readonly id = signal<string | null>(null);
  readonly isEdit = computed(() => !!this.id());
  readonly step = signal(1);
  name = '';
  description = '';
  endpointId = '';
  ownerTeamId = '';
  priority = 0;
  selectedEventTypes: string[] = [];
  filter: OutboundWebhookFilter = {
    ...DEFAULT_OUTBOUND_WEBHOOK_FILTER,
  };
  trigger: OutboundWebhookTrigger = {
    ...DEFAULT_OUTBOUND_WEBHOOK_TRIGGER,
    groupByFields: [...DEFAULT_OUTBOUND_WEBHOOK_TRIGGER.groupByFields],
  };
  policy: OutboundWebhookDeliveryPolicy = {
    ...DEFAULT_OUTBOUND_WEBHOOK_DELIVERY_POLICY,
    retryableStatusCodes: [...DEFAULT_OUTBOUND_WEBHOOK_DELIVERY_POLICY.retryableStatusCodes],
  };
  readonly stepTitles = [
    'Điểm nhận & Thông tin',
    'Dữ liệu cần gửi',
    'Điều kiện lọc',
    'Thời điểm gửi',
    'Chính sách thử lại',
    'Kiểm tra & Kích hoạt',
  ];
  readonly currentStepTitle = computed(() => this.stepTitles[this.step() - 1]);
  readonly progressPercentage = computed(() => Math.round((this.step() / 6) * 100));
  constructor() {
    // Tự động bật Toast và chờ 350ms để người dùng nhìn thấy trước khi chuyển trang
    this.actions$
      .pipe(
        ofType(OutboundWebhookActions.createSubscriptionSuccess, OutboundWebhookActions.updateSubscriptionSuccess),
        takeUntilDestroyed(),
      )
      .subscribe(({ subscription }) => {
        // 1. Bật thông báo Toast thành công ngay lập tức
        this.toast.success(
          this.isEdit()
            ? `Cập nhật quy tắc "${subscription.name}" thành công!`
            : `Quy tắc "${subscription.name}" đã được tạo thành công!`,
        );
        // 2. Chờ 350ms cho hiệu ứng Toast hiển thị rõ ràng rồi mới chuyển trang
        setTimeout(() => {
          void this.router.navigate(this.isEdit() ? ['../'] : ['../', subscription.id], { relativeTo: this.route });
        }, 350);
      });
    // Hydrate dữ liệu khi xem/sửa (giữ nguyên logic cũ)
    effect(() => {
      const subscription = this.selected();
      if (!subscription || subscription.id !== this.id()) {
        return;
      }
      this.name = subscription.name;
      this.description = subscription.description ?? '';
      this.endpointId = subscription.endpointId;
      this.ownerTeamId = subscription.ownerTeamId;
      this.priority = subscription.priority;
      this.selectedEventTypes = [...subscription.eventTypes];
      this.filter = subscription.filter;
      this.trigger = subscription.trigger;
      this.policy = subscription.deliveryPolicy;
    });
  }
  ngOnInit(): void {
    const subscriptionId = this.route.snapshot.paramMap.get('subscriptionId');
    this.id.set(subscriptionId);
    this.endpointId = this.route.snapshot.queryParamMap.get('endpointId') ?? '';
    // Nạp danh sách team cho dropdown
    this.cache.ensureTeams().subscribe();
    this.store.dispatch(
      OutboundWebhookActions.loadEndpoints({
        query: {
          page: 0,
          size: 100,
          search: null,
          status: null,
        },
      }),
    );
    this.store.dispatch(OutboundWebhookActions.loadEventTypes());
    if (subscriptionId) {
      this.store.dispatch(
        OutboundWebhookActions.loadSubscription({
          subscriptionId,
        }),
      );
    }
  }
  canNavigateToStep(targetStep: number): boolean {
    return targetStep <= this.step();
  }
  next(): void {
    this.step.update((value) => Math.min(6, value + 1));
  }
  previous(): void {
    this.step.update((value) => Math.max(1, value - 1));
  }
  back(): void {
    this.previous();
  }
  goToStep(step: number): void {
    this.step.set(Math.min(6, Math.max(1, step)));
  }
  cancel(): void {
    void this.router.navigate(['../'], { relativeTo: this.route });
  }
  isCurrentStepInvalid(): boolean {
    if (this.step() === 1) {
      return !this.endpointId || !this.name.trim() || !this.ownerTeamId;
    }
    if (this.step() === 2) {
      return this.selectedEventTypes.length === 0;
    }
    return false;
  }
  getSelectedTeamName(): string {
    if (!this.ownerTeamId) return 'Chưa chọn';
    const team = this.cache.teams().find((t) => t.id === this.ownerTeamId);
    return team?.displayName || team?.name || this.ownerTeamId;
  }
  getSelectedEndpointName(): string {
    if (!this.endpointId) return 'Chưa chọn';
    const ep = this.endpoints().find((e) => e.id === this.endpointId);
    return ep ? `${ep.name} (${ep.targetUrl})` : this.endpointId;
  }
  selectedCatalog() {
    const selectedCodes = new Set(this.selectedEventTypes);
    return this.catalog().filter((eventType) => selectedCodes.has(eventType.code));
  }
  save(): void {
    const commonRequest = {
      name: this.name.trim(),
      description: this.description.trim() || null,
      eventTypes: this.selectedEventTypes,
      filter: this.filter,
      trigger: this.trigger,
      deliveryPolicy: this.policy,
      ownerTeamId: this.ownerTeamId,
      priority: this.priority,
      startAt: null,
      endAt: null,
    };
    const subscriptionId = this.id();
    if (subscriptionId) {
      this.store.dispatch(
        OutboundWebhookActions.updateSubscription({
          subscriptionId,
          request: commonRequest,
        }),
      );
      return;
    }
    this.store.dispatch(
      OutboundWebhookActions.createSubscription({
        request: {
          endpointId: this.endpointId,
          ...commonRequest,
        },
      }),
    );
  }
}
