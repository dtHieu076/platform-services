import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  HostListener,
  computed,
  effect,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router } from '@angular/router';
import { Store } from '@ngrx/store';
import { TranslatePipe } from '@ngx-translate/core';

import { APP_ICONS } from '../../../icon/icons.token';
import { ClickOutsideDirective } from '../../../directives/click-outside.directive';
import { TabHistoryActions } from '../store/tab-history.action';
import { selectActiveTabId, selectTabs } from '../store/tab-history.reducer';
import { TabItem } from '../types/tab-history.interface';

interface ContextMenuState {
  readonly open: boolean;
  readonly x: number;
  readonly y: number;
  readonly targetTabId: string | null;
}

const MENU_WIDTH = 200;
const MENU_HEIGHT = 190; // ước lượng để clamp
const MENU_PADDING = 8;

@Component({
  selector: 'app-tab-history',
  standalone: true,
  imports: [CommonModule, TranslatePipe, ClickOutsideDirective],
  templateUrl: './tab-history.component.html',
  styleUrl: './tab-history.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class TabHistoryComponent {
  private readonly store = inject(Store);
  private readonly router = inject(Router);
  private readonly icons = inject(APP_ICONS);

  private readonly scrollContainer = viewChild<ElementRef<HTMLDivElement>>('scrollContainer');

  protected readonly tabs = this.store.selectSignal(selectTabs);
  protected readonly activeTabId = this.store.selectSignal(selectActiveTabId);

  protected readonly hasLeftArrow = signal(false);
  protected readonly hasRightArrow = signal(false);

  protected readonly contextMenu = signal<ContextMenuState>({
    open: false,
    x: 0,
    y: 0,
    targetTabId: null,
  });

  protected readonly menuTargetTab = computed<TabItem | null>(() => {
    const { targetTabId } = this.contextMenu();
    if (!targetTabId) return null;
    return this.tabs().find((t) => t.id === targetTabId) ?? null;
  });

  constructor() {
    effect(() => {
      const activeId = this.activeTabId();
      if (!activeId) return;

      queueMicrotask(() => {
        requestAnimationFrame(() => {
          const container = this.scrollContainer()?.nativeElement;
          if (!container) return;

          const target = Array.from(container.querySelectorAll<HTMLElement>('[data-tab-id]')).find(
            (el) => el.dataset['tabId'] === activeId,
          );

          if (target) {
            target.scrollIntoView({
              behavior: 'smooth',
              block: 'nearest',
              inline: 'nearest',
            });
          }

          this.refreshArrows();
        });
      });
    });
  }

  protected iconPath(name?: string): string {
    if (!name) return '';
    return this.icons[name] ?? '';
  }

  protected isActive(tab: TabItem): boolean {
    return tab.id === this.activeTabId();
  }

  // ── Tab actions ─────────────────────────────────────────────
  protected selectTab(tab: TabItem): void {
    if (tab.id === this.activeTabId()) return;
    void this.router.navigateByUrl(tab.id);
  }

  protected closeTab(tabId: string, event: MouseEvent): void {
    event.stopPropagation();
    this.store.dispatch(TabHistoryActions.closeTab({ tabId }));
  }

  // ── Context menu: mở từ right-click HOẶC nút ⋯ ──────────────
  /**
   * Dùng chung cho cả right-click và click nút ⋯.
   * - `event` sẽ có clientX/clientY thật khi right-click,
   *   còn khi click nút ⋯ thì toạ độ của nút cũng hợp lý.
   */
  protected openContextMenu(event: MouseEvent, tab: TabItem): void {
    event.preventDefault();
    event.stopPropagation();

    // Clamp để menu không tràn viewport
    const x = Math.min(event.clientX, window.innerWidth - MENU_WIDTH - MENU_PADDING);
    const y = Math.min(event.clientY, window.innerHeight - MENU_HEIGHT - MENU_PADDING);

    this.contextMenu.set({
      open: true,
      x: Math.max(MENU_PADDING, x),
      y: Math.max(MENU_PADDING, y),
      targetTabId: tab.id,
    });
  }

  protected closeContextMenu(): void {
    if (this.contextMenu().open) {
      this.contextMenu.set({ open: false, x: 0, y: 0, targetTabId: null });
    }
  }

  // ── Menu actions ────────────────────────────────────────────
  protected pinTab(): void {
    const id = this.contextMenu().targetTabId;
    if (id) this.store.dispatch(TabHistoryActions.togglePinTab({ tabId: id }));
    this.closeContextMenu();
  }

  protected closeTabFromMenu(): void {
    const id = this.contextMenu().targetTabId;
    if (id) this.store.dispatch(TabHistoryActions.closeTab({ tabId: id }));
    this.closeContextMenu();
  }

  protected closeOtherTabs(): void {
    const id = this.contextMenu().targetTabId;
    if (id) this.store.dispatch(TabHistoryActions.closeOtherTabs({ keepTabId: id }));
    this.closeContextMenu();
  }

  protected closeAllTabs(): void {
    this.store.dispatch(TabHistoryActions.closeAllTabs());
    this.closeContextMenu();
  }

  // ── Scroll ──────────────────────────────────────────────────
  protected onWheel(event: WheelEvent): void {
    const el = this.scrollContainer()?.nativeElement;
    if (!el) return;
    event.preventDefault();
    el.scrollLeft += event.deltaY;
    this.refreshArrows();
  }

  protected scroll(direction: 'left' | 'right'): void {
    const el = this.scrollContainer()?.nativeElement;
    if (!el) return;
    el.scrollBy({ left: direction === 'left' ? -200 : 200, behavior: 'smooth' });
  }

  protected onScroll(): void {
    this.refreshArrows();
  }

  @HostListener('window:resize')
  protected onResize(): void {
    this.refreshArrows();
  }

  private refreshArrows(): void {
    const el = this.scrollContainer()?.nativeElement;
    if (!el) {
      this.hasLeftArrow.set(false);
      this.hasRightArrow.set(false);
      return;
    }
    const { scrollLeft, scrollWidth, clientWidth } = el;
    this.hasLeftArrow.set(scrollLeft > 2);
    this.hasRightArrow.set(scrollWidth > clientWidth && scrollLeft + clientWidth < scrollWidth - 2);
  }

  /**
   * Chuột phải vào vùng trống của thanh tab → mở menu cho tab đang active.
   * Nếu không có tab active → bỏ qua, để browser xử lý mặc định.
   */
  protected onEmptyAreaContextMenu(event: MouseEvent): void {
    // Nếu event xuất phát từ bên trong một .tab-item → để handler của tab xử lý
    const target = event.target as HTMLElement | null;
    if (target?.closest('.tab-item')) {
      return;
    }

    const activeId = this.activeTabId();
    if (!activeId) return;

    const activeTab = this.tabs().find((t) => t.id === activeId);
    if (!activeTab) return;

    this.openContextMenu(event, activeTab);
  }
}
