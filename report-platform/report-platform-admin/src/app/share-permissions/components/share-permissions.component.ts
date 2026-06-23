import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Store } from '@ngrx/store';
import { SharePermissionsActions } from '../store/share-permissions.actions';
import { sharePermissionsFeature } from '../store/share-permissions.reducer';
import { TenantActions } from '../../tenants/store/tenants.actions';
import { tenantsFeature } from '../../tenants/store/tenants.reducer';

@Component({
  selector: 'app-share-permissions',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './share-permissions.component.html'
})
export class SharePermissionsComponent implements OnInit {
  private store = inject(Store);

  permissions$ = this.store.select(sharePermissionsFeature.selectPermissions);
  status$ = this.store.select(sharePermissionsFeature.selectStatus);
  error$ = this.store.select(sharePermissionsFeature.selectError);

  // Tenants Selector State
  tenants$ = this.store.select(tenantsFeature.selectTenants);

  // Modal Signal State
  isGrantModalOpen = signal(false);

  // Form Fields
  ownerTenantId = '';
  targetTenantId = '';
  reportCode = '';
  expiresAt = '';

  ngOnInit(): void {
    this.store.dispatch(SharePermissionsActions.loadPermissions());
    this.store.dispatch(TenantActions.loadTenants());
  }

  openGrantModal(): void {
    this.ownerTenantId = '';
    this.targetTenantId = '';
    this.reportCode = '';
    this.expiresAt = '';
    this.isGrantModalOpen.set(true);
  }

  closeGrantModal(): void {
    this.isGrantModalOpen.set(false);
  }

  submitGrant(): void {
    if (this.ownerTenantId && this.targetTenantId && this.reportCode.trim()) {
      this.store.dispatch(SharePermissionsActions.grantPermission({
        ownerTenantId: this.ownerTenantId,
        targetTenantId: this.targetTenantId,
        reportCode: this.reportCode.trim().toUpperCase(),
        expiresAt: this.expiresAt ? new Date(this.expiresAt).toISOString() : undefined
      }));
      this.closeGrantModal();
    }
  }
}
