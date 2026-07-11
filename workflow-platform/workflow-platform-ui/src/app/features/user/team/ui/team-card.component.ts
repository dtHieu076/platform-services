import { Component, ChangeDetectionStrategy, input, output, signal, HostListener, ElementRef, inject } from "@angular/core";
import { CommonModule } from "@angular/common";
import { RouterLink } from "@angular/router";
import { TranslatePipe } from "@ngx-translate/core";
import { Team } from "../data-access/team.model";
import { DateRelativePipe } from "../../../../share/pipes/date-relative.pipe";

@Component({
  selector: "app-team-card",
  standalone: true,
  imports: [CommonModule, RouterLink, TranslatePipe, DateRelativePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="card">
      <div class="avatar-wrap">
        <div class="avatar" [style.background]="gradient()">
          {{ initial() }}
        </div>
      </div>

      <div class="body">
        <div class="head">
          <a [routerLink]="['/users/teams', team().id]" class="name">
            {{ team().displayName }}
          </a>
          <div class="menu" (click)="$event.stopPropagation()">
            <button type="button" class="menu-btn" (click)="toggleMenu()" aria-label="menu">
              <svg width="18" height="18" viewBox="0 0 24 24" fill="currentColor">
                <circle cx="12" cy="5" r="2"/><circle cx="12" cy="12" r="2"/><circle cx="12" cy="19" r="2"/>
              </svg>
            </button>
            @if (menuOpen()) {
              <div class="menu-dropdown">
                <button type="button" class="menu-item" (click)="edit.emit(team()); menuOpen.set(false)">
                  <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                    <path stroke-linecap="round" stroke-linejoin="round" d="M11 5H6a2 2 0 0 0-2 2v11a2 2 0 0 0 2 2h11a2 2 0 0 0 2-2v-5"/>
                    <path stroke-linecap="round" stroke-linejoin="round" d="M18.5 2.5a2.121 2.121 0 1 1 3 3L12 15l-4 1 1-4 9.5-9.5z"/>
                  </svg>
                  {{ "common.actions.edit" | translate }}
                </button>
                <button type="button" class="menu-item danger" (click)="delete.emit(team()); menuOpen.set(false)">
                  <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                    <polyline stroke-linecap="round" stroke-linejoin="round" points="3 6 5 6 21 6"/>
                    <path stroke-linecap="round" stroke-linejoin="round" d="M19 6l-2 14a2 2 0 0 1-2 2H9a2 2 0 0 1-2-2L5 6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/>
                  </svg>
                  {{ "common.actions.delete" | translate }}
                </button>
              </div>
            }
          </div>
        </div>

        <span class="slug">&#64;{{ team().name }}</span>

        <p class="desc">{{ team().description || "-" }}</p>

        <div class="meta">
          <span class="meta-item">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <rect x="3" y="4" width="18" height="18" rx="2" ry="2"/>
              <line x1="16" y1="2" x2="16" y2="6"/><line x1="8" y1="2" x2="8" y2="6"/><line x1="3" y1="10" x2="21" y2="10"/>
            </svg>
            {{ team().createdAt | dateRelative }}
          </span>
        </div>
      </div>
    </div>
  `,
  styles: [`
    :host { display: block; }
    .card {
      background: white; border: 1px solid #e5e7eb; border-radius: 16px;
      padding: 20px; display: flex; gap: 16px;
      transition: all 0.2s ease;
      position: relative;
    }
    .card:hover {
      border-color: #c7d2fe;
      box-shadow: 0 10px 25px -5px rgba(79,70,229,0.15);
      transform: translateY(-2px);
    }
    .avatar-wrap { flex-shrink: 0; }
    .avatar {
      width: 52px; height: 52px; border-radius: 14px;
      display: flex; align-items: center; justify-content: center;
      color: white; font-weight: 700; font-size: 22px;
      box-shadow: 0 4px 12px rgba(0,0,0,0.15);
      letter-spacing: -0.02em;
    }
    .body { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 4px; }
    .head { display: flex; align-items: flex-start; justify-content: space-between; gap: 8px; }
    .name {
      font-size: 15px; font-weight: 700; color: #111827; text-decoration: none;
      line-height: 1.3; word-break: break-word;
    }
    .name:hover { color: #4f46e5; }
    .slug {
      font-family: "JetBrains Mono", "Fira Code", monospace;
      font-size: 11px; color: #9ca3af; letter-spacing: 0.02em;
    }
    .desc {
      font-size: 13px; color: #6b7280; line-height: 1.5; margin: 4px 0 8px;
      display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical;
      overflow: hidden;
    }
    .meta { display: flex; gap: 12px; margin-top: auto; }
    .meta-item {
      display: inline-flex; align-items: center; gap: 4px;
      font-size: 11px; color: #9ca3af;
    }
    .menu { position: relative; }
    .menu-btn {
      width: 30px; height: 30px; border-radius: 8px; border: none;
      background: transparent; color: #9ca3af; cursor: pointer;
      display: flex; align-items: center; justify-content: center;
      transition: all 0.15s;
    }
    .menu-btn:hover { background: #f3f4f6; color: #374151; }
    .menu-dropdown {
      position: absolute; top: calc(100% + 4px); right: 0; z-index: 10;
      background: white; border: 1px solid #e5e7eb; border-radius: 10px;
      box-shadow: 0 10px 25px -5px rgba(0,0,0,0.15);
      min-width: 160px; padding: 4px;
      animation: fadeIn 0.15s ease;
    }
    @keyframes fadeIn { from { opacity: 0; transform: translateY(-4px); } to { opacity: 1; transform: translateY(0); } }
    .menu-item {
      width: 100%; display: flex; align-items: center; gap: 8px;
      padding: 8px 10px; border: none; background: transparent;
      border-radius: 6px; cursor: pointer; font-size: 13px; color: #374151;
      transition: background 0.1s;
      text-align: left;
    }
    .menu-item:hover { background: #f3f4f6; }
    .menu-item.danger { color: #dc2626; }
    .menu-item.danger:hover { background: #fee2e2; }
  `]
})
export class TeamCardComponent {
  private readonly elementRef = inject(ElementRef);

  readonly team = input.required<Team>();
  readonly edit = output<Team>();
  readonly delete = output<Team>();

  protected readonly menuOpen = signal(false);

  private static readonly GRADIENTS = [
    "linear-gradient(135deg, #6366f1, #8b5cf6)",
    "linear-gradient(135deg, #ec4899, #f43f5e)",
    "linear-gradient(135deg, #10b981, #059669)",
    "linear-gradient(135deg, #f59e0b, #ef4444)",
    "linear-gradient(135deg, #06b6d4, #3b82f6)",
    "linear-gradient(135deg, #a855f7, #d946ef)"
  ];

  protected initial(): string {
    return (this.team().displayName || this.team().name || "?").charAt(0).toUpperCase();
  }
  protected gradient(): string {
    const hash = Array.from(this.team().id).reduce((s, c) => s + c.charCodeAt(0), 0);
    return TeamCardComponent.GRADIENTS[hash % TeamCardComponent.GRADIENTS.length];
  }

  toggleMenu(): void { this.menuOpen.update(v => !v); }

  @HostListener("document:click", ["$event"])
  onDocumentClick(event: MouseEvent): void {
    if (this.menuOpen() && !this.elementRef.nativeElement.contains(event.target as Node)) {
      this.menuOpen.set(false);
    }
  }
}