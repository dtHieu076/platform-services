// breadcrumb.component.ts
import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { Store } from '@ngrx/store';
import { NgIconComponent, provideIcons } from '@ng-icons/core';
import {
  heroDocument,
  heroHome,
  heroShieldCheck,
  heroDocumentText,
  heroComputerDesktop,
  heroExclamationTriangle,
  heroKey,
  heroClipboardDocumentList
} from '@ng-icons/heroicons/outline';
import { selectBreadcrumb } from '../tab-history/store/tab-history.selectors';

@Component({
  selector: 'um-breadcrumb',
  standalone: true,
  imports: [CommonModule, NgIconComponent, RouterLink],
  templateUrl: './breadcrumb.component.html',
  providers: [
    // Register all potential dynamic icons used in menus/breadcrumbs
    provideIcons({
      heroDocument,
      heroHome,
      heroShieldCheck,
      heroDocumentText,
      heroComputerDesktop,
      heroExclamationTriangle,
      heroKey,
      heroClipboardDocumentList
    })
  ]
})
export class BreadcrumbComponent {
  private store = inject(Store);
  public breadcrumb = this.store.selectSignal(selectBreadcrumb);
}