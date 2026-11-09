import { ChangeDetectionStrategy, Component, computed, effect, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';

import type { CreateLlmProviderPayload, LlmProvider, LlmTestConnectionResult } from '../../models';
import { LLM_PROVIDER_PROFILES, type LlmProviderProfile } from './llm-provider-profiles';

export interface LlmProviderSaveRequest {
  readonly id: string | null;
  readonly payload: CreateLlmProviderPayload;
}

export interface LlmTestAdhocPayload {
  provider?: string;
  baseUrl?: string;
  model?: string;
  apiKey?: string;
  timeoutMs?: number;
}

@Component({
  selector: 'app-llm-config-panel',
  standalone: true,
  imports: [FormsModule, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="panel">
      <header class="panel__header">
        <h2 class="panel__title">{{ 'selfhealing.config.llm.title' | translate }}</h2>
      </header>

      <div class="panel__body">
        <div class="split-layout">
          <!-- ═══════════════════════════════════════════════════ -->
          <!-- LEFT: Provider list                                 -->
          <!-- ═══════════════════════════════════════════════════ -->
          <aside class="list-pane">
            <button type="button" class="add-btn" (click)="onSelect(null)">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" aria-hidden="true">
                <path d="M12 5v14M5 12h14" />
              </svg>
              {{ 'selfhealing.config.llm.addProvider' | translate }}
            </button>

            @if (providers().length === 0) {
              <p class="empty-note">{{ 'selfhealing.config.llm.noProviders' | translate }}</p>
            } @else {
              <ul class="provider-list">
                @for (p of providers(); track p.id) {
                  <li
                    class="provider-item"
                    [class.provider-item--selected]="p.id === selectedProviderId()"
                    [class.provider-item--active]="p.active"
                    [class.provider-item--disabled]="!p.enabled"
                    (click)="onSelect(p.id)">
                    <div class="provider-item__indicator">
                      @if (p.active) {
                        <span class="active-dot" aria-hidden="true"></span>
                      }
                    </div>
                    <div class="provider-item__body">
                      <div class="provider-item__title">
                        <span class="provider-item__name">{{ p.name }}</span>
                        @if (!p.enabled) {
                          <span class="badge badge--disabled">
                            {{ 'selfhealing.config.llm.disabled' | translate }}
                          </span>
                        }
                      </div>
                      <div class="provider-item__meta">
                        <code>{{ p.provider }}</code>
                        <span>·</span>
                        <code>{{ p.model }}</code>
                      </div>
                    </div>
                  </li>
                }
              </ul>
            }
          </aside>

          <!-- ═══════════════════════════════════════════════════ -->
          <!-- RIGHT: Form (create / edit)                        -->
          <!-- ═══════════════════════════════════════════════════ -->
          <div class="form-pane" [class.form-pane--create]="isCreateMode()">
            @if (isCreateMode()) {
              <div class="create-banner">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" aria-hidden="true">
                  <path d="M12 5v14M5 12h14" />
                </svg>
                <span>{{ 'selfhealing.config.llm.newProviderTitle' | translate }}</span>
              </div>
            } @else {
              <div class="edit-header">
                <h3>
                  {{ 'selfhealing.config.llm.editProviderTitle' | translate }}:
                  <span class="edit-header__name">{{ selectedProvider()?.name }}</span>
                </h3>
              </div>
            }

            <!-- Row 1: Name + Enabled -->
            <div class="form-grid-2">
              <label class="field">
                <span class="field__label">
                  {{ 'selfhealing.config.llm.name' | translate }}
                  <span class="req">*</span>
                </span>
                <input
                  type="text"
                  class="field__input"
                  [ngModel]="name()"
                  (ngModelChange)="name.set($event)"
                  placeholder="GPT-4o Production" />
              </label>
              <label class="field check-field">
                <input type="checkbox" [ngModel]="enabled()" (ngModelChange)="enabled.set($event)" />
                <span>{{ 'selfhealing.config.llm.enabled' | translate }}</span>
              </label>
            </div>

            <!-- Row 2: Provider + Model -->
            <div class="form-grid-2">
              <label class="field">
                <span class="field__label">
                  {{ 'selfhealing.config.llm.provider' | translate }}
                </span>
                <select
                  class="field__input"
                  [ngModel]="provider()"
                  (ngModelChange)="onProviderChange($event)"
                  [disabled]="!enabled()">
                  @for (opt of allProfiles; track opt.id) {
                    <option [value]="opt.id">{{ opt.displayName }}</option>
                  }
                </select>
              </label>
              <label class="field">
                <span class="field__label">
                  {{ 'selfhealing.config.llm.model' | translate }}
                </span>
                <input
                  type="text"
                  class="field__input mono"
                  list="llm-model-suggestions"
                  [ngModel]="model()"
                  (ngModelChange)="model.set($event)"
                  [disabled]="!enabled()"
                  [placeholder]="activeProfile().defaultModel || 'model-name'" />
                <datalist id="llm-model-suggestions">
                  @for (m of activeProfile().modelSuggestions; track m) {
                    <option [value]="m">{{ m }}</option>
                  }
                </datalist>
              </label>
            </div>

            <!-- Base URL -->
            <label class="field">
              <span class="field__label">
                {{ 'selfhealing.config.llm.baseUrl' | translate }}
                @if (activeProfile().baseUrlRequired) {
                  <span class="req">*</span>
                }
              </span>
              <input
                type="url"
                class="field__input mono"
                [ngModel]="baseUrl()"
                (ngModelChange)="baseUrl.set($event)"
                [disabled]="!enabled()"
                [placeholder]="activeProfile().defaultBaseUrl || 'https://...'" />
              @if (!activeProfile().baseUrlRequired && activeProfile().defaultBaseUrl) {
                <span class="field__hint">
                  {{ 'selfhealing.config.llm.baseUrlDefaultHint' | translate }}:
                  <code>{{ activeProfile().defaultBaseUrl }}</code>
                </span>
              }
            </label>

            <!-- API Key -->
            <label class="field">
              <span class="field__label">
                {{ 'selfhealing.config.llm.apiKey' | translate }}
                @if (activeProfile().apiKeyRequired) {
                  <span class="req">*</span>
                } @else {
                  <span class="optional">
                    {{ 'selfhealing.config.llm.apiKeyOptional' | translate }}
                  </span>
                }
                @if (apiKeyPrefix()) {
                  <code class="key-prefix">{{ apiKeyPrefix() }}</code>
                }
              </span>
              <input
                type="password"
                class="field__input mono"
                [ngModel]="apiKey()"
                (ngModelChange)="apiKey.set($event)"
                [disabled]="!enabled()"
                autocomplete="new-password"
                [placeholder]="
                  activeProfile().apiKeyRequired
                    ? ('selfhealing.config.llm.apiKeyPlaceholder' | translate)
                    : ('selfhealing.config.llm.apiKeyOptionalHint' | translate)
                " />
              @if (!activeProfile().apiKeyRequired) {
                <span class="field__hint">
                  {{ 'selfhealing.config.llm.apiKeyOptionalHint' | translate }}
                </span>
              }
            </label>

            <!-- Timeout / MaxTokens / Cache -->
            <div class="form-grid-3">
              <label class="field">
                <span class="field__label">
                  {{ 'selfhealing.config.llm.timeoutMs' | translate }}
                </span>
                <input
                  type="number"
                  class="field__input mono"
                  [ngModel]="timeoutMs()"
                  (ngModelChange)="timeoutMs.set($event)"
                  [disabled]="!enabled()"
                  min="1000" />
              </label>
              <label class="field">
                <span class="field__label">
                  {{ 'selfhealing.config.llm.maxTokens' | translate }}
                </span>
                <input
                  type="number"
                  class="field__input mono"
                  [ngModel]="maxTokens()"
                  (ngModelChange)="maxTokens.set($event)"
                  [disabled]="!enabled()"
                  min="1" />
              </label>
              <label class="field check-field">
                <input
                  type="checkbox"
                  [ngModel]="cacheEnabled()"
                  (ngModelChange)="cacheEnabled.set($event)"
                  [disabled]="!enabled()" />
                <span>{{ 'selfhealing.config.llm.cacheEnabled' | translate }}</span>
              </label>
            </div>

            @if (errorMessage()) {
              <div class="error-banner">{{ errorMessage() }}</div>
            }

            @if (testResult(); as r) {
              <div class="test-result" [class.test-result--ok]="r.success" [class.test-result--fail]="!r.success">
                <strong>
                  {{ (r.success ? 'selfhealing.config.llm.testOk' : 'selfhealing.config.llm.testFail') | translate }}
                </strong>
                @if (r.success) {
                  <span class="mono">{{ r.latencyMs }}ms</span>
                } @else if (r.errorMessage) {
                  <!-- NEW: dùng <pre> để giữ xuống dòng giữa "[HTTP_404]..." và "→ hint..." -->
                  <pre class="test-result__error">{{ r.errorMessage }}</pre>
                }
              </div>
            }

            <footer class="form-footer">
              <!-- Left side: Cancel (create) OR Delete (edit) -->
              @if (isCreateMode()) {
                <button type="button" class="btn btn--ghost" [disabled]="saving()" (click)="onCancelCreate()">
                  {{ 'common.actions.cancel' | translate }}
                </button>
              } @else {
                <button type="button" class="btn btn--danger btn--sm" [disabled]="saving()" (click)="onDelete()">
                  {{ 'common.actions.delete' | translate }}
                </button>
              }

              <!-- Right side: Activate / Test / Save -->
              <div class="form-footer__right">
                @if (!isCreateMode() && !selectedProvider()?.active) {
                  <button type="button" class="btn btn--secondary" [disabled]="saving()" (click)="onActivate()">
                    {{ 'selfhealing.config.llm.activate' | translate }}
                  </button>
                }
                <button
                  type="button"
                  class="btn btn--secondary"
                  [disabled]="testing() || !enabled()"
                  (click)="onTest()">
                  {{ (testing() ? 'common.status.loading' : 'selfhealing.config.llm.testConnection') | translate }}
                </button>
                <button type="button" class="btn btn--primary" [disabled]="saving() || !canSave()" (click)="onSave()">
                  {{
                    (saving()
                      ? 'common.status.saving'
                      : isCreateMode()
                        ? 'common.actions.create'
                        : 'common.actions.save'
                    ) | translate
                  }}
                </button>
              </div>
            </footer>
          </div>
        </div>
      </div>
    </section>
  `,
  styles: [
    `
      /* ═══════════════════════════════════════════════════════════
         Panel shell
         ═══════════════════════════════════════════════════════════ */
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
        margin: 0;
        font-size: var(--text-lg);
        font-weight: var(--weight-bold);
        color: var(--color-gray-900);
      }
      .panel__body {
        padding: var(--space-6) var(--space-7);
      }

      /* ═══════════════════════════════════════════════════════════
         Split layout (master-detail)
         ═══════════════════════════════════════════════════════════ */
      .split-layout {
        display: grid;
        grid-template-columns: 300px 1fr;
        gap: var(--space-6);
        align-items: start;
      }

      /* ── LEFT: List pane ───────────────────────────────────── */
      .list-pane {
        display: flex;
        flex-direction: column;
        gap: var(--space-3);
        min-width: 0;
      }

      .add-btn {
        display: flex;
        align-items: center;
        justify-content: center;
        gap: 6px;
        height: 40px;
        padding: 0 var(--space-4);
        border: 1px dashed var(--color-primary-border);
        border-radius: var(--radius-md);
        background: var(--color-primary-soft);
        color: var(--color-primary-dark);
        font: inherit;
        font-size: var(--text-sm);
        font-weight: var(--weight-semibold);
        cursor: pointer;
        transition: all 120ms ease;
      }
      .add-btn:hover {
        background: var(--color-primary);
        color: #fff;
        border-color: var(--color-primary);
        border-style: solid;
      }
      .add-btn svg {
        width: 14px;
        height: 14px;
        flex-shrink: 0;
      }

      .provider-list {
        list-style: none;
        margin: 0;
        padding: 0;
        display: flex;
        flex-direction: column;
        gap: 6px;
      }
      .provider-item {
        display: flex;
        align-items: stretch;
        gap: 8px;
        padding: var(--space-3) var(--space-4);
        border: 1px solid var(--color-gray-200);
        border-radius: var(--radius-md);
        cursor: pointer;
        transition: all 120ms ease;
        background: #fff;
        min-width: 0;
      }
      .provider-item:hover {
        border-color: var(--color-primary-border);
        background: var(--color-gray-50);
      }
      .provider-item--selected {
        border-color: var(--color-primary);
        background: var(--color-primary-soft);
        box-shadow: 0 0 0 3px rgba(79, 70, 229, 0.08);
      }
      .provider-item--disabled {
        opacity: 0.65;
      }
      .provider-item__indicator {
        width: 8px;
        flex-shrink: 0;
        display: flex;
        justify-content: center;
        padding-top: 6px;
      }
      .active-dot {
        display: block;
        width: 8px;
        height: 8px;
        border-radius: 50%;
        background: var(--accent, #f97316);
        box-shadow: 0 0 0 3px rgba(249, 115, 22, 0.18);
      }
      .provider-item__body {
        flex: 1;
        min-width: 0;
      }
      .provider-item__title {
        display: flex;
        align-items: center;
        gap: var(--space-2);
        flex-wrap: wrap;
      }
      .provider-item__name {
        font-size: var(--text-base);
        font-weight: var(--weight-semibold);
        color: var(--color-gray-900);
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }
      .provider-item__meta {
        display: flex;
        align-items: center;
        gap: 4px;
        font-size: var(--text-xs);
        color: var(--color-gray-500);
        margin-top: 2px;
      }
      .provider-item__meta code {
        font-family: var(--font-mono);
        padding: 1px 6px;
        background: var(--color-gray-100);
        border-radius: var(--radius-xs);
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
        max-width: 120px;
      }

      .badge {
        display: inline-flex;
        padding: 1px 6px;
        border-radius: var(--radius-pill);
        font-size: var(--text-2xs);
        font-weight: var(--weight-bold);
        text-transform: uppercase;
        letter-spacing: 0.04em;
      }
      .badge--disabled {
        background: var(--color-gray-100);
        color: var(--color-gray-500);
      }

      .empty-note {
        margin: 0;
        padding: var(--space-4);
        background: var(--color-gray-50);
        border-radius: var(--radius-md);
        color: var(--color-gray-500);
        font-size: var(--text-sm);
        text-align: center;
        line-height: 1.5;
      }

      /* ── RIGHT: Form pane ──────────────────────────────────── */
      .form-pane {
        position: relative;
        display: flex;
        flex-direction: column;
        gap: var(--space-5);
        padding: var(--space-6);
        border: 1px solid var(--border-color);
        border-radius: var(--radius-lg);
        background: #fff;
        transition:
          border-color 150ms ease,
          background 150ms ease,
          box-shadow 150ms ease;
        min-width: 0;
      }

      /* ── CREATE mode visual: prominent, unmistakable ─────── */
      .form-pane--create {
        border: 2px solid var(--color-primary);
        background: linear-gradient(180deg, var(--color-primary-soft) 0%, var(--color-primary-soft) 15%, #fff 60%);
        box-shadow: 0 0 0 4px rgba(79, 70, 229, 0.1);
      }
      .form-pane--create::before {
        content: '';
        position: absolute;
        left: -2px;
        top: 24px;
        bottom: 24px;
        width: 4px;
        background: var(--color-primary);
        border-radius: 0 var(--radius-sm) var(--radius-sm) 0;
      }

      .create-banner {
        display: flex;
        align-items: center;
        gap: var(--space-2);
        padding: var(--space-3) var(--space-4);
        background: var(--color-primary);
        color: #fff;
        border-radius: var(--radius-md);
        font-size: var(--text-sm);
        font-weight: var(--weight-bold);
        text-transform: uppercase;
        letter-spacing: 0.04em;
        box-shadow: var(--shadow-sm);
      }
      .create-banner svg {
        width: 16px;
        height: 16px;
        flex-shrink: 0;
      }

      .edit-header h3 {
        margin: 0;
        font-size: var(--text-md);
        font-weight: var(--weight-bold);
        color: var(--color-gray-900);
      }
      .edit-header__name {
        color: var(--color-primary-dark);
        font-weight: var(--weight-semibold);
      }

      /* ── Form fields ───────────────────────────────────────── */
      .form-grid-2 {
        display: grid;
        grid-template-columns: 1fr 1fr;
        gap: var(--space-4);
      }
      .form-grid-3 {
        display: grid;
        grid-template-columns: repeat(3, 1fr);
        gap: var(--space-4);
      }
      .field {
        display: flex;
        flex-direction: column;
        gap: 6px;
        min-width: 0;
      }
      .field__label {
        display: flex;
        align-items: center;
        gap: 8px;
        font-size: var(--text-sm);
        font-weight: var(--weight-semibold);
        color: var(--color-gray-700);
        flex-wrap: wrap;
      }
      .field__hint {
        font-size: var(--text-xs);
        color: var(--color-gray-500);
        line-height: 1.4;
      }
      .field__hint code {
        font-family: var(--font-mono);
        background: var(--color-gray-100);
        padding: 1px 6px;
        border-radius: var(--radius-xs);
      }
      .field__input {
        width: 100%;
        height: 36px;
        padding: 0 12px;
        border: 1px solid var(--color-gray-300);
        border-radius: var(--radius-md);
        font: inherit;
        font-size: var(--text-base);
        background: #fff;
        outline: none;
      }
      .field__input:disabled {
        background: var(--color-gray-50);
        color: var(--color-gray-400);
        cursor: not-allowed;
      }
      .field__input:focus {
        border-color: var(--color-primary);
        box-shadow: var(--shadow-focus-soft);
      }
      .mono {
        font-family: var(--font-mono);
        font-size: var(--text-sm);
      }
      .req {
        color: var(--color-danger);
      }
      .optional {
        color: var(--color-gray-400);
        font-weight: var(--weight-normal);
        font-size: var(--text-xs);
      }
      .key-prefix {
        padding: 1px 6px;
        background: var(--color-gray-100);
        border-radius: var(--radius-xs);
        font-family: var(--font-mono);
        font-size: var(--text-2xs);
        color: var(--color-gray-600);
      }
      .check-field {
        flex-direction: row;
        align-items: center;
        height: 36px;
        align-self: end;
      }
      .check-field input {
        accent-color: var(--color-primary);
      }

      /* ── Banners ───────────────────────────────────────────── */
      .error-banner {
        padding: var(--space-3) var(--space-4);
        background: var(--color-danger-soft);
        border: 1px solid var(--color-danger-border);
        border-radius: var(--radius-md);
        color: var(--color-danger);
        font-size: var(--text-sm);
      }
      .test-result {
        display: flex;
        align-items: center;
        gap: var(--space-3);
        padding: var(--space-3) var(--space-4);
        border-radius: var(--radius-md);
        font-size: var(--text-sm);
        flex-wrap: wrap;
      }
      .test-result--ok {
        background: var(--color-success-soft);
        color: var(--color-success);
        border: 1px solid var(--color-success-border);
      }
      .test-result--fail {
        background: var(--color-danger-soft);
        color: var(--color-danger);
        border: 1px solid var(--color-danger-border);
        /* NEW: align-items stretch để block pre chiếm full chiều rộng */
        align-items: flex-start;
        flex-direction: column;
        gap: var(--space-2);
      }
      .test-result__error {
        margin: 0;
        padding: var(--space-2) var(--space-3);
        width: 100%;
        box-sizing: border-box;
        background: rgba(255, 255, 255, 0.7);
        border-radius: var(--radius-sm);
        font-family: var(--font-mono);
        font-size: var(--text-xs);
        line-height: 1.6;
        color: var(--color-gray-800);
        white-space: pre-wrap;
        word-break: break-word;
      }

      /* ── Footer ────────────────────────────────────────────── */
      .form-footer {
        display: flex;
        justify-content: space-between;
        gap: var(--space-3);
        padding-top: var(--space-5);
        border-top: 1px solid var(--color-gray-100);
        flex-wrap: wrap;
      }
      .form-footer__right {
        display: flex;
        gap: var(--space-3);
        flex-wrap: wrap;
        margin-left: auto;
      }

      /* ═══════════════════════════════════════════════════════════
         Buttons
         ═══════════════════════════════════════════════════════════ */
      .btn {
        display: inline-flex;
        align-items: center;
        justify-content: center;
        height: 36px;
        padding: 0 var(--space-5);
        border: 1px solid transparent;
        border-radius: var(--radius-md);
        font: inherit;
        font-size: var(--text-base);
        font-weight: var(--weight-semibold);
        cursor: pointer;
        transition: all 150ms ease;
      }
      .btn--sm {
        height: 32px;
        padding: 0 var(--space-4);
        font-size: var(--text-sm);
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
      .btn--secondary:hover:not(:disabled) {
        background: var(--color-gray-50);
      }
      .btn--ghost {
        background: transparent;
        color: var(--color-gray-600);
      }
      .btn--ghost:hover:not(:disabled) {
        background: var(--color-gray-100);
        color: var(--color-gray-900);
      }
      .btn--danger {
        background: #fff;
        color: var(--color-danger);
        border-color: var(--color-danger-border);
      }
      .btn--danger:hover:not(:disabled) {
        background: var(--color-danger-soft);
      }

      /* ═══════════════════════════════════════════════════════════
         Responsive: stack below 1024px
         ═══════════════════════════════════════════════════════════ */
      @media (max-width: 1023px) {
        .split-layout {
          grid-template-columns: 1fr;
        }
        .form-grid-2,
        .form-grid-3 {
          grid-template-columns: 1fr;
        }
        .form-footer {
          flex-direction: column;
          align-items: stretch;
        }
        .form-footer__right {
          margin-left: 0;
        }
        .form-footer__right .btn {
          flex: 1;
        }
      }
    `,
  ],
})
export class LlmConfigPanelComponent {
  readonly providers = input<readonly LlmProvider[]>([]);
  readonly selectedProviderId = input<string | null>(null);
  readonly saving = input<boolean>(false);
  readonly testing = input<boolean>(false);
  readonly errorMessage = input<string | null>(null);
  readonly testResult = input<LlmTestConnectionResult | null>(null);

  readonly selectProvider = output<string | null>();
  readonly save = output<LlmProviderSaveRequest>();
  readonly testConnection = output<LlmTestAdhocPayload>();
  readonly deleteProvider = output<string>();
  readonly activateProvider = output<string>();

  protected readonly allProfiles = LLM_PROVIDER_PROFILES;

  protected readonly selectedProvider = computed<LlmProvider | null>(() => {
    const id = this.selectedProviderId();
    if (!id) return null;
    return this.providers().find((p) => p.id === id) ?? null;
  });

  protected readonly isCreateMode = computed(() => this.selectedProvider() === null);

  protected readonly activeProfile = computed<LlmProviderProfile>(
    () => LLM_PROVIDER_PROFILES.find((p) => p.id === this.provider()) ?? LLM_PROVIDER_PROFILES[0],
  );

  protected readonly name = signal('');
  protected readonly enabled = signal(true);
  protected readonly provider = signal('openai');
  protected readonly model = signal('');
  protected readonly baseUrl = signal('');
  protected readonly apiKey = signal('');
  protected readonly timeoutMs = signal(30000);
  protected readonly maxTokens = signal<number | null>(8000);
  protected readonly cacheEnabled = signal(true);
  protected readonly apiKeyPrefix = signal<string | null>(null);

  private lastPatchedKey: string | null = null;

  constructor() {
    effect(() => {
      const p = this.selectedProvider();
      const key = p ? `${p.id}|${p.updatedAt}` : '__create__';
      if (this.lastPatchedKey === key) return;
      this.lastPatchedKey = key;

      if (p) {
        this.name.set(p.name);
        this.enabled.set(p.enabled);
        this.provider.set(p.provider);
        this.model.set(p.model);
        this.baseUrl.set(p.baseUrl ?? '');
        this.apiKey.set('');
        this.apiKeyPrefix.set(p.apiKeyPrefix);
        this.timeoutMs.set(p.timeoutMs);
        this.maxTokens.set(p.maxTokens);
        this.cacheEnabled.set(p.cacheEnabled);
      } else {
        const profile = LLM_PROVIDER_PROFILES[0];
        this.name.set('');
        this.enabled.set(true);
        this.provider.set(profile.id);
        this.model.set(profile.defaultModel);
        this.baseUrl.set(profile.defaultBaseUrl);
        this.apiKey.set('');
        this.apiKeyPrefix.set(null);
        this.timeoutMs.set(30000);
        this.maxTokens.set(8000);
        this.cacheEnabled.set(true);
      }
    });
  }

  protected readonly canSave = computed(() => {
    const prof = this.activeProfile();
    const nameOk = this.name().trim().length > 0;
    const modelOk = this.model().trim().length > 0;
    const baseUrlOk = !prof.baseUrlRequired || this.baseUrl().trim().length > 0;
    const apiKeyOk = !prof.apiKeyRequired || this.apiKey().trim().length > 0 || this.apiKeyPrefix() !== null;
    return nameOk && modelOk && baseUrlOk && apiKeyOk;
  });

  protected onProviderChange(newId: string): void {
    const oldId = this.provider();
    if (oldId === newId) return;
    this.provider.set(newId);

    if (!this.isCreateMode()) return;

    const oldProfile = LLM_PROVIDER_PROFILES.find((p) => p.id === oldId);
    const newProfile = LLM_PROVIDER_PROFILES.find((p) => p.id === newId);
    if (!newProfile) return;

    const curBaseUrl = this.baseUrl().trim();
    const shouldFillBaseUrl = curBaseUrl === '' || curBaseUrl === (oldProfile?.defaultBaseUrl ?? '');
    if (shouldFillBaseUrl) {
      this.baseUrl.set(newProfile.defaultBaseUrl);
    }

    const curModel = this.model().trim();
    const shouldFillModel = curModel === '' || curModel === (oldProfile?.defaultModel ?? '');
    if (shouldFillModel) {
      this.model.set(newProfile.defaultModel);
    }
  }

  protected onSelect(id: string | null): void {
    this.selectProvider.emit(id);
  }

  protected onCancelCreate(): void {
    // Thoát create mode → chọn provider active (hoặc provider đầu tiên)
    const active = this.providers().find((p) => p.active) ?? this.providers()[0];
    this.selectProvider.emit(active?.id ?? null);
  }

  protected onSave(): void {
    const payload: CreateLlmProviderPayload = {
      name: this.name().trim(),
      provider: this.provider(),
      model: this.model().trim(),
      baseUrl: this.baseUrl().trim() || undefined,
      apiKey: this.apiKey().trim() || undefined,
      timeoutMs: this.timeoutMs(),
      maxTokens: this.maxTokens() ?? undefined,
      cacheEnabled: this.cacheEnabled(),
      enabled: this.enabled(),
    };
    this.save.emit({ id: this.selectedProviderId(), payload });
  }

  protected onTest(): void {
    const key = this.apiKey().trim();
    this.testConnection.emit({
      provider: this.provider(),
      baseUrl: this.baseUrl().trim() || undefined,
      model: this.model().trim() || undefined,
      apiKey: key || undefined,
      timeoutMs: this.timeoutMs(),
    });
  }

  protected onDelete(): void {
    const p = this.selectedProvider();
    if (p) this.deleteProvider.emit(p.id);
  }

  protected onActivate(): void {
    const p = this.selectedProvider();
    if (p) this.activateProvider.emit(p.id);
  }
}
