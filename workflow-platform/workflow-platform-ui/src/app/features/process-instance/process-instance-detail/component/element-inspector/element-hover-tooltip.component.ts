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
          <div class="hover-tooltip__line">⚙ {{ element()!.assigneeServiceName }}</div>
        }
        @if (element()!.durationMs != null) {
          <div class="hover-tooltip__line">⏱ {{ formatDuration(element()!.durationMs) }}</div>
        }
        <div class="hover-tooltip__hint">Click để xem đầy đủ</div>
      </div>
    }
  `,
  styles: [
    `
      .hover-tooltip {
        position: absolute;
        transform: translate(12px, 12px);
        background: rgba(17, 24, 39, 0.95);
        color: white;
        border-radius: 6px;
        padding: 8px 12px;
        font-size: 12px;
        pointer-events: none;
        z-index: 999;
        max-width: 240px;
        box-shadow: 0 4px 12px rgba(0, 0, 0, 0.2);
      }
      .hover-tooltip__name {
        font-weight: 600;
        margin-bottom: 2px;
      }
      .hover-tooltip__type {
        color: #9ca3af;
        font-size: 11px;
        margin-bottom: 4px;
      }
      .hover-tooltip__line {
        font-size: 11px;
        color: #e5e7eb;
      }
      .hover-tooltip__hint {
        margin-top: 4px;
        font-size: 10px;
        color: #9ca3af;
        font-style: italic;
      }
    `,
  ],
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
