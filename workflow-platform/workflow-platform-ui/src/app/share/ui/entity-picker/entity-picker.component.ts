import {
  Component,
  ChangeDetectionStrategy,
  input,
  model,
  signal,
  computed,
  HostListener,
  ElementRef,
  inject,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';

@Component({
  selector: 'app-entity-picker',
  standalone: true,
  imports: [CommonModule, FormsModule, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="picker" [class.open]="isOpen()">
      <button type="button" class="picker__trigger" (click)="toggle()">
        <span class="picker__label" [class.placeholder]="!selectedItem()">
          {{ selectedItem() ? labelFn()(selectedItem()!) : placeholder() || ('common.picker.placeholder' | translate) }}
        </span>
        <span class="picker__arrow" aria-hidden="true">{{ isOpen() ? '▴' : '▾' }}</span>
      </button>

      @if (isOpen()) {
        <div class="picker__dropdown">
          <input
            type="text"
            class="picker__search"
            [placeholder]="'common.actions.search' | translate"
            [ngModel]="searchTerm()"
            (ngModelChange)="searchTerm.set($event)"
            (click)="$event.stopPropagation()"
            autofocus />

          @if (filteredItems().length === 0) {
            <div class="picker__empty">{{ 'common.picker.noResult' | translate }}</div>
          } @else {
            <ul class="picker__options">
              @for (item of filteredItems(); track valueFn()(item)) {
                <li class="picker__option" [class.selected]="valueFn()(item) === value()" (click)="select(item)">
                  {{ labelFn()(item) }}
                </li>
              }
            </ul>
          }
        </div>
      }
    </div>
  `,
  styles: [
    `
      :host {
        display: block;
        position: relative;
        --ink: #15243b;
        --ink-strong: #14284b;
        --muted: #637083;
        --line: #dce2e9;
        --line-soft: #e9edf2;
        --surface: #ffffff;
        --surface-soft: #f8fafc;
        --surface-hover: #f3f5f8;
        --font-sans: 'Be Vietnam Pro', sans-serif;
      }
      *,
      *::before,
      *::after {
        box-sizing: border-box;
      }

      .picker {
        position: relative;
        font-family: var(--font-sans);
      }

      .picker__trigger {
        display: flex;
        align-items: center;
        justify-content: space-between;
        width: 100%;
        height: 40px;
        padding: 0 12px;
        border: 1px solid var(--line);
        border-radius: 7px;
        background: var(--surface);
        color: var(--ink);
        font: 400 13px/1.7 var(--font-sans);
        cursor: pointer;
        transition: all 150ms cubic-bezier(0.16, 1, 0.3, 1);
        outline: none;
      }
      .picker__trigger:hover {
        border-color: #a8b4c4;
      }
      .picker.open .picker__trigger {
        border-color: #334b6b;
        box-shadow: 0 0 0 3px rgba(51, 75, 107, 0.1);
      }

      .picker__label {
        flex: 1;
        text-align: left;
        white-space: nowrap;
        overflow: hidden;
        text-overflow: ellipsis;
        color: var(--ink);
      }
      .picker__label.placeholder {
        color: #7b8798;
      }

      .picker__arrow {
        color: var(--muted);
        margin-left: 8px;
        font-size: 11px;
        flex-shrink: 0;
      }

      .picker__dropdown {
        position: absolute;
        top: calc(100% + 4px);
        left: 0;
        right: 0;
        background: var(--surface);
        border: 1px solid var(--line);
        border-radius: 7px;
        box-shadow: 0 12px 32px rgba(21, 36, 59, 0.08);
        z-index: 100;
        max-height: 280px;
        overflow: hidden;
        display: flex;
        flex-direction: column;
      }

      .picker__search {
        width: 100%;
        height: 38px;
        padding: 0 12px;
        border: 0;
        border-bottom: 1px solid var(--line-soft);
        background: var(--surface);
        color: var(--ink);
        font: inherit;
        font-size: 13px;
        outline: none;
        box-sizing: border-box;
      }
      .picker__search::placeholder {
        color: #7b8798;
        opacity: 1;
      }

      .picker__options {
        list-style: none;
        margin: 0;
        padding: 4px;
        overflow-y: auto;
      }

      .picker__option {
        padding: 8px 10px;
        border-radius: 4px;
        cursor: pointer;
        font-size: 13px;
        color: var(--ink);
        transition: background 120ms ease;
      }
      .picker__option:hover {
        background: var(--surface-hover);
      }
      .picker__option.selected {
        background: var(--surface-hover);
        color: var(--ink-strong);
        font-weight: 600;
      }

      .picker__empty {
        padding: 16px;
        text-align: center;
        color: var(--muted);
        font-size: 12px;
      }
    `,
  ],
})
export class EntityPickerComponent<T = any> {
  private readonly elementRef = inject(ElementRef);

  readonly items = input<readonly T[]>([]);
  readonly labelFn = input<(item: T) => string>((item: any) =>
    String(item?.displayName ?? item?.name ?? item?.id ?? item),
  );
  readonly valueFn = input<(item: T) => any>((item: any) => item?.id ?? item);
  readonly placeholder = input<string>('');
  readonly value = model<any>(null);

  protected readonly isOpen = signal(false);
  protected readonly searchTerm = signal('');

  protected readonly selectedItem = computed<T | null>(() => {
    const val = this.value();
    if (val === null || val === undefined) return null;
    return this.items().find((item) => this.valueFn()(item) === val) ?? null;
  });

  protected readonly filteredItems = computed<readonly T[]>(() => {
    const term = this.searchTerm().trim().toLowerCase();
    if (!term) return this.items();
    return this.items().filter((item) => this.labelFn()(item).toLowerCase().includes(term));
  });

  toggle(): void {
    this.isOpen.update((v) => !v);
    if (!this.isOpen()) this.searchTerm.set('');
  }

  select(item: T): void {
    this.value.set(this.valueFn()(item));
    this.isOpen.set(false);
    this.searchTerm.set('');
  }

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    if (!this.elementRef.nativeElement.contains(event.target as Node)) {
      this.isOpen.set(false);
    }
  }
}