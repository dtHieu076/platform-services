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

@Component({
  selector: 'app-topbar',
  standalone: true,
  imports: [CommonModule, LanguageSwitcherComponent, BreadcrumbComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <header class="topbar">
      <!-- LEFT: hamburger (mobile) + breadcrumb -->
      <div class="topbar__left">
        <button type="button" class="topbar__hamburger" aria-label="Mở menu" (click)="menuToggle.emit()">
          <svg
            width="18"
            height="18"
            viewBox="0 0 24 24"
            fill="none"
            stroke="currentColor"
            stroke-width="2"
            stroke-linecap="round">
            <path d="M4 6h16M4 12h16M4 18h16" />
          </svg>
        </button>

        <app-breadcrumb class="topbar__breadcrumb" />
      </div>

      <!-- RIGHT: env + search + notif + lang + user -->
      <div class="topbar__right">
        <!-- Environment switcher -->
        <div class="topbar__env" [class.open]="envOpen()">
          <button
            type="button"
            class="topbar__env-trigger"
            (click)="toggleEnv($event)"
            [attr.aria-expanded]="envOpen()">
            <span class="env-dot" [attr.data-env]="env.current()"></span>
            <span class="env-label">{{ env.current() }}</span>
            <svg
              class="env-arrow"
              width="10"
              height="10"
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              stroke-width="2.5">
              <path d="M19 9l-7 7-7-7" />
            </svg>
          </button>

          @if (envOpen()) {
            <ul class="env-menu" (click)="$event.stopPropagation()">
              @for (e of envOptions; track e) {
                <li class="env-item" [class.active]="e === env.current()" (click)="selectEnv(e)">
                  <span class="env-dot" [attr.data-env]="e"></span>
                  <span>{{ e }}</span>
                  @if (e === env.current()) {
                    <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="3">
                      <path d="M5 13l4 4L19 7" />
                    </svg>
                  }
                </li>
              }
            </ul>
          }
        </div>

        <!-- Search box (mở command palette) -->
        <button type="button" class="topbar__search" (click)="openSearch()" aria-label="Tìm kiếm">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <circle cx="11" cy="11" r="8" />
            <path d="m21 21-4.35-4.35" />
          </svg>
          <span class="topbar__search-hint">Tìm kiếm</span>
          <kbd class="topbar__kbd">⌘K</kbd>
        </button>

        <!-- Notification -->
        <button type="button" class="topbar__icon-btn" aria-label="Thông báo">
          <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9" />
            <path d="M13.73 21a2 2 0 0 1-3.46 0" />
          </svg>
          <span class="topbar__dot"></span>
        </button>

        <!-- User menu (chứa language + logout) -->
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
                <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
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
    </header>
  `,
  styles: [
    `
      :host {
        display: block;
      }

      .topbar {
        display: flex;
        align-items: center;
        justify-content: space-between;
        gap: 12px;
        height: 52px;
        padding: 0 16px;
        background: #ffffff;
        border-bottom: 1px solid var(--border-color, #e5e7eb);
        flex-shrink: 0;
        position: relative;
        z-index: 50;
      }

      .topbar__left {
        display: flex;
        align-items: center;
        gap: 12px;
        flex: 1;
        min-width: 0;
      }

      .topbar__hamburger {
        display: none;
        align-items: center;
        justify-content: center;
        width: 34px;
        height: 34px;
        flex-shrink: 0;
        padding: 0;
        border: 0;
        border-radius: 8px;
        background: transparent;
        color: var(--color-gray-600, #4b5563);
        cursor: pointer;
        transition: background-color 120ms;
      }
      .topbar__hamburger:hover {
        background: var(--color-gray-100, #f3f4f6);
      }

      .topbar__breadcrumb {
        min-width: 0;
      }

      .topbar__right {
        display: flex;
        align-items: center;
        gap: 6px;
        flex-shrink: 0;
      }

      .topbar__env {
        position: relative;
      }
      .topbar__env-trigger {
        display: inline-flex;
        align-items: center;
        gap: 6px;
        height: 30px;
        padding: 0 8px 0 10px;
        border: 1px solid var(--color-gray-200, #e5e7eb);
        border-radius: 8px;
        background: #fff;
        color: var(--color-gray-700, #374151);
        font: inherit;
        font-size: 12px;
        font-weight: 600;
        cursor: pointer;
        transition: all 120ms;
      }
      .topbar__env-trigger:hover {
        background: var(--color-gray-50, #f9fafb);
      }
      .env-dot {
        width: 8px;
        height: 8px;
        border-radius: 50%;
        flex-shrink: 0;
        background: #9ca3af;
      }
      .env-dot[data-env='dev'] {
        background: #3b82f6;
      }
      .env-dot[data-env='staging'] {
        background: #f59e0b;
      }
      .env-dot[data-env='prod'] {
        background: #dc2626;
      }
      .env-arrow {
        color: var(--color-gray-400, #9ca3af);
      }
      .topbar__env.open .env-arrow {
        transform: rotate(180deg);
      }

      .env-menu {
        position: absolute;
        top: calc(100% + 6px);
        right: 0;
        min-width: 160px;
        list-style: none;
        margin: 0;
        padding: 4px;
        background: #fff;
        border: 1px solid var(--color-gray-200, #e5e7eb);
        border-radius: 10px;
        box-shadow: 0 10px 30px rgba(15, 23, 42, 0.1);
        z-index: 200;
      }
      .env-item {
        display: flex;
        align-items: center;
        gap: 8px;
        padding: 7px 10px;
        border-radius: 6px;
        font-size: 12px;
        color: var(--color-gray-700, #374151);
        cursor: pointer;
        text-transform: capitalize;
      }
      .env-item:hover {
        background: var(--color-gray-100, #f3f4f6);
      }
      .env-item.active {
        background: #eef2ff;
        color: #4338ca;
        font-weight: 600;
      }
      .env-item svg {
        margin-left: auto;
        color: #4f46e5;
      }

      .topbar__search {
        display: inline-flex;
        align-items: center;
        gap: 8px;
        height: 32px;
        padding: 0 10px;
        border: 1px solid var(--color-gray-200, #e5e7eb);
        border-radius: 8px;
        background: var(--color-gray-50, #f9fafb);
        color: var(--color-gray-500, #6b7280);
        font: inherit;
        font-size: 12px;
        cursor: pointer;
        transition: all 120ms;
        min-width: 220px;
      }
      .topbar__search:hover {
        background: #fff;
        border-color: var(--color-gray-300, #d1d5db);
        color: var(--color-gray-700, #374151);
      }
      .topbar__search-hint {
        flex: 1;
        text-align: left;
      }
      .topbar__kbd {
        font-family: monospace;
        font-size: 10px;
        padding: 2px 6px;
        background: #fff;
        border: 1px solid var(--color-gray-200, #e5e7eb);
        border-radius: 4px;
        color: var(--color-gray-500, #6b7280);
      }

      .topbar__icon-btn {
        position: relative;
        width: 34px;
        height: 34px;
        display: grid;
        place-items: center;
        border: 0;
        border-radius: 8px;
        background: transparent;
        color: var(--color-gray-500, #6b7280);
        cursor: pointer;
        transition: all 120ms;
      }
      .topbar__icon-btn:hover {
        background: var(--color-gray-100, #f3f4f6);
        color: var(--color-gray-800, #1f2937);
      }
      .topbar__dot {
        position: absolute;
        top: 8px;
        right: 8px;
        width: 6px;
        height: 6px;
        border-radius: 50%;
        background: #ef4444;
        border: 1.5px solid #fff;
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
        border-radius: 10px;
        background: linear-gradient(135deg, #6366f1, #8b5cf6);
        color: #fff;
        font-size: 12px;
        font-weight: 700;
        cursor: pointer;
        transition: box-shadow 120ms;
      }
      .topbar__avatar:hover {
        box-shadow: 0 0 0 3px rgba(99, 102, 241, 0.18);
      }

      .user-menu {
        position: absolute;
        top: calc(100% + 8px);
        right: 0;
        min-width: 260px;
        padding: 6px;
        background: #fff;
        border: 1px solid var(--color-gray-200, #e5e7eb);
        border-radius: 12px;
        box-shadow: 0 12px 32px rgba(15, 23, 42, 0.14);
        z-index: 200;
        animation: menu-in 150ms cubic-bezier(0.16, 1, 0.3, 1);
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
        border-radius: 10px;
        background: linear-gradient(135deg, #6366f1, #8b5cf6);
        color: #fff;
        font-weight: 700;
        font-size: 15px;
        flex-shrink: 0;
      }
      .user-menu__info {
        min-width: 0;
      }
      .user-menu__name {
        font-size: 13px;
        font-weight: 600;
        color: var(--color-gray-900, #111827);
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }
      .user-menu__email {
        font-size: 11px;
        color: var(--color-gray-500, #6b7280);
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }
      .user-menu__divider {
        height: 1px;
        background: var(--color-gray-100, #f3f4f6);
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
        color: var(--color-gray-600, #4b5563);
      }
      .user-menu__item {
        display: flex;
        align-items: center;
        gap: 10px;
        width: 100%;
        padding: 8px 10px;
        border: 0;
        border-radius: 6px;
        background: transparent;
        color: var(--color-gray-700, #374151);
        font: inherit;
        font-size: 13px;
        text-align: left;
        cursor: pointer;
        transition: background-color 100ms;
      }
      .user-menu__item:hover {
        background: var(--color-gray-100, #f3f4f6);
      }
      .user-menu__item--danger {
        color: #dc2626;
      }
      .user-menu__item--danger:hover {
        background: #fef2f2;
      }

      @media (max-width: 768px) {
        .topbar {
          padding: 0 12px;
        }
        .topbar__hamburger {
          display: inline-flex;
        }
        .topbar__breadcrumb {
          display: none;
        }
        .topbar__search {
          min-width: auto;
          padding: 0 10px;
        }
        .topbar__search-hint,
        .topbar__kbd {
          display: none;
        }
      }

      @media (max-width: 480px) {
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

  protected readonly envOptions = ['dev', 'staging', 'prod'];
  protected readonly envOpen = signal(false);
  protected readonly userOpen = signal(false);

  protected toggleEnv(event: MouseEvent): void {
    event.stopPropagation();
    this.envOpen.update((v) => !v);
    this.userOpen.set(false);
  }

  protected toggleUser(event: MouseEvent): void {
    event.stopPropagation();
    this.userOpen.update((v) => !v);
    this.envOpen.set(false);
  }

  protected selectEnv(env: string): void {
    this.env.set(env);
    this.envOpen.set(false);
  }

  protected openSearch(): void {
    // TODO: mở command palette
    // Ví dụ: this.dialog.open(CommandPaletteComponent)
    console.log('Open command palette');
  }

  protected onLogout(): void {
    this.userOpen.set(false);
    this.store.dispatch(AuthActions.logout());
  }

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    if (!this.elementRef.nativeElement.contains(event.target)) {
      this.envOpen.set(false);
      this.userOpen.set(false);
    }
  }
}
