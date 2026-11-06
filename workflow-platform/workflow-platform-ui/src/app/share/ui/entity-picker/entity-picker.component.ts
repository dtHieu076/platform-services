import {
  Component, ChangeDetectionStrategy, input, model,
  signal, computed, HostListener, ElementRef, inject
} from "@angular/core";
import { CommonModule } from "@angular/common";
import { FormsModule } from "@angular/forms";
import { TranslatePipe } from "@ngx-translate/core";

@Component({
  selector: 'app-entity-picker',
  standalone: true,
  imports: [CommonModule, FormsModule, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="picker" [class.open]="isOpen()">
      <button type="button" class="trigger" (click)="toggle()">
        <span class="label" [class.placeholder]="!selectedItem()">
          {{ selectedItem() ? labelFn()(selectedItem()!) : placeholder() || ('common.picker.placeholder' | translate) }}
        </span>
        <span class="arrow">{{ isOpen() ? 'â–´' : 'â–¾' }}</span>
      </button>
      @if (isOpen()) {
        <div class="dropdown">
          <input
            type="text"
            class="search"
            [placeholder]="'common.actions.search' | translate"
            [ngModel]="searchTerm()"
            (ngModelChange)="searchTerm.set($event)"
            (click)="$event.stopPropagation()"
            autofocus />
          @if (filteredItems().length === 0) {
            <div class="no-result">{{ 'common.picker.noResult' | translate }}</div>
          } @else {
            <ul class="options">
              @for (item of filteredItems(); track valueFn()(item)) {
                <li class="option" [class.selected]="valueFn()(item) === value()" (click)="select(item)">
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
      }
      .picker {
        position: relative;
      }
      .trigger {
        display: flex;
        align-items: center;
        justify-content: space-between;
        width: 100%;
        padding: 10px 12px;
        border: 1px solid #d1d5db;
        border-radius: 8px;
        background: white;
        cursor: pointer;
        font-size: 14px;
        transition: border-color 0.2s;
      }
      .trigger:hover {
        border-color: #9ca3af;
      }
      .picker.open .trigger {
        border-color: #4f46e5;
        box-shadow: 0 0 0 3px rgba(79, 70, 229, 0.1);
      }
      .label {
        color: #111827;
        text-align: left;
        flex: 1;
        white-space: nowrap;
        overflow: hidden;
        text-overflow: ellipsis;
      }
      .label.placeholder {
        color: #9ca3af;
      }
      .arrow {
        color: #6b7280;
        margin-left: 8px;
        font-size: 12px;
      }
      .dropdown {
        position: absolute;
        top: calc(100% + 4px);
        left: 0;
        right: 0;
        background: white;
        border: 1px solid #e5e7eb;
        border-radius: 8px;
        box-shadow: 0 10px 15px -3px rgba(0, 0, 0, 0.1);
        z-index: 100;
        max-height: 280px;
        overflow: hidden;
        display: flex;
        flex-direction: column;
      }
      .search {
        width: 100%;
        padding: 10px 12px;
        border: none;
        border-bottom: 1px solid #e5e7eb;
        font-size: 14px;
        outline: none;
        box-sizing: border-box;
      }
      .options {
        list-style: none;
        margin: 0;
        padding: 4px;
        overflow-y: auto;
      }
      .option {
        padding: 8px 12px;
        border-radius: 6px;
        cursor: pointer;
        font-size: 14px;
        transition: background 0.15s;
      }
      .option:hover {
        background: #f3f4f6;
      }
      .option.selected {
        background: #eef2ff;
        color: #4338ca;
        font-weight: 600;
      }
      .no-result {
        padding: 16px;
        text-align: center;
        color: #9ca3af;
        font-size: 13px;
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