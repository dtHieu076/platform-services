import { TranslocoModule } from '@jsverse/transloco';
import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Store } from '@ngrx/store';
import { ConsumerActions } from '../store/consumers.actions';
import { consumersFeature } from '../store/consumers.reducer';
import { TenantActions } from '../../tenants/store/tenants.actions';
import { tenantsFeature } from '../../tenants/store/tenants.reducer';

@Component({
  selector: 'app-consumers',
  standalone: true,
  imports: [CommonModule, FormsModule, TranslocoModule],
  templateUrl: './consumers.component.html'
})
export class ConsumersComponent implements OnInit {
  private store = inject(Store);

  consumers$ = this.store.select(consumersFeature.selectConsumers);
  status$ = this.store.select(consumersFeature.selectStatus);
  error$ = this.store.select(consumersFeature.selectError);

  tenants$ = this.store.select(tenantsFeature.selectTenants);

  // UI state
  isRegisterModalOpen = signal(false);

  // Form Model
  tenantId = '';
  requestRateLimit = 120;
  maxConcurrent = 5;
  maxDaily = 5000;

  ngOnInit(): void {
    this.store.dispatch(ConsumerActions.loadConsumers());
    this.store.dispatch(TenantActions.loadTenants());
  }

  openRegister(): void {
    this.tenantId = '';
    this.isRegisterModalOpen.set(true);
  }

  closeRegister(): void {
    this.isRegisterModalOpen.set(false);
  }

  submitRegister(): void {
    if (this.tenantId) {
      this.store.dispatch(ConsumerActions.registerConsumer({
        payload: {
          tenantId: this.tenantId,
          requestRateLimitPerMin: this.requestRateLimit,
          maxConcurrentJobs: this.maxConcurrent,
          maxJobsPerDay: this.maxDaily
        }
      }));
      this.closeRegister();
    }
  }

  onRegenerateKey(id: string): void {
    this.store.dispatch(ConsumerActions.regenerateKey({ id }));
  }
}

