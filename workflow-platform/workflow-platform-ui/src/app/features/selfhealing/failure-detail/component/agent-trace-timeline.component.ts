import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { JsonPipe } from '@angular/common';
import type { AgentStepView } from '../../models';
@Component({
  selector: 'app-agent-trace-timeline',
  standalone: true,
  imports: [JsonPipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="trace">
      @for (turn of turns(); track turn.turnIndex) {
        <div class="trace__turn">
          <header class="trace__turn-head">
            <span class="trace__turn-badge">Turn {{ turn.turnIndex + 1 }}</span>
            @if (turn.requestPayload) {
              <span class="trace__turn-meta">LLM Request / LLM Response</span>
            } @else if (turn.modelText) {
              <span class="trace__turn-meta">Legacy Trace</span>
            }
          </header>
          @if (turn.requestPayload) {
            <div class="trace__block trace__block--request">
              <div class="trace__block-label">Agent → LLM Request</div>
              <pre class="trace__pre">{{ turn.requestPayload | json }}</pre>
            </div>
          }
          @if (turn.modelText) {
            <div class="trace__block trace__block--model">
              <div class="trace__block-label">Model reasoning</div>
              <p class="trace__block-text">{{ turn.modelText }}</p>
            </div>
          }
          @for (call of turn.toolCalls; track call.seq) {
            <div class="trace__block trace__block--tool-call" [attr.data-policy]="call.policyDecision ?? ''">
              <div class="trace__block-head">
                <span class="trace__tool-name">→ {{ call.toolName }}</span>
                @if (call.policyDecision) {
                  <span class="trace__policy" [attr.data-policy]="call.policyDecision">
                    {{ call.policyDecision }}
                  </span>
                }
                @if (call.riskTier) {
                  <span class="trace__risk">{{ call.riskTier }}</span>
                }
              </div>
              @if (call.toolArgs && hasKeys(call.toolArgs)) {
                <pre class="trace__pre">{{ call.toolArgs | json }}</pre>
              }
            </div>
            @if (call.result) {
              <div class="trace__block trace__block--tool-result" [class.trace__block--error]="isError(call.result)">
                <div class="trace__block-head">
                  <span class="trace__result-label">← result</span>
                  @if (call.evidenceRef) {
                    <code class="trace__evidence">{{ call.evidenceRef }}</code>
                  }
                </div>
                <pre class="trace__pre">{{ call.result | json }}</pre>
              </div>
            }
          }
          @for (note of turn.systemNotes; track note.seq) {
            <div class="trace__block trace__block--note">
              <span class="trace__note-icon">ℹ</span>
              <span>{{ note.content }}</span>
            </div>
          }
        </div>
      }
      @if (turns().length === 0) {
        <p class="trace__empty">Chưa có bước nào trong phiên này.</p>
      }
    </div>
  `,
  styles: [
    `
      .trace {
        display: flex;
        flex-direction: column;
        gap: var(--space-6);
        padding: var(--space-5);
      }
      .trace__block--request {
        background: #eff6ff;
        border-color: #bfdbfe;
      }
      .trace__empty {
        text-align: center;
        padding: 40px;
        color: var(--color-gray-500);
        font-size: var(--text-sm);
      }
      .trace__turn {
        display: flex;
        flex-direction: column;
        gap: var(--space-3);
        padding-left: var(--space-5);
        border-left: 2px solid var(--color-gray-200);
      }
      .trace__turn-head {
        display: flex;
        align-items: center;
        gap: var(--space-3);
        margin-bottom: var(--space-2);
      }
      .trace__turn-badge {
        padding: 2px 10px;
        border-radius: var(--radius-sm);
        background: var(--color-primary-soft);
        color: var(--color-primary-dark);
        font-size: var(--text-xs);
        font-weight: var(--weight-bold);
      }
      .trace__turn-meta {
        font-size: var(--text-xs);
        color: var(--color-gray-500);
      }
      .trace__block {
        display: flex;
        flex-direction: column;
        gap: var(--space-2);
        padding: var(--space-3) var(--space-4);
        border-radius: var(--radius-md);
        border: 1px solid var(--color-gray-200);
      }
      .trace__block--model {
        background: var(--color-gray-50);
      }
      .trace__block--tool-call {
        background: #eff6ff;
        border-color: #bfdbfe;
      }
      .trace__block--tool-call[data-policy='AUTO'] {
        background: #f0fdf4;
        border-color: #bbf7d0;
      }
      .trace__block--tool-call[data-policy='DENY'] {
        background: #fef2f2;
        border-color: #fecaca;
      }
      .trace__block--tool-result {
        background: #fff;
      }
      .trace__block--tool-result.trace__block--error {
        background: #fef2f2;
        border-color: #fecaca;
      }
      .trace__block--note {
        background: var(--color-gray-100);
        flex-direction: row;
        align-items: center;
        gap: var(--space-3);
        font-size: var(--text-sm);
        color: var(--color-gray-700);
      }
      .trace__block-label {
        font-size: var(--text-2xs);
        font-weight: var(--weight-bold);
        text-transform: uppercase;
        letter-spacing: 0.06em;
        color: var(--color-gray-500);
      }
      .trace__block-text {
        margin: 0;
        font-size: var(--text-sm);
        white-space: pre-wrap;
        line-height: 1.55;
        color: var(--color-gray-800);
      }
      .trace__block-head {
        display: flex;
        align-items: center;
        gap: var(--space-2);
        flex-wrap: wrap;
      }
      .trace__tool-name {
        font-family: var(--font-mono);
        font-size: var(--text-sm);
        font-weight: var(--weight-semibold);
        color: var(--color-gray-900);
      }
      .trace__policy {
        padding: 1px 8px;
        border-radius: var(--radius-xs);
        font-size: var(--text-2xs);
        font-weight: var(--weight-bold);
        text-transform: uppercase;
      }
      .trace__policy[data-policy='AUTO'] {
        background: #dcfce7;
        color: #15803d;
      }
      .trace__policy[data-policy='NEED_APPROVAL'] {
        background: #fef3c7;
        color: #b45309;
      }
      .trace__policy[data-policy='DENY'] {
        background: #fee2e2;
        color: #b91c1c;
      }
      .trace__risk {
        font-size: var(--text-2xs);
        color: var(--color-gray-500);
      }
      .trace__result-label {
        font-size: var(--text-xs);
        color: var(--color-gray-500);
      }
      .trace__evidence {
        padding: 1px 6px;
        border-radius: var(--radius-xs);
        background: var(--color-gray-100);
        font-family: var(--font-mono);
        font-size: var(--text-2xs);
      }
      .trace__note-icon {
        color: var(--color-primary);
        font-weight: var(--weight-bold);
      }
      .trace__pre {
        margin: 0;
        padding: var(--space-2);
        background: #1e1e1e;
        color: #d4d4d4;
        border-radius: var(--radius-sm);
        font-family: var(--font-mono);
        font-size: var(--text-xs);
        white-space: pre-wrap;
        word-break: break-word;
        max-height: 240px;
        overflow: auto;
      }
    `,
  ],
})
export class AgentTraceTimelineComponent {
  readonly steps = input.required<readonly AgentStepView[]>();
  protected readonly turns = computed(() => {
    interface CallAccum {
      seq: number;
      toolName: string;
      toolArgs: Record<string, unknown> | null;
      policyDecision: string | null;
      riskTier: string | null;
      evidenceRef: string | null;
      result: Record<string, unknown> | null;
    }
    interface Turn {
      turnIndex: number;
      requestPayload: unknown | null;
      modelText: string | null;
      toolCalls: CallAccum[];
      systemNotes: Array<{ seq: number; content: string }>;
    }
    const out: Turn[] = [];
    let currentTurn: Turn | null = null;
    let lastCall: CallAccum | null = null;
    for (const s of this.steps()) {
      if (s.type === 'LLM_REQUEST') {
        let requestPayload: unknown = s.content;
        try {
          requestPayload = s.content ? JSON.parse(s.content) : null;
        } catch {
          requestPayload = s.content;
        }
        currentTurn = {
          turnIndex: out.length,
          requestPayload,
          modelText: null,
          toolCalls: [],
          systemNotes: [],
        };
        out.push(currentTurn);
        lastCall = null;
        continue;
      }
      if (s.type === 'MODEL_TURN' || s.type === 'REASONING') {
        if (!currentTurn || currentTurn.modelText !== null) {
          currentTurn = {
            turnIndex: out.length,
            requestPayload: null,
            modelText: null,
            toolCalls: [],
            systemNotes: [],
          };
          out.push(currentTurn);
        }
        currentTurn.modelText = s.content;
        lastCall = null;
        continue;
      }
      if (s.type === 'TOOL_CALL') {
        if (!currentTurn) {
          currentTurn = {
            turnIndex: out.length,
            requestPayload: null,
            modelText: null,
            toolCalls: [],
            systemNotes: [],
          };
          out.push(currentTurn);
        }
        lastCall = {
          seq: s.seq,
          toolName: s.toolName ?? 'unknown',
          toolArgs: s.toolArgs,
          policyDecision: s.policyDecision,
          riskTier: s.riskTier,
          evidenceRef: s.evidenceRef,
          result: null,
        };
        currentTurn.toolCalls.push(lastCall);
        continue;
      }
      if (s.type === 'TOOL_RESULT') {
        if (lastCall) {
          lastCall.result = s.toolResult;
          if (s.evidenceRef) lastCall.evidenceRef = s.evidenceRef;
          if (s.policyDecision) lastCall.policyDecision = s.policyDecision;
        } else if (currentTurn) {
          currentTurn.toolCalls.push({
            seq: s.seq,
            toolName: s.toolName ?? 'unknown',
            toolArgs: s.toolArgs,
            policyDecision: s.policyDecision,
            riskTier: s.riskTier,
            evidenceRef: s.evidenceRef,
            result: s.toolResult,
          });
        }
        continue;
      }
      if (s.type === 'SYSTEM_NOTE' && currentTurn) {
        currentTurn.systemNotes.push({
          seq: s.seq,
          content: s.content ?? '',
        });
      }
    }
    return out;
  });
  protected hasKeys(v: Record<string, unknown>): boolean {
    return Object.keys(v).length > 0;
  }
  protected isError(r: Record<string, unknown>): boolean {
    return typeof r['error'] === 'string' && (r['error'] as string).length > 0;
  }
}
