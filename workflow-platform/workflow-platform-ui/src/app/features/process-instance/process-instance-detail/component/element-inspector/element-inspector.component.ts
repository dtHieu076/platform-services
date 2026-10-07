import { ChangeDetectionStrategy, Component, EventEmitter, Input, OnInit, Output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { ElementHistoryItem } from '../../../models';

@Component({
  selector: 'app-element-inspector',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './element-inspector.component.html',
  styleUrl: './element-inspector.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ElementInspectorComponent implements OnInit {
  @Input() element: ElementHistoryItem | null = null;
  @Input() loading = false;
  @Input() collapsible = false;
  @Input() defaultCollapsed = false;

  @Output() close = new EventEmitter<void>();
  @Output() viewInTimeline = new EventEmitter<void>();

  protected readonly collapsed = signal(false);

  ngOnInit(): void {
    this.collapsed.set(this.defaultCollapsed);
  }

  protected toggleCollapse(): void {
    this.collapsed.update((v) => !v);
  }

  protected formatDuration(ms: number | null | undefined): string {
    if (ms == null) return '—';
    if (ms < 1000) return `${ms} ms`;
    return `${(ms / 1000).toFixed(2)} s`;
  }

  protected prettyJson(value: unknown): string {
    if (value == null) return '—';
    try {
      return JSON.stringify(value, null, 2);
    } catch {
      return String(value);
    }
  }
}
