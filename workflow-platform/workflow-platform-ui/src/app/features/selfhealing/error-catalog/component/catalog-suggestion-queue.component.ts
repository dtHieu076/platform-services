import { ChangeDetectionStrategy, Component, OnDestroy, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Store } from '@ngrx/store';
import { TranslatePipe } from '@ngx-translate/core';

import { DateRelativePipe } from '../../../../share/pipes/date-relative.pipe';
import { ConfidenceMeterComponent } from '../../share/confidence-meter.component';
import { SeverityBadgeComponent } from '../../share/severity-badge.component';
import { PlaybookPreviewComponent } from './playbook-preview.component';
import { ErrorCatalogActions } from '../store/error-catalog.action';
import { selectErrorCatalogState } from '../store/error-catalog.reducer';
import type { ErrorCatalogState } from '../types/error-catalog.state';
import type { CatalogSuggestion, FailureSeverity } from '../../models';

type SortOrder = 'newest' | 'confidence' | 'mttr';

const SEVERITY_ORDER: readonly FailureSeverity[] = ['CRITICAL', 'HIGH', 'MEDIUM', 'LOW'];

@Component({
  selector: 'app-catalog-suggestion-queue',
  standalone: true,
  imports: [
    RouterLink,
    TranslatePipe,
    DateRelativePipe,
    ConfidenceMeterComponent,
    SeverityBadgeComponent,
    PlaybookPreviewComponent,
    FormsModule,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="page-container">
      <a class="back-link" routerLink="/selfhealing/catalog">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true">
          <path d="M19 12H5M12 19l-7-7 7-7" />
        </svg>
        {{ 'selfhealing.catalog.detail.back' | translate }}
      </a>

      <header class="page-hero">
        <div class="page-hero__main">
          <div class="page-hero__title-row">
            <h1 class="page-hero__title">{{ 'selfhealing.catalog.suggestions' | translate }}</h1>
            @if (rawSuggestions().length > 0) {
              <span class="count-badge">{{ rawSuggestions().length }}</span>
            }
          </div>
          <p class="page-hero__subtitle">{{ 'selfhealing.catalog.suggestionsSubtitle' | translate }}</p>
        </div>
      </header>

      @if (status() === 'loading' && rawSuggestions().length === 0) {
        <div class="state-card state-card--loading">
          <div class="spinner"></div>
          <p>{{ 'common.status.loading' | translate }}</p>
        </div>
      }

      @if (error()) {
        <div class="state-card state-card--error">
          <div class="state-card__body">
            <strong>{{ 'selfhealing.catalog.detail.loadError' | translate }}</strong>
            <p>{{ error()?.message || ('common.status.error' | translate) }}</p>
          </div>
        </div>
      }

      @if (status() === 'succeeded' && rawSuggestions().length === 0) {
        <div class="state-card state-card--empty">
          <div class="empty-illustration" aria-hidden="true">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
              <path d="M12 2l2.39 7.36H22l-6.19 4.5L18.2 21 12 16.44 5.8 21l2.39-7.14L2 9.36h7.61z" />
            </svg>
          </div>
          <h3>{{ 'selfhealing.catalog.suggestions.emptyTitle' | translate }}</h3>
          <p>{{ 'selfhealing.catalog.suggestions.emptyHint' | translate }}</p>
        </div>
      }

      @if (rawSuggestions().length > 0) {
        <div class="suggestions-toolbar">
          <div class="toolbar-row">
            <div class="severity-filter">
              <span class="toolbar-label">{{ 'selfhealing.catalog.suggestions.filter.severity' | translate }}</span>
              <div class="chip-group">
                @for (sev of severityOptions; track sev) {
                  <button
                    type="button"
                    class="chip"
                    [class.chip--active]="isSeverityActive(sev)"
                    (click)="toggleSeverity(sev)">
                    <span class="chip__dot" [attr.data-sev]="sev.toLowerCase()"></span>
                    {{ 'selfhealing.severity.' + sev.toLowerCase() | translate }}
                  </button>
                }
              </div>
            </div>

            <label class="sort-field">
              <span class="toolbar-label">{{ 'selfhealing.catalog.suggestions.sort.label' | translate }}</span>
              <select class="sort-select" [ngModel]="sortOrder()" (ngModelChange)="sortOrder.set($event)">
                <option value="newest">{{ 'selfhealing.catalog.suggestions.sort.newest' | translate }}</option>
                <option value="confidence">{{ 'selfhealing.catalog.suggestions.sort.confidence' | translate }}</option>
                <option value="mttr">{{ 'selfhealing.catalog.suggestions.sort.mttr' | translate }}</option>
              </select>
            </label>
          </div>
        </div>

        @if (suggestions().length === 0) {
          <div class="state-card state-card--empty">
            <h3>{{ 'selfhealing.catalog.suggestions.filteredEmpty' | translate }}</h3>
            <p>{{ 'selfhealing.catalog.suggestions.filteredHint' | translate }}</p>
          </div>
        }

        <div class="suggestion-list">
          @for (s of suggestions(); track s.id) {
            <article class="suggestion" [attr.data-severity]="s.severity?.toLowerCase() ?? 'unknown'">
              <!-- ═══ Header: "Học được" + thời gian ═══ -->
              <header class="suggestion__head">
                <div class="suggestion__head-left">
                  <svg
                    class="suggestion__head-icon"
                    viewBox="0 0 24 24"
                    fill="none"
                    stroke="currentColor"
                    stroke-width="2"
                    stroke-linecap="round"
                    stroke-linejoin="round"
                    aria-hidden="true">
                    <path d="M12 2l2.39 7.36H22l-6.19 4.5L18.2 21 12 16.44 5.8 21l2.39-7.14L2 9.36h7.61z" />
                  </svg>
                  <span class="suggestion__head-label">
                    {{ 'selfhealing.catalog.suggestions.learnedFrom' | translate }}
                  </span>
                </div>
                <span class="suggestion__time">{{ s.createdAt | dateRelative }}</span>
              </header>

              <!-- ═══ Title row: code + severity + confidence ═══ -->
              <div class="suggestion__title-row">
                <code class="suggestion__code">{{ s.code }}</code>
                @if (s.severity) {
                  <app-severity-badge [severity]="s.severity" />
                }
                @if (s.confidence != null) {
                  <div class="suggestion__confidence" [attr.title]="confidenceTooltip(s)">
                    <app-confidence-meter [value]="s.confidence" />
                  </div>
                }
              </div>

              <!-- ═══ Business meaning ═══ -->
              @if (s.businessMeaning) {
                <p class="suggestion__meaning">{{ s.businessMeaning }}</p>
              }

              <!-- ═══ Meta: scope + MTTR ═══ -->
              @if (hasMeta(s)) {
                <div class="suggestion__meta">
                  @if (s.scopeJobType) {
                    <span class="meta-chip">
                      <span class="meta-chip__label">
                        {{ 'selfhealing.catalog.suggestions.appliesTo' | translate }}:
                      </span>
                      <span class="meta-chip__value">job type = {{ s.scopeJobType }}</span>
                    </span>
                  }
                  @if (s.estimatedMttrSeconds != null && s.estimatedMttrSeconds > 0) {
                    <span class="meta-chip">
                      <span class="meta-chip__label">
                        {{ 'selfhealing.catalog.suggestions.savedMttr' | translate }}:
                      </span>
                      <span class="meta-chip__value">{{ formatDuration(s.estimatedMttrSeconds) }}</span>
                    </span>
                  }
                </div>
              }

              <!-- ═══ Match conditions decoded ═══ -->
              @if (matchConditionLabels(s).length > 0) {
                <div class="suggestion__conditions">
                  <span class="suggestion__conditions-label">
                    {{ 'selfhealing.catalog.suggestions.matchWhen' | translate }}:
                  </span>
                  @for (label of matchConditionLabels(s); track $index) {
                    <span class="condition-chip">{{ label }}</span>
                  }
                </div>
              }

              <!-- ═══ Root cause ═══ -->
              @if (s.rootCauseSummary) {
                <div class="suggestion__cause">
                  <span class="suggestion__cause-label">
                    {{ 'selfhealing.catalog.suggestions.rootCause' | translate }}:
                  </span>
                  <span class="suggestion__cause-text">{{ s.rootCauseSummary }}</span>
                </div>
              }

              <!-- ═══ Playbook preview (expandable) ═══ -->
              @if (s.playbook) {
                <button
                  type="button"
                  class="playbook-toggle"
                  [attr.aria-expanded]="isExpanded(s.id)"
                  (click)="toggleExpanded(s.id)">
                  <svg
                    class="playbook-toggle__chevron"
                    viewBox="0 0 24 24"
                    fill="none"
                    stroke="currentColor"
                    stroke-width="2"
                    stroke-linecap="round"
                    stroke-linejoin="round"
                    aria-hidden="true">
                    @if (isExpanded(s.id)) {
                      <path d="M6 9l6 6 6-6" />
                    } @else {
                      <path d="M9 6l6 6-6 6" />
                    }
                  </svg>
                  <span class="playbook-toggle__text">
                    @if (isExpanded(s.id)) {
                      {{ 'selfhealing.catalog.suggestions.hidePlaybook' | translate }}
                    } @else {
                      {{ 'selfhealing.catalog.suggestions.viewPlaybook' | translate }}
                      ({{ s.stepCount }} {{ 'selfhealing.catalog.suggestions.stepsUnit' | translate }})
                    }
                  </span>
                </button>

                @if (isExpanded(s.id)) {
                  <app-playbook-preview [playbook]="s.playbook!" />
                }
              } @else {
                <div class="no-playbook">
                  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true">
                    <circle cx="12" cy="12" r="10" />
                    <path d="M12 16v-4M12 8h.01" />
                  </svg>
                  <span>{{ 'selfhealing.catalog.suggestions.noPlaybook' | translate }}</span>
                </div>
              }

              <!-- ═══ Footer: view source + actions ═══ -->
              <footer class="suggestion__footer">
                @if (sourceFailureRoute(s); as route) {
                  <a class="source-link" [routerLink]="route">
                    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true">
                      <path d="M18 13v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h6M15 3h6v6M10 14L21 3" />
                    </svg>
                    {{ 'selfhealing.catalog.suggestions.viewSourceSession' | translate }}
                  </a>
                } @else {
                  <span></span>
                }
                <div class="suggestion__actions">
                  <button type="button" class="btn btn--danger btn--sm" (click)="onReject(s.id)">
                    {{ 'selfhealing.catalog.suggestion.reject' | translate }}
                  </button>
                  <button type="button" class="btn btn--primary btn--sm" (click)="onApprove(s.id)">
                    {{ 'selfhealing.catalog.suggestion.approve' | translate }}
                  </button>
                </div>
              </footer>
            </article>
          }
        </div>
      }
    </div>
  `,
  styles: [
    `
      :host {
        display: block;
      }

      .page-container {
        display: flex;
        flex-direction: column;
        gap: var(--space-8);
        padding: 32px 60px 60px;
        max-width: 1200px;
        margin: 0 auto;
      }

      /* ── Back link ───────────────────────────────── */
      .back-link {
        display: inline-flex;
        align-items: center;
        gap: 6px;
        align-self: flex-start;
        padding: 4px 0;
        font-size: var(--text-sm);
        font-weight: var(--weight-medium);
        color: var(--muted);
        text-decoration: none;
        transition: color var(--duration-normal) var(--easing-standard);
      }
      .back-link svg {
        width: 12px;
        height: 12px;
      }
      .back-link:hover {
        color: var(--accent-ink);
      }

      /* ── Page hero (Nexura pattern) ──────────────── */
      .page-hero {
        display: flex;
        justify-content: space-between;
        align-items: flex-end;
        gap: var(--space-9);
        flex-wrap: wrap;
      }
      .page-hero__main {
        flex: 1 1 480px;
        min-width: 0;
      }
      .page-hero__title-row {
        display: flex;
        align-items: center;
        gap: var(--space-5);
        flex-wrap: wrap;
        margin-bottom: var(--space-4);
      }
      .page-hero__title {
        margin: 0;
        font-family: var(--font-display);
        font-size: var(--text-3xl);
        font-weight: 500;
        line-height: var(--leading-snug);
        letter-spacing: 0;
        color: var(--ink);
        text-rendering: optimizeSpeed;
      }
      .page-hero__subtitle {
        margin: 0;
        font-size: var(--text-base);
        line-height: var(--leading-relaxed);
        color: var(--muted);
        max-width: 640px;
      }

      .count-badge {
        display: inline-flex;
        align-items: center;
        justify-content: center;
        height: 22px;
        padding: 0 10px;
        border-radius: var(--radius-sm);
        background: var(--surface-hover);
        color: var(--muted);
        font-family: var(--font-sans);
        font-size: var(--text-xs);
        font-weight: var(--weight-medium);
        font-variant-numeric: tabular-nums;
      }

      /* ── Toolbar ─────────────────────────────────── */
      .suggestions-toolbar {
        padding: var(--space-5) var(--space-6);
        background: var(--surface);
        border: 1px solid var(--line);
        border-radius: var(--radius-xl);
      }
      .toolbar-row {
        display: flex;
        align-items: flex-end;
        justify-content: space-between;
        gap: var(--space-6);
        flex-wrap: wrap;
      }
      .toolbar-label {
        display: block;
        margin-bottom: var(--space-2);
        font-size: var(--text-xs);
        font-weight: var(--weight-medium);
        color: var(--muted);
      }
      .severity-filter {
        display: flex;
        flex-direction: column;
        gap: 0;
        min-width: 0;
      }
      .chip-group {
        display: flex;
        flex-wrap: wrap;
        gap: var(--space-2);
      }
      .chip {
        display: inline-flex;
        align-items: center;
        gap: 5px;
        height: 28px;
        padding: 0 10px;
        border: 1px solid var(--line);
        border-radius: var(--radius-pill);
        background: var(--surface);
        color: var(--muted);
        font-family: var(--font-sans);
        font-size: var(--text-xs);
        font-weight: var(--weight-medium);
        cursor: pointer;
        transition: all var(--duration-normal) var(--easing-standard);
      }
      .chip:hover {
        border-color: #a8b4c4;
        color: var(--ink);
      }
      .chip--active {
        border-color: var(--accent-ink);
        color: var(--accent-ink);
        background: var(--surface-soft);
        font-weight: var(--weight-medium);
      }
      .chip__dot {
        width: 5px;
        height: 5px;
        border-radius: 50%;
        background: currentColor;
      }
      .chip__dot[data-sev='critical'] {
        color: var(--danger);
      }
      .chip__dot[data-sev='high'] {
        color: var(--warning);
      }
      .chip__dot[data-sev='medium'] {
        color: var(--info);
      }
      .chip__dot[data-sev='low'] {
        color: var(--success);
      }

      .sort-field {
        display: flex;
        flex-direction: column;
        min-width: 180px;
      }
      .sort-select {
        height: 32px;
        padding: 0 32px 0 12px;
        background: var(--surface);
        border: 1px solid var(--line);
        border-radius: var(--radius-md);
        font: 400 var(--text-sm)/var(--leading-relaxed) var(--font-sans);
        color: var(--ink);
        outline: none;
        cursor: pointer;
        appearance: none;
        background-image:
          linear-gradient(45deg, transparent 50%, var(--muted) 50%),
          linear-gradient(135deg, var(--muted) 50%, transparent 50%);
        background-position:
          calc(100% - 16px) 50%,
          calc(100% - 11px) 50%;
        background-size: 5px 5px;
        background-repeat: no-repeat;
        transition: border-color var(--duration-normal) var(--easing-standard);
      }
      .sort-select:hover {
        border-color: #a8b4c4;
      }
      .sort-select:focus {
        border-color: #334b6b;
        box-shadow: 0 0 0 3px rgba(51, 75, 107, 0.1);
      }

      /* ── Suggestion list ─────────────────────────── */
      .suggestion-list {
        display: flex;
        flex-direction: column;
        gap: var(--space-5);
      }

      .suggestion {
        display: flex;
        flex-direction: column;
        gap: var(--space-4);
        padding: var(--space-6) var(--space-7);
        background: var(--surface);
        border: 1px solid var(--line);
        border-radius: var(--radius-xl);
        border-left: 3px solid var(--line);
        transition: border-color var(--duration-normal) var(--easing-standard);
      }
      .suggestion:hover {
        border-color: #a8b4c4;
        border-left-color: var(--line);
      }
      .suggestion[data-severity='critical'] {
        border-left-color: var(--danger);
      }
      .suggestion[data-severity='high'] {
        border-left-color: var(--warning);
      }
      .suggestion[data-severity='medium'] {
        border-left-color: var(--info);
      }
      .suggestion[data-severity='low'] {
        border-left-color: var(--success);
      }
      .suggestion:hover {
        border-left-color: var(--accent-ink);
      }

      /* Head */
      .suggestion__head {
        display: flex;
        justify-content: space-between;
        align-items: center;
        gap: var(--space-4);
        flex-wrap: wrap;
      }
      .suggestion__head-left {
        display: flex;
        align-items: center;
        gap: 6px;
      }
      .suggestion__head-icon {
        width: 12px;
        height: 12px;
        flex-shrink: 0;
        color: var(--accent-ink);
      }
      .suggestion__head-label {
        font-size: var(--text-xs);
        font-weight: var(--weight-medium);
        color: var(--muted);
      }
      .suggestion__time {
        font-size: var(--text-xs);
        font-weight: 400;
        color: var(--muted);
        font-variant-numeric: tabular-nums;
        white-space: nowrap;
      }

      /* Title row */
      .suggestion__title-row {
        display: flex;
        align-items: center;
        gap: var(--space-4);
        flex-wrap: wrap;
      }
      .suggestion__code {
        font-family: var(--font-sans);
        font-size: var(--text-lg);
        font-weight: var(--weight-medium);
        color: var(--ink);
        letter-spacing: 0;
        font-variant-numeric: tabular-nums;
        padding: 2px 8px;
        background: var(--surface-soft);
        border: 1px solid var(--line-soft);
        border-radius: var(--radius-sm);
      }
      .suggestion__confidence {
        margin-left: auto;
        min-width: 110px;
        max-width: 180px;
        cursor: help;
      }

      /* Meaning */
      .suggestion__meaning {
        margin: 0;
        font-size: var(--text-base);
        line-height: var(--leading-relaxed);
        color: var(--ink);
      }

      /* Meta chips */
      .suggestion__meta {
        display: flex;
        flex-wrap: wrap;
        gap: var(--space-4) var(--space-7);
      }
      .meta-chip {
        display: inline-flex;
        align-items: baseline;
        gap: 6px;
        font-size: var(--text-sm);
        line-height: var(--leading-relaxed);
        color: var(--muted);
      }
      .meta-chip__label {
        color: var(--muted);
        font-weight: 400;
      }
      .meta-chip__value {
        color: var(--ink);
        font-weight: var(--weight-medium);
        font-variant-numeric: tabular-nums;
      }

      /* Conditions */
      .suggestion__conditions {
        display: flex;
        align-items: center;
        flex-wrap: wrap;
        gap: 6px;
      }
      .suggestion__conditions-label {
        font-size: var(--text-xs);
        font-weight: var(--weight-medium);
        color: var(--muted);
      }
      .condition-chip {
        display: inline-flex;
        align-items: center;
        height: 22px;
        padding: 0 8px;
        border-radius: var(--radius-sm);
        background: var(--surface-soft);
        border: 1px solid var(--line-soft);
        font-family: var(--font-sans);
        font-size: var(--text-xs);
        font-weight: var(--weight-medium);
        color: var(--ink);
        font-variant-numeric: tabular-nums;
      }

      /* Root cause */
      .suggestion__cause {
        display: flex;
        gap: 6px;
        padding: var(--space-3) var(--space-4);
        background: var(--surface-soft);
        border: 1px solid var(--line-soft);
        border-radius: var(--radius-md);
        font-size: var(--text-sm);
        line-height: var(--leading-relaxed);
      }
      .suggestion__cause-label {
        flex-shrink: 0;
        color: var(--muted);
        font-weight: var(--weight-medium);
      }
      .suggestion__cause-text {
        color: var(--ink);
      }

      /* Playbook toggle */
      .playbook-toggle {
        display: inline-flex;
        align-items: center;
        gap: 6px;
        align-self: flex-start;
        padding: 6px 0;
        background: transparent;
        border: 0;
        color: var(--accent-ink);
        font-family: var(--font-sans);
        font-size: var(--text-sm);
        font-weight: var(--weight-medium);
        cursor: pointer;
        transition: color var(--duration-normal) var(--easing-standard);
      }
      .playbook-toggle:hover {
        color: var(--ink-strong);
        text-decoration: underline;
        text-underline-offset: 4px;
      }
      .playbook-toggle:focus-visible {
        outline: 2px solid var(--accent-ink);
        outline-offset: 3px;
        border-radius: var(--radius-sm);
      }
      .playbook-toggle__chevron {
        width: 12px;
        height: 12px;
        flex-shrink: 0;
        transition: transform var(--duration-normal) var(--easing-standard);
      }
      .playbook-toggle__text {
        white-space: nowrap;
      }

      /* No playbook fallback */
      .no-playbook {
        display: flex;
        align-items: center;
        gap: 6px;
        padding: var(--space-3) var(--space-4);
        background: var(--surface-soft);
        border: 1px dashed var(--line);
        border-radius: var(--radius-md);
        font-size: var(--text-sm);
        color: var(--muted);
        font-style: italic;
      }
      .no-playbook svg {
        width: 14px;
        height: 14px;
        flex-shrink: 0;
      }

      /* Footer */
      .suggestion__footer {
        display: flex;
        justify-content: space-between;
        align-items: center;
        gap: var(--space-4);
        padding-top: var(--space-4);
        border-top: 1px solid var(--line-soft);
        flex-wrap: wrap;
      }
      .source-link {
        display: inline-flex;
        align-items: center;
        gap: 5px;
        padding: 4px 0;
        font-size: var(--text-sm);
        font-weight: var(--weight-medium);
        color: var(--accent-ink);
        text-decoration: none;
        transition: color var(--duration-normal) var(--easing-standard);
      }
      .source-link svg {
        width: 12px;
        height: 12px;
        flex-shrink: 0;
      }
      .source-link:hover {
        color: var(--ink-strong);
        text-decoration: underline;
        text-underline-offset: 4px;
      }
      .suggestion__actions {
        display: flex;
        gap: var(--space-3);
      }

      /* ── Buttons — dùng pattern Nexura ───────────── */
      .btn {
        display: inline-flex;
        align-items: center;
        justify-content: center;
        gap: 6px;
        min-height: 40px;
        padding: 10px 20px;
        border: 1px solid transparent;
        border-radius: var(--radius-md);
        font-family: var(--font-sans);
        font-size: var(--text-sm);
        font-weight: var(--weight-medium);
        line-height: var(--leading-relaxed);
        white-space: nowrap;
        cursor: pointer;
        transition: all var(--duration-normal) var(--easing-standard);
      }
      .btn:focus-visible {
        outline: 2px solid var(--accent-ink);
        outline-offset: 3px;
      }
      .btn--sm {
        min-height: 32px;
        padding: 6px 14px;
        font-size: var(--text-xs);
      }
      .btn--primary {
        background: var(--ink-strong);
        color: #ffffff;
      }
      .btn--primary:hover {
        background: var(--ink-dark);
      }
      .btn--danger {
        background: var(--surface);
        color: var(--danger);
        border-color: var(--danger-border);
      }
      .btn--danger:hover {
        background: var(--danger-soft);
      }

      /* ── State cards ─────────────────────────────── */
      .state-card {
        background: var(--surface);
        border: 1px solid var(--line);
        border-radius: var(--radius-xl);
      }
      .state-card--loading {
        display: flex;
        flex-direction: column;
        align-items: center;
        gap: 14px;
        padding: 80px 24px;
        text-align: center;
        color: var(--muted);
        font-size: var(--text-base);
      }
      .state-card--loading p {
        margin: 0;
      }
      .state-card--error {
        display: flex;
        align-items: center;
        gap: 14px;
        padding: 18px 24px;
        background: var(--danger-soft);
        border-color: var(--danger-border);
        color: var(--danger);
      }
      .state-card--error strong {
        display: block;
        font-size: var(--text-sm);
        font-weight: var(--weight-medium);
      }
      .state-card--error p {
        margin: 2px 0 0;
        font-size: var(--text-sm);
        color: #862222;
      }
      .state-card--empty {
        display: flex;
        flex-direction: column;
        align-items: center;
        gap: 14px;
        padding: 80px 24px;
        text-align: center;
      }
      .state-card--empty h3 {
        margin: 0;
        font-family: var(--font-display);
        font-size: var(--text-xl);
        font-weight: 500;
        line-height: var(--leading-snug);
        color: var(--ink);
      }
      .state-card--empty p {
        margin: 0 0 4px;
        font-size: var(--text-base);
        line-height: var(--leading-relaxed);
        color: var(--muted);
        max-width: 480px;
      }
      .empty-illustration {
        display: grid;
        place-items: center;
        width: 56px;
        height: 56px;
        border-radius: var(--radius-lg);
        background: var(--surface-hover);
        color: var(--muted);
      }
      .empty-illustration svg {
        width: 26px;
        height: 26px;
        stroke-width: 1.5;
      }

      .spinner {
        width: 28px;
        height: 28px;
        border: 3px solid var(--line-soft);
        border-top-color: var(--ink-strong);
        border-radius: 50%;
        animation: spin 0.8s linear infinite;
      }
      @keyframes spin {
        to {
          transform: rotate(360deg);
        }
      }

      /* ── Responsive ──────────────────────────────── */
      @media (max-width: 1100px) {
        .page-container {
          padding: 24px 32px 32px;
        }
      }
      @media (max-width: 760px) {
        .page-container {
          padding: 20px 20px 28px;
          gap: var(--space-6);
        }
        .page-hero__title {
          font-size: 28px;
        }
        .suggestion {
          padding: var(--space-5);
        }
        .suggestion__footer {
          flex-direction: column;
          align-items: stretch;
        }
        .suggestion__actions {
          justify-content: flex-end;
        }
        .suggestion__confidence {
          margin-left: 0;
          max-width: none;
          width: 100%;
        }
        .toolbar-row {
          flex-direction: column;
          align-items: stretch;
        }
        .sort-field {
          min-width: 0;
        }
      }
      @media (max-width: 480px) {
        .page-container {
          padding: 16px 16px 24px;
        }
        .page-hero__title {
          font-size: 26px;
        }
      }
    `,
  ],
})
export class CatalogSuggestionQueueComponent implements OnInit, OnDestroy {
  private readonly store = inject(Store<{ errorCatalog: ErrorCatalogState }>);
  private readonly state = this.store.selectSignal(selectErrorCatalogState);

  protected readonly rawSuggestions = computed(() => this.state()?.suggestions ?? []);
  protected readonly status = computed(() => this.state()?.suggestionsStatus ?? 'idle');
  protected readonly error = computed(() => this.state()?.suggestionsError);

  protected readonly sortOrder = signal<SortOrder>('newest');
  protected readonly severityFilter = signal<ReadonlySet<FailureSeverity>>(new Set());
  protected readonly expandedIds = signal<ReadonlySet<string>>(new Set());

  protected readonly severityOptions = SEVERITY_ORDER;

  /** Sort + filter phía client — đủ nhanh cho danh sách < 100 items. */
  protected readonly suggestions = computed<readonly CatalogSuggestion[]>(() => {
    const filter = this.severityFilter();
    const order = this.sortOrder();

    let items = this.rawSuggestions().slice();

    if (filter.size > 0) {
      items = items.filter((s) => s.severity != null && filter.has(s.severity));
    }

    switch (order) {
      case 'confidence':
        items.sort((a, b) => (b.confidence ?? 0) - (a.confidence ?? 0));
        break;
      case 'mttr':
        items.sort((a, b) => (b.estimatedMttrSeconds ?? 0) - (a.estimatedMttrSeconds ?? 0));
        break;
      case 'newest':
      default:
        items.sort((a, b) => b.createdAt.localeCompare(a.createdAt));
        break;
    }

    return items;
  });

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

  /* ── Sort / filter ────────────────────────────── */
  protected isSeverityActive(s: FailureSeverity): boolean {
    return this.severityFilter().has(s);
  }

  protected toggleSeverity(s: FailureSeverity): void {
    this.severityFilter.update((set) => {
      const next = new Set(set);
      if (next.has(s)) next.delete(s);
      else next.add(s);
      return next;
    });
  }

  /* ── Playbook expand ──────────────────────────── */
  protected isExpanded(id: string): boolean {
    return this.expandedIds().has(id);
  }

  protected toggleExpanded(id: string): void {
    this.expandedIds.update((set) => {
      const next = new Set(set);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  }

  /* ── Link phiên gốc ──────────────────────────── */
  protected sourceFailureRoute(s: CatalogSuggestion): readonly string[] | null {
    const failureId = s.playbook?.sourceFailureId;
    if (!failureId) return null;
    return ['/selfhealing', failureId];
  }

  /* ── Helpers ─────────────────────────────────── */
  protected hasMeta(s: CatalogSuggestion): boolean {
    return !!s.scopeJobType || (s.estimatedMttrSeconds != null && s.estimatedMttrSeconds > 0);
  }

  protected matchConditionLabels(s: CatalogSuggestion): readonly string[] {
    const out: string[] = [];
    const m = s.matchConditions;
    if (typeof m['errorCodeEquals'] === 'string' && m['errorCodeEquals']) {
      out.push(`lỗi = ${m['errorCodeEquals']}`);
    }
    if (typeof m['jobTypeEquals'] === 'string' && m['jobTypeEquals']) {
      out.push(`job type = ${m['jobTypeEquals']}`);
    }
    if (typeof m['messageContains'] === 'string' && m['messageContains']) {
      out.push(`message chứa "${m['messageContains']}"`);
    }
    return out;
  }

  protected confidenceTooltip(s: CatalogSuggestion): string {
    const reasons = s.playbook?.confidenceReasons ?? [];
    if (reasons.length === 0) return '';
    return reasons.join(' · ');
  }

  protected formatDuration(seconds: number): string {
    if (seconds < 60) return `${Math.round(seconds)}s`;
    if (seconds < 3600) {
      const m = Math.floor(seconds / 60);
      const s = Math.round(seconds % 60);
      return s > 0 ? `${m}m ${s}s` : `${m}m`;
    }
    const h = Math.floor(seconds / 3600);
    const m = Math.round((seconds % 3600) / 60);
    return m > 0 ? `${h}h ${m}m` : `${h}h`;
  }
}
