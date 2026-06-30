import { TranslocoModule } from '@jsverse/transloco';
import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Store } from '@ngrx/store';
import { TenantActions } from '../store/tenants.actions';
import { tenantsFeature } from '../store/tenants.reducer';
import { TenantsService } from '../services/tenants.service';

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
  isActivateModalOpen = signal(false);

  // S3 Buckets Management signals
  isBucketModalOpen = signal(false);
  availableBuckets = signal<string[]>([]);
  newBucketName = '';
  private tenantsService = inject(TenantsService);

  // Form Fields & Cache IDs
  newTenantCode = '';
  newTenantName = '';
  newTenantDesc = '';
  suspendTenantId = '';
  suspendReason = '';
  activateTenantId = '';
  requestRateLimit = 120;
  maxConcurrent = 20;
  maxDaily = 5000;
  newS3Bucket = '';

  ngOnInit(): void {
    this.store.dispatch(TenantActions.loadTenants());
  }

  openCreateModal(): void {
    this.newTenantCode = '';
    this.newTenantName = '';
    this.newTenantDesc = '';
    this.requestRateLimit = 120;
    this.maxConcurrent = 20;
    this.maxDaily = 5000;
    this.newS3Bucket = '';
    this.loadBucketsList();
    this.isCreateModalOpen.set(true);
  }

  closeCreateModal(): void {
    this.isCreateModalOpen.set(false);
  }

  submitCreate(): void {
    const codePattern = /^[a-z0-9-]+$/;
    const normalizedCode = this.newTenantCode.trim().toLowerCase();

    if (!codePattern.test(normalizedCode)) {
      alert('Mã Tenant Code không hợp lệ! Chỉ cho phép sử dụng chữ cái thường, số và dấu gạch ngang (Regex: ^[a-z0-9-]+$).');
      return;
    }

    if (normalizedCode && this.newTenantName.trim()) {
      this.store.dispatch(TenantActions.createTenant({
        tenantCode: normalizedCode,
        name: this.newTenantName.trim(),
        description: this.newTenantDesc.trim(),
        requestRateLimitPerMin: this.requestRateLimit,
        maxConcurrentJobs: this.maxConcurrent,
        maxJobsPerDay: this.maxDaily,
        s3Bucket: this.newS3Bucket.trim() || undefined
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

  openActivateModal(tenantId: string): void {
    this.activateTenantId = tenantId;
    this.isActivateModalOpen.set(true);
  }

  closeActivateModal(): void {
    this.isActivateModalOpen.set(false);
    this.activateTenantId = '';
  }

  submitActivate(): void {
    if (this.activateTenantId) {
      this.store.dispatch(TenantActions.updateStatus({
        tenantId: this.activateTenantId,
        status: 'ACTIVE'
      }));
      this.closeActivateModal();
    }
  }

  openBucketModal(): void {
    this.newBucketName = '';
    this.loadBucketsList();
    this.isBucketModalOpen.set(true);
  }

  closeBucketModal(): void {
    this.isBucketModalOpen.set(false);
  }

  loadBucketsList(): void {
    this.tenantsService.getAvailableBuckets().subscribe({
      next: (buckets: string[]) => this.availableBuckets.set(buckets || []),
      error: () => this.availableBuckets.set([])
    });
  }

  submitCreateBucket(): void {
    const bucket = this.newBucketName.trim().toLowerCase();
    if (bucket) {
      this.tenantsService.createBucket(bucket).subscribe({
        next: () => {
          this.newBucketName = '';
          this.loadBucketsList();
        },
        error: (err: any) => alert('Lỗi tạo bucket: ' + (err.message || err))
      });
    }
  }

  submitDeleteBucket(bucketName: string): void {
    if (confirm(`Bạn chắc chắn muốn xóa vĩnh viễn S3 Bucket '${bucketName}' chứ?`)) {
      this.tenantsService.deleteBucket(bucketName).subscribe({
        next: () => this.loadBucketsList(),
        error: (err: any) => alert('Lỗi xóa bucket: ' + (err.message || err))
      });
    }
  }
}