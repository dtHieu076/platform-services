import type { AutonomyProgression } from '../../models';
import { ChangeDetectionStrategy, Component, computed, input, output, signal } from '@angular/core';

@Component({
  selector: 'app-autonomy-progression-panel',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (!progression()) {
      <div class="state-card">
        <div class="spinner"></div>
        <p>Đang tải...</p>
      </div>
    } @else {
      <section class="panel">
        <header class="panel__header">
          <h2 class="panel__title">Mức tự chủ của Agent</h2>
          <p class="panel__subtitle">
            Mức tự chủ quyết định agent được làm gì mà không cần phê duyệt. Chuyển cấp từ từ để xây dựng niềm tin qua
            thời gian.
          </p>
        </header>
        <div class="panel__body">
          <div class="progress-row">
            @for (level of [0, 1, 2]; track level) {
              <div
                class="level"
                [class.level--current]="progression()!.current.level === level"
                [class.level--done]="progression()!.current.level > level">
                <span class="level__badge">L{{ level }}</span>
                <div class="level__body">
                  <span class="level__label">{{ levelLabel(level) }}</span>
                  <span class="level__hint">{{ levelHint(level) }}</span>
                </div>
              </div>
            }
          </div>

          <div class="current-info">
            <div class="stat">
              <span class="stat__label">Sessions 30 ngày qua</span>
              <span class="stat__value">{{ progression()!.sessionsAtCurrentLevel }}</span>
            </div>
            <div class="stat" [class.stat--success]="progression()!.currentSuccessRate >= 0.8">
              <span class="stat__label">Tỷ lệ thành công</span>
              <span class="stat__value">{{ (progression()!.currentSuccessRate * 100).toFixed(0) }}%</span>
            </div>
          </div>

          <p class="criteria">{{ progression()!.upgradeCriteria }}</p>

          @if (progression()!.next; as next) {
            <div class="upgrade-card">
              <div class="upgrade-card__title">Cấp tiếp theo: {{ next.label }}</div>
              <p class="upgrade-card__desc">{{ next.description }}</p>
              <button
                type="button"
                class="btn btn--primary"
                [disabled]="!progression()!.canUpgrade || saving()"
                (click)="onUpgrade()">
                {{ progression()!.canUpgrade ? 'Nâng lên ' + next.label : 'Chưa đủ điều kiện' }}
              </button>
            </div>
          } @else {
            <div class="upgrade-card upgrade-card--done">
              <div class="upgrade-card__title">Đã ở cấp cao nhất</div>
              <p class="upgrade-card__desc">Agent đang ở mức tự chủ tối đa. Mọi action HIGH risk vẫn cần phê duyệt.</p>
            </div>
          }

          @if (progression()!.current.level > 0) {
            <div class="upgrade-card">
              <div class="upgrade-card__title">Hạ mức tự chủ của Agent</div>

              <p class="upgrade-card__desc">
                Chọn trực tiếp mức tự chủ mong muốn. Hệ thống sẽ chuyển thẳng đến cấp đã chọn.
              </p>

              <label class="level-select">
                <span>Chọn mức tự chủ</span>

                <select [value]="selectedDowngradeLevel() ?? ''" (change)="onDowngradeLevelChange($event)">
                  <option value="" disabled>-- Chọn cấp độ --</option>
                  <option value="0">L0 – Quan sát</option>

                  @if (progression()!.current.level > 1) {
                    <option value="1">L1 – Đề xuất</option>
                  }
                </select>
              </label>

              <button
                type="button"
                class="btn btn--primary"
                [disabled]="!canConfirmDowngrade()"
                (click)="onConfirmDowngrade()">
                {{
                  selectedDowngradeLevel() === null
                    ? 'Chọn cấp độ cần hạ'
                    : 'Đồng ý hạ xuống L' + selectedDowngradeLevel()
                }}
              </button>
            </div>
          }

          @if (errorMessage()) {
            <div class="error-banner">{{ errorMessage() }}</div>
          }
        </div>
      </section>
    }
  `,
  styles: [
    `
      .panel {
        background: var(--bg-surface);
        border: 1px solid var(--border-color);
        border-radius: var(--radius-xl);
        box-shadow: var(--shadow-sm);
        overflow: hidden;
      }
      .panel__header {
        padding: var(--space-5) var(--space-7);
        border-bottom: 1px solid var(--color-gray-100);
      }
      .panel__title {
        margin: 0 0 4px;
        font-size: var(--text-lg);
        font-weight: var(--weight-bold);
      }
      .panel__subtitle {
        margin: 0;
        font-size: var(--text-sm);
        color: var(--color-gray-500);
      }
      .panel__body {
        padding: var(--space-6) var(--space-7);
        display: flex;
        flex-direction: column;
        gap: var(--space-5);
      }
      .progress-row {
        display: flex;
        gap: var(--space-3);
        align-items: stretch;
      }
      .level {
        flex: 1;
        display: flex;
        align-items: flex-start;
        gap: var(--space-3);
        padding: var(--space-4);
        border: 1px solid var(--color-gray-200);
        border-radius: var(--radius-md);
        background: #fff;
      }
      .level--current {
        border-color: var(--color-primary);
        background: var(--color-primary-soft);
        box-shadow: 0 0 0 3px rgba(79, 70, 229, 0.1);
      }
      .level--done {
        background: #f0fdf4;
        border-color: var(--color-success-border);
      }
      .level__badge {
        flex-shrink: 0;
        display: grid;
        place-items: center;
        width: 32px;
        height: 32px;
        border-radius: 50%;
        background: var(--color-gray-100);
        color: var(--color-gray-700);
        font-weight: var(--weight-bold);
        font-size: var(--text-sm);
      }
      .level--current .level__badge {
        background: var(--color-primary);
        color: #fff;
      }
      .level--done .level__badge {
        background: var(--color-success);
        color: #fff;
      }
      .level__body {
        display: flex;
        flex-direction: column;
        gap: 2px;
        min-width: 0;
      }
      .level__label {
        font-weight: var(--weight-bold);
        font-size: var(--text-sm);
        color: var(--color-gray-900);
      }
      .level__hint {
        font-size: var(--text-xs);
        color: var(--color-gray-500);
        line-height: 1.4;
      }
      .current-info {
        display: flex;
        gap: var(--space-4);
      }
      .stat {
        flex: 1;
        padding: var(--space-4);
        background: var(--color-gray-50);
        border-radius: var(--radius-md);
        display: flex;
        flex-direction: column;
        gap: 4px;
      }
      .stat--success {
        background: var(--color-success-soft);
      }
      .stat__label {
        font-size: var(--text-2xs);
        text-transform: uppercase;
        letter-spacing: 0.06em;
        color: var(--color-gray-500);
        font-weight: var(--weight-bold);
      }
      .stat__value {
        font-family: var(--font-mono);
        font-size: var(--text-xl);
        font-weight: var(--weight-bold);
        color: var(--color-gray-900);
      }
      .criteria {
        margin: 0;
        padding: var(--space-3) var(--space-4);
        background: var(--color-gray-50);
        border-radius: var(--radius-md);
        font-size: var(--text-sm);
        color: var(--color-gray-700);
      }
      .upgrade-card {
        padding: var(--space-5);
        border: 1px solid var(--color-primary-border);
        background: var(--color-primary-soft);
        border-radius: var(--radius-md);
        display: flex;
        flex-direction: column;
        gap: var(--space-3);
      }
      .upgrade-card--done {
        background: var(--color-success-soft);
        border-color: var(--color-success-border);
      }
      .upgrade-card__title {
        font-weight: var(--weight-bold);
        font-size: var(--text-md);
        color: var(--color-gray-900);
      }
      .upgrade-card__desc {
        margin: 0;
        font-size: var(--text-sm);
        color: var(--color-gray-700);
      }
      .btn {
        display: inline-flex;
        align-items: center;
        justify-content: center;
        height: 36px;
        padding: 0 var(--space-6);
        border: 1px solid transparent;
        border-radius: var(--radius-md);
        font: inherit;
        font-size: var(--text-base);
        font-weight: var(--weight-semibold);
        cursor: pointer;
        align-self: flex-start;
      }
      .btn--primary {
        background: var(--color-primary);
        color: #fff;
      }
      .btn:disabled {
        opacity: 0.5;
        cursor: not-allowed;
      }
      .error-banner {
        padding: var(--space-3) var(--space-4);
        background: var(--color-danger-soft);
        border: 1px solid var(--color-danger-border);
        border-radius: var(--radius-md);
        color: var(--color-danger);
        font-size: var(--text-sm);
      }
      .state-card {
        padding: 40px;
        text-align: center;
        color: var(--color-gray-500);
      }
      .spinner {
        width: 24px;
        height: 24px;
        border: 2px solid var(--color-gray-200);
        border-top-color: var(--color-primary);
        border-radius: 50%;
        animation: spin 0.8s linear infinite;
        margin: 0 auto var(--space-3);
      }
      .level-select {
        display: flex;
        flex-direction: column;
        gap: 6px;
        max-width: 360px;
        font-size: var(--text-sm);
        color: var(--color-gray-700);
      }

      .level-select select {
        height: 38px;
        padding: 0 12px;
        border: 1px solid var(--color-gray-300);
        border-radius: var(--radius-md);
        background: #fff;
        color: var(--color-gray-900);
        font: inherit;
      }
      @keyframes spin {
        to {
          transform: rotate(360deg);
        }
      }
      @media (max-width: 700px) {
        .progress-row {
          flex-direction: column;
        }
      }
    `,
  ],
})
export class AutonomyProgressionPanelComponent {
  readonly progression = input<AutonomyProgression | null>(null);
  readonly saving = input<boolean>(false);
  readonly errorMessage = input<string | null>(null);
  readonly upgrade = output<void>();

  readonly downgrade = output<number>();

  protected readonly selectedDowngradeLevel = signal<number | null>(null);

  protected onDowngradeLevelChange(event: Event): void {
    const value = (event.target as HTMLSelectElement).value;
    this.selectedDowngradeLevel.set(value === '' ? null : Number(value));
  }

  protected canConfirmDowngrade(): boolean {
    const target = this.selectedDowngradeLevel();
    const current = this.progression()?.current.level;

    return target !== null && current !== undefined && target >= 0 && target < current && !this.saving();
  }

  protected onConfirmDowngrade(): void {
    if (!this.canConfirmDowngrade()) return;

    const target = this.selectedDowngradeLevel();
    if (target === null) return;

    this.downgrade.emit(target);
  }

  protected levelLabel(level: number): string {
    return ['Quan sát', 'Đề xuất', 'Tự động có duyệt'][level] ?? 'Unknown';
  }
  protected levelHint(level: number): string {
    return ['Chỉ phân tích, không act', 'LOW risk tự chạy', 'MEDIUM có precedent tự chạy'][level] ?? '';
  }
  protected onUpgrade(): void {
    this.upgrade.emit();
  }
}
