import {
  Component,
  ChangeDetectionStrategy,
  inject,
  output,
  signal,
  computed,
  HostListener,
  ElementRef,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router, NavigationEnd } from '@angular/router';
import { Store } from '@ngrx/store';
import { TranslatePipe } from '@ngx-translate/core';
import { LanguageSwitcherComponent } from '../language-switcher/language-switcher.component';
import { BreadcrumbComponent } from '../breadcrumb/breadcrumb.component';
import { AuthActions } from '../../../features/audit/auth/store/auth.action';
import { EnvContextService } from '../../../core/context/env-context.service';
import { selectCurrentUser } from '../../../features/audit/auth/store/auth.reducer';
import { filter } from 'rxjs';
import { OrgSwitcherComponent } from '../../../features/organization/org-switcher/org-switcher.component';

@Component({
  selector: 'app-topbar',
  standalone: true,
  imports: [CommonModule, LanguageSwitcherComponent, BreadcrumbComponent, OrgSwitcherComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <header class="topbar">
      <!-- LEFT: hamburger (mobile) + breadcrumb -->
      <div class="topbar__left">
        <app-breadcrumb class="topbar__breadcrumb" />
      </div>

      <!-- RIGHT: search + context + user -->
      <div class="topbar__right">
        <!-- Context: Org & Env -->
        <div class="topbar__context">
          <app-org-switcher />
          <div class="topbar__env">
            <div class="topbar__env-trigger static-env">
              <span class="env-dot" data-env="default"></span>
              <span class="env-label">{{ env.current() }}</span>
            </div>
          </div>
        </div>

        <div class="topbar__divider"></div>

        <!-- Actions: Notification + User -->
        <div class="topbar__actions">
          <button type="button" class="topbar__icon-btn" aria-label="Thông báo">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
              <path d="M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9" />
              <path d="M13.73 21a2 2 0 0 1-3.46 0" />
            </svg>
            <span class="topbar__dot"></span>
          </button>

          <div class="topbar__user" [class.open]="userOpen()">
            <button type="button" class="topbar__avatar" (click)="toggleUser($event)" [attr.aria-expanded]="userOpen()">
              {{ userInitial() }}
            </button>

            @if (userOpen()) {
              <div class="user-menu" (click)="$event.stopPropagation()">
                <div class="user-menu__header">
                  <div class="user-menu__avatar">{{ userInitial() }}</div>
                  <div class="user-menu__info">
                    <div class="user-menu__name">{{ user()?.displayName || 'User' }}</div>
                    <div class="user-menu__email">{{ user()?.email || '' }}</div>
                  </div>
                </div>
                <div class="user-menu__divider"></div>
                <div class="user-menu__lang">
                  <span class="user-menu__label">Ngôn ngữ</span>
                  <app-language-switcher></app-language-switcher>
                </div>
                <div class="user-menu__divider"></div>
                <button type="button" class="user-menu__item user-menu__item--danger" (click)="onLogout()">
                  <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
                    <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4" />
                    <polyline points="16 17 21 12 16 7" />
                    <line x1="21" y1="12" x2="9" y2="12" />
                  </svg>
                  <span>Đăng xuất</span>
                </button>
              </div>
            }
          </div>
        </div>
      </div>
    </header>
  `,
  styles: [
    `
      :host {
        display: block;
        /* ── Nexura design tokens ─────────────────────────────── */
        --ink: #15243b;
        --ink-strong: #14284b;
        --muted: #637083;
        --line: #dce2e9;
        --line-soft: #e9edf2;
        --surface: #ffffff;
        --surface-soft: #f8fafc;
        --surface-hover: #f3f5f8;
        --accent: #f97316;
        --accent-ink: #b6430e;
        --danger: #b91c1c;
        --danger-soft: #fee2e2;
        --font-sans: 'Be Vietnam Pro', sans-serif;
        --easing: cubic-bezier(0.16, 1, 0.3, 1);
      }

      *,
      *::before,
      *::after {
        box-sizing: border-box;
      }

      .topbar {
        display: flex;
        align-items: center;
        justify-content: space-between;
        gap: 16px;
        height: 56px;
        padding: 0 24px;
        background: var(--surface);
        border-bottom: 1px solid var(--line);
        flex-shrink: 0;
        position: relative;
        z-index: 50;
        color: var(--ink);
        font-family: var(--font-sans);
      }

      .topbar__left {
        display: flex;
        align-items: center;
        gap: 12px;
        flex: 1;
        min-width: 0;
      }

      .topbar__right {
        display: flex;
        align-items: center;
        gap: 12px;
        flex-shrink: 0;
      }

      /* ── Divider ─────────────────────────────────────────── */
      .topbar__divider {
        width: 1px;
        height: 20px;
        background: var(--line);
        margin: 0 4px;
      }

      /* ── Search (Command Palette) ────────────────────────── */
      .topbar__search {
        display: inline-flex;
        align-items: center;
        gap: 8px;
        height: 32px;
        padding: 0 12px;
        border: 1px solid transparent; /* Không viền mặc định */
        border-radius: 7px;
        background: var(--surface-soft);
        color: var(--muted);
        font: 400 12px/1.7 var(--font-sans);
        cursor: pointer;
        transition: all 150ms var(--easing);
        width: 260px;

        &:hover {
          background: var(--surface);
          border-color: var(--line);
          color: var(--ink);
        }
        &:focus-visible {
          outline: 2px solid var(--accent-ink);
          outline-offset: 2px;
        }
      }

      .topbar__search-hint {
        flex: 1;
        text-align: left;
      }

      .topbar__kbd {
        font-family: var(--font-sans);
        font-size: 10px;
        font-weight: 500;
        padding: 2px 6px;
        background: var(--surface);
        border: 1px solid var(--line);
        border-radius: 4px;
        color: var(--muted);
        line-height: 1;
      }

      /* ── Context (Org + Env) ─────────────────────────────── */
      .topbar__context {
        display: flex;
        align-items: center;
        gap: 8px;
      }

      /* ── Environment Switcher ────────────────────────────── */
      .topbar__env {
        position: relative;
      }

      .topbar__env-trigger {
        display: inline-flex;
        align-items: center;
        gap: 6px;
        height: 32px;
        padding: 0 10px;
        border: 1px solid transparent; /* Minimalist, chỉ hiện viền khi hover */
        border-radius: 7px;
        background: transparent;
        color: var(--ink);
        font: 500 12px/1.7 var(--font-sans);
        cursor: pointer;
        transition: all 150ms var(--easing);

        &:hover {
          background: var(--surface-hover);
        }
        &:focus-visible {
          outline: 2px solid var(--accent-ink);
          outline-offset: 2px;
        }
      }

      .env-dot {
        width: 6px;
        height: 6px;
        border-radius: 50%;
        flex-shrink: 0;
        background: #9ca3af;
        &[data-env='dev'] {
          background: #3b82f6;
        }
        &[data-env='staging'] {
          background: var(--accent);
        }
        &[data-env='prod'] {
          background: var(--danger);
        }
      }

      .env-arrow {
        color: var(--muted);
        transition: transform 150ms ease;
      }
      .topbar__env.open .env-arrow {
        transform: rotate(180deg);
      }

      .env-menu {
        position: absolute;
        top: calc(100% + 8px);
        right: 0;
        min-width: 160px;
        list-style: none;
        margin: 0;
        padding: 6px;
        background: var(--surface);
        border: 1px solid var(--line);
        border-radius: 12px;
        box-shadow: 0 12px 32px rgba(21, 36, 59, 0.08);
        z-index: 200;
        animation: menu-in 150ms var(--easing);
      }

      .env-item {
        display: flex;
        align-items: center;
        gap: 8px;
        padding: 8px 10px;
        border-radius: 7px;
        font-size: 12px;
        font-weight: 400;
        line-height: 1.7;
        color: var(--muted);
        cursor: pointer;
        text-transform: capitalize;
        transition:
          background-color 120ms ease,
          color 120ms ease;

        &:hover {
          background: var(--surface-soft);
          color: var(--ink);
        }
        &.active {
          background: var(--surface-hover);
          color: var(--ink);
          font-weight: 500;
        }
        svg {
          margin-left: auto;
          color: var(--accent-ink);
        }
      }

      /* ── Actions (Notif + User) ──────────────────────────── */
      .topbar__actions {
        display: flex;
        align-items: center;
        gap: 8px;
      }

      .topbar__icon-btn {
        position: relative;
        width: 32px;
        height: 32px;
        display: grid;
        place-items: center;
        border: 0;
        border-radius: 7px;
        background: transparent;
        color: var(--muted);
        cursor: pointer;
        transition:
          background-color 150ms ease,
          color 150ms ease;

        &:hover {
          background: var(--surface-hover);
          color: var(--ink);
        }
        &:focus-visible {
          outline: 2px solid var(--accent-ink);
          outline-offset: 2px;
        }
      }

      .topbar__dot {
        position: absolute;
        top: 8px;
        right: 8px;
        width: 6px;
        height: 6px;
        border-radius: 50%;
        background: var(--accent);
        border: 1.5px solid var(--surface);
      }

      .topbar__user {
        position: relative;
      }

      .topbar__avatar {
        width: 32px;
        height: 32px;
        display: grid;
        place-items: center;
        border: 0;
        border-radius: 7px;
        background: var(--ink-strong);
        color: #ffffff;
        font: 500 12px/1.7 var(--font-sans);
        cursor: pointer;
        transition:
          background-color 150ms ease,
          box-shadow 150ms ease;

        &:hover {
          background: var(--ink-dark);
          box-shadow: 0 0 0 3px rgba(20, 40, 75, 0.12);
        }
        &:focus-visible {
          outline: 2px solid var(--accent-ink);
          outline-offset: 2px;
        }
      }

      /* ── User Dropdown Menu ──────────────────────────────── */
      .user-menu {
        position: absolute;
        top: calc(100% + 8px);
        right: 0;
        min-width: 260px;
        padding: 6px;
        background: var(--surface);
        border: 1px solid var(--line);
        border-radius: 12px;
        box-shadow: 0 12px 32px rgba(21, 36, 59, 0.08);
        z-index: 200;
        animation: menu-in 150ms var(--easing);
      }

      @keyframes menu-in {
        from {
          opacity: 0;
          transform: translateY(-6px);
        }
        to {
          opacity: 1;
          transform: translateY(0);
        }
      }

      .user-menu__header {
        display: flex;
        align-items: center;
        gap: 10px;
        padding: 10px;
      }
      .user-menu__avatar {
        width: 40px;
        height: 40px;
        display: grid;
        place-items: center;
        border-radius: 7px;
        background: var(--ink-strong);
        color: #ffffff;
        font-weight: 500;
        font-size: 14px;
        flex-shrink: 0;
      }
      .user-menu__info {
        min-width: 0;
      }
      .user-menu__name {
        font-size: 13px;
        font-weight: 500;
        color: var(--ink);
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }
      .user-menu__email {
        font-size: 11px;
        color: var(--muted);
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }
      .user-menu__divider {
        height: 1px;
        background: var(--line-soft);
        margin: 4px 6px;
      }
      .user-menu__lang {
        display: flex;
        align-items: center;
        justify-content: space-between;
        padding: 8px 10px;
      }
      .user-menu__label {
        font-size: 12px;
        color: var(--muted);
      }
      .user-menu__item {
        display: flex;
        align-items: center;
        gap: 10px;
        width: 100%;
        padding: 8px 10px;
        border: 0;
        border-radius: 7px;
        background: transparent;
        color: var(--ink);
        font: 400 12px/1.7 var(--font-sans);
        text-align: left;
        cursor: pointer;
        transition: background-color 120ms ease;

        &:hover {
          background: var(--surface-soft);
        }

        /* Thêm dấu chấm (.) và tên class đầy đủ sau & */
        &.user-menu__item--danger {
          color: var(--danger);
          &:hover {
            background: var(--danger-soft);
          }
        }
      }

      .static-env {
        cursor: default;
        pointer-events: none; /* Không cho click */
        background: var(--surface-soft) !important;
        border-color: var(--line) !important;

        .env-dot[data-env='default'] {
          background: var(--ink-strong); /* Hoặc màu xanh lá để thể hiện đang active */
        }
      }

      @media (max-width: 768px) {
        .topbar {
          padding: 0 16px;
        }
        .topbar__hamburger {
          display: inline-flex;
        }
        .topbar__breadcrumb {
          display: none;
        }
        .topbar__search {
          width: 40px;
          padding: 0;
          justify-content: center;
        }
        .topbar__search-hint,
        .topbar__kbd {
          display: none;
        }
        .topbar__divider {
          display: none;
        }
        .topbar__env-trigger .env-label {
          display: none;
        }
        .topbar__env-trigger {
          padding: 0 8px;
        }
      }
    `,
  ],
})
export class TopbarComponent {
  private readonly store = inject(Store);
  private readonly router = inject(Router);
  private readonly elementRef = inject(ElementRef);
  protected readonly env = inject(EnvContextService);

  readonly menuToggle = output<void>();

  protected readonly user = this.store.selectSignal(selectCurrentUser);
  protected readonly userInitial = computed(() => {
    const u = this.user();
    const src = u?.displayName || u?.email || 'U';
    return src.charAt(0).toUpperCase();
  });

  protected readonly userOpen = signal(false);

  protected toggleUser(event: MouseEvent): void {
    event.stopPropagation();
    this.userOpen.update((v) => !v);
  }

  protected openSearch(): void {
    // TODO: mở command palette
    console.log('Open command palette');
  }

  protected onLogout(): void {
    this.userOpen.set(false);
    this.store.dispatch(AuthActions.logout());
  }

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    if (!this.elementRef.nativeElement.contains(event.target)) {
      this.userOpen.set(false);
    }
  }
}
