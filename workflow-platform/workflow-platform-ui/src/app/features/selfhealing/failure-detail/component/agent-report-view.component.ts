import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';

@Component({
  selector: 'app-agent-report-view',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="report">
      <header class="report__head">
        <span class="report__title">Post-incident report</span>
        <div class="report__actions">
          <button type="button" class="btn btn--secondary btn--sm" (click)="onCopy()">Copy Markdown</button>
          <button type="button" class="btn btn--secondary btn--sm" (click)="onDownload()">Download .md</button>
        </div>
      </header>
      @if (markdown()) {
        <pre class="report__body">{{ markdown() }}</pre>
      } @else {
        <p class="report__empty">Chưa có report cho session này.</p>
      }
    </div>
  `,
  styles: [
    `
      .report {
        display: flex;
        flex-direction: column;
        gap: var(--space-4);
        padding: var(--space-5);
      }
      .report__head {
        display: flex;
        justify-content: space-between;
        align-items: center;
        gap: var(--space-3);
        flex-wrap: wrap;
      }
      .report__title {
        font-weight: var(--weight-bold);
        font-size: var(--text-md);
        color: var(--color-gray-900);
      }
      .report__actions {
        display: flex;
        gap: var(--space-3);
      }
      .report__body {
        margin: 0;
        padding: var(--space-5);
        background: var(--color-gray-50);
        border: 1px solid var(--color-gray-200);
        border-radius: var(--radius-md);
        font-family: var(--font-mono);
        font-size: var(--text-sm);
        white-space: pre-wrap;
        word-break: break-word;
        line-height: 1.55;
        color: var(--color-gray-800);
        max-height: 600px;
        overflow: auto;
      }
      .report__empty {
        padding: 40px;
        text-align: center;
        color: var(--color-gray-500);
        font-size: var(--text-sm);
      }
      .btn {
        display: inline-flex;
        align-items: center;
        padding: 6px 14px;
        border-radius: var(--radius-md);
        font: inherit;
        font-size: var(--text-sm);
        font-weight: var(--weight-semibold);
        cursor: pointer;
      }
      .btn--secondary {
        background: #fff;
        color: var(--color-gray-700);
        border: 1px solid var(--color-gray-300);
      }
      .btn--secondary:hover {
        background: var(--color-gray-50);
      }
    `,
  ],
})
export class AgentReportViewComponent {
  readonly markdown = input<string | null>(null);
  readonly copy = output<void>();

  protected onCopy(): void {
    this.copy.emit();
  }

  protected onDownload(): void {
    const md = this.markdown();
    if (!md) return;
    const blob = new Blob([md], { type: 'text/markdown;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = 'incident-report.md';
    a.click();
    URL.revokeObjectURL(url);
  }
}
