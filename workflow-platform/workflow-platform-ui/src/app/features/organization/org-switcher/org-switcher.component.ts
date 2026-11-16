import { ChangeDetectionStrategy, Component, ElementRef, HostListener, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Dialog, DialogModule } from '@angular/cdk/dialog';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { Router, RouterModule } from '@angular/router';
import { Store } from '@ngrx/store';
import { filter, take } from 'rxjs';
import { SharedCacheService } from '../../../core/cache/shared-cache.service';
import { TabHistoryActions } from '../../../share/components/tab-history/store/tab-history.action';
import { AuthActions } from '../../audit/auth/store/auth.action';
import { selectAvailableOrganizations, selectCurrentUser } from '../../audit/auth/store/auth.reducer';
import { CreateWorkspaceDialogComponent } from '../components/create-workspace-dialog/create-workspace-dialog.component';
import { OrganizationResponse } from '../models/organization.model';
@Component({
  selector: 'app-org-switcher',
  standalone: true,
  imports: [CommonModule, RouterModule, DialogModule],
  template: `
    <div class="org-switcher" [class.is-open]="open()">
      <button
        type="button"
        class="org-switcher__trigger"
        [attr.aria-expanded]="open()"
        aria-haspopup="listbox"
        (click)="toggle()">
        <span class="org-switcher__avatar" aria-hidden="true">
          {{ initial() }}
        </span>
        <span class="org-switcher__label">
          <span class="org-switcher__name">{{ currentName() }}</span>
          <span class="org-switcher__role">{{ currentRole() | titlecase }}</span>
        </span>
        <svg
          class="org-switcher__chevron"
          viewBox="0 0 24 24"
          fill="none"
          stroke="currentColor"
          stroke-width="1.8"
          aria-hidden="true">
          <path d="M6 9l6 6 6-6"></path>
        </svg>
      </button>
      @if (open()) {
        <div class="org-switcher__menu" role="listbox" aria-label="Danh sách workspace">
          <div class="org-switcher__header">Workspace của bạn</div>
          @for (org of orgs(); track org.id) {
            <button
              type="button"
              class="org-switcher__item"
              [class.is-current]="org.id === currentId()"
              role="option"
              [attr.aria-selected]="org.id === currentId()"
              (click)="select(org.id)">
              <span class="org-switcher__item-name">{{ org.name }}</span>
              <span class="org-switcher__item-role">{{ org.role | titlecase }}</span>
              @if (org.id === currentId()) {
                <svg
                  class="org-switcher__check"
                  viewBox="0 0 24 24"
                  fill="none"
                  stroke="currentColor"
                  stroke-width="2.2"
                  aria-hidden="true">
                  <path d="M5 12l5 5 9-11"></path>
                </svg>
              }
            </button>
          }
          <div class="org-switcher__divider" role="separator"></div>
          <button type="button" class="org-switcher__action" (click)="openCreateDialog()">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" aria-hidden="true">
              <path d="M12 5v14"></path>
              <path d="M5 12h14"></path>
            </svg>
            Tạo workspace mới
          </button>
          <a
            class="org-switcher__action org-switcher__action--muted"
            [routerLink]="['/organizations', currentId()]"
            (click)="close()">
            Cài đặt workspace
          </a>
        </div>
      }
    </div>
  `,
  styles: [
    `
      :host {
        display: inline-block;
      }
      .org-switcher {
        position: relative;
      }
      .org-switcher__trigger {
        display: flex;
        align-items: center;
        gap: 8px;
        height: 32px;
        padding: 0 8px 0 6px;
        border: 1px solid transparent; /* Phẳng, không viền mặc định */
        border-radius: 7px; /* Đúng chuẩn Design System */
        background: transparent;
        cursor: pointer;
        font-family: 'Be Vietnam Pro', sans-serif;
        transition: all 150ms cubic-bezier(0.16, 1, 0.3, 1);
        &:hover {
          background: #f3f5f8; /* --surface-hover */
        }
        &:focus-visible {
          outline: 2px solid #b6430e;
          outline-offset: 2px;
        }
      }
      .org-switcher__avatar {
        width: 24px; /* Thu gọn lại cho thanh thoát hơn */
        height: 24px;
        display: grid;
        place-items: center;
        border-radius: 6px;
        background: linear-gradient(135deg, #14284b, #1b355d);
        color: #fff;
        font-size: 11px;
        font-weight: 600;
        flex-shrink: 0;
      }
      .org-switcher__label {
        display: flex;
        flex-direction: column;
        align-items: flex-start;
        line-height: 1.2;
        min-width: 0;
      }
      .org-switcher__name {
        font-size: 12px;
        font-weight: 500;
        color: #15243b;
        max-width: 140px; /* Thu hẹp lại */
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }
      .org-switcher__role {
        font-size: 9px;
        font-weight: 500;
        color: #637083;
        text-transform: uppercase;
        letter-spacing: 0.04em;
      }
      .org-switcher__chevron {
        width: 14px;
        height: 14px;
        color: #637083;
        transition: transform 0.18s ease;
      }
      .org-switcher.is-open .org-switcher__chevron {
        transform: rotate(180deg);
      }
      .org-switcher__menu {
        position: absolute;
        top: calc(100% + 8px);
        left: 0;
        min-width: 260px;
        padding: 8px;
        background: #fff;
        border: 1px solid #dce2e9;
        border-radius: 12px;
        box-shadow: 0 12px 32px rgba(21, 36, 59, 0.12); /* Chỉ dùng shadow cho dropdown */
        z-index: 50;
        animation: dropdown-in 0.14s ease-out;
      }
      @keyframes dropdown-in {
        from {
          opacity: 0;
          transform: translateY(-4px);
        }
        to {
          opacity: 1;
          transform: translateY(0);
        }
      }
      .org-switcher__header {
        padding: 6px 10px 8px;
        font-size: 10px;
        font-weight: 600;
        letter-spacing: 0.06em;
        text-transform: uppercase;
        color: #637083;
      }
      .org-switcher__item {
        display: flex;
        align-items: center;
        gap: 8px;
        width: 100%;
        padding: 8px 10px;
        border: 0;
        border-radius: 7px;
        background: transparent;
        cursor: pointer;
        font-family: 'Be Vietnam Pro', sans-serif;
        text-align: left;
        transition: background-color 0.12s ease;
        &:hover {
          background: #f3f5f8;
        }
        &.is-current {
          background: #f8fafc;
        }
        &:focus-visible {
          outline: 2px solid #b6430e;
          outline-offset: -2px;
        }
      }
      .org-switcher__item-name {
        flex: 1;
        font-size: 12px;
        font-weight: 500;
        color: #15243b;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }
      .org-switcher__item-role {
        font-size: 10px;
        font-weight: 500;
        color: #637083;
        text-transform: uppercase;
        letter-spacing: 0.04em;
      }
      .org-switcher__check {
        width: 14px;
        height: 14px;
        color: #16a34a;
        flex-shrink: 0;
      }
      .org-switcher__divider {
        height: 1px;
        margin: 8px 4px;
        background: #e5e9ef;
      }
      .org-switcher__action {
        display: flex;
        align-items: center;
        gap: 8px;
        width: 100%;
        padding: 8px 10px;
        border: 0;
        background: transparent;
        cursor: pointer;
        font-family: 'Be Vietnam Pro', sans-serif;
        text-align: left;
        border-radius: 7px;
        color: #b6430e;
        font-size: 12px;
        font-weight: 500;
        text-decoration: none;
        transition: background-color 0.12s ease;
        svg {
          width: 16px;
          height: 16px;
        }
        &:hover {
          background: #fff7ed;
        }
        &:focus-visible {
          outline: 2px solid #b6430e;
          outline-offset: -2px;
        }
        &--muted {
          color: #15243b;
          &:hover {
            background: #f3f5f8;
          }
        }
      }
    `,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class OrgSwitcherComponent {
  private readonly store = inject(Store);
  private readonly host = inject(ElementRef<HTMLElement>);
  private readonly dialog = inject(Dialog);
  private readonly router = inject(Router);
  private readonly sharedCache = inject(SharedCacheService);
  readonly currentUser = this.store.selectSignal(selectCurrentUser);
  readonly orgs = this.store.selectSignal(selectAvailableOrganizations);
  private readonly currentUser$ = toObservable(this.currentUser);
  readonly open = signal(false);
  readonly switching = signal(false);
  readonly currentId = () => this.currentUser()?.organizationId ?? '';
  readonly currentName = () => this.currentUser()?.organizationName ?? 'Workspace';
  readonly currentRole = () => {
    const id = this.currentId();
    return this.orgs().find((o) => o.id === id)?.role ?? 'member';
  };
  readonly initial = () => (this.currentName().trim().charAt(0) || 'W').toUpperCase();
  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    if (!this.host.nativeElement.contains(event.target as Node)) {
      this.open.set(false);
    }
  }
  @HostListener('document:keydown.escape')
  onEscape(): void {
    this.open.set(false);
  }
  toggle(): void {
    this.open.update((v) => !v);
  }
  close(): void {
    this.open.set(false);
  }
  openCreateDialog(): void {
    this.close();
    const ref = this.dialog.open<OrganizationResponse | null>(CreateWorkspaceDialogComponent, {
      backdropClass: 'app-dialog-backdrop',
      panelClass: 'app-dialog-panel',
    });
    ref.closed.pipe(take(1)).subscribe((created) => {
      if (created?.id) {
        this.select(created.id);
      }
    });
  }
  select(orgId: string): void {
    this.close();
    if (!orgId || orgId === this.currentId() || this.switching()) return;
    this.switching.set(true);
    this.store.dispatch(AuthActions.switchOrganization({ organizationId: orgId }));
    this.currentUser$
      .pipe(
        filter((u) => u?.organizationId === orgId),
        take(1),
      )
      .subscribe(() => {
        this.switching.set(false);
        this.sharedCache.invalidateAll();
        this.store.dispatch(TabHistoryActions.clearAll());
        const nextUrl = this.router.url.startsWith('/organizations/') ? `/organizations/${orgId}` : '/dashboard';
        void this.router.navigateByUrl(nextUrl);
      });
  }
}
