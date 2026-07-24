import { Component, ChangeDetectionStrategy, inject, signal, HostListener, ElementRef } from "@angular/core";
import { CommonModule } from "@angular/common";
import { TranslatePipe } from "@ngx-translate/core";
import { LanguageService, SupportedLang } from "../../../core/i18n/language.service";

interface LangOption {
  code: SupportedLang;
  labelKey: string;
  colorFrom: string;
  colorTo: string;
}

@Component({
  selector: "app-language-switcher",
  standalone: true,
  imports: [CommonModule, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="lang-switcher" [class.open]="isOpen()">
      <button type="button"
              class="trigger"
              (click)="onTriggerClick($event)"
              [attr.aria-expanded]="isOpen()"
              [attr.aria-label]="currentOption().labelKey | translate">
        <span class="badge"
              [style.background]="'linear-gradient(135deg, ' + currentOption().colorFrom + ', ' + currentOption().colorTo + ')'">
          {{ currentOption().code.toUpperCase() }}
        </span>
        <svg class="arrow" width="12" height="12" viewBox="0 0 24 24"
             fill="none" stroke="currentColor" stroke-width="2.5">
          <path stroke-linecap="round" stroke-linejoin="round" d="M19 9l-7 7-7-7"/>
        </svg>
      </button>
      @if (isOpen()) {
        <ul class="menu" role="menu" (click)="$event.stopPropagation()">
          @for (opt of options; track opt.code) {
            <li class="item"
                role="menuitem"
                [class.active]="opt.code === langService.currentLang()"
                (click)="select(opt.code)">
              <span class="badge"
                    [style.background]="'linear-gradient(135deg, ' + opt.colorFrom + ', ' + opt.colorTo + ')'">
                {{ opt.code.toUpperCase() }}
              </span>
              <span class="label">{{ opt.labelKey | translate }}</span>
              @if (opt.code === langService.currentLang()) {
                <svg class="check" width="16" height="16" viewBox="0 0 24 24"
                     fill="none" stroke="currentColor" stroke-width="3">
                  <path stroke-linecap="round" stroke-linejoin="round" d="M5 13l4 4L19 7"/>
                </svg>
              }
            </li>
          }
        </ul>
      }
    </div>
  `,
  styles: [`
    :host { display: inline-block; position: relative; }
    .lang-switcher { position: relative; }
    .trigger {
      display: inline-flex; align-items: center; gap: 8px;
      padding: 5px 10px 5px 5px; background: white;
      border: 1px solid #e5e7eb; border-radius: 999px;
      cursor: pointer; transition: all 0.15s;
      font-family: inherit;
    }
    .trigger:hover { background: #f9fafb; border-color: #d1d5db; }
    .lang-switcher.open .trigger {
      background: #f9fafb; border-color: #a5b4fc;
      box-shadow: 0 0 0 3px rgba(165, 180, 252, 0.2);
    }
    .badge {
      display: inline-flex; align-items: center; justify-content: center;
      min-width: 28px; height: 22px; padding: 0 6px;
      border-radius: 999px; color: white;
      font-size: 11px; font-weight: 800;
      letter-spacing: 0.05em;
      box-shadow: 0 1px 2px rgba(0,0,0,0.1);
    }
    .arrow { color: #6b7280; transition: transform 0.2s; flex-shrink: 0; }
    .lang-switcher.open .arrow { transform: rotate(180deg); color: #4f46e5; }
    .menu {
      position: absolute; top: calc(100% + 6px); right: 0; z-index: 200;
      list-style: none; margin: 0; padding: 6px;
      background: white; border: 1px solid #e5e7eb; border-radius: 12px;
      box-shadow: 0 10px 25px -5px rgba(0,0,0,0.15);
      min-width: 180px; animation: fadeIn 0.15s ease;
    }
    @keyframes fadeIn {
      from { opacity: 0; transform: translateY(-4px); }
      to { opacity: 1; transform: translateY(0); }
    }
    .item {
      display: flex; align-items: center; gap: 10px;
      padding: 8px 12px 8px 8px; border-radius: 8px; cursor: pointer;
      font-size: 13px; color: #374151; transition: background 0.1s;
    }
    .item:hover { background: #f3f4f6; }
    .item.active { background: #eef2ff; color: #4338ca; font-weight: 600; }
    .item .label { flex: 1; }
    .item .check { color: #4f46e5; flex-shrink: 0; }
  `]
})
export class LanguageSwitcherComponent {
  private readonly elementRef = inject(ElementRef);
  readonly langService = inject(LanguageService);

  protected readonly isOpen = signal(false);
  protected readonly options: LangOption[] = [
    { code: "vi", labelKey: "common.language.vi", colorFrom: "#ef4444", colorTo: "#dc2626" },
    { code: "en", labelKey: "common.language.en", colorFrom: "#3b82f6", colorTo: "#1e40af" }
  ];

  protected currentOption(): LangOption {
    const current = this.langService.currentLang();
    return this.options.find(o => o.code === current) ?? this.options[0];
  }

  onTriggerClick(event: MouseEvent): void {
    event.stopPropagation();
    this.isOpen.update(v => !v);
  }

  select(code: SupportedLang): void {
    this.langService.setLang(code);
    this.isOpen.set(false);
  }

  @HostListener("document:click")
  onDocumentClick(): void {
    if (this.isOpen()) this.isOpen.set(false);
  }
}