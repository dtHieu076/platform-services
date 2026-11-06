import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';

@Component({
  selector: 'app-mini-sparkline',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <svg
      class="sparkline"
      [attr.viewBox]="'0 0 ' + width() + ' ' + height()"
      preserveAspectRatio="none"
      aria-hidden="true">
      @if (points(); as pts) {
        <polyline [attr.points]="pts" fill="none" [attr.stroke]="color()" stroke-width="1.5" />
      }
    </svg>
  `,
  styles: [`
    :host {
      --ink-strong: #14284b;
      display: block;
    }
    .sparkline {
      display: block;
      width: 100%;
      height: 100%;
    }
  `],
})
export class MiniSparklineComponent {
  readonly data = input<readonly number[]>([]);
  readonly color = input<string>('#14284b'); // Navy default
  readonly width = input<number>(40);
  readonly height = input<number>(12);

  protected readonly points = computed<string>(() => {
    const d = this.data();
    if (d.length === 0) return '';

    const w = this.width();
    const h = this.height();
    const max = Math.max(...d, 1);
    const min = 0;
    const range = max - min || 1;
    const step = d.length > 1 ? w / (d.length - 1) : 0;

    return d
      .map((v, i) => {
        const x = i * step;
        const y = h - ((v - min) / range) * (h - 2) - 1;
        return `${x.toFixed(1)},${y.toFixed(1)}`;
      })
      .join(' ');
  });
}