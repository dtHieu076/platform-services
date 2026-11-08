import { Component, ChangeDetectionStrategy, inject, signal, HostListener, ElementRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { TranslatePipe } from '@ngx-translate/core';
import { LanguageService, SupportedLang } from '../../../core/i18n/language.service';

interface LangOption {
  code: SupportedLang;
  labelKey: string;
  colorFrom: string;
  colorTo: string;
}

@Component({
  selector: 'app-language-switcher',
  standalone: true,
  imports: [CommonModule, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="lang-switcher" [class.open]="isOpen()">
      <button
        type="button"
        class="lang-switcher__trigger"
        (click)="onTriggerClick($event)"
        [attr.aria-expanded]="isOpen()"
        [attr.aria-label]="currentOption().labelKey | translate">
        <span
          class="lang-switcher__badge"
          [style.background]="
            'linear-gradient(135deg, ' + currentOption().colorFrom + ', ' + currentOption().colorTo + ')'
          ">
          {{ currentOption().code.toUpperCase() }}
        </span>
        <svg
          class="lang-switcher__arrow"
          width="12"
          height="12"
          viewBox="0 0 24 24"
          fill="none"
          stroke="currentColor"
          stroke-width="2.5"
          aria-hidden="true">
          <path stroke-linecap="round" stroke-linejoin="round" d="M19 9l-7 7-7-7" />
        </svg>
      </button>

      @if (isOpen()) {
        <ul class="lang-switcher__menu" role="menu" (click)="$event.stopPropagation()">
          @for (opt of options; track opt.code) {
            <li
              class="lang-switcher__item"
              role="menuitem"
              [class.active]="opt.code === langService.currentLang()"
              (click)="select(opt.code)">
              <span
                class="lang-switcher__badge"
                [style.background]="'linear-gradient(135deg, ' + opt.colorFrom + ', ' + opt.colorTo + ')'">
                {{ opt.code.toUpperCase() }}
              </span>
              <span class="lang-switcher__label">{{ opt.labelKey | translate }}</span>
              @if (opt.code === langService.currentLang()) {
                <svg
                  class="lang-switcher__check"
                  width="14"
                  height="14"
                  viewBox="0 0 24 24"
                  fill="none"
                  stroke="currentColor"
                  stroke-width="3"
                  aria-hidden="true">
                  <path stroke-linecap="round" stroke-linejoin="round" d="M5 13l4 4L19 7" />
                </svg>
              }
            </li>
          }
        </ul>
      }
    </div>
  `,
  styles: [
    `
      :host {
        display: inline-block;
        position: relative;
        --ink: #15243b;
        --ink-strong: #14284b;
        --muted: #637083;
        --line: #dce2e9;
        --line-soft: #e9edf2;
        --surface: #ffffff;
        --surface-soft: #f8fafc;
        --surface-hover: #f3f5f8;
        --accent-ink: #b6430e;
        --font-sans: 'Be Vietnam Pro', sans-serif;
      }
      *,
      *::before,
      *::after {
        box-sizing: border-box;
      }

      .lang-switcher {
        position: relative;
        font-family: var(--font-sans);
      }

      .lang-switcher__trigger {
        display: inline-flex;
        align-items: center;
        gap: 8px;
        padding: 4px 10px 4px 4px;
        background: var(--surface);
        border: 1px solid var(--line);
        border-radius: 7px;
        cursor: pointer;
        font: inherit;
        transition: all 150ms cubic-bezier(0.16, 1, 0.3, 1);
      }
      .lang-switcher__trigger:hover {
        border-color: #a8b4c4;
        background: var(--surface-soft);
      }
      .lang-switcher.open .lang-switcher__trigger {
        border-color: #334b6b;
        box-shadow: 0 0 0 3px rgba(51, 75, 107, 0.1);
      }

      .lang-switcher__badge {
        display: inline-flex;
        align-items: center;
        justify-content: center;
        min-width: 26px;
        height: 22px;
        padding: 0 6px;
        border-radius: 4px;
        color: #fff;
        font-size: 10px;
        font-weight: 600;
        letter-spacing: 0.03em;
      }

      .lang-switcher__arrow {
        color: var(--muted);
        transition: transform 150ms ease;
        flex-shrink: 0;
      }
      .lang-switcher.open .lang-switcher__arrow {
        transform: rotate(180deg);
        color: var(--ink-strong);
      }

      .lang-switcher__menu {
        position: absolute;
        top: calc(100% + 6px);
        right: 0;
        z-index: 200;
        list-style: none;
        margin: 0;
        padding: 4px;
        background: var(--surface);
        border: 1px solid var(--line);
        border-radius: 7px;
        box-shadow: 0 12px 32px rgba(21, 36, 59, 0.08);
        min-width: 180px;
        animation: lang-in 150ms cubic-bezier(0.16, 1, 0.3, 1);
      }

      @keyframes lang-in {
        from {
          opacity: 0;
          transform: translateY(-4px);
        }
        to {
          opacity: 1;
          transform: translateY(0);
        }
      }

      .lang-switcher__item {
        display: flex;
        align-items: center;
        gap: 10px;
        padding: 8px 10px 8px 8px;
        border-radius: 4px;
        cursor: pointer;
        font-size: 13px;
        color: var(--ink);
        transition: background 120ms ease;
      }
      .lang-switcher__item:hover {
        background: var(--surface-hover);
      }
      .lang-switcher__item.active {
        background: var(--surface-hover);
        color: var(--ink-strong);
        font-weight: 600;
      }

      .lang-switcher__label {
        flex: 1;
      }
      .lang-switcher__check {
        color: var(--accent-ink);
        flex-shrink: 0;
      }
    `,
  ],
})
export class LanguageSwitcherComponent {
  private readonly elementRef = inject(ElementRef);
  readonly langService = inject(LanguageService);

  protected readonly isOpen = signal(false);
  protected readonly options: LangOption[] = [
    { code: 'vi', labelKey: 'common.language.vi', colorFrom: '#ef4444', colorTo: '#dc2626' },
    { code: 'en', labelKey: 'common.language.en', colorFrom: '#3b82f6', colorTo: '#1e40af' },
  ];

  protected currentOption(): LangOption {
    const current = this.langService.currentLang();
    return this.options.find((o) => o.code === current) ?? this.options[0];
  }

  onTriggerClick(event: MouseEvent): void {
    event.stopPropagation();
    this.isOpen.update((v) => !v);
  }

  select(code: SupportedLang): void {
    this.langService.setLang(code);
    this.isOpen.set(false);
  }

  @HostListener('document:click')
  onDocumentClick(): void {
    if (this.isOpen()) this.isOpen.set(false);
  }
}
