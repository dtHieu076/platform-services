import { Component, inject } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { CommonModule } from '@angular/common';
import { SidebarComponent } from './shared/components/sidebar/sidebar.component';
import { TabHistoryComponent } from './shared/components/tab-history/tab-history.component';
import { BreadcrumbComponent } from './shared/components/breadcrumb/breadcrumb.component';
import { TranslocoService, TranslocoModule } from '@jsverse/transloco';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [
    CommonModule,
    RouterOutlet, 
    SidebarComponent, 
    TabHistoryComponent, 
    BreadcrumbComponent,
    TranslocoModule
  ],
  templateUrl: './app.component.html',
})
export class AppComponent { 
  private transloco = inject(TranslocoService);

  constructor() {
    // KhÃ´i phá»¥c tÃ¹y chá»n ngÃ´n ngá»¯ lÆ°u trong mÃ¡y
    const savedLang = localStorage.getItem('lang');
    if (savedLang) {
      this.transloco.setActiveLang(savedLang);
    }
  }

  get currentLang(): string {
    return this.transloco.getActiveLang();
  }

  changeLang(lang: string): void {
    this.transloco.setActiveLang(lang);
    localStorage.setItem('lang', lang);
  }
}
