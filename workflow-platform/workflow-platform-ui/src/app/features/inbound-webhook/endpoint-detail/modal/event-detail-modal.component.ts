import { ChangeDetectionStrategy, Component, computed, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { DateRelativePipe } from '../../../../share/pipes/date-relative.pipe';
import { WebhookEventDetailResponse } from '../../models';

@Component({
  selector: 'app-event-detail-modal',
  standalone: true,
  imports: [CommonModule, DateRelativePipe],
  templateUrl: './event-detail-modal.component.html',
  styleUrl: './event-detail-modal.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class EventDetailModalComponent {
  readonly event = input<WebhookEventDetailResponse | null>(null);
  readonly loading = input<boolean>(false);
  readonly error = input<string | null>(null);

  readonly close = output<void>();

  protected readonly prettyBody = computed(() => this.prettyJson(this.event()?.rawBody));
  protected readonly prettyHeaders = computed(() => this.prettyJson(this.event()?.headers));
  protected readonly prettyMapped = computed(() => this.prettyJson(this.event()?.mappedVariables));

  protected onClose(): void {
    this.close.emit();
  }

  protected copyBody(): void {
    const body = this.event()?.rawBody;
    if (body) void navigator.clipboard.writeText(body).catch(() => {});
  }

  private prettyJson(value: unknown): string {
    if (value === null || value === undefined) return '—';
    if (typeof value === 'string') {
      try {
        const parsed = JSON.parse(value);
        return JSON.stringify(parsed, null, 2);
      } catch {
        return value;
      }
    }
    try {
      return JSON.stringify(value, null, 2);
    } catch {
      return String(value);
    }
  }
}
