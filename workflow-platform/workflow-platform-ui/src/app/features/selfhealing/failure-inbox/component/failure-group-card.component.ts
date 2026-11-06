import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';

import { DateRelativePipe } from '../../../../share/pipes/date-relative.pipe';
import { AiBadgeComponent } from '../../share/ai-badge.component';
import { FailureStatusPillComponent } from '../../share/failure-status-pill.component';
import { FailureTypeIconComponent } from '../../share/failure-type-icon.component';
import { SeverityBadgeComponent } from '../../share/severity-badge.component';
import type { FailureListItem } from '../../models';

@Component({
  selector: 'app-failure-group-card',
  standalone: true,
  imports: [
    RouterLink,
    TranslatePipe,
    DateRelativePipe,
    AiBadgeComponent,
    FailureStatusPillComponent,
    FailureTypeIconComponent,
    SeverityBadgeComponent,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <a class="card" [routerLink]="['/selfhealing', item().id]">
      <div class="card__header">
        <app-failure-type-icon [type]="item().type" />
        <div class="card__title-block">
          <div class="card__title-row">
            <h3 class="card__title">{{ titleText() }}</h3>
            @if (item().aiSuggested) {
              <app-ai-badge />
            }
          </div>

          <!-- HIỂN THỊ LỖI THAY VÌ FINGERPRINT -->
          <p class="card__subtitle">
            @if (item().normalizedMessage || item().errorCode) {
              <span class="error-message">
                {{ item().normalizedMessage || item().errorCode }}
              </span>
            } @else {
              <span class="error-message error-message--empty">Không có thông điệp lỗi chi tiết</span>
            }
          </p>
        </div>
      </div>

      <div class="card__badges">
        <app-severity-badge [severity]="item().severity" />
        <app-failure-status-pill [status]="item().status" />
      </div>

      <dl class="card__meta">
        <div class="meta">
          <dt>{{ 'selfhealing.failures.columns.instances' | translate }}</dt>
          <dd class="mono">{{ item().affectedInstanceCount }}</dd>
        </div>
        @if (item().slaDeadline) {
          <div class="meta">
            <dt>{{ 'selfhealing.failures.columns.sla' | translate }}</dt>
            <dd class="mono" [class.meta--danger]="isSlaAtRisk()">
              {{ item().slaDeadline | dateRelative }}
            </dd>
          </div>
        }
        <div class="meta">
          <dt>{{ 'selfhealing.failures.columns.detectedAt' | translate }}</dt>
          <dd class="mono">{{ item().detectedAt | dateRelative }}</dd>
        </div>

        <!-- ĐƯA FINGERPRINT XUỐNG DƯỚI CÙNG -->
        <div class="meta">
          <dt>Fingerprint</dt>
          <dd class="mono fingerprint" [title]="item().fingerprint">
            {{ shortId(item().fingerprint) }}
          </dd>
        </div>
      </dl>
    </a>
  `,
  styles: [
    `
      .card {
        display: flex;
        flex-direction: column;
        gap: var(--space-5);
        padding: var(--space-6) var(--space-7);
        background: var(--bg-surface);
        border: 1px solid var(--border-color);
        border-radius: var(--radius-xl);
        box-shadow: var(--shadow-sm);
        text-decoration: none;
        color: inherit;
        transition:
          border-color var(--duration-normal) var(--easing-standard),
          box-shadow var(--duration-normal) var(--easing-standard),
          transform var(--duration-normal) var(--easing-standard);
      }
      .card:hover {
        border-color: var(--color-primary-border);
        box-shadow: var(--shadow-hover);
        transform: translateY(-2px);
      }

      .card__header {
        display: flex;
        align-items: flex-start;
        gap: var(--space-5);
        min-width: 0;
      }
      .card__title-block {
        flex: 1;
        min-width: 0;
      }
      .card__title-row {
        display: flex;
        align-items: center;
        gap: var(--space-3);
        flex-wrap: wrap;
        margin-bottom: 4px;
      }
      .card__title {
        margin: 0;
        font-size: var(--text-lg);
        font-weight: var(--weight-bold);
        line-height: var(--leading-snug);
        color: var(--color-gray-900);
      }
      .card__subtitle {
        margin: 0;
        display: flex;
        flex-wrap: wrap;
        align-items: center;
        gap: 6px;
        font-size: var(--text-sm);
      }

      /* Style cho thông điệp lỗi */
      .error-message {
        color: var(--color-danger); /* Màu đỏ */
        font-weight: var(--weight-medium);
        display: -webkit-box;
        -webkit-line-clamp: 2;
        -webkit-box-orient: vertical;
        overflow: hidden;
      }
      .error-message--empty {
        color: var(--color-gray-400);
        font-style: italic;
      }

      .card__badges {
        display: flex;
        flex-wrap: wrap;
        gap: var(--space-3);
      }

      .card__meta {
        display: grid;
        grid-template-columns: repeat(auto-fit, minmax(120px, 1fr));
        gap: var(--space-4);
        margin: 0;
        padding-top: var(--space-5);
        border-top: 1px solid var(--color-gray-100);
      }
      .meta {
        display: flex;
        flex-direction: column;
        gap: 2px;
        min-width: 0;
      }
      .meta dt {
        font-size: var(--text-2xs);
        font-weight: var(--weight-bold);
        text-transform: uppercase;
        letter-spacing: 0.06em;
        color: var(--color-gray-500);
      }
      .meta dd {
        margin: 0;
        font-size: var(--text-sm);
        color: var(--color-gray-900);
        white-space: nowrap;
        overflow: hidden;
        text-overflow: ellipsis;
      }
      .meta dd.mono {
        font-family: var(--font-mono);
        font-variant-numeric: tabular-nums;
      }
      .meta--danger {
        color: var(--color-danger) !important;
      }

      /* Style cho Fingerprint bị làm mờ */
      .fingerprint {
        color: var(--color-gray-400) !important;
        cursor: help;
      }
    `,
  ],
})
export class FailureGroupCardComponent {
  readonly item = input.required<FailureListItem>();

  // CẬP NHẬT LOGIC HIỂN THỊ TITLE
  protected readonly titleText = computed(() => {
    const i = this.item();

    // Ưu tiên 1: Kết hợp Tên quy trình + Tên bước
    if (i.processName && i.elementName) {
      return `${i.processName} - ${i.elementName}`;
    }
    // Ưu tiên 2: Chỉ có tên quy trình
    if (i.processName) {
      return i.processName;
    }
    // Ưu tiên 3: Job Type
    if (i.jobType) {
      return i.jobType;
    }
    // Fallback cuối cùng: Rút gọn fingerprint
    return this.shortId(i.fingerprint);
  });

  protected readonly isSlaAtRisk = computed(() => {
    const sla = this.item().slaDeadline;
    if (!sla) return false;
    return new Date(sla).getTime() - Date.now() < 60 * 60 * 1000; // < 1h
  });

  // Hàm rút gọn Fingerprint
  protected shortId(id: string | null | undefined): string {
    if (!id) return '';
    return id.length > 12 ? id.slice(0, 10) + '…' : id;
  }
}
