import { Component, ChangeDetectionStrategy, inject, signal, computed } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink, Router, NavigationEnd, ActivatedRoute } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { filter } from 'rxjs/operators';

interface Crumb {
  readonly label: string;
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
        --ink: #15243b;
        --muted: #637083;
        --line: #dce2e9;
        --surface-hover: #f3f5f8;
        --accent-ink: #b6430e;
        --font-sans: 'Be Vietnam Pro', sans-serif;
      }

      .breadcrumb__list {
        display: flex;
        align-items: center;
        gap: 6px;
        margin: 0;
        padding: 0;
        list-style: none;
        min-width: 0;
        font-family: var(--font-sans);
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
        font-size: 12px;
        line-height: 1.4;
      }

      .breadcrumb__link {
        color: var(--muted);
        text-decoration: none;
        border-radius: 4px;
        padding: 2px 4px;
        margin: -2px -4px;
        transition:
          color 120ms ease,
          background 120ms ease;
      }
      .breadcrumb__link:hover {
        color: var(--accent-ink);
        background: var(--surface-hover);
      }

      .breadcrumb__current {
        color: var(--ink);
        font-weight: 500;
      }

      .breadcrumb__sep {
        width: 12px;
        height: 12px;
        flex-shrink: 0;
        color: var(--line);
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
    this.rebuild();
  }

  private rebuild(): void {
    const chain: ActivatedRoute[] = [];
    let current: ActivatedRoute | null = this.route.root;
    while (current) {
      chain.push(current);
      current = current.firstChild;
    }

    const urls: string[] = [];
    let url = '';
    for (const r of chain) {
      const segments = r.snapshot.url.map((s) => s.path).filter(Boolean);
      if (segments.length > 0) {
        url += '/' + segments.join('/');
      }
      urls.push(url);
    }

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

    const deduped: Crumb[] = [];
    for (const crumb of rawCrumbs) {
      const prev = deduped[deduped.length - 1];
      if (prev && prev.label === crumb.label) {
        deduped[deduped.length - 1] = crumb;
      } else {
        deduped.push(crumb);
      }
    }

    if (deduped.length > 0) {
      deduped[deduped.length - 1] = {
        ...deduped[deduped.length - 1],
        isLast: true,
      };
    }

    this.crumbsState.set(deduped);
  }
}
