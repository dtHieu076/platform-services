import { ChangeDetectionStrategy, Component, computed, input, signal } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';

import { DateRelativePipe } from '../../../../share/pipes/date-relative.pipe';
import { ConfidenceMeterComponent } from '../../share/confidence-meter.component';
import type { ContextPackData } from '../../models';

/** Map EvidenceGroup (BE enum) → i18n key */
const GROUP_KEY_MAP: Record<string, string> = {
  TYPE_DRIFT: 'selfhealing.evidenceGroup.dataTypeMismatch',
  LAST_SUCCESS_DIFF: 'selfhealing.evidenceGroup.diffFromLastSuccess',
  CHANGE_CORRELATION: 'selfhealing.evidenceGroup.changeCorrelation',
  BLAST_RADIUS: 'selfhealing.evidenceGroup.blastRadius',
  RETRY_PATTERN: 'selfhealing.evidenceGroup.retryPattern',
  SILENCE_SIGNAL: 'selfhealing.evidenceGroup.silentSignal',
  HISTORICAL_PRECEDENT: 'selfhealing.evidenceGroup.pastIncidents',
};

/** Mirror BE DefaultSensitiveDataRedactor.SENSITIVE_KEYS */
const SENSITIVE_KEYS = new Set([
  'password',
  'passwd',
  'secret',
  'token',
  'accesstoken',
  'refreshtoken',
  'apikey',
  'authorization',
  'clientsecret',
  'credential',
  'ssn',
  'creditcard',
  'cardnumber',
  'cvv',
]);

const MAX_STRING_PREVIEW = 200;

@Component({
  selector: 'app-context-pack-panel',
  standalone: true,
  imports: [TranslatePipe, DateRelativePipe, ConfidenceMeterComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="panel">
      <header class="panel__header">
        <div>
          <h2 class="panel__title">{{ 'selfhealing.detail.contextPack.title' | translate }}</h2>
          <p class="panel__subtitle">{{ 'selfhealing.detail.contextPack.subtitle' | translate }}</p>
        </div>
        @if (contextPack()?.capturedAt) {
          <span class="meta-chip">
            {{ 'selfhealing.detail.contextPack.capturedAt' | translate }}:
            <strong>{{ contextPack()!.capturedAt | dateRelative }}</strong>
          </span>
        }
      </header>

      <div class="panel__body">
        @if (!contextPack()) {
          <p class="empty-note">{{ 'selfhealing.detail.contextPack.empty' | translate }}</p>
        } @else {
          <!-- ═══ Overview: what was collected (sent to LLM) ═══ -->
          <div class="overview-grid">
            <div class="overview-stat">
              <span class="overview-stat__value">{{ contextPack()!.findings.length }}</span>
              <span class="overview-stat__label">
                {{ 'selfhealing.detail.contextPack.stats.findings' | translate }}
              </span>
            </div>
            <div class="overview-stat">
              <span class="overview-stat__value">{{ contextPack()!.rawExcerpts.length }}</span>
              <span class="overview-stat__label">
                {{ 'selfhealing.detail.contextPack.stats.rawExcerpts' | translate }}
              </span>
            </div>
            <div class="overview-stat">
              <span class="overview-stat__value">{{ contextPack()!.precedents.length }}</span>
              <span class="overview-stat__label">
                {{ 'selfhealing.detail.contextPack.stats.precedents' | translate }}
              </span>
            </div>
            <div class="overview-stat">
              <span class="overview-stat__value">{{ contextPack()!.allowedActions.length }}</span>
              <span class="overview-stat__label">
                {{ 'selfhealing.detail.contextPack.stats.allowedActions' | translate }}
              </span>
            </div>
          </div>

          <!-- ═══ 1. Failure summary (gửi đầu tiên vào prompt) ═══ -->
          @if (contextPack()!.failureSummary) {
            <div class="section">
              <h3 class="section__label">
                📋 {{ 'selfhealing.detail.contextPack.sections.failureSummary' | translate }}
              </h3>
              <p class="summary-text">{{ contextPack()!.failureSummary }}</p>
            </div>
          }

          <!-- ═══ 2. Findings (evidence có cấu trúc) ═══ -->
          @if (contextPack()!.findings.length > 0) {
            <div class="section">
              <h3 class="section__label">
                🔎 {{ 'selfhealing.detail.contextPack.sections.findings' | translate }}
                <span class="count-badge">{{ contextPack()!.findings.length }}</span>
              </h3>
              <p class="section__hint">{{ 'selfhealing.detail.contextPack.hints.findings' | translate }}</p>
              <ul class="finding-list">
                @for (f of contextPack()!.findings; track f.evidenceId) {
                  <li class="finding">
                    <div class="finding__head">
                      <code class="finding__id">{{ f.evidenceId }}</code>
                      <span class="finding__group">{{ groupLabelKey(f.group) | translate }}</span>
                      <app-confidence-meter [value]="f.confidence" />
                    </div>
                    <p class="finding__content">{{ f.content }}</p>
                  </li>
                }
              </ul>
            </div>
          }

          <!-- ═══ 3. Raw excerpts (SDK metadata, worker log, error msg) ═══ -->
          @if (contextPack()!.rawExcerpts.length > 0) {
            <div class="section">
              <button type="button" class="section__toggle" (click)="toggleRawExcerpts()">
                <h3 class="section__label">
                  📄 {{ 'selfhealing.detail.contextPack.sections.rawExcerpts' | translate }}
                  <span class="count-badge">{{ contextPack()!.rawExcerpts.length }}</span>
                </h3>
                <span class="chevron">{{ rawExcerptsOpen() ? '▼' : '▶' }}</span>
              </button>
              <p class="section__hint">{{ 'selfhealing.detail.contextPack.hints.rawExcerpts' | translate }}</p>
              @if (rawExcerptsOpen()) {
                <div class="excerpt-list">
                  @for (e of contextPack()!.rawExcerpts; track e.excerptId) {
                    <div class="excerpt">
                      <div class="excerpt__head">
                        <code class="excerpt__source">{{ e.source }}</code>
                        <span class="excerpt__id">{{ e.excerptId }}</span>
                      </div>
                      <pre class="excerpt__content">{{ e.content }}</pre>
                    </div>
                  }
                </div>
              }
            </div>
          }

          <!-- ═══ 4. Historical precedents ═══ -->
          @if (contextPack()!.precedents.length > 0) {
            <div class="section">
              <h3 class="section__label">
                📚 {{ 'selfhealing.detail.contextPack.sections.precedents' | translate }}
                <span class="count-badge">{{ contextPack()!.precedents.length }}</span>
              </h3>
              <ul class="precedent-list">
                @for (p of contextPack()!.precedents; track p.failureId) {
                  <li class="precedent">
                    <code class="precedent__id">{{ shortId(p.failureId) }}</code>
                    <div class="precedent__text">
                      @if (p.summary) {
                        <p>
                          <strong>{{ 'selfhealing.detail.contextPack.labels.rootCause' | translate }}:</strong>
                          {{ p.summary }}
                        </p>
                      }
                      @if (p.resolution) {
                        <p>
                          <strong>{{ 'selfhealing.detail.contextPack.labels.resolution' | translate }}:</strong>
                          {{ p.resolution }}
                        </p>
                      }
                    </div>
                  </li>
                }
              </ul>
            </div>
          }

          <!-- ═══ 5. Business context ═══ -->
          @if (businessEntries().length > 0) {
            <div class="section">
              <h3 class="section__label">
                🏢 {{ 'selfhealing.detail.contextPack.sections.businessContext' | translate }}
              </h3>
              <div class="info-grid">
                @for (b of businessEntries(); track b.key) {
                  <div class="info-item">
                    <span class="info-item__label">{{ b.labelKey | translate }}:</span>
                    <span class="info-item__value">{{ b.value }}</span>
                  </div>
                }
              </div>
            </div>
          }

          <!-- ═══ 6. Allowed actions ═══ -->
          @if (contextPack()!.allowedActions.length > 0) {
            <div class="section">
              <h3 class="section__label">
                ⚙️ {{ 'selfhealing.detail.contextPack.sections.allowedActions' | translate }}
              </h3>
              <div class="chip-group">
                @for (a of contextPack()!.allowedActions; track a) {
                  <span class="chip">{{ a }}</span>
                }
              </div>
            </div>
          }

          <!-- ═══ 7. Variables — DE-EMPHASIZED, không gửi trực tiếp vào prompt ═══ -->
          @if (variableKeys().length > 0) {
            <div class="section section--muted">
              <button type="button" class="section__toggle" (click)="toggleVariables()">
                <h3 class="section__label">
                  🔀 {{ 'selfhealing.detail.contextPack.sections.variables' | translate }}
                  <span class="count-badge">{{ variableCount() }}</span>
                </h3>
                <span class="chevron">{{ variablesOpen() ? '▼' : '▶' }}</span>
              </button>
              <p class="section__hint">{{ 'selfhealing.detail.contextPack.hints.variables' | translate }}</p>
              @if (variablesOpen()) {
                <div class="variable-table">
                  @for (key of variableKeys(); track key) {
                    <div class="variable-row" [class.variable-row--sensitive]="isSensitive(key)">
                      <code class="variable-key">{{ key }}</code>
                      <code class="variable-val" [title]="formatValueTooltip(contextPack()!.variablesAtFailure[key])">
                        {{ formatValue(contextPack()!.variablesAtFailure[key]) }}
                      </code>
                    </div>
                  }
                </div>
              }
            </div>
          }

          <!-- ═══ Footer meta ═══ -->
          @if (contextPack()!.promptHash || contextPack()!.llmCalledAt) {
            <div class="footer-meta">
              @if (contextPack()!.promptHash) {
                <span class="footer-meta__item">
                  <span class="footer-meta__label">Prompt hash:</span>
                  <code [title]="contextPack()!.promptHash!">{{ shortHash(contextPack()!.promptHash!) }}</code>
                </span>
              }
              @if (contextPack()!.llmCalledAt) {
                <span class="footer-meta__item">
                  <span class="footer-meta__label">LLM called:</span>
                  <strong>{{ contextPack()!.llmCalledAt | dateRelative }}</strong>
                </span>
              }
            </div>
          }
        }
      </div>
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
      .meta-chip {
        display: inline-flex;
        align-items: center;
        gap: 6px;
        padding: 4px 10px;
        border-radius: var(--radius-sm);
        background: var(--color-gray-50);
        border: 1px solid var(--color-gray-200);
        font-size: var(--text-xs);
        color: var(--color-gray-600);
        white-space: nowrap;
      }
      .meta-chip strong {
        font-family: var(--font-mono);
        color: var(--color-gray-900);
      }
      .panel__body {
        padding: var(--space-5) var(--space-7);
        display: flex;
        flex-direction: column;
        gap: var(--space-5);
      }
      .empty-note {
        padding: var(--space-5);
        text-align: center;
        color: var(--color-gray-500);
        font-size: var(--text-sm);
        background: var(--color-gray-50);
        border-radius: var(--radius-md);
        margin: 0;
      }

      /* ── Overview stats ─────────────────────────── */
      .overview-grid {
        display: grid;
        grid-template-columns: repeat(auto-fit, minmax(120px, 1fr));
        gap: var(--space-3);
        padding: var(--space-4);
        background: var(--color-primary-soft);
        border: 1px solid var(--color-primary-border);
        border-radius: var(--radius-md);
      }
      .overview-stat {
        display: flex;
        flex-direction: column;
        gap: 2px;
        align-items: center;
        text-align: center;
      }
      .overview-stat__value {
        font-family: var(--font-mono);
        font-size: var(--text-xl);
        font-weight: var(--weight-bold);
        color: var(--color-primary-dark);
      }
      .overview-stat__label {
        font-size: var(--text-2xs);
        font-weight: var(--weight-semibold);
        text-transform: uppercase;
        letter-spacing: 0.05em;
        color: var(--color-primary-dark);
        opacity: 0.8;
      }

      /* ── Sections ──────────────────────────────── */
      .section {
        display: flex;
        flex-direction: column;
        gap: var(--space-2);
      }
      .section--muted {
        opacity: 0.85;
        padding-top: var(--space-3);
        border-top: 1px dashed var(--color-gray-200);
      }
      .section__label {
        margin: 0;
        display: flex;
        align-items: center;
        gap: 8px;
        font-size: var(--text-2xs);
        font-weight: var(--weight-bold);
        text-transform: uppercase;
        letter-spacing: 0.06em;
        color: var(--color-gray-500);
      }
      .section__toggle {
        display: flex;
        justify-content: space-between;
        align-items: center;
        width: 100%;
        padding: 0;
        background: transparent;
        border: 0;
        cursor: pointer;
        text-align: left;
      }
      .section__toggle:hover .section__label {
        color: var(--color-gray-800);
      }
      .section__hint {
        margin: 0;
        font-size: var(--text-xs);
        color: var(--color-gray-400);
        font-style: italic;
        line-height: 1.4;
      }
      .chevron {
        color: var(--color-gray-400);
        font-size: var(--text-xs);
      }
      .count-badge {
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

      /* ── Summary ───────────────────────────────── */
      .summary-text {
        margin: 0;
        padding: var(--space-3) var(--space-4);
        background: var(--color-gray-50);
        border-radius: var(--radius-md);
        font-size: var(--text-sm);
        color: var(--color-gray-700);
        line-height: var(--leading-relaxed);
      }

      /* ── Info grid ────────────────────────────── */
      .info-grid {
        display: flex;
        flex-direction: column;
        gap: 4px;
        padding: var(--space-3) var(--space-4);
        background: var(--color-gray-50);
        border-radius: var(--radius-md);
        font-size: var(--text-sm);
      }
      .info-item__label {
        font-weight: var(--weight-semibold);
        color: var(--color-gray-600);
        margin-right: 8px;
      }
      .info-item__value {
        color: var(--color-gray-900);
      }

      /* ── Findings ─────────────────────────────── */
      .finding-list,
      .precedent-list {
        list-style: none;
        margin: 0;
        padding: 0;
        display: flex;
        flex-direction: column;
        gap: var(--space-2);
      }
      .finding {
        padding: var(--space-3) var(--space-4);
        background: #fff;
        border: 1px solid var(--color-gray-100);
        border-radius: var(--radius-md);
        display: flex;
        flex-direction: column;
        gap: var(--space-2);
      }
      .finding__head {
        display: flex;
        align-items: center;
        gap: var(--space-3);
        flex-wrap: wrap;
      }
      .finding__id {
        font-family: var(--font-mono);
        font-size: var(--text-2xs);
        background: var(--color-gray-100);
        color: var(--color-gray-600);
        padding: 1px 6px;
        border-radius: var(--radius-xs);
      }
      .finding__group {
        font-size: var(--text-xs);
        font-weight: var(--weight-semibold);
        color: var(--color-primary-dark);
        background: var(--color-primary-soft);
        padding: 2px 8px;
        border-radius: var(--radius-xs);
      }
      .finding__content {
        margin: 0;
        font-size: var(--text-sm);
        color: var(--color-gray-700);
        white-space: pre-wrap;
        line-height: var(--leading-normal);
      }

      /* ── Raw excerpts ─────────────────────────── */
      .excerpt-list {
        display: flex;
        flex-direction: column;
        gap: var(--space-2);
      }
      .excerpt {
        border: 1px solid var(--color-gray-200);
        border-radius: var(--radius-md);
        overflow: hidden;
      }
      .excerpt__head {
        display: flex;
        justify-content: space-between;
        gap: var(--space-2);
        padding: 4px 10px;
        background: var(--color-gray-50);
        border-bottom: 1px solid var(--color-gray-200);
      }
      .excerpt__source {
        font-family: var(--font-mono);
        font-size: var(--text-2xs);
        color: var(--color-gray-700);
        font-weight: var(--weight-semibold);
      }
      .excerpt__id {
        font-family: var(--font-mono);
        font-size: var(--text-2xs);
        color: var(--color-gray-400);
      }
      .excerpt__content {
        margin: 0;
        padding: var(--space-3);
        font-family: var(--font-mono);
        font-size: var(--text-xs);
        color: var(--color-gray-700);
        white-space: pre-wrap;
        word-break: break-word;
        max-height: 240px;
        overflow-y: auto;
        line-height: 1.5;
      }

      /* ── Precedents ───────────────────────────── */
      .precedent {
        display: flex;
        gap: var(--space-3);
        padding: var(--space-3);
        background: var(--color-gray-50);
        border-radius: var(--radius-md);
        align-items: flex-start;
      }
      .precedent__id {
        font-family: var(--font-mono);
        font-size: var(--text-xs);
        color: var(--color-primary-dark);
        background: var(--color-primary-soft);
        padding: 1px 6px;
        border-radius: var(--radius-xs);
        white-space: nowrap;
      }
      .precedent__text {
        display: flex;
        flex-direction: column;
        gap: 2px;
        font-size: var(--text-sm);
        color: var(--color-gray-700);
      }
      .precedent__text p {
        margin: 0;
      }

      /* ── Variables ────────────────────────────── */
      .variable-table {
        display: flex;
        flex-direction: column;
        gap: 2px;
        padding: var(--space-3);
        background: var(--color-gray-50);
        border-radius: var(--radius-md);
        font-family: var(--font-mono);
        font-size: var(--text-xs);
      }
      .variable-row {
        display: flex;
        justify-content: space-between;
        gap: var(--space-4);
        padding: 3px 0;
        border-bottom: 1px dashed var(--color-gray-200);
      }
      .variable-row:last-child {
        border-bottom: none;
      }
      .variable-row--sensitive .variable-val {
        color: var(--color-danger);
        font-weight: var(--weight-bold);
      }
      .variable-key {
        color: var(--color-primary-dark);
        font-weight: var(--weight-semibold);
      }
      .variable-val {
        color: var(--color-gray-700);
        word-break: break-all;
        text-align: right;
        cursor: help;
      }

      /* ── Chips ────────────────────────────────── */
      .chip-group {
        display: flex;
        flex-wrap: wrap;
        gap: 6px;
      }
      .chip {
        display: inline-flex;
        align-items: center;
        padding: 2px 8px;
        border-radius: var(--radius-sm);
        background: var(--color-primary-soft);
        color: var(--color-primary-dark);
        font-family: var(--font-mono);
        font-size: var(--text-2xs);
        font-weight: var(--weight-semibold);
      }

      /* ── Footer meta ──────────────────────────── */
      .footer-meta {
        display: flex;
        flex-wrap: wrap;
        gap: var(--space-4);
        padding-top: var(--space-3);
        border-top: 1px dashed var(--color-gray-200);
        font-size: var(--text-2xs);
        color: var(--color-gray-500);
      }
      .footer-meta__item {
        display: inline-flex;
        align-items: center;
        gap: 6px;
      }
      .footer-meta__label {
        font-weight: var(--weight-semibold);
      }
      .footer-meta code {
        font-family: var(--font-mono);
        background: var(--color-gray-100);
        padding: 1px 6px;
        border-radius: var(--radius-xs);
        color: var(--color-gray-700);
      }
    `,
  ],
})
export class ContextPackPanelComponent {
  readonly contextPack = input<ContextPackData | null>(null);

  protected readonly rawExcerptsOpen = signal(false);
  protected readonly variablesOpen = signal(false);

  protected readonly businessEntries = computed(() => {
    const bc = this.contextPack()?.businessContext ?? {};
    const out: { key: string; labelKey: string; value: string }[] = [];
    if (bc['processName']) {
      out.push({
        key: 'processName',
        labelKey: 'selfhealing.detail.contextPack.labels.process',
        value: String(bc['processName']),
      });
    }
    if (bc['ownerTeam']) {
      out.push({
        key: 'ownerTeam',
        labelKey: 'selfhealing.detail.contextPack.labels.team',
        value: String(bc['ownerTeam']),
      });
    }
    const sf = bc['sensitiveFields'];
    if (Array.isArray(sf) && sf.length > 0) {
      out.push({
        key: 'sensitiveFields',
        labelKey: 'selfhealing.detail.contextPack.labels.sensitiveFields',
        value: (sf as string[]).join(', '),
      });
    }
    return out;
  });

  protected readonly variableKeys = computed(() => {
    const cp = this.contextPack();
    return cp ? Object.keys(cp.variablesAtFailure) : [];
  });

  protected readonly variableCount = computed(() => this.variableKeys().length);

  protected groupLabelKey(group: string): string {
    return GROUP_KEY_MAP[group] ?? group;
  }

  protected toggleRawExcerpts(): void {
    this.rawExcerptsOpen.update((v) => !v);
  }

  protected toggleVariables(): void {
    this.variablesOpen.update((v) => !v);
  }

  protected isSensitive(key: string): boolean {
    const normalized = key.replace(/[_-]/g, '').toLowerCase();
    return SENSITIVE_KEYS.has(normalized);
  }

  /** Hiển thị ngắn gọn — KHÔNG dump raw JSON */
  protected formatValue(value: unknown): string {
    if (value === null) return 'null';
    if (value === undefined) return '';
    if (typeof value === 'string') {
      return this.truncate(value, MAX_STRING_PREVIEW);
    }
    if (typeof value === 'number' || typeof value === 'boolean') {
      return String(value);
    }
    if (Array.isArray(value)) {
      return `[${value.length} items]`;
    }
    if (typeof value === 'object') {
      const keys = Object.keys(value as object);
      return `{${keys.length} fields}`;
    }
    return String(value);
  }

  /** Tooltip: full value (pretty JSON nếu là object) — chỉ hiện khi hover */
  protected formatValueTooltip(value: unknown): string {
    if (value === null) return 'null';
    if (value === undefined) return '';
    if (typeof value === 'string') return this.truncate(value, 1000);
    if (typeof value === 'object') {
      try {
        return this.truncate(JSON.stringify(value, null, 2), 1000);
      } catch {
        return String(value);
      }
    }
    return String(value);
  }

  protected shortHash(hash: string): string {
    return hash.length > 12 ? hash.slice(0, 12) + '…' : hash;
  }

  protected shortId(id: string): string {
    return id.length > 10 ? id.slice(0, 8) + '…' : id;
  }

  private truncate(s: string, max: number): string {
    return s.length > max ? s.slice(0, max) + '…' : s;
  }
}
