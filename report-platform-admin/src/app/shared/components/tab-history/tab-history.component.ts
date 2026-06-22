import { Component, ElementRef, HostListener, inject, viewChild, effect } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router } from '@angular/router';
import { Store } from '@ngrx/store';
import { NgIconComponent, provideIcons } from '@ng-icons/core';
import { 
  heroChevronLeft, 
  heroChevronRight, 
  heroXMark, 
  heroBookmark, 
  heroQueueList, 
  heroTrash 
} from '@ng-icons/heroicons/outline';

import { selectActiveTabId, selectAllTabs } from './store/tab-history.selectors';
import { TabHistoryActions } from './store/tab-history.actions';

@Component({
  selector: 'um-tab-history',
  standalone: true,
  imports: [CommonModule, NgIconComponent],
  templateUrl: './tab-history.component.html',
  styleUrls: ['./tab-history.component.css'],
  providers: [
    provideIcons({
      heroChevronLeft,
      heroChevronRight,
      heroXMark,
      heroBookmark,
      heroQueueList,
      heroTrash
    })
  ]
})
export class TabHistoryComponent {
  private store = inject(Store);
  private router = inject(Router);
  private tabContainer = viewChild<ElementRef<HTMLDivElement>>('tabContainer');

  public tabs = this.store.selectSignal(selectAllTabs);
  public activeTabId = this.store.selectSignal(selectActiveTabId);

  contextMenu = { isOpen: false, x: 0, y: 0, targetTabId: '' };
  showLeftIndicator = false;
  showRightIndicator = false;

  constructor() {
    effect(() => {
      const activeId = this.activeTabId();
      const tabList = this.tabs();

      if (tabList.length > 0) {
        setTimeout(() => {
          this.scrollToActiveTab(activeId);
          this.checkScroll();
        }, 150);
      }
    });
  }

  private scrollToActiveTab(activeId: string | null): void {
    const container = this.tabContainer()?.nativeElement;
    if (!container || !activeId) return;

    const activeTabElement = container.querySelector(`[data-tab-id="${activeId}"]`) as HTMLElement;
    if (activeTabElement) {
      activeTabElement.scrollIntoView({
        behavior: 'smooth',
        block: 'nearest',
        inline: 'nearest'
      });
    }
  }

  checkScroll() {
    const container = this.tabContainer()?.nativeElement;
    if (!container) return;

    const { scrollLeft, scrollWidth, clientWidth } = container;
    this.showLeftIndicator = scrollLeft > 2;
    this.showRightIndicator = scrollWidth > clientWidth && (scrollLeft + clientWidth < scrollWidth - 2);
  }

  scrollTabs(direction: 'left' | 'right') {
    const container = this.tabContainer()?.nativeElement;
    if (container) {
      const scrollAmount = direction === 'left' ? -200 : 200;
      container.scrollBy({ left: scrollAmount, behavior: 'smooth' });
    }
  }

  selectTab(tabId: string): void {
    this.router.navigateByUrl(tabId);
  }

  @HostListener('wheel', ['$event'])
  onWheelScroll(event: WheelEvent) {
    const container = this.tabContainer()?.nativeElement;
    if (container) {
      event.preventDefault();
      container.scrollLeft += event.deltaY;
      this.checkScroll();
    }
  }

  @HostListener('window:resize')
  onResize() {
    this.checkScroll();
  }

  openContextMenu(event: MouseEvent, tabId: string) {
    event.preventDefault();
    event.stopPropagation();
    this.contextMenu = { isOpen: true, x: event.clientX, y: event.clientY, targetTabId: tabId };
  }

  @HostListener('document:click')
  closeContextMenu() {
    this.contextMenu.isOpen = false;
  }

  pinTab(): void {
    this.store.dispatch(TabHistoryActions.togglePinTab({ tabId: this.contextMenu.targetTabId }));
  }

  closeTabDirect(tabId: string, event: MouseEvent): void {
    event.stopPropagation();
    this.store.dispatch(TabHistoryActions.closeTab({ tabId }));
  }

  closeTabFromMenu(): void {
    this.store.dispatch(TabHistoryActions.closeTab({ tabId: this.contextMenu.targetTabId }));
  }

  closeOthers(): void {
    this.store.dispatch(TabHistoryActions.closeOtherTabs({ activeTabId: this.contextMenu.targetTabId }));
  }

  closeAll(): void {
    this.store.dispatch(TabHistoryActions.clearAllTabs());
  }
}
