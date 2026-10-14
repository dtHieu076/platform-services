import { Component, ChangeDetectionStrategy, inject, signal, computed } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink, Router, NavigationEnd, ActivatedRoute } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { filter } from 'rxjs/operators';

interface Crumb {
  readonly label: string; // i18n key hoặc text
  readonly url: string;
  readonly isLast: boolean;
}

@Component({
  selector: 'app-breadcrumb',
  standalone: true,
  imports: [CommonModule, RouterLink, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (crumbs().length > 0) {
      <nav class="breadcrumb" aria-label="Breadcrumb">
        <ol class="breadcrumb__list">
          @for (crumb of crumbs(); track crumb.url) {
            <li class="breadcrumb__item">
              @if (!crumb.isLast) {
                <a class="breadcrumb__link" [routerLink]="crumb.url" [title]="crumb.label | translate">
                  {{ crumb.label | translate }}
                </a>
                <svg
                  class="breadcrumb__sep"
                  viewBox="0 0 24 24"
                  fill="none"
                  stroke="currentColor"
                  stroke-width="2"
                  aria-hidden="true">
                  <path d="M9 18l6-6-6-6" />
                </svg>
              } @else {
                <span class="breadcrumb__current" aria-current="page" [title]="crumb.label | translate">
                  {{ crumb.label | translate }}
                </span>
              }
            </li>
          }
        </ol>
      </nav>
    }
  `,
  styles: [
    `
      :host {
        display: block;
        min-width: 0;
      }

      .breadcrumb__list {
        display: flex;
        align-items: center;
        gap: 6px;
        margin: 0;
        padding: 0;
        list-style: none;
        min-width: 0;
      }

      .breadcrumb__item {
        display: inline-flex;
        align-items: center;
        gap: 6px;
        min-width: 0;
      }

      .breadcrumb__link,
      .breadcrumb__current {
        display: inline-block;
        max-width: 200px;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
        font-size: 13px;
        line-height: 1.4;
      }

      .breadcrumb__link {
        color: var(--color-gray-500, #6b7280);
        text-decoration: none;
        border-radius: 4px;
        padding: 2px 4px;
        margin: -2px -4px;
        transition:
          color 120ms,
          background-color 120ms;
      }
      .breadcrumb__link:hover {
        color: var(--color-primary, #4f46e5);
        background: var(--color-primary-soft, #eef2ff);
      }

      .breadcrumb__current {
        color: var(--color-gray-900, #111827);
        font-weight: 600;
      }

      .breadcrumb__sep {
        width: 12px;
        height: 12px;
        flex-shrink: 0;
        color: var(--color-gray-300, #d1d5db);
      }
    `,
  ],
})
export class BreadcrumbComponent {
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  private readonly crumbsState = signal<Crumb[]>([]);
  readonly crumbs = computed(() => this.crumbsState());

  constructor() {
    this.router.events.pipe(filter((e) => e instanceof NavigationEnd)).subscribe(() => this.rebuild());

    // Build lần đầu
    this.rebuild();
  }

  private rebuild(): void {
    // 1. Duyệt chain từ root → leaf
    const chain: ActivatedRoute[] = [];
    let current: ActivatedRoute | null = this.route.root;
    while (current) {
      chain.push(current);
      current = current.firstChild;
    }

    // 2. Cộng dồn URL theo từng cấp
    const urls: string[] = [];
    let url = '';
    for (const r of chain) {
      const segments = r.snapshot.url.map((s) => s.path).filter(Boolean);
      if (segments.length > 0) {
        url += '/' + segments.join('/');
      }
      urls.push(url);
    }

    // 3. Build raw crumbs
    const rawCrumbs: Crumb[] = [];
    for (let i = 0; i < chain.length; i++) {
      const snapshot = chain[i].snapshot;
      const title = snapshot.data['title'];
      if (!title || snapshot.data['breadcrumb'] === false) continue;

      rawCrumbs.push({
        label: title,
        url: urls[i] || '/',
        isLast: false,
      });
    }

    // 4. ✅ DEDUP: 2 crumb liên tiếp cùng label → giữ crumb sau (URL sâu hơn)
    const deduped: Crumb[] = [];
    for (const crumb of rawCrumbs) {
      const prev = deduped[deduped.length - 1];
      if (prev && prev.label === crumb.label) {
        deduped[deduped.length - 1] = crumb; // replace, giữ crumb sau
      } else {
        deduped.push(crumb);
      }
    }

    // 5. Đánh dấu crumb cuối
    if (deduped.length > 0) {
      deduped[deduped.length - 1] = {
        ...deduped[deduped.length - 1],
        isLast: true,
      };
    }

    this.crumbsState.set(deduped);
  }
}
