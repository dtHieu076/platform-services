import { TranslocoModule } from '@jsverse/transloco';
import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Store } from '@ngrx/store';
import { Actions, ofType } from '@ngrx/effects'; // Bổ sung import này
import { ProviderActions } from '../store/providers.actions';
import { providersFeature } from '../store/providers.reducer';
import { TenantActions } from '../../tenants/store/tenants.actions';
import { tenantsFeature } from '../../tenants/store/tenants.reducer';

@Component({
  selector: 'app-providers',
  standalone: true,
  imports: [CommonModule, FormsModule, TranslocoModule],
  templateUrl: './providers.component.html'
})
export class ProvidersComponent implements OnInit {
  private store = inject(Store);
  private actions$ = inject(Actions); // Inject Actions để lắng nghe sự kiện thành công

  providers$ = this.store.select(providersFeature.selectProviders);
  status$ = this.store.select(providersFeature.selectStatus);
  error$ = this.store.select(providersFeature.selectError);
  tenants$ = this.store.select(tenantsFeature.selectTenants);

  // UI state signals
  isRegisterModalOpen = signal(false);
  generatedKeyModalOpen = signal(false); // Signal quản lý đóng/mở modal hiển thị khóa
  shownApiKey = signal('');             // Signal chứa khóa thô thu được

  // Form Model
  tenantId = '';
  callbackUrl = '';
  maxAttempts = 3;
  initialBackoffMs = 2000;
  backoffMultiplier = 2;
  timeoutMs = 30000;

  constructor() {
    // Đăng ký lắng nghe sự kiện tạo mới hoặc tạo lại khóa thành công từ Store
    this.actions$.pipe(
      ofType(ProviderActions.registerProviderSuccess, ProviderActions.regenerateKeySuccess)
    ).subscribe((action: any) => {
      // Lấy apiKey thô từ action thành công
      const apiKey = action.provider?.apiKey || action.apiKey;
      if (apiKey) {
        this.shownApiKey.set(apiKey);
        this.generatedKeyModalOpen.set(true); // Mở Modal hiển thị khóa lên
      }
    });
  }

  ngOnInit(): void {
    this.store.dispatch(ProviderActions.loadProviders());
    this.store.dispatch(TenantActions.loadTenants());
  }

  openRegister(): void {
    this.tenantId = '';
    this.callbackUrl = '';
    this.isRegisterModalOpen.set(true);
  }

  closeRegister(): void {
    this.isRegisterModalOpen.set(false);
  }

  submitRegister(): void {
    if (this.tenantId && this.callbackUrl) {
      this.store.dispatch(ProviderActions.registerProvider({
        payload: {
          tenantId: this.tenantId,
          callbackUrl: this.callbackUrl,
          maxAttempts: this.maxAttempts,
          initialBackoffMs: this.initialBackoffMs,
          backoffMultiplier: this.backoffMultiplier,
          timeoutMs: this.timeoutMs,
          pullRateLimitPerMin: 60,
          maxPayloadBytes: 5242880
        }
      }));
      this.closeRegister();
    }
  }

  onRegenerateKey(id: string): void {
    this.store.dispatch(ProviderActions.regenerateKey({ id }));
  }

  copyApiKey(): void {
    if (this.shownApiKey()) {
      navigator.clipboard.writeText(this.shownApiKey());
      alert('Đã sao chép API Key thành công vào bộ nhớ tạm!');
    }
  }

  closeKeyModal(): void {
    this.generatedKeyModalOpen.set(false);
    this.shownApiKey.set('');
  }
}