import {
  ChangeDetectionStrategy, Component, OnDestroy, OnInit,
  inject, signal,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Subject, Subscription, takeUntil } from 'rxjs';

import { findProduct } from '../../core/data/products.data';
import { Product } from '../../core/models';
import { OrderService } from '../../core/services/order.service';
import { PaymentRealtimeService } from '../../core/services/payment-realtime.service';

type CheckoutState =
  | 'form'
  | 'submitting'
  | 'waiting-payment-url'
  | 'redirecting'
  | 'check-email'
  | 'error';

const PAYMENT_URL_TIMEOUT_MS = 30_000;

@Component({
  selector: 'app-checkout',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink],
  templateUrl: './checkout.component.html',
  styleUrl: './checkout.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CheckoutComponent implements OnInit, OnDestroy {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder);
  private readonly orderService = inject(OrderService);
  private readonly realtime = inject(PaymentRealtimeService);

  private readonly destroy$ = new Subject<void>();
  private sseSub?: Subscription;
  private urlTimeout?: ReturnType<typeof setTimeout>;

  protected readonly product = signal<Product | null>(null);
  protected readonly quantity = signal(1);
  protected readonly state = signal<CheckoutState>('form');
  protected readonly errorMessage = signal<string | null>(null);
  protected readonly orderId = signal<string | null>(null);

protected readonly form = this.fb.nonNullable.group({
  name: ['Đặng Thanh Hiếu', [Validators.required, Validators.minLength(2)]],
  email: ['2224802010076@student.tdmu.edu.vn', [Validators.required, Validators.email]],
  phone: ['0399399667'],
  address: ['Thuận An', [Validators.required, Validators.minLength(5)]],
});

  ngOnInit(): void {
    const productId = this.route.snapshot.paramMap.get('productId');
    if (!productId) { void this.router.navigate(['/']); return; }

    const p = findProduct(productId);
    if (!p) { void this.router.navigate(['/']); return; }

    this.product.set(p);
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
    this.sseSub?.unsubscribe();
    if (this.urlTimeout) clearTimeout(this.urlTimeout);
  }

  protected total(): number {
    return (this.product()?.price ?? 0) * this.quantity();
  }

  protected formatVnd(n: number): string {
    return n.toLocaleString('vi-VN') + ' đ';
  }

  protected changeQty(delta: number): void {
    const p = this.product();
    if (!p) return;
    this.quantity.set(Math.max(1, Math.min(p.stock, this.quantity() + delta)));
  }

  protected submit(): void {
    const product = this.product();
    if (this.form.invalid || !product || this.state() !== 'form') {
      this.form.markAllAsTouched();
      return;
    }

    const orderId = this.generateOrderId();
    this.orderId.set(orderId);
    const customer = this.form.getRawValue();

    this.state.set('submitting');
    this.errorMessage.set(null);

    // 1. Mở SSE trước khi POST — tránh miss event payment-ready
    this.sseSub = this.realtime.connect(orderId).subscribe({
      next: (ev) => {
        if (ev.status === 'PAYMENT_READY' && ev.paymentUrl) {
          this.state.set('redirecting');
          if (this.urlTimeout) clearTimeout(this.urlTimeout);
          // Cho user thấy trạng thái "Đang chuyển..." 300ms trước khi redirect
          setTimeout(() => { window.location.href = ev.paymentUrl!; }, 300);
        } else if (ev.status === 'FAILED') {
          this.state.set('error');
          this.errorMessage.set(ev.message ?? 'Đơn hàng đã bị huỷ trước khi thanh toán.');
        }
      },
      error: () => {
        // SSE down → vẫn chờ URL qua fallback
      },
    });

    // 2. Timeout nếu không nhận được payment-ready
    this.urlTimeout = setTimeout(() => {
      if (this.state() === 'waiting-payment-url') {
        this.state.set('check-email');
      }
    }, PAYMENT_URL_TIMEOUT_MS);

    // 3. POST /api/orders
    this.orderService
      .placeOrder({
        orderId,
        customer: { name: customer.name, email: customer.email, phone: customer.phone },
        shippingAddress: customer.address,
        items: [{ sku: product.sku, qty: this.quantity() }],
        amount: this.total(),
      })
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: () => this.state.set('waiting-payment-url'),
        error: (err) => {
          this.state.set('error');
          this.errorMessage.set(
            err?.error?.error?.message ?? 'Không tạo được đơn hàng. Vui lòng thử lại.',
          );
          if (this.urlTimeout) clearTimeout(this.urlTimeout);
        },
      });
  }

  private generateOrderId(): string {
    const ts = Date.now().toString(36);
    const rnd = crypto.randomUUID().substring(0, 6);
    return `ORD-${ts}-${rnd}`.toUpperCase();
  }
}