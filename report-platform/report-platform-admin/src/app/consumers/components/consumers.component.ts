import { TranslocoModule } from '@jsverse/transloco';
import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Store } from '@ngrx/store';
import { Actions, ofType } from '@ngrx/effects'; // Bổ sung import này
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
  private actions$ = inject(Actions); // Bổ sung inject này

  consumers$ = this.store.select(consumersFeature.selectConsumers);
  status$ = this.store.select(consumersFeature.selectStatus);
  error$ = this.store.select(consumersFeature.selectError);
  tenants$ = this.store.select(tenantsFeature.selectTenants);

  // UI state signals
  isRegisterModalOpen = signal(false);
  generatedKeyModalOpen = signal(false); // Thêm signal
  shownApiKey = signal('');             // Thêm signal

  // Form Model
  tenantId = '';
  consumerCode = '';
  name = '';
  description = '';
  webhookUrl = '';
  requestRateLimit = 120;
  maxConcurrent = 5;
  maxDaily = 5000;

  constructor() {
    // Đăng ký lắng nghe sự kiện gieo hạt hoặc tạo mới thành công của Consumer
    this.actions$.pipe(
      ofType(ConsumerActions.registerConsumerSuccess, ConsumerActions.regenerateKeySuccess)
    ).subscribe((action: any) => {
      const apiKey = action.consumer?.apiKey || action.apiKey;
      if (apiKey) {
        this.shownApiKey.set(apiKey);
        this.generatedKeyModalOpen.set(true); // Hiển thị popup khóa
      }
    });
  }

  ngOnInit(): void {
    this.store.dispatch(ConsumerActions.loadConsumers());
    this.store.dispatch(TenantActions.loadTenants());
  }

  openRegister(): void {
    this.tenantId = '';
    this.consumerCode = '';
    this.name = '';
    this.description = '';
    this.webhookUrl = '';   
    this.isRegisterModalOpen.set(true);
  }

  closeRegister(): void {
    this.isRegisterModalOpen.set(false);
  }

  submitRegister(): void {
    if (this.tenantId && this.consumerCode.trim() && this.name.trim()) {
      this.store.dispatch(ConsumerActions.registerConsumer({
        payload: {
          tenantId: this.tenantId,
          consumerCode: this.consumerCode.trim().toLowerCase(),
          name: this.name.trim(),
          description: this.description.trim() || undefined,
          webhookUrl: this.webhookUrl.trim() || undefined
        }
      }));
      this.closeRegister();
    }
  }

  onRegenerateKey(id: string): void {
    this.store.dispatch(ConsumerActions.regenerateKey({ id }));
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