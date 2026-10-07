import { Component, ChangeDetectionStrategy, inject } from "@angular/core";
import { CommonModule } from "@angular/common";
import { Store } from "@ngrx/store";
import { TranslatePipe } from "@ngx-translate/core";
import { LanguageSwitcherComponent } from "../language-switcher/language-switcher.component";
import { AuthActions } from '../../../features/audit/auth/store/auth.action';

@Component({
  selector: "app-topbar",
  standalone: true,
  imports: [CommonModule, TranslatePipe, LanguageSwitcherComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <header class="topbar">
      <div class="left"></div>
      <div class="right">
        <button type="button" class="icon-btn" [attr.aria-label]="'common.actions.search' | translate">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <circle cx="11" cy="11" r="8"/>
            <path d="m21 21-4.35-4.35"/>
          </svg>
        </button>
        <button type="button" class="icon-btn" aria-label="Notifications">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9"/>
            <path d="M13.73 21a2 2 0 0 1-3.46 0"/>
          </svg>
          <span class="dot"></span>
        </button>
        <div class="divider"></div>
        <app-language-switcher></app-language-switcher>
        <div class="divider"></div>
        <div class="user-menu">
          <div class="avatar">A</div>
          <button type="button" class="logout" (click)="onLogout()" [title]="'topbar.logout' | translate">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/>
              <polyline points="16 17 21 12 16 7"/>
              <line x1="21" y1="12" x2="9" y2="12"/>
            </svg>
          </button>
        </div>
      </div>
    </header>
  `,
  styles: [`
    .topbar {
      display: flex; align-items: center; justify-content: space-between;
      height: 60px; padding: 0 24px; background: white;
      border-bottom: 1px solid #e5e7eb;
      position: sticky; top: 0; z-index: 50;
    }
    .left { flex: 1; }
    .right { display: flex; align-items: center; gap: 8px; }
    .icon-btn {
      position: relative; width: 36px; height: 36px;
      display: inline-flex; align-items: center; justify-content: center;
      background: transparent; border: none; border-radius: 8px;
      color: #6b7280; cursor: pointer; transition: all 0.15s;
    }
    .icon-btn:hover { background: #f3f4f6; color: #111827; }
    .icon-btn .dot {
      position: absolute; top: 8px; right: 8px;
      width: 7px; height: 7px; border-radius: 50%;
      background: #ef4444; border: 2px solid white;
    }
    .divider { width: 1px; height: 24px; background: #e5e7eb; margin: 0 4px; }
    .user-menu { display: flex; align-items: center; gap: 8px; }
    .avatar {
      width: 34px; height: 34px; border-radius: 50%;
      background: linear-gradient(135deg, #6366f1, #8b5cf6);
      color: white; display: flex; align-items: center; justify-content: center;
      font-weight: 700; font-size: 13px;
    }
    .logout {
      width: 34px; height: 34px;
      display: inline-flex; align-items: center; justify-content: center;
      background: transparent; border: none; border-radius: 8px;
      color: #6b7280; cursor: pointer; transition: all 0.15s;
    }
    .logout:hover { background: #fee2e2; color: #dc2626; }
  `]
})
export class TopbarComponent {
  private readonly store = inject(Store);
  onLogout(): void { this.store.dispatch(AuthActions.logout()); }
}