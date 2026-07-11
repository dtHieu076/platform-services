import { Component, ChangeDetectionStrategy, input } from "@angular/core";

@Component({
  selector: "app-skeleton",
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div
      class="skeleton"
      [style.width]="width()"
      [style.height]="height()"
      [style.border-radius]="rounded() ? '999px' : '6px'"
    ></div>
  `,
  styles: [`
    .skeleton {
      background: linear-gradient(90deg, #f3f4f6 25%, #e5e7eb 50%, #f3f4f6 75%);
      background-size: 200% 100%;
      animation: shimmer 1.5s ease-in-out infinite;
      display: inline-block;
    }
    @keyframes shimmer {
      0% { background-position: -200% 0; }
      100% { background-position: 200% 0; }
    }
  `]
})
export class SkeletonComponent {
  readonly width = input<string>("100%");
  readonly height = input<string>("16px");
  readonly rounded = input<boolean>(false);
}