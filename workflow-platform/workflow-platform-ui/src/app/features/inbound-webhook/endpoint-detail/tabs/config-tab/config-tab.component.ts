import { ChangeDetectionStrategy, Component, computed, inject, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Store } from '@ngrx/store';

import { DateRelativePipe } from '../../../../../share/pipes/date-relative.pipe';
import { WebhookEndpointResponse } from '../../../models';
import { EndpointDetailState } from '../../types/endpoint-detail.state';
import { findPreset } from '../../../share/provider-presets';
import { ProviderBadgeComponent } from '../../../share/provider-badge.component';

interface MappingRow {
  readonly variable: string;
  readonly path: string;
}

@Component({
  selector: 'app-config-tab',
  standalone: true,
  imports: [CommonModule, DateRelativePipe, ProviderBadgeComponent],
  templateUrl: './config-tab.component.html',
  styleUrl: './config-tab.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ConfigTabComponent {
  private readonly store = inject(Store<{ endpointDetail: EndpointDetailState }>);

  readonly endpoint = input.required<WebhookEndpointResponse>();
  readonly rotateKey = output<void>();

  protected readonly endpointUrl = computed(() => this.endpoint().publicUrl);

  protected readonly mappingRows = computed<MappingRow[]>(() => {
    const map = this.endpoint().payloadMapping ?? {};
    return Object.entries(map).map(([variable, path]) => ({ variable, path }));
  });

  protected readonly actionTarget = computed(() => {
    const ep = this.endpoint();
    switch (ep.actionType) {
      case 'start_process':
        return ep.targetProcessKey ?? '—';
      case 'correlate_message':
        return ep.targetMessageName ?? '—';
      case 'broadcast_signal':
        return ep.targetSignalName ?? '—';
      default:
        return '—';
    }
  });

  protected readonly schemeDescription = computed(() => {
    const ep = this.endpoint();
    return findPreset(ep.provider)?.schemeDescription ?? 'HMAC-SHA256 (custom)';
  });

  protected readonly correlationKeyHint = computed<string | null>(() => {
    const ep = this.endpoint();
    if (ep.actionType !== 'correlate_message') return null;
    const map = ep.payloadMapping ?? {};
    if (map['correlationKey']) return `=correlationKey (${map['correlationKey']})`;
    if (map['businessKey']) return `=businessKey (${map['businessKey']})`;
    return '⚠ Chưa map biến correlationKey / businessKey — webhook sẽ fail khi trigger';
  });

  private readonly statsState = this.store.selectSignal((s) => s.endpointDetail?.stats);
  protected readonly statsData = computed(() => this.statsState()?.data ?? null);
  protected readonly statsStatus = computed(() => this.statsState()?.status ?? 'idle');

  protected readonly rateLimitLabel = computed(() => `${this.endpoint().rateLimitPerMin} req/phút`);

  protected readonly allowlistLabel = computed(() => {
    const list = this.endpoint().ipAllowlist ?? [];
    return list.length === 0 ? 'Không giới hạn' : `${list.length} IP/CIDR`;
  });

  protected readonly ipList = computed(() => this.endpoint().ipAllowlist ?? []);

  // Copy state
  protected readonly copiedField = signal<'url' | 'prefix' | 'header' | null>(null);

  protected async copyField(field: 'url' | 'prefix' | 'header', value: string | null | undefined): Promise<void> {
    if (!value) return;
    try {
      await navigator.clipboard.writeText(value);
      this.copiedField.set(field);
      setTimeout(() => this.copiedField.set(null), 2000);
    } catch {
      // Fallback đơn giản: tạo textarea tạm
      const el = document.createElement('textarea');
      el.value = value;
      document.body.appendChild(el);
      el.select();
      document.execCommand('copy');
      document.body.removeChild(el);
      this.copiedField.set(field);
      setTimeout(() => this.copiedField.set(null), 2000);
    }
  }

  protected onRotateKey(): void {
    this.rotateKey.emit();
  }

  protected formatPercent(value: number | null | undefined): string {
    if (value === null || value === undefined) return '—';
    return `${(value * 100).toFixed(2)}%`;
  }

  private buildPublicUrl(ep: WebhookEndpointResponse): string {
    const origin = typeof window !== 'undefined' ? window.location.origin : 'https://platform.example.com';
    return `${origin}/api/v1/hooks/${ep.id}/${ep.pathSecret}`;
  }
}
