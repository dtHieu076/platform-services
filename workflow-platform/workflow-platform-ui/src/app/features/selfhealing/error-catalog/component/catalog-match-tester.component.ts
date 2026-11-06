import { ChangeDetectionStrategy, Component, OnDestroy, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Store } from '@ngrx/store';
import { TranslatePipe } from '@ngx-translate/core';

import { ErrorCatalogActions } from '../store/error-catalog.action';
import { selectErrorCatalogState } from '../store/error-catalog.reducer';
import type { ErrorCatalogState } from '../types/error-catalog.state';

@Component({
  selector: 'app-catalog-match-tester',
  standalone: true,
  imports: [FormsModule, RouterLink, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="page-container">
      <a class="back-link" routerLink="/selfhealing/catalog">← {{ 'selfhealing.catalog.detail.back' | translate }}</a>

      <header class="page-hero">
        <div>
          <h1 class="page-hero__title">{{ 'selfhealing.catalog.matchTester.title' | translate }}</h1>
          <p class="page-hero__subtitle">{{ 'selfhealing.catalog.matchTester.subtitle' | translate }}</p>
        </div>
      </header>

      <section class="panel">
        <div class="form-grid">
          <label class="field">
            <span class="field__label">{{ 'selfhealing.catalog.form.entry' | translate }}</span>
            <select class="field__input" [ngModel]="selectedEntryId()" (ngModelChange)="selectedEntryId.set($event)">
              <option value="">— {{ 'selfhealing.catalog.matchTester.selectEntry' | translate }} —</option>
              @for (e of entries(); track e.id) {
                <option [value]="e.id">{{ e.code }}</option>
              }
            </select>
          </label>

          <label class="field">
            <span class="field__label">{{ 'selfhealing.catalog.matchTester.failureId' | translate }}</span>
            <input
              class="field__input mono"
              type="text"
              [ngModel]="failureId()"
              (ngModelChange)="failureId.set($event)"
              placeholder="failure-uuid" />
          </label>
        </div>

        <div class="actions">
          <button type="button" class="btn btn--secondary" (click)="onReset()">
            {{ 'common.actions.cancel' | translate }}
          </button>
          <button
            type="button"
            class="btn btn--primary"
            [disabled]="!failureId().trim() || status() === 'loading'"
            (click)="onRun()">
            {{ (status() === 'loading' ? 'common.status.loading' : 'selfhealing.catalog.matchTester.run') | translate }}
          </button>
        </div>
      </section>

      @if (error(); as err) {
        <section class="panel panel--error">
          <p>{{ err.message }}</p>
        </section>
      }

      @if (result(); as r) {
        <section class="panel" [class.panel--matched]="r.matched" [class.panel--unmatched]="!r.matched">
          <div class="result-head">
            <span class="result-badge" [class.result-badge--matched]="r.matched">
              {{
                (r.matched ? 'selfhealing.catalog.matchTester.matched' : 'selfhealing.catalog.matchTester.notMatched')
                  | translate
              }}
            </span>
          </div>
          <p class="result-reason">{{ r.reason }}</p>
          @if (r.matchedConditions.length > 0) {
            <ul class="condition-list">
              @for (c of r.matchedConditions; track $index) {
                <li class="condition">
                  <span class="condition__field">{{ c.field }}</span>
                  <span class="condition__op">{{ c.operator }}</span>
                  <code class="condition__value">{{ c.value }}</code>
                </li>
              }
            </ul>
          }
        </section>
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
        max-width: 900px;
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
        padding: var(--space-6) var(--space-7);
        background: var(--bg-surface);
        border: 1px solid var(--border-color);
        border-radius: var(--radius-xl);
        box-shadow: var(--shadow-sm);
      }
      .page-hero__title {
        margin: 0 0 4px;
        font-size: var(--text-xl);
        font-weight: var(--weight-bold);
        color: var(--color-gray-900);
      }
      .page-hero__subtitle {
        margin: 0;
        font-size: var(--text-sm);
        color: var(--color-gray-500);
      }
      .panel {
        padding: var(--space-6);
        background: var(--bg-surface);
        border: 1px solid var(--border-color);
        border-radius: var(--radius-xl);
        box-shadow: var(--shadow-sm);
        display: flex;
        flex-direction: column;
        gap: var(--space-5);
      }
      .panel--error {
        background: #fef2f2;
        border-color: var(--color-danger-border);
        color: var(--color-danger);
      }
      .panel--matched {
        border-color: var(--color-success-border);
        background: #f0fdf4;
      }
      .panel--unmatched {
        border-color: var(--color-gray-300);
      }
      .form-grid {
        display: grid;
        grid-template-columns: 1fr 1fr;
        gap: var(--space-5);
      }
      .field {
        display: flex;
        flex-direction: column;
        gap: 6px;
      }
      .field__label {
        font-size: var(--text-sm);
        font-weight: var(--weight-semibold);
        color: var(--color-gray-700);
      }
      .field__input {
        height: 36px;
        padding: 0 12px;
        border: 1px solid var(--color-gray-300);
        border-radius: var(--radius-md);
        font: inherit;
        font-size: var(--text-base);
        outline: none;
      }
      .field__input.mono {
        font-family: var(--font-mono);
        font-size: var(--text-sm);
      }
      .field__input:focus {
        border-color: var(--color-primary);
        box-shadow: var(--shadow-focus-soft);
      }
      .actions {
        display: flex;
        justify-content: flex-end;
        gap: var(--space-3);
        padding-top: var(--space-4);
        border-top: 1px solid var(--color-gray-100);
      }
      .result-head {
        display: flex;
        justify-content: space-between;
        align-items: center;
      }
      .result-badge {
        display: inline-flex;
        padding: 4px 12px;
        border-radius: var(--radius-pill);
        background: var(--color-gray-100);
        color: var(--color-gray-600);
        font-size: var(--text-sm);
        font-weight: var(--weight-bold);
        text-transform: uppercase;
      }
      .result-badge--matched {
        background: var(--color-success-soft);
        color: var(--color-success);
      }
      .result-reason {
        margin: 0;
        font-size: var(--text-base);
        color: var(--color-gray-700);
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
        background: #fff;
        border-radius: var(--radius-sm);
        font-size: var(--text-sm);
      }
      .condition__field {
        font-weight: var(--weight-semibold);
        color: var(--color-gray-700);
      }
      .condition__op {
        color: var(--color-gray-500);
        text-transform: uppercase;
        font-size: var(--text-xs);
      }
      .condition__value {
        font-family: var(--font-mono);
        font-size: var(--text-xs);
        color: var(--color-primary-dark);
        background: var(--color-primary-soft);
        padding: 1px 6px;
        border-radius: var(--radius-xs);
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
      .btn:disabled {
        opacity: 0.5;
        cursor: not-allowed;
      }
      .btn--primary {
        background: var(--color-primary);
        color: #fff;
      }
      .btn--primary:hover:not(:disabled) {
        background: var(--color-primary-dark);
      }
      .btn--secondary {
        background: #fff;
        color: var(--color-gray-700);
        border-color: var(--color-gray-300);
      }
      .btn--secondary:hover {
        background: var(--color-gray-50);
      }
      @media (max-width: 600px) {
        .form-grid {
          grid-template-columns: 1fr;
        }
        .page-container {
          padding: var(--space-5);
        }
      }
    `,
  ],
})
export class CatalogMatchTesterComponent implements OnInit, OnDestroy {
  private readonly store = inject(Store<{ errorCatalog: ErrorCatalogState }>);
  private readonly state = this.store.selectSignal(selectErrorCatalogState);

  protected readonly entries = computed(() => this.state()?.items ?? []);
  protected readonly result = computed(() => this.state()?.matchTest.result ?? null);
  protected readonly status = computed(() => this.state()?.matchTest.status ?? 'idle');
  protected readonly error = computed(() => this.state()?.matchTest.error);

  protected readonly selectedEntryId = signal<string>('');
  protected readonly failureId = signal<string>('');

  ngOnInit(): void {
    this.store.dispatch(ErrorCatalogActions.loadList({ filter: { pageSize: 100 } }));
  }

  ngOnDestroy(): void {
    this.store.dispatch(ErrorCatalogActions.reset());
  }

  protected onRun(): void {
    const id = this.failureId().trim();
    if (!id) return;
    this.store.dispatch(
      ErrorCatalogActions.runMatchTest({
        entryId: this.selectedEntryId() || undefined,
        failureId: id,
      }),
    );
  }

  protected onReset(): void {
    this.selectedEntryId.set('');
    this.failureId.set('');
    this.store.dispatch(ErrorCatalogActions.resetMatchTest());
  }
}
