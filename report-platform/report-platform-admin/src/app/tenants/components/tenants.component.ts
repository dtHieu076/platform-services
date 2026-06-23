import { TranslocoModule } from '@jsverse/transloco';
import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Store } from '@ngrx/store';
import { TenantActions } from '../store/tenants.actions';
import { tenantsFeature } from '../store/tenants.reducer';

@Component({
  selector: 'app-tenants',
  standalone: true,
  imports: [CommonModule, FormsModule, TranslocoModule],
  templateUrl: './tenants.component.html'
})
export class TenantsComponent implements OnInit {
  private store = inject(Store);

  tenants$ = this.store.select(tenantsFeature.selectTenants);
  status$ = this.store.select(tenantsFeature.selectStatus);
  error$ = this.store.select(tenantsFeature.selectError);

  // Modal Reactive State Signals
  isCreateModalOpen = signal(false);
  isSuspendModalOpen = signal(false);

  // Form Fields
  newTenantCode = '';
  newTenantName = '';
  newTenantDesc = '';

  suspendTenantId = '';
  suspendReason = '';

  ngOnInit(): void {
    this.store.dispatch(TenantActions.loadTenants());
  }

  openCreateModal(): void {
    this.newTenantCode = '';
    this.newTenantName = '';
    this.newTenantDesc = '';
    this.isCreateModalOpen.set(true);
  }

  closeCreateModal(): void {
    this.isCreateModalOpen.set(false);
  }

  submitCreate(): void {
    if (this.newTenantCode.trim() && this.newTenantName.trim()) {
      this.store.dispatch(TenantActions.createTenant({
        tenantCode: this.newTenantCode.trim(),
        name: this.newTenantName.trim(),
        description: this.newTenantDesc.trim()
      }));
      this.closeCreateModal();
    }
  }

  openSuspendModal(tenantId: string): void {
    this.suspendTenantId = tenantId;
    this.suspendReason = '';
    this.isSuspendModalOpen.set(true);
  }

  closeSuspendModal(): void {
    this.isSuspendModalOpen.set(false);
  }

  submitSuspend(): void {
    if (this.suspendTenantId && this.suspendReason.trim()) {
      this.store.dispatch(TenantActions.updateStatus({
        tenantId: this.suspendTenantId,
        status: 'SUSPENDED',
        reason: this.suspendReason.trim()
      }));
      this.closeSuspendModal();
    }
  }
}

