import { ChangeDetectionStrategy, Component, OnDestroy, OnInit, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Store } from '@ngrx/store';
import { TranslatePipe } from '@ngx-translate/core';

import { DateRelativePipe } from '../../../../share/pipes/date-relative.pipe';
import { ConfidenceMeterComponent } from '../../share/confidence-meter.component';
import { ErrorCatalogActions } from '../store/error-catalog.action';
import { selectErrorCatalogState } from '../store/error-catalog.reducer';
import type { ErrorCatalogState } from '../types/error-catalog.state';

@Component({
  selector: 'app-catalog-suggestion-queue',
  standalone: true,
  imports: [RouterLink, TranslatePipe, DateRelativePipe, ConfidenceMeterComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="page-container">
      <a class="back-link" routerLink="/selfhealing/catalog">← {{ 'selfhealing.catalog.detail.back' | translate }}</a>

      <header class="page-hero">
        <div class="page-hero__main">
          <div class="page-hero__title-row">
            <h1 class="page-hero__title">{{ 'selfhealing.catalog.suggestions' | translate }}</h1>
            @if (suggestions().length > 0) {
              <span class="count-badge">{{ suggestions().length }}</span>
            }
          </div>
          <p class="page-hero__subtitle">{{ 'selfhealing.catalog.suggestionsSubtitle' | translate }}</p>
        </div>
      </header>

      @if (status() === 'loading' && suggestions().length === 0) {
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

      @if (status() === 'succeeded' && suggestions().length === 0) {
        <div class="state-card state-card--empty">
          <h3>{{ 'selfhealing.catalog.suggestionsEmpty.title' | translate }}</h3>
          <p>{{ 'selfhealing.catalog.suggestionsEmpty.message' | translate }}</p>
        </div>
      }

      @if (suggestions().length > 0) {
        <div class="suggestion-list">
          @for (s of suggestions(); track s.id) {
            <article class="suggestion">
              <header class="suggestion__head">
                <div class="suggestion__title-block">
                  <code class="suggestion__code">{{ s.proposedCode }}</code>
                  <span class="proposed-by">
                    {{ 'selfhealing.catalog.source.' + s.proposedBy.toLowerCase() | translate }}
                  </span>
                  <app-confidence-meter [value]="s.confidence" />
                </div>
                <span class="time">{{ s.createdAt | dateRelative }}</span>
              </header>

              <p class="suggestion__meaning">{{ s.proposedMeaning }}</p>

              @if (s.proposedConditions.length > 0) {
                <ul class="condition-list">
                  @for (c of s.proposedConditions; track $index) {
                    <li class="condition">
                      <span class="condition__field">{{ c.field }}</span>
                      <span class="condition__op">{{ c.operator }}</span>
                      <code class="condition__value">{{ c.value }}</code>
                    </li>
                  }
                </ul>
              }

              <footer class="suggestion__actions">
                <button type="button" class="btn btn--danger btn--sm" (click)="onReject(s.id)">
                  {{ 'selfhealing.catalog.suggestion.reject' | translate }}
                </button>
                <button type="button" class="btn btn--primary btn--sm" (click)="onApprove(s.id)">
                  {{ 'selfhealing.catalog.suggestion.approve' | translate }}
                </button>
              </footer>
            </article>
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
      }
      .page-hero__title-row {
        display: flex;
        align-items: center;
        gap: var(--space-3);
        margin-bottom: var(--space-2);
      }
      .page-hero__title {
        margin: 0;
        font-size: var(--text-2xl);
        font-weight: var(--weight-bold);
        color: var(--color-gray-900);
      }
      .page-hero__subtitle {
        margin: 0;
        font-size: var(--text-base);
        color: var(--color-gray-500);
        max-width: 640px;
      }
      .count-badge {
        display: inline-flex;
        align-items: center;
        justify-content: center;
        min-width: 26px;
        height: 22px;
        padding: 0 9px;
        border-radius: var(--radius-pill);
        background: var(--color-primary-soft);
        color: var(--color-primary-dark);
        font-family: var(--font-mono);
        font-size: var(--text-xs);
        font-weight: var(--weight-bold);
      }
      .suggestion-list {
        display: flex;
        flex-direction: column;
        gap: var(--space-4);
      }
      .suggestion {
        padding: var(--space-5) var(--space-6);
        background: var(--bg-surface);
        border: 1px solid var(--border-color);
        border-radius: var(--radius-lg);
        box-shadow: var(--shadow-sm);
        display: flex;
        flex-direction: column;
        gap: var(--space-4);
      }
      .suggestion__head {
        display: flex;
        justify-content: space-between;
        align-items: flex-start;
        gap: var(--space-4);
        flex-wrap: wrap;
      }
      .suggestion__title-block {
        display: flex;
        align-items: center;
        gap: var(--space-3);
        flex-wrap: wrap;
      }
      .suggestion__code {
        font-family: var(--font-mono);
        font-size: var(--text-sm);
        font-weight: var(--weight-bold);
        background: var(--color-primary-soft);
        color: var(--color-primary-dark);
        padding: 3px 10px;
        border-radius: var(--radius-sm);
      }
      .proposed-by {
        padding: 2px 8px;
        border-radius: var(--radius-sm);
        background: var(--color-gray-100);
        color: var(--color-gray-700);
        font-size: var(--text-2xs);
        font-weight: var(--weight-bold);
        text-transform: uppercase;
      }
      .time {
        font-size: var(--text-xs);
        color: var(--color-gray-400);
        font-family: var(--font-mono);
      }
      .suggestion__meaning {
        margin: 0;
        font-size: var(--text-base);
        color: var(--color-gray-700);
        line-height: var(--leading-relaxed);
      }
      .condition-list {
        list-style: none;
        margin: 0;
        padding: 0;
        display: flex;
        flex-direction: column;
        gap: 4px;
      }
      .condition {
        display: flex;
        align-items: center;
        gap: 6px;
        padding: 6px 10px;
        background: var(--color-gray-50);
        border-radius: var(--radius-sm);
        font-size: var(--text-xs);
      }
      .condition__field {
        font-weight: var(--weight-semibold);
        color: var(--color-gray-700);
      }
      .condition__op {
        color: var(--color-gray-500);
        text-transform: uppercase;
      }
      .condition__value {
        font-family: var(--font-mono);
        color: var(--color-primary-dark);
        background: var(--color-primary-soft);
        padding: 1px 6px;
        border-radius: var(--radius-xs);
      }
      .suggestion__actions {
        display: flex;
        justify-content: flex-end;
        gap: var(--space-3);
        padding-top: var(--space-3);
        border-top: 1px solid var(--color-gray-100);
      }
      .btn {
        display: inline-flex;
        align-items: center;
        justify-content: center;
        height: 30px;
        padding: 0 var(--space-5);
        border: 1px solid transparent;
        border-radius: var(--radius-md);
        font: inherit;
        font-size: var(--text-sm);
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
      .btn--danger {
        background: #fff;
        color: var(--color-danger);
        border-color: var(--color-danger-border);
      }
      .btn--danger:hover {
        background: var(--color-danger-soft);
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
      .state-card--empty h3 {
        margin: 0;
        font-size: var(--text-lg);
        color: var(--color-gray-800);
      }
      .state-card--empty p {
        margin: 0;
        font-size: var(--text-base);
        color: var(--color-gray-500);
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
      @media (max-width: 768px) {
        .page-container {
          padding: var(--space-5);
        }
      }
    `,
  ],
})
export class CatalogSuggestionQueueComponent implements OnInit, OnDestroy {
  private readonly store = inject(Store<{ errorCatalog: ErrorCatalogState }>);
  private readonly state = this.store.selectSignal(selectErrorCatalogState);

  protected readonly suggestions = computed(() => this.state()?.suggestions ?? []);
  protected readonly status = computed(() => this.state()?.suggestionsStatus ?? 'idle');
  protected readonly error = computed(() => this.state()?.suggestionsError);

  ngOnInit(): void {
    this.store.dispatch(ErrorCatalogActions.loadSuggestions());
  }

  ngOnDestroy(): void {
    this.store.dispatch(ErrorCatalogActions.reset());
  }

  protected onApprove(id: string): void {
    this.store.dispatch(ErrorCatalogActions.approveSuggestion({ id }));
  }

  protected onReject(id: string): void {
    this.store.dispatch(ErrorCatalogActions.rejectSuggestion({ id }));
  }
}
