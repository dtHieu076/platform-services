import {
  ChangeDetectionStrategy,
  Component,
  OnDestroy,
  computed,
  effect,
  inject,
  input,
  signal,
} from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Store } from '@ngrx/store';
import { TranslatePipe } from '@ngx-translate/core';

import { DateRelativePipe } from '../../../../share/pipes/date-relative.pipe';
import { AgentSessionActions } from '../store/agent-session.action';
import { selectAgentSessionState } from '../store/agent-session.reducer';
import type { AgentSessionState } from '../types/agent-session.state';
import type {
  AgentReportCriterionResult,
  AgentSession,
  AgentStepView,
} from '../../models';
import { JsonPipe } from '@angular/common';   

const STEP_EMOJI: Record<string, string> = {
  MODEL_TURN: '🧠',
  REASONING: '💭',
  TOOL_CALL: '🔧',
  TOOL_RESULT: '📋',
  HUMAN_REQUEST: '❓',
  HUMAN_ANSWER: '💬',
  SYSTEM_NOTE: '📝',
  FINISH_ATTEMPT: '🏁',
  FINISH_REJECTED: '⛔',
  REPORT: '📄',
};

const OUTCOME_KEY: Record<string, string> = {
  RESOLVED_VERIFIED: 'selfhealing.agent.outcome.resolvedVerified',
  MITIGATED_UNVERIFIED: 'selfhealing.agent.outcome.mitigated',
  HANDED_OFF: 'selfhealing.agent.outcome.handedOff',
  NO_ACTION_NEEDED: 'selfhealing.agent.outcome.noAction',
};

const ACTIVE_STATUSES = new Set([
  'QUEUED',
  'RUNNING',
  'WAITING_APPROVAL',
  'WAITING_OBSERVATION',
  'WAITING_HUMAN',
]);

@Component({
  selector: 'app-agent-session-panel',
  standalone: true,
  imports: [FormsModule, TranslatePipe, DateRelativePipe,JsonPipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="panel">
      <header class="panel__header">
        <div>
          <h2 class="panel__title">{{ 'selfhealing.agent.title' | translate }}</h2>
          <p class="panel__subtitle">{{ 'selfhealing.agent.subtitle' | translate }}</p>
        </div>
        @if (sessions().length > 0) {
          <button
            type="button"
            class="btn btn--primary btn--sm"
            [disabled]="hasActiveSession() || actionStatus() === 'loading'"
            (click)="onInvestigate()">
            {{ 'selfhealing.agent.investigate' | translate }}
          </button>
        }
      </header>

      @if (status() === 'loading' && sessions().length === 0) {
        <div class="state">
          <div class="spinner"></div>
          <span>{{ 'common.status.loading' | translate }}</span>
        </div>
      }

      @if (error()) {
        <div class="error-banner">{{ error()!.message }}</div>
      }

      @if (status() !== 'loading' && sessions().length === 0) {
        <div class="empty">
          <p>{{ 'selfhealing.agent.empty' | translate }}</p>
          <button
            type="button"
            class="btn btn--primary"
            [disabled]="actionStatus() === 'loading'"
            (click)="onInvestigate()">
            {{ (actionStatus() === 'loading' ? 'common.status.loading' : 'selfhealing.agent.investigate') | translate }}
          </button>
        </div>
      }

      @if (sessions().length > 0) {
        <!-- Session picker (tabs) -->
        <nav class="session-tabs" role="tablist">
          @for (s of sessions(); track s.id) {
            <button
              type="button"
              role="tab"
              class="session-tab"
              [class.session-tab--active]="s.id === selectedId()"
              (click)="onSelect(s.id)">
              <span class="session-tab__dot" [attr.data-status]="s.status"></span>
              <span class="session-tab__date">{{ s.createdAt | dateRelative }}</span>
              <span class="session-tab__status">{{ s.status }}</span>
            </button>
          }
        </nav>

        @if (selected(); as s) {
          <!-- Meta -->
          <div class="meta-grid">
            <div class="meta-item">
              <span class="meta-item__label">{{ 'selfhealing.agent.meta.status' | translate }}</span>
              <span class="meta-item__value" [attr.data-status]="s.status">{{ s.status }}</span>
            </div>
            <div class="meta-item">
              <span class="meta-item__label">{{ 'selfhealing.agent.meta.mode' | translate }}</span>
              <span class="meta-item__value">{{ s.mode }}</span>
            </div>
            @if (s.outcome) {
              <div class="meta-item">
                <span class="meta-item__label">{{ 'selfhealing.agent.meta.outcome' | translate }}</span>
                <span class="meta-item__value meta-item__value--strong">
                  {{ outcomeKey(s.outcome) | translate }}
                </span>
              </div>
            }
            <div class="meta-item">
              <span class="meta-item__label">{{ 'selfhealing.agent.meta.steps' | translate }}</span>
              <span class="meta-item__value mono">{{ s.stepCount }}</span>
            </div>
            <div class="meta-item">
              <span class="meta-item__label">{{ 'selfhealing.agent.meta.writes' | translate }}</span>
              <span class="meta-item__value mono">{{ s.writeCount }}</span>
            </div>
            <div class="meta-item">
              <span class="meta-item__label">{{ 'selfhealing.agent.meta.tokens' | translate }}</span>
              <span class="meta-item__value mono">{{ s.tokensPrompt }} / {{ s.tokensCompletion }}</span>
            </div>
            <div class="meta-item">
              <span class="meta-item__label">{{ 'selfhealing.agent.meta.startedAt' | translate }}</span>
              <span class="meta-item__value mono">{{ s.createdAt | dateRelative }}</span>
            </div>
          </div>

          @if (isActive(s)) {
            <div class="action-row">
              <button
                type="button"
                class="btn btn--danger btn--sm"
                [disabled]="actionStatus() === 'loading'"
                (click)="onCancel(s.id)">
                {{ 'selfhealing.agent.cancel' | translate }}
              </button>
              @if (actionError()) {
                <span class="action-error">{{ actionError()!.message }}</span>
              }
            </div>
          }

          @if (s.status === 'WAITING_HUMAN') {
            <div class="ask-block">
              <h3 class="section-label">{{ 'selfhealing.agent.askHuman.title' | translate }}</h3>
              @if (pendingQuestion()) {
                <p class="ask-question">{{ pendingQuestion() }}</p>
              }
              <textarea
                class="field__textarea"
                rows="3"
                [ngModel]="answerText()"
                (ngModelChange)="answerText.set($event)"
                [placeholder]="'selfhealing.agent.askHuman.placeholder' | translate"></textarea>
              <button
                type="button"
                class="btn btn--primary btn--sm"
                [disabled]="!answerText().trim() || actionStatus() === 'loading'"
                (click)="onAnswer(s.id)">
                {{ 'selfhealing.agent.askHuman.submit' | translate }}
              </button>
            </div>
          }

          <!-- Final report -->
          @if (s.report; as r) {
            <div class="section">
              <h3 class="section-label">{{ 'selfhealing.agent.report.title' | translate }}</h3>

              <div class="report-summary">{{ r.summary }}</div>

              @if (r.rootCause?.summary) {
                <div class="report-block">
                  <span class="report-block__label">{{ 'selfhealing.agent.report.rootCause' | translate }}</span>
                  <p class="report-block__text">{{ r.rootCause!.summary }}</p>
                  @if (r.rootCause!.evidenceRefs.length > 0) {
                    <div class="chip-group">
                      @for (ref of r.rootCause!.evidenceRefs; track ref) {
                        <code class="chip">{{ ref }}</code>
                      }
                    </div>
                  }
                </div>
              }

              @if (r.actionsTaken.length > 0) {
                <div class="report-block">
                  <span class="report-block__label">{{ 'selfhealing.agent.report.actionsTaken' | translate }}</span>
                  <ul class="action-list">
                    @for (a of r.actionsTaken; track $index) {
                      <li class="action-item">
                        <code class="action-item__tool">{{ a.toolName }}</code>
                        <span class="action-item__policy" [attr.data-outcome]="a.policyDecision">
                          {{ a.policyDecision }}
                        </span>
                      </li>
                    }
                  </ul>
                </div>
              }

              @if (r.verification; as v) {
                <div class="report-block">
                  <span class="report-block__label">
                    {{ 'selfhealing.agent.report.verification' | translate }}
                    <span
                      class="overall"
                      [class.overall--ok]="v.allPass"
                      [class.overall--fail]="!v.allPass">
                      {{ (v.allPass ? 'selfhealing.agent.report.allPass' : 'selfhealing.agent.report.notAllPass') | translate }}
                    </span>
                  </span>
                  <ul class="criterion-list">
                    @for (c of v.criteria; track $index) {
                      <li class="criterion-item">
                        <span class="criterion-item__type">{{ c.type }}</span>
                        <span
                          class="criterion-item__outcome"
                          [attr.data-outcome]="c.outcome">
                          {{ c.outcome }}
                        </span>
                      </li>
                    }
                  </ul>
                </div>
              }

              @if (r.followUp.length > 0) {
                <div class="report-block">
                  <span class="report-block__label">{{ 'selfhealing.agent.report.followUp' | translate }}</span>
                  <ul class="followup-list">
                    @for (f of r.followUp; track $index) {
                      <li>{{ f }}</li>
                    }
                  </ul>
                </div>
              }

              @if (r.catalogSuggestion; as cs) {
                <div class="report-block report-block--muted">
                  <span class="report-block__label">{{ 'selfhealing.agent.report.catalogSuggestion' | translate }}</span>
                  <code class="chip">{{ cs.code }}</code>
                  <p class="report-block__text">{{ cs.businessMeaning }}</p>
                </div>
              }
            </div>
          }

          <!-- Steps -->
          <div class="section">
            <button type="button" class="section-toggle" (click)="toggleSteps()">
              <h3 class="section-label">
                {{ 'selfhealing.agent.steps.title' | translate }}
                <span class="count">{{ s.steps.length }}</span>
              </h3>
              <span class="chevron">{{ stepsOpen() ? '▼' : '▶' }}</span>
            </button>

            @if (stepsOpen()) {
              <ol class="step-list">
                @for (step of visibleSteps(); track step.seq) {
                  <li class="step" [attr.data-type]="step.type">
                    <div class="step__head">
                      <span class="step__icon">{{ stepEmoji(step.type) }}</span>
                      <span class="step__seq">#{{ step.seq }}</span>
                      <span class="step__type">{{ step.type }}</span>
                      @if (step.evidenceRef) {
                        <code class="step__evidence">{{ step.evidenceRef }}</code>
                      }
                      @if (step.policyDecision) {
                        <span class="step__policy">{{ step.policyDecision }}</span>
                      }
                      <span class="step__time">{{ step.createdAt | dateRelative }}</span>
                    </div>

                    @if (step.toolName) {
                      <code class="step__tool">{{ step.toolName }}</code>
                    }

                    @if (step.content) {
                      <pre class="step__content">{{ step.content }}</pre>
                    }

                    @if (step.toolArgs && hasKeys(step.toolArgs)) {
                      <details class="step__details">
                        <summary>{{ 'selfhealing.agent.steps.args' | translate }}</summary>
                        <pre class="step__json">{{ step.toolArgs | json }}</pre>
                      </details>
                    }
                    @if (step.toolResult && hasKeys(step.toolResult)) {
                      <details class="step__details">
                        <summary>{{ 'selfhealing.agent.steps.result' | translate }}</summary>
                        <pre class="step__json">{{ step.toolResult | json }}</pre>
                      </details>
                    }
                  </li>
                }
              </ol>
            }
          </div>
        }
      }
    </section>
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
        display: flex;
        justify-content: space-between;
        align-items: flex-start;
        gap: var(--space-4);
        padding: var(--space-5) var(--space-7);
        border-bottom: 1px solid var(--color-gray-100);
      }
      .panel__title {
        margin: 0 0 4px;
        font-size: var(--text-lg);
        font-weight: var(--weight-bold);
        color: var(--color-gray-900);
      }
      .panel__subtitle {
        margin: 0;
        font-size: var(--text-sm);
        color: var(--color-gray-500);
      }
      .state,
      .empty {
        display: flex;
        flex-direction: column;
        align-items: center;
        gap: var(--space-3);
        padding: var(--space-7);
        color: var(--color-gray-500);
        font-size: var(--text-sm);
      }
      .spinner {
        width: 24px;
        height: 24px;
        border: 3px solid var(--color-gray-200);
        border-top-color: var(--color-primary);
        border-radius: 50%;
        animation: spin 0.8s linear infinite;
      }
      @keyframes spin {
        to { transform: rotate(360deg); }
      }
      .error-banner {
        margin: var(--space-4) var(--space-7) 0;
        padding: var(--space-3) var(--space-4);
        background: var(--color-danger-soft);
        border: 1px solid var(--color-danger-border);
        border-radius: var(--radius-md);
        color: var(--color-danger);
        font-size: var(--text-sm);
      }
      .session-tabs {
        display: flex;
        gap: 4px;
        padding: var(--space-3) var(--space-7);
        border-bottom: 1px solid var(--color-gray-100);
        overflow-x: auto;
      }
      .session-tab {
        display: inline-flex;
        align-items: center;
        gap: 6px;
        height: 30px;
        padding: 0 10px;
        border: 1px solid var(--color-gray-200);
        border-radius: var(--radius-pill);
        background: #fff;
        color: var(--color-gray-600);
        font: inherit;
        font-size: var(--text-xs);
        cursor: pointer;
        white-space: nowrap;
      }
      .session-tab--active {
        background: var(--color-primary-soft);
        border-color: var(--color-primary-border);
        color: var(--color-primary-dark);
        font-weight: var(--weight-semibold);
      }
      .session-tab__dot {
        width: 6px;
        height: 6px;
        border-radius: 50%;
        background: var(--color-gray-300);
        flex-shrink: 0;
      }
      .session-tab__dot[data-status='RUNNING'],
      .session-tab__dot[data-status='QUEUED'] {
        background: var(--color-info);
      }
      .session-tab__dot[data-status='WAITING_APPROVAL'],
      .session-tab__dot[data-status='WAITING_OBSERVATION'],
      .session-tab__dot[data-status='WAITING_HUMAN'] {
        background: var(--color-warning);
      }
      .session-tab__dot[data-status='COMPLETED'] {
        background: var(--color-success);
      }
      .session-tab__dot[data-status='FAILED'],
      .session-tab__dot[data-status='CANCELLED'] {
        background: var(--color-danger);
      }
      .session-tab__status {
        text-transform: uppercase;
        font-weight: var(--weight-bold);
        letter-spacing: 0.04em;
        font-size: 10px;
      }

      .meta-grid {
        display: grid;
        grid-template-columns: repeat(auto-fit, minmax(140px, 1fr));
        gap: var(--space-3);
        padding: var(--space-5) var(--space-7);
        background: var(--color-gray-50);
      }
      .meta-item {
        display: flex;
        flex-direction: column;
        gap: 2px;
      }
      .meta-item__label {
        font-size: var(--text-2xs);
        font-weight: var(--weight-bold);
        text-transform: uppercase;
        letter-spacing: 0.06em;
        color: var(--color-gray-500);
      }
      .meta-item__value {
        font-size: var(--text-sm);
        color: var(--color-gray-900);
      }
      .meta-item__value--strong {
        font-weight: var(--weight-semibold);
      }
      .mono {
        font-family: var(--font-mono);
      }

      .action-row {
        display: flex;
        align-items: center;
        gap: var(--space-3);
        padding: var(--space-4) var(--space-7);
      }
      .action-error {
        color: var(--color-danger);
        font-size: var(--text-xs);
      }

      .ask-block {
        display: flex;
        flex-direction: column;
        gap: var(--space-2);
        padding: var(--space-4) var(--space-7);
        background: var(--color-warning-soft);
        border-top: 1px solid var(--color-warning-border);
        border-bottom: 1px solid var(--color-warning-border);
      }
      .ask-question {
        margin: 0;
        font-size: var(--text-sm);
        color: var(--color-gray-800);
        white-space: pre-wrap;
      }

      .section {
        display: flex;
        flex-direction: column;
        gap: var(--space-3);
        padding: var(--space-5) var(--space-7);
        border-top: 1px solid var(--color-gray-100);
      }
      .section-label {
        margin: 0;
        display: inline-flex;
        align-items: center;
        gap: 8px;
        font-size: var(--text-2xs);
        font-weight: var(--weight-bold);
        text-transform: uppercase;
        letter-spacing: 0.06em;
        color: var(--color-gray-500);
      }
      .section-toggle {
        display: flex;
        justify-content: space-between;
        align-items: center;
        gap: var(--space-3);
        width: 100%;
        padding: 0;
        border: 0;
        background: transparent;
        cursor: pointer;
        text-align: left;
      }
      .chevron {
        color: var(--color-gray-400);
        font-size: var(--text-xs);
      }
      .count {
        display: inline-flex;
        align-items: center;
        justify-content: center;
        min-width: 20px;
        height: 18px;
        padding: 0 6px;
        border-radius: var(--radius-pill);
        background: var(--color-gray-100);
        color: var(--color-gray-600);
        font-family: var(--font-mono);
        font-size: 10px;
        font-weight: var(--weight-bold);
      }

      /* ── Report ── */
      .report-summary {
        padding: var(--space-3) var(--space-4);
        background: var(--color-primary-soft);
        border-radius: var(--radius-md);
        color: var(--color-gray-800);
        font-size: var(--text-sm);
        line-height: var(--leading-relaxed);
      }
      .report-block {
        display: flex;
        flex-direction: column;
        gap: var(--space-2);
      }
      .report-block--muted {
        opacity: 0.85;
      }
      .report-block__label {
        font-size: var(--text-2xs);
        font-weight: var(--weight-bold);
        text-transform: uppercase;
        letter-spacing: 0.05em;
        color: var(--color-gray-500);
      }
      .report-block__text {
        margin: 0;
        font-size: var(--text-sm);
        color: var(--color-gray-700);
        line-height: var(--leading-normal);
      }
      .overall {
        margin-left: 6px;
        padding: 1px 6px;
        border-radius: var(--radius-xs);
        font-size: 10px;
        background: var(--color-gray-100);
        color: var(--color-gray-600);
      }
      .overall--ok {
        background: var(--color-success-soft);
        color: var(--color-success);
      }
      .overall--fail {
        background: var(--color-danger-soft);
        color: var(--color-danger);
      }
      .chip-group {
        display: flex;
        flex-wrap: wrap;
        gap: 4px;
      }
      .chip {
        display: inline-flex;
        padding: 1px 6px;
        border-radius: var(--radius-xs);
        background: var(--color-primary-soft);
        color: var(--color-primary-dark);
        font-family: var(--font-mono);
        font-size: var(--text-2xs);
      }
      .action-list,
      .criterion-list,
      .followup-list {
        list-style: none;
        margin: 0;
        padding: 0;
        display: flex;
        flex-direction: column;
        gap: 4px;
      }
      .action-item,
      .criterion-item {
        display: flex;
        align-items: center;
        justify-content: space-between;
        gap: var(--space-3);
        padding: 4px 10px;
        background: #fff;
        border: 1px solid var(--color-gray-100);
        border-radius: var(--radius-sm);
        font-size: var(--text-xs);
      }
      .action-item__tool,
      .criterion-item__type {
        font-family: var(--font-mono);
        color: var(--color-gray-700);
      }
      .action-item__policy,
      .criterion-item__outcome {
        padding: 1px 6px;
        border-radius: var(--radius-xs);
        background: var(--color-gray-100);
        color: var(--color-gray-600);
        font-family: var(--font-mono);
        font-size: 10px;
        font-weight: var(--weight-bold);
      }
      .criterion-item__outcome[data-outcome='PASS'] {
        background: var(--color-success-soft);
        color: var(--color-success);
      }
      .criterion-item__outcome[data-outcome='FAIL'] {
        background: var(--color-danger-soft);
        color: var(--color-danger);
      }
      .criterion-item__outcome[data-outcome='UNKNOWN'] {
        background: var(--color-warning-soft);
        color: var(--color-warning);
      }
      .followup-list li {
        font-size: var(--text-sm);
        color: var(--color-gray-700);
        padding-left: 14px;
        position: relative;
      }
      .followup-list li::before {
        content: '→';
        position: absolute;
        left: 0;
        color: var(--color-primary);
      }

      /* ── Steps ── */
      .step-list {
        list-style: none;
        margin: 0;
        padding: 0;
        display: flex;
        flex-direction: column;
        gap: var(--space-2);
      }
      .step {
        padding: var(--space-3) var(--space-4);
        background: #fff;
        border: 1px solid var(--color-gray-100);
        border-radius: var(--radius-md);
        display: flex;
        flex-direction: column;
        gap: var(--space-2);
      }
      .step__head {
        display: flex;
        align-items: center;
        gap: 8px;
        flex-wrap: wrap;
      }
      .step__icon {
        font-size: 14px;
      }
      .step__seq {
        font-family: var(--font-mono);
        font-size: var(--text-2xs);
        color: var(--color-gray-400);
      }
      .step__type {
        font-size: var(--text-2xs);
        font-weight: var(--weight-bold);
        text-transform: uppercase;
        letter-spacing: 0.05em;
        color: var(--color-gray-600);
      }
      .step__evidence {
        padding: 1px 6px;
        background: var(--color-primary-soft);
        color: var(--color-primary-dark);
        border-radius: var(--radius-xs);
        font-family: var(--font-mono);
        font-size: 10px;
      }
      .step__policy {
        padding: 1px 6px;
        background: var(--color-gray-100);
        color: var(--color-gray-600);
        border-radius: var(--radius-xs);
        font-family: var(--font-mono);
        font-size: 10px;
      }
      .step__time {
        margin-left: auto;
        font-family: var(--font-mono);
        font-size: var(--text-2xs);
        color: var(--color-gray-400);
      }
      .step__tool {
        font-family: var(--font-mono);
        font-size: var(--text-xs);
        color: var(--color-primary-dark);
      }
      .step__content,
      .step__json {
        margin: 0;
        padding: var(--space-3);
        background: var(--color-gray-50);
        border-radius: var(--radius-sm);
        font-family: var(--font-mono);
        font-size: var(--text-xs);
        color: var(--color-gray-700);
        white-space: pre-wrap;
        word-break: break-word;
        max-height: 240px;
        overflow-y: auto;
      }
      .step__details > summary {
        cursor: pointer;
        font-size: var(--text-2xs);
        color: var(--color-gray-500);
        user-select: none;
      }
      .step__details > summary:hover {
        color: var(--color-gray-700);
      }

      .btn {
        display: inline-flex;
        align-items: center;
        justify-content: center;
        height: 34px;
        padding: 0 var(--space-5);
        border: 1px solid transparent;
        border-radius: var(--radius-md);
        font: inherit;
        font-size: var(--text-sm);
        font-weight: var(--weight-semibold);
        cursor: pointer;
      }
      .btn--sm {
        height: 30px;
        padding: 0 var(--space-4);
        font-size: var(--text-xs);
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
      .btn--danger {
        background: #fff;
        color: var(--color-danger);
        border-color: var(--color-danger-border);
      }
      .btn--danger:hover:not(:disabled) {
        background: var(--color-danger-soft);
      }
      .field__textarea {
        width: 100%;
        padding: 8px 12px;
        border: 1px solid var(--color-gray-300);
        border-radius: var(--radius-md);
        font: inherit;
        font-size: var(--text-sm);
        resize: vertical;
        outline: none;
      }
      .field__textarea:focus {
        border-color: var(--color-primary);
        box-shadow: var(--shadow-focus-soft);
      }
    `,
  ],
})
export class AgentSessionPanelComponent implements OnDestroy {
  readonly failureId = input.required<string>();

  private readonly store = inject(Store<{ agentSession: AgentSessionState }>);
  private readonly state = this.store.selectSignal(selectAgentSessionState);

  protected readonly sessions = computed(() => this.state()?.sessions ?? []);
  protected readonly status = computed(() => this.state()?.status ?? 'idle');
  protected readonly error = computed(() => this.state()?.error);
  protected readonly selectedId = computed(() => this.state()?.selectedSessionId ?? null);
  protected readonly actionStatus = computed(() => this.state()?.actionStatus ?? 'idle');
  protected readonly actionError = computed(() => this.state()?.actionError);

  protected readonly selected = computed<AgentSession | null>(() => {
    const id = this.selectedId();
    if (!id) return null;
    const fromList = this.sessions().find((s) => s.id === id);
    return fromList ?? this.state()?.detail ?? null;
  });

  protected readonly hasActiveSession = computed(() =>
    this.sessions().some((s) => ACTIVE_STATUSES.has(s.status)),
  );

  protected readonly stepsOpen = signal(false);
  protected readonly answerText = signal('');

  protected readonly visibleSteps = computed<readonly AgentStepView[]>(() => {
    const steps = this.selected()?.steps ?? [];
    if (this.stepsOpen()) return steps;
    return steps.slice(-5);
  });

  protected readonly pendingQuestion = computed<string | null>(() => {
    const s = this.selected();
    if (!s || s.status !== 'WAITING_HUMAN') return null;
    const notes = s.steps.filter(
      (st) => st.type === 'SYSTEM_NOTE' && st.content?.startsWith('[ASK_HUMAN]'),
    );
    if (notes.length === 0) return null;
    return notes[notes.length - 1].content!.replace('[ASK_HUMAN]', '').trim();
  });

  constructor() {
    effect(() => {
      const id = this.failureId();
      if (!id) return;
      this.store.dispatch(AgentSessionActions.loadSessions({ failureId: id }));
    });
  }

  ngOnDestroy(): void {
    this.store.dispatch(AgentSessionActions.reset());
  }

  protected outcomeKey(outcome: string): string {
    return OUTCOME_KEY[outcome] ?? outcome;
  }

  protected stepEmoji(type: string): string {
    return STEP_EMOJI[type] ?? '•';
  }

  protected isActive(s: AgentSession): boolean {
    return ACTIVE_STATUSES.has(s.status);
  }

  protected hasKeys(obj: Record<string, unknown>): boolean {
    return Object.keys(obj).length > 0;
  }

  protected onSelect(sessionId: string): void {
    this.store.dispatch(AgentSessionActions.selectSession({ sessionId }));
  }

  protected onInvestigate(): void {
    const id = this.failureId();
    if (!id) return;
    this.store.dispatch(AgentSessionActions.startInvestigation({ failureId: id }));
  }

  protected onCancel(sessionId: string): void {
    this.store.dispatch(AgentSessionActions.cancelSession({ sessionId }));
  }

  protected onAnswer(sessionId: string): void {
    const text = this.answerText().trim();
    if (!text) return;
    this.store.dispatch(
      AgentSessionActions.answerQuestion({ sessionId, answer: text }),
    );
    this.answerText.set('');
  }

  protected toggleSteps(): void {
    this.stepsOpen.update((v) => !v);
  }
}