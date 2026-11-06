import { Component, input } from "@angular/core";
import { ElementHistoryItem } from "../../../models";

@Component({
  selector: 'app-element-hover-tooltip',
  standalone: true,
  template: `
    @if (element()) {
      <div class="hover-tooltip" [style.left.px]="x()" [style.top.px]="y()">
        <div class="hover-tooltip__name">{{ element()!.elementName || element()!.elementId }}</div>
        <div class="hover-tooltip__type">{{ element()!.elementType }}</div>
        @if (element()!.assigneeServiceName) {
          <div class="hover-tooltip__line">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"
                 stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <circle cx="12" cy="12" r="3" />
              <path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 0 1 0 2.83 2 2 0 0 1-2.83 0l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 0 1-2 2 2 2 0 0 1-2-2v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 0 1-2.83 0 2 2 0 0 1 0-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 0 1-2-2 2 2 0 0 1 2-2h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 0 1 0-2.83 2 2 0 0 1 2.83 0l.06.06a1.65 1.65 0 0 0 1.82.33H9a1.65 1.65 0 0 0 1-1.51V3a2 2 0 0 1 2-2 2 2 0 0 1 2 2v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 0 1 2.83 0 2 2 0 0 1 0 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82V9a1.65 1.65 0 0 0 1.51 1H21a2 2 0 0 1 2 2 2 2 0 0 1-2 2h-.09a1.65 1.65 0 0 0-1.51 1z" />
            </svg>
            <span>{{ element()!.assigneeServiceName }}</span>
          </div>
        }
        @if (element()!.durationMs != null) {
          <div class="hover-tooltip__line">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"
                 stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <circle cx="12" cy="12" r="10" />
              <polyline points="12 6 12 12 16 14" />
            </svg>
            <span>{{ formatDuration(element()!.durationMs) }}</span>
          </div>
        }
        <div class="hover-tooltip__hint">Click để xem đầy đủ</div>
      </div>
    }
  `,
  styles: [`
    :host {
      --ink: #15243b;
      --ink-strong: #14284b;
      --muted: #637083;
      --line: #dce2e9;
      --surface: #ffffff;
    }

    .hover-tooltip {
      position: absolute;
      transform: translate(12px, 12px);
      background: var(--ink-strong);
      color: #ffffff;
      border-radius: 7px;
      padding: 10px 14px;
      font-family: 'Be Vietnam Pro', sans-serif;
      font-size: 12px;
      line-height: 1.7;
      pointer-events: none;
      z-index: 999;
      max-width: 260px;
      box-shadow: 0 8px 24px rgba(21, 36, 59, 0.18);
    }

    .hover-tooltip__name {
      font-weight: 500;
      margin-bottom: 2px;
    }

    .hover-tooltip__type {
      color: rgba(255, 255, 255, 0.65);
      font-size: 11px;
      margin-bottom: 6px;
    }

    .hover-tooltip__line {
      display: flex;
      align-items: center;
      gap: 6px;
      font-size: 11px;
      color: rgba(255, 255, 255, 0.9);
      font-variant-numeric: tabular-nums;

      svg { width: 12px; height: 12px; flex-shrink: 0; opacity: 0.7; }
    }

    .hover-tooltip__hint {
      margin-top: 6px;
      font-size: 10px;
      color: rgba(255, 255, 255, 0.55);
      font-style: italic;
    }
  `],
})
export class ElementHoverTooltipComponent {
  readonly element = input<ElementHistoryItem | null>(null);
  readonly x = input(0);
  readonly y = input(0);

  protected formatDuration(ms: number | null | undefined): string {
    if (ms == null) return '—';
    if (ms < 1000) return `${ms} ms`;
    return `${(ms / 1000).toFixed(2)} s`;
  }
}