import {
  ChangeDetectionStrategy, Component, OnDestroy, OnInit,
  inject, signal,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Subject, Subscription, takeUntil } from 'rxjs';
import QRCode from 'qrcode';                              // NEW

import { findProduct } from '../../core/data/products.data';
import { Product } from '../../core/models';
import { OrderService } from '../../core/services/order.service';
import { OrderWebSocketService } from '../../core/services/order-websocket.service'; // NEW

type CheckoutState =
  | 'form'
  | 'submitting'
  | 'show-qr'          // NEW — đang hiển thị QR, chờ user quét
  | 'success'          // NEW
  | 'failed'           // NEW
  | 'error';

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
  private readonly ws = inject(OrderWebSocketService);      // thay PaymentRealtimeService

  private readonly destroy$ = new Subject<void>();
  private wsSub?: Subscription;

  protected readonly product = signal<Product | null>(null);
  protected readonly quantity = signal(1);
  protected readonly state = signal<CheckoutState>('form');
  protected readonly errorMessage = signal<string | null>(null);
  protected readonly orderId = signal<string | null>(null);
  protected readonly qrDataUrl = signal<string | null>(null);   // NEW
  protected readonly amount = signal<number>(0);                // NEW
  protected readonly trackingNumber = signal<string | null>(null); // NEW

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
    this.wsSub?.unsubscribe();
  }

  protected total(): number { return (this.product()?.price ?? 0) * this.quantity(); }
  protected formatVnd(n: number): string { return n.toLocaleString('vi-VN') + ' đ'; }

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
    this.amount.set(this.total());
    const customer = this.form.getRawValue();

    this.state.set('submitting');
    this.errorMessage.set(null);
    this.qrDataUrl.set(null);
    this.trackingNumber.set(null);

    // 1. Mở WS trước khi POST để không miss event payment-ready
    this.wsSub = this.ws.connect(orderId).subscribe({
      next: async (ev) => {
        if (ev.status === 'PAYMENT_READY' && ev.qrCode) {
          const dataUrl = await QRCode.toDataURL(ev.qrCode, { width: 320, margin: 1 });
          this.qrDataUrl.set(dataUrl);
          this.state.set('show-qr');
        } else if (ev.status === 'COMPLETED') {
          this.trackingNumber.set(ev.trackingNumber ?? null);
          this.state.set('success');
        } else if (ev.status === 'FAILED') {
          this.errorMessage.set(ev.message ?? 'Đơn hàng đã bị huỷ hoặc thanh toán thất bại.');
          this.state.set('failed');
        }
      },
      error: () => {
        this.state.set('error');
        this.errorMessage.set('Không kết nối được kênh realtime.');
      },
    });

    // 2. POST tạo đơn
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
        next: () => { /* chờ WS event payment-ready */ },
        error: (err) => {
          this.state.set('error');
          this.errorMessage.set(
            err?.error?.error?.message ?? 'Không tạo được đơn hàng. Vui lòng thử lại.',
          );
        },
      });
  }

  private generateOrderId(): string {
    const ts = Date.now().toString(36);
    const rnd = crypto.randomUUID().substring(0, 6);
    return `ORD-${ts}-${rnd}`.toUpperCase();
  }
}