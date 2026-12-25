import { ChangeDetectionStrategy, Component, computed, inject, input, output, signal } from '@angular/core';
import { DomSanitizer, SafeHtml } from '@angular/platform-browser';

@Component({
  selector: 'app-agent-report-view',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="report">
      <header class="report__head">
        <div class="report__head-left">
          <span class="report__title">Post-incident report</span>
          @if (markdown()) {
            <div class="segmented">
              <button
                type="button"
                class="segmented__btn"
                [class.segmented__btn--active]="viewMode() === 'preview'"
                (click)="viewMode.set('preview')">
                Preview
              </button>
              <button
                type="button"
                class="segmented__btn"
                [class.segmented__btn--active]="viewMode() === 'raw'"
                (click)="viewMode.set('raw')">
                Markdown
              </button>
            </div>
          }
        </div>
        <div class="report__actions">
          <button type="button" class="btn btn--secondary btn--sm" (click)="onCopy()">Copy Markdown</button>
          <button type="button" class="btn btn--secondary btn--sm" (click)="onDownload()">Download .md</button>
        </div>
      </header>

      @if (markdown()) {
        @if (viewMode() === 'preview') {
          <article class="report__doc" [innerHTML]="renderedHtml()"></article>
        } @else {
          <pre class="report__raw">{{ markdown() }}</pre>
        }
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
        gap: var(--space-4, 16px);
        padding: var(--space-5, 20px);
      }
      .report__head {
        display: flex;
        justify-content: space-between;
        align-items: center;
        gap: var(--space-3, 12px);
        flex-wrap: wrap;
      }
      .report__head-left {
        display: flex;
        align-items: center;
        gap: var(--space-3, 12px);
        flex-wrap: wrap;
      }
      .report__title {
        font-weight: var(--weight-bold, 700);
        font-size: var(--text-md, 16px);
        color: var(--color-gray-900, #111827);
      }
      .report__actions {
        display: flex;
        gap: var(--space-2, 8px);
      }

      /* Toggle Preview / Raw */
      .segmented {
        display: inline-flex;
        padding: 2px;
        background: var(--color-gray-100, #f3f4f6);
        border: 1px solid var(--color-gray-200, #e5e7eb);
        border-radius: var(--radius-md, 8px);
      }
      .segmented__btn {
        border: 0;
        background: transparent;
        padding: 4px 10px;
        font: inherit;
        font-size: var(--text-xs, 12px);
        font-weight: var(--weight-medium, 500);
        color: var(--color-gray-600, #4b5563);
        border-radius: calc(var(--radius-md, 8px) - 2px);
        cursor: pointer;
        transition: all 0.15s ease;
      }
      .segmented__btn--active {
        background: #fff;
        color: var(--color-gray-900, #111827);
        font-weight: var(--weight-semibold, 600);
        box-shadow: 0 1px 2px rgba(0, 0, 0, 0.06);
      }

      /* Rendered Markdown Document */
      .report__doc {
        padding: 24px;
        background: #fff;
        border: 1px solid var(--color-gray-200, #e5e7eb);
        border-radius: var(--radius-md, 8px);
        color: var(--color-gray-800, #1f2937);
        font-size: 14px;
        line-height: 1.6;
        max-height: 620px;
        overflow: auto;
      }

      :host ::ng-deep .report__doc h1 {
        font-size: 1.25rem;
        font-weight: 700;
        color: var(--color-gray-900, #111827);
        padding-bottom: 12px;
        margin: 0 0 18px;
        border-bottom: 1px solid var(--color-gray-200, #e5e7eb);
        line-height: 1.3;
      }

      :host ::ng-deep .report__doc h2 {
        font-size: 0.85rem;
        font-weight: 600;
        text-transform: uppercase;
        letter-spacing: 0.04em;
        color: var(--color-gray-500, #6b7280);
        margin: 24px 0 10px;
        line-height: 1.3;
      }

      :host ::ng-deep .report__doc h3 {
        font-size: 0.95rem;
        font-weight: 600;
        color: var(--color-gray-900, #111827);
        margin: 16px 0 8px;
      }

      :host ::ng-deep .report__doc p {
        margin: 0 0 10px;
        color: var(--color-gray-700, #374151);
        font-size: 14px;
      }

      :host ::ng-deep .report__doc ul {
        margin: 0 0 12px;
        padding-left: 0;
        list-style: none;
        display: flex;
        flex-direction: column;
        gap: 6px;
      }

      :host ::ng-deep .report__doc li {
        padding: 10px 14px;
        background: var(--color-gray-50, #f9fafb);
        border: 1px solid var(--color-gray-200, #e5e7eb);
        border-radius: 6px;
        font-size: 14px;
        color: var(--color-gray-800, #1f2937);
      }

      :host ::ng-deep .report__doc li strong {
        color: var(--color-gray-900, #111827);
        font-weight: 600;
        margin-right: 6px;
      }

      /* Danh sách dọc key-value thẳng hàng cho phần Summary */
      :host ::ng-deep .report__doc ul.kv-grid {
        display: flex;
        flex-direction: column;
        gap: 0;
        border: 1px solid var(--color-gray-200, #e5e7eb);
        border-radius: 8px;
        overflow: hidden;
      }

      :host ::ng-deep .report__doc ul.kv-grid li {
        display: flex;
        align-items: baseline;
        gap: 16px;
        padding: 10px 14px;
        border: 0;
        border-bottom: 1px solid var(--color-gray-200, #e5e7eb);
        border-radius: 0;
        background: #fff;
        word-break: break-word;
      }

      :host ::ng-deep .report__doc ul.kv-grid li:last-child {
        border-bottom: 0;
      }

      :host ::ng-deep .report__doc ul.kv-grid li:nth-child(even) {
        background: var(--color-gray-50, #f9fafb);
      }

      :host ::ng-deep .report__doc ul.kv-grid li strong {
        flex: 0 0 160px;
        font-size: 0.78rem;
        text-transform: uppercase;
        letter-spacing: 0.03em;
        color: var(--color-gray-500, #6b7280);
        font-weight: 600;
        margin-right: 0;
      }

      :host ::ng-deep .report__doc code {
        font-family: var(--font-mono, monospace);
        font-size: 0.85em;
        background: var(--color-gray-100, #f3f4f6);
        color: var(--color-gray-900, #111827);
        padding: 2px 6px;
        border-radius: 4px;
      }

      :host ::ng-deep .report__doc pre {
        background: #111827;
        color: #f9fafb;
        padding: 12px 14px;
        border-radius: 6px;
        overflow-x: auto;
        font-family: var(--font-mono, monospace);
        font-size: 0.82rem;
        margin: 10px 0;
      }

      :host ::ng-deep .report__doc hr {
        border: 0;
        border-top: 1px solid var(--color-gray-200, #e5e7eb);
        margin: 16px 0;
      }

      /* Raw Markdown */
      .report__raw {
        margin: 0;
        padding: var(--space-5, 20px);
        background: var(--color-gray-50, #f9fafb);
        border: 1px solid var(--color-gray-200, #e5e7eb);
        border-radius: var(--radius-md, 8px);
        font-family: var(--font-mono, monospace);
        font-size: var(--text-sm, 14px);
        white-space: pre-wrap;
        word-break: break-word;
        line-height: 1.55;
        color: var(--color-gray-800, #1f2937);
        max-height: 620px;
        overflow: auto;
      }
      .report__empty {
        padding: 40px;
        text-align: center;
        color: var(--color-gray-500, #6b7280);
        font-size: var(--text-sm, 14px);
      }
      .btn {
        display: inline-flex;
        align-items: center;
        padding: 6px 14px;
        border-radius: var(--radius-md, 8px);
        font: inherit;
        font-size: var(--text-sm, 14px);
        font-weight: var(--weight-semibold, 600);
        cursor: pointer;
      }
      .btn--secondary {
        background: #fff;
        color: var(--color-gray-700, #374151);
        border: 1px solid var(--color-gray-300, #d1d5db);
      }
      .btn--secondary:hover {
        background: var(--color-gray-50, #f9fafb);
      }
    `,
  ],
})
export class AgentReportViewComponent {
  private readonly sanitizer = inject(DomSanitizer);

  readonly markdown = input<string | null>(null);
  readonly copy = output<void>();

  protected readonly viewMode = signal<'preview' | 'raw'>('preview');

  protected readonly renderedHtml = computed<SafeHtml>(() => {
    const md = this.markdown() ?? '';
    return this.sanitizer.bypassSecurityTrustHtml(this.parseMarkdown(md));
  });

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

  private escapeHtml(str: string): string {
    return str.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
  }

  private formatInline(text: string): string {
    return this.escapeHtml(text)
      .replace(/`([^`]+)`/g, '<code>\$1</code>')
      .replace(/\*\*([^*]+)\*\*/g, '<strong>\$1</strong>')
      .replace(/\*([^*]+)\*/g, '<em>\$1</em>');
  }

  private parseMarkdown(md: string): string {
    const lines = md.replace(/\r\n/g, '\n').split('\n');
    const out: string[] = [];
    let listItems: string[] = [];
    let allKeyValue = true;
    let inCodeBlock = false;
    let codeLines: string[] = [];

    const flushList = () => {
      if (!listItems.length) return;
      const cls = allKeyValue && listItems.length >= 2 ? ' class="kv-grid"' : '';
      out.push(`<ul${cls}>${listItems.join('')}</ul>`);
      listItems = [];
      allKeyValue = true;
    };

    for (const rawLine of lines) {
      const line = rawLine.trim();

      if (line.startsWith('```')) {
        flushList();
        if (inCodeBlock) {
          out.push(`<pre><code>${this.escapeHtml(codeLines.join('\n'))}</code></pre>`);
          codeLines = [];
          inCodeBlock = false;
        } else {
          inCodeBlock = true;
        }
        continue;
      }

      if (inCodeBlock) {
        codeLines.push(rawLine);
        continue;
      }

      if (!line) {
        flushList();
        continue;
      }

      if (line.startsWith('### ')) {
        flushList();
        out.push(`<h3>${this.formatInline(line.slice(4))}</h3>`);
      } else if (line.startsWith('## ')) {
        flushList();
        out.push(`<h2>${this.formatInline(line.slice(3))}</h2>`);
      } else if (line.startsWith('# ')) {
        flushList();
        out.push(`<h1>${this.formatInline(line.slice(2))}</h1>`);
      } else if (/^[-*_]{3,}$/.test(line)) {
        flushList();
        out.push('<hr />');
      } else if (/^[-*]\s+/.test(line)) {
        const content = line.replace(/^[-*]\s+/, '');
        const kvMatch = content.match(/^\*\*([^*]+?):\*\*\s*(.*)$/);
        if (kvMatch) {
          listItems.push(
            `<li><strong>${this.escapeHtml(kvMatch[1])}</strong><span>${this.formatInline(kvMatch[2] || '—')}</span></li>`,
          );
        } else {
          allKeyValue = false;
          listItems.push(`<li>${this.formatInline(content)}</li>`);
        }
      } else {
        flushList();
        out.push(`<p>${this.formatInline(line)}</p>`);
      }
    }

    flushList();
    if (inCodeBlock && codeLines.length) {
      out.push(`<pre><code>${this.escapeHtml(codeLines.join('\n'))}</code></pre>`);
    }

    return out.join('\n');
  }
}
