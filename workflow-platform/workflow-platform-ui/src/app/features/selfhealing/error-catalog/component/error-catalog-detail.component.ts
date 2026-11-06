import { ChangeDetectionStrategy, Component, OnDestroy, OnInit, computed, inject } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Store } from '@ngrx/store';
import { TranslatePipe } from '@ngx-translate/core';

import { DateRelativePipe } from '../../../../share/pipes/date-relative.pipe';
import { SeverityBadgeComponent } from '../../share/severity-badge.component';
import { SourceLabelComponent } from '../../share/source-label.component';
import { ActionTypeLabelPipe } from '../../share/action-type-label.pipe';
import { ErrorCatalogActions } from '../store/error-catalog.action';
import { selectErrorCatalogState } from '../store/error-catalog.reducer';
import type { ErrorCatalogState } from '../types/error-catalog.state';

@Component({
  selector: 'app-error-catalog-detail',
  standalone: true,
  imports: [
    RouterLink,
    TranslatePipe,
    DateRelativePipe,
    SeverityBadgeComponent,
    SourceLabelComponent,
    ActionTypeLabelPipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="page-container">
      <a class="back-link" routerLink="/selfhealing/catalog">← {{ 'selfhealing.catalog.detail.back' | translate }}</a>

      @if (status() === 'loading' && !entry()) {
        <div class="state-card">
          <div class="spinner"></div>
          <p>{{ 'common.status.loading' | translate }}</p>
        </div>
      }

      @if (error()) {
        <div class="state-card state-card--error">
          <div>
            <strong>{{ 'selfhealing.catalog.detail.loadError' | translate }}</strong>
            <p>{{ error()?.message || ('common.status.error' | translate) }}</p>
          </div>
        </div>
      }

      @if (entry(); as e) {
        <header class="page-hero">
          <div class="page-hero__main">
            <div class="page-hero__title-row">
              <h1 class="page-hero__title">
                <code>{{ e.code }}</code>
              </h1>
              <app-severity-badge [severity]="e.severity" />
              <app-source-label [source]="e.source === 'AI_SUGGESTED' ? 'LLM' : 'MANUAL'" />
            </div>
            <p class="page-hero__subtitle">{{ e.businessMeaning }}</p>
          </div>
          <div class="page-hero__actions">
            <button type="button" class="btn btn--primary" (click)="onEdit()">
              {{ 'common.actions.edit' | translate }}
            </button>
          </div>
        </header>

        <div class="detail-grid">
          <section class="panel">
            <h2 class="panel__title">{{ 'selfhealing.catalog.detail.info' | translate }}</h2>
            <dl class="info">
              <div class="info__row">
                <dt>{{ 'selfhealing.catalog.form.scope' | translate }}</dt>
                <dd>{{ e.scope }}{{ e.scopeRef ? ' (' + e.scopeRef + ')' : '' }}</dd>
              </div>
              <div class="info__row">
                <dt>{{ 'selfhealing.catalog.form.owner' | translate }}</dt>
                <dd>{{ e.ownerName || '—' }}</dd>
              </div>
              <div class="info__row">
                <dt>{{ 'selfhealing.catalog.form.severity' | translate }}</dt>
                <dd>{{ e.severity }}</dd>
              </div>
              <div class="info__row">
                <dt>{{ 'selfhealing.catalog.form.sla' | translate }}</dt>
                <dd class="mono">{{ e.slaHours ? e.slaHours + 'h' : '—' }}</dd>
              </div>
              <div class="info__row">
                <dt>{{ 'selfhealing.catalog.form.handlingPlan' | translate }}</dt>
                <dd>{{ e.handlingPlan || '—' }}</dd>
              </div>
              @if (e.approvedBy) {
                <div class="info__row">
                  <dt>{{ 'selfhealing.catalog.detail.approvedBy' | translate }}</dt>
                  <dd>{{ e.approvedBy }} · {{ e.approvedAt | dateRelative }}</dd>
                </div>
              }
              <div class="info__row">
                <dt>{{ 'selfhealing.catalog.detail.createdAt' | translate }}</dt>
                <dd>{{ e.createdAt | dateRelative }}</dd>
              </div>
            </dl>
          </section>

          <section class="panel">
            <h2 class="panel__title">{{ 'selfhealing.catalog.form.matchConditions' | translate }}</h2>
            @if (e.matchConditions.length === 0) {
              <p class="empty">{{ 'selfhealing.catalog.detail.noConditions' | translate }}</p>
            } @else {
              <ul class="condition-list">
                @for (c of e.matchConditions; track $index) {
                  <li class="condition">
                    <span class="condition__field">{{ c.field }}</span>
                    <span class="condition__op">{{ c.operator }}</span>
                    <code class="condition__value">{{ c.value }}</code>
                  </li>
                }
              </ul>
            }
          </section>

          @if (e.autoPolicy; as policy) {
            <section class="panel panel--full">
              <h2 class="panel__title">{{ 'selfhealing.catalog.form.autoPolicy' | translate }}</h2>
              <div class="policy-grid">
                <div class="stat">
                  <span class="stat__label">{{ 'selfhealing.catalog.detail.autoEnabled' | translate }}</span>
                  <span class="stat__value">{{ policy.enabled ? '✓' : '—' }}</span>
                </div>
                <div class="stat">
                  <span class="stat__label">{{ 'selfhealing.catalog.detail.minConfidence' | translate }}</span>
                  <span class="stat__value">{{ (policy.minConfidence * 100).toFixed(0) }}%</span>
                </div>
                <div class="stat">
                  <span class="stat__label">{{ 'selfhealing.catalog.detail.maxBlastRadius' | translate }}</span>
                  <span class="stat__value">{{ policy.maxBlastRadius }}</span>
                </div>
                <div class="stat">
                  <span class="stat__label">{{ 'selfhealing.catalog.detail.maxAttempts' | translate }}</span>
                  <span class="stat__value">{{ policy.maxAttempts }}</span>
                </div>
                <div class="stat stat--wide">
                  <span class="stat__label">{{ 'selfhealing.catalog.detail.allowedActions' | translate }}</span>
                  <span class="stat__chips">
                    @for (a of policy.allowedActions; track a) {
                      <span class="chip">{{ a | actionTypeLabel | translate }}</span>
                    }
                  </span>
                </div>
              </div>
            </section>
          }
        </div>
      }
    </div>
  `,
  styles: [
    `
      .page-container {
        display: flex;
        flex-direction: column;
        gap: var(--space-6);
        padding: var(--space-8);
        max-width: 1200px;
        margin: 0 auto;
      }
      .back-link {
        color: var(--color-primary);
        font-size: var(--text-sm);
        font-weight: var(--weight-semibold);
        text-decoration: none;
      }
      .back-link:hover {
        text-decoration: underline;
      }
      .page-hero {
        display: flex;
        justify-content: space-between;
        align-items: flex-start;
        gap: var(--space-6);
        padding: var(--space-6) var(--space-7);
        background: var(--bg-surface);
        border: 1px solid var(--border-color);
        border-radius: var(--radius-xl);
        box-shadow: var(--shadow-sm);
        flex-wrap: wrap;
      }
      .page-hero__title-row {
        display: flex;
        align-items: center;
        gap: var(--space-3);
        flex-wrap: wrap;
        margin-bottom: var(--space-2);
      }
      .page-hero__title {
        margin: 0;
        font-size: var(--text-2xl);
        font-weight: var(--weight-bold);
        color: var(--color-gray-900);
      }
      .page-hero__title code {
        font-family: var(--font-mono);
        background: var(--color-primary-soft);
        color: var(--color-primary-dark);
        padding: 4px 12px;
        border-radius: var(--radius-md);
      }
      .page-hero__subtitle {
        margin: 0;
        font-size: var(--text-base);
        color: var(--color-gray-600);
        max-width: 700px;
      }
      .detail-grid {
        display: grid;
        grid-template-columns: 1fr 1fr;
        gap: var(--space-5);
      }
      .panel {
        padding: var(--space-6);
        background: var(--bg-surface);
        border: 1px solid var(--border-color);
        border-radius: var(--radius-xl);
        box-shadow: var(--shadow-sm);
        display: flex;
        flex-direction: column;
        gap: var(--space-4);
      }
      .panel--full {
        grid-column: 1 / -1;
      }
      .panel__title {
        margin: 0;
        font-size: var(--text-md);
        font-weight: var(--weight-bold);
        color: var(--color-gray-900);
      }
      .info {
        display: flex;
        flex-direction: column;
        gap: var(--space-3);
        margin: 0;
      }
      .info__row {
        display: flex;
        justify-content: space-between;
        gap: var(--space-4);
      }
      .info__row dt {
        font-size: var(--text-sm);
        color: var(--color-gray-500);
      }
      .info__row dd {
        margin: 0;
        font-size: var(--text-sm);
        color: var(--color-gray-900);
        text-align: right;
        max-width: 60%;
        word-break: break-word;
      }
      .mono {
        font-family: var(--font-mono);
      }
      .empty {
        margin: 0;
        padding: var(--space-5);
        background: var(--color-gray-50);
        border-radius: var(--radius-md);
        color: var(--color-gray-500);
        font-size: var(--text-sm);
        text-align: center;
      }
      .condition-list {
        list-style: none;
        margin: 0;
        padding: 0;
        display: flex;
        flex-direction: column;
        gap: 6px;
      }
      .condition {
        display: flex;
        align-items: center;
        gap: 6px;
        padding: var(--space-2) var(--space-3);
        background: var(--color-gray-50);
        border-radius: var(--radius-sm);
        font-size: var(--text-sm);
      }
      .condition__field {
        font-weight: var(--weight-semibold);
        color: var(--color-gray-700);
      }
      .condition__op {
        color: var(--color-gray-500);
        font-size: var(--text-xs);
        text-transform: uppercase;
      }
      .condition__value {
        font-family: var(--font-mono);
        font-size: var(--text-xs);
        color: var(--color-primary-dark);
        background: var(--color-primary-soft);
        padding: 1px 6px;
        border-radius: var(--radius-xs);
      }
      .policy-grid {
        display: grid;
        grid-template-columns: repeat(auto-fit, minmax(140px, 1fr));
        gap: var(--space-3);
      }
      .stat {
        padding: var(--space-4);
        background: var(--color-gray-50);
        border-radius: var(--radius-md);
        display: flex;
        flex-direction: column;
        gap: 4px;
      }
      .stat--wide {
        grid-column: 1 / -1;
      }
      .stat__label {
        font-size: var(--text-2xs);
        font-weight: var(--weight-bold);
        text-transform: uppercase;
        letter-spacing: 0.06em;
        color: var(--color-gray-500);
      }
      .stat__value {
        font-family: var(--font-mono);
        font-size: var(--text-md);
        font-weight: var(--weight-bold);
        color: var(--color-gray-900);
      }
      .stat__chips {
        display: flex;
        flex-wrap: wrap;
        gap: 4px;
        margin-top: 4px;
      }
      .chip {
        padding: 2px 8px;
        border-radius: var(--radius-sm);
        background: var(--color-primary-soft);
        color: var(--color-primary-dark);
        font-size: var(--text-2xs);
        font-weight: var(--weight-semibold);
      }
      .state-card {
        display: flex;
        flex-direction: column;
        align-items: center;
        gap: var(--space-4);
        padding: 60px var(--space-8);
        background: var(--bg-surface);
        border: 1px solid var(--border-color);
        border-radius: var(--radius-lg);
        box-shadow: var(--shadow-sm);
        text-align: center;
      }
      .state-card--error {
        background: #fef2f2;
        border-color: var(--color-danger-border);
        color: var(--color-danger);
      }
      .spinner {
        width: 28px;
        height: 28px;
        border: 3px solid var(--color-gray-200);
        border-top-color: var(--color-primary);
        border-radius: 50%;
        animation: spin 0.8s linear infinite;
      }
      @keyframes spin {
        to {
          transform: rotate(360deg);
        }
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
      }
      .btn--primary {
        background: var(--color-primary);
        color: #fff;
      }
      .btn--primary:hover {
        background: var(--color-primary-dark);
      }
      @media (max-width: 900px) {
        .detail-grid {
          grid-template-columns: 1fr;
        }
        .page-container {
          padding: var(--space-5);
        }
      }
    `,
  ],
})
export class ErrorCatalogDetailComponent implements OnInit, OnDestroy {
  private readonly route = inject(ActivatedRoute);
  private readonly store = inject(Store<{ errorCatalog: ErrorCatalogState }>);
  private readonly state = this.store.selectSignal(selectErrorCatalogState);

  protected readonly entry = computed(() => this.state()?.detail);
  protected readonly status = computed(() => this.state()?.detailStatus ?? 'idle');
  protected readonly error = computed(() => this.state()?.detailError);

  private id = '';

  ngOnInit(): void {
    this.id = this.route.snapshot.paramMap.get('id') ?? '';
    if (this.id) {
      this.store.dispatch(ErrorCatalogActions.loadDetail({ id: this.id }));
    }
  }

  ngOnDestroy(): void {
    this.store.dispatch(ErrorCatalogActions.reset());
  }

  protected onEdit(): void {
    const e = this.entry();
    if (e) {
      this.store.dispatch(ErrorCatalogActions.openFormEdit({ entry: e }));
    }
  }
}
