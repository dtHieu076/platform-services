import { ChangeDetectionStrategy, Component, computed, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ServiceResponse } from '../../../models';
import { DateRelativePipe } from '../../../../../share/pipes/date-relative.pipe';

@Component({
  selector: 'app-service-hero',
  standalone: true,
  imports: [CommonModule, DateRelativePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <header class="hero">
      <div class="hero__row">
        <div class="hero__title-row">
          <div class="hero__title-group">
            <span
              class="status-dot"
              [class.status-dot--online]="isOnline()"
              [class.status-dot--offline]="!isOnline()"
              [attr.aria-label]="isOnline() ? 'Online' : 'Offline'"
              [attr.title]="isOnline() ? 'Online' : 'Offline'"></span>
            <h1 class="hero__title">{{ service().displayName }}</h1>
            <span class="status-pill" [class]="'status-pill--' + statusVariant()">
              <span class="status-pill__dot" aria-hidden="true"></span>
              {{ service().lifecycleStatus }}
            </span>
          </div>
        </div>

        <div class="hero__actions">
          <button type="button" class="btn btn--secondary" (click)="issueCredential.emit()">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"
                 stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M21 2l-2 2m-7.61 7.61a5.5 5.5 0 1 1-7.778 7.778 5.5 5.5 0 0 1 7.777-7.777zm0 0L15.5 7.5m0 0l3 3L22 7l-3-3m-3.5 3.5L19 4" />
            </svg>
            Cấp API Key
          </button>
          <button type="button" class="btn btn--secondary" (click)="healthCheck.emit()">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"
                 stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M22 12h-4l-3 9L9 3l-3 9H2" />
            </svg>
            Health Check
          </button>
          <button type="button" class="btn btn--secondary" (click)="viewJobs.emit()">
            Jobs đang chạy ({{ inFlightJobCount() }})
          </button>
          <button type="button" class="btn btn--secondary" (click)="viewIncidents.emit()">
            Sự cố
          </button>
          <button type="button" class="btn btn--secondary" (click)="editConfig.emit()">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"
                 stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M12 20h9M16.5 3.5a2.121 2.121 0 0 1 3 3L7 19l-4 1 1-4L16.5 3.5z" />
            </svg>
            Sửa cấu hình
          </button>

          @if (canSuspend()) {
            <button type="button" class="btn btn--secondary" (click)="suspend.emit()">Tạm ngưng</button>
          }
          @if (canActivate()) {
            <button type="button" class="btn btn--primary" (click)="activate.emit()">Kích hoạt</button>
          }

          <button type="button" class="btn btn--danger" (click)="unregister.emit()">Xóa</button>
        </div>
      </div>

      <div class="hero__meta-list">
        <span class="meta-item">
          <span class="meta-item__label">Service ID</span>
          <span class="code-inline">{{ service().serviceId }}</span>
        </span>

        <span class="meta-item">
          <span class="meta-item__label">Giao thức</span>
          <span class="meta-item__value">{{ service().communicationMode }}</span>
        </span>

        @if (ownerTeamName(); as team) {
          <span class="meta-item">
            <span class="meta-item__label">Team</span>
            <span class="meta-item__value">{{ team }}</span>
          </span>
        }

        @if (createdAt(); as created) {
          <span class="meta-item">
            <span class="meta-item__label">Tạo</span>
            <span class="meta-item__value">{{ created | date: 'dd/MM/yyyy' }}</span>
          </span>
        }

        @if (activeWorkerCount() > 0) {
          <span class="meta-item meta-item--highlight">
            <span class="status-dot status-dot--online" aria-hidden="true"></span>
            <strong>{{ activeWorkerCount() }}</strong>
            {{ activeWorkerCount() === 1 ? 'worker online' : 'workers online' }}
          </span>
        }

        @if (lastHeartbeatAt(); as hb) {
          <span class="meta-item meta-item--muted">
            Heartbeat {{ hb | dateRelative }}
          </span>
        }

        @if (description(); as desc) {
          <span class="meta-item meta-item--description">
            <span class="meta-item__label">Mô tả</span>
            <span class="meta-item__value">{{ desc }}</span>
          </span>
        }
      </div>
    </header>
  `,
  styles: [`
    :host {
      --ink:           #15243b;
      --ink-strong:    #14284b;
      --ink-dark:      #1b355d;
      --muted:         #637083;
      --accent-ink:    #b6430e;
      --line:          #dce2e9;
      --line-soft:     #e9edf2;
      --surface:       #ffffff;
      --surface-soft:  #f8fafc;
      --success:       #047857;
      --danger:        #b91c1c;
      --danger-soft:   #fee2e2;
      --danger-border: #f0caca;
      --warning:       #92400e;
      --font-sans:    'Be Vietnam Pro', sans-serif;
      --font-display: 'Playfair Display', 'Lora', Georgia, serif;
      --easing:       cubic-bezier(0.16, 1, 0.3, 1);
      display: block;
      container-type: inline-size;
      container-name: hero;
    }

    *, *::before, *::after { box-sizing: border-box; }

    .hero {
      display: flex;
      flex-direction: column;
      gap: 20px;
      padding: 24px;
      background: var(--surface);
      border: 1px solid var(--line);
      border-radius: 16px;
      margin-bottom: 24px;
    }

    .hero__row {
      display: flex;
      flex-direction: column;
      gap: 16px;
      width: 100%;
    }

    .hero__title-row {
      display: flex;
      align-items: center;
      gap: 12px;
      flex-wrap: wrap;
      min-width: 0;
    }

    .hero__title-group {
      display: inline-flex;
      align-items: center;
      gap: 10px;
      min-width: 0;
      flex-shrink: 0;
    }

    .hero__title {
      margin: 0;
      font-family: var(--font-display);
      font-size: 34px;
      font-weight: 500;
      line-height: 1.3;
      letter-spacing: 0;
      color: var(--ink);
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
      min-width: 0;
    }

    .hero__actions {
      display: flex;
      flex-wrap: wrap;
      gap: 8px;
      align-items: center;
      justify-content: flex-start;
      width: 100%;
    }

    /* Layout container queries */
    @container hero (min-width: 900px) {
      .hero__row {
        flex-direction: row;
        justify-content: space-between;
        align-items: flex-end;
        gap: 24px;
      }
      .hero__title-row { flex: 1 1 auto; width: auto; }
      .hero__actions { flex: 0 1 auto; justify-content: flex-end; width: auto; }
    }

    /* Dots & Pills */
    .status-dot {
      display: inline-block;
      width: 8px;
      height: 8px;
      border-radius: 50%;
      flex-shrink: 0;
    }
    .status-dot--online  { background: var(--success); }
    .status-dot--offline { background: var(--muted); }

    .status-pill {
      display: inline-flex;
      align-items: center;
      gap: 6px;
      padding: 0;
      background: transparent;
      font-size: 12px;
      font-weight: 500;
      text-transform: capitalize;
      white-space: nowrap;
    }
    .status-pill__dot {
      width: 5px;
      height: 5px;
      border-radius: 50%;
      background: currentColor;
      flex-shrink: 0;
    }
    .status-pill--active    { color: var(--success); }
    .status-pill--suspended { color: var(--warning); }
    .status-pill--inactive  { color: var(--muted); }

    /* Meta list */
    .hero__meta-list {
      display: flex;
      flex-wrap: wrap;
      gap: 12px 24px;
    }

    .meta-item {
      display: inline-flex;
      align-items: baseline;
      gap: 6px;
      font-size: 12px;
      line-height: 1.7;
      color: var(--ink);
    }

    .meta-item__label {
      color: var(--muted);
      font-weight: 400;
    }

    .meta-item__value {
      font-weight: 500;
    }

    .meta-item--highlight { color: var(--success); }
    .meta-item--muted     { color: var(--muted); }
    .meta-item--description {
      flex-basis: 100%;
      color: var(--muted);
    }

    .code-inline {
      display: inline-block;
      padding: 0 6px;
      background: var(--surface-soft);
      border: 1px solid var(--line-soft);
      border-radius: 4px;
      font-size: 11px;
      font-weight: 500;
      color: var(--ink);
      font-variant-numeric: tabular-nums;
      line-height: 1.5;
    }

    /* Buttons */
    .btn {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      gap: 6px;
      min-height: 40px;
      padding: 10px 20px;
      border: 1px solid transparent;
      border-radius: 7px;
      font-family: var(--font-sans);
      font-size: 12px;
      font-weight: 500;
      line-height: 1.7;
      white-space: nowrap;
      cursor: pointer;
      transition: all 150ms var(--easing);
    }
    .btn svg { width: 14px; height: 14px; flex-shrink: 0; }
    .btn:focus-visible { outline: 2px solid var(--accent-ink); outline-offset: 3px; }

    .btn--primary {
      background: var(--ink-strong);
      color: #ffffff;
    }
    .btn--primary:hover { background: var(--ink-dark); }

    .btn--secondary {
      background: var(--surface);
      color: var(--ink);
      border-color: var(--line);
    }
    .btn--secondary:hover {
      background: var(--surface-soft);
      border-color: #a8b4c4;
    }

    .btn--danger {
      background: var(--surface);
      color: var(--danger);
      border-color: var(--danger-border);
    }
    .btn--danger:hover { background: var(--danger-soft); }

    @supports not (container-type: inline-size) {
      @media (max-width: 900px) {
        .hero__row { flex-direction: column; align-items: stretch; }
        .hero__actions { justify-content: flex-start; }
      }
    }
  `],
})
export class ServiceHeroComponent {
  readonly service = input.required<ServiceResponse>();
  readonly activeWorkerCount = input<number>(0);
  readonly isOnline = input<boolean>(false);
  readonly lastHeartbeatAt = input<string | null>(null);
  readonly ownerTeamName = input<string | null>(null);
  readonly description = input<string | null>(null);
  readonly createdAt = input<string | null>(null);
  readonly inFlightJobCount = input<number>(0);

  readonly healthCheck = output<void>();
  readonly issueCredential = output<void>();
  readonly editConfig = output<void>();
  readonly suspend = output<void>();
  readonly activate = output<void>();
  readonly unregister = output<void>();
  readonly viewJobs = output<void>();
  readonly viewIncidents = output<void>();

  protected readonly statusVariant = computed(() => {
    const s = this.service().lifecycleStatus;
    if (s === 'active') return 'active';
    if (s === 'suspended') return 'suspended';
    return 'inactive';
  });

  protected readonly canSuspend = computed(() => this.service().lifecycleStatus === 'active');
  protected readonly canActivate = computed(() => this.service().lifecycleStatus === 'suspended');
}