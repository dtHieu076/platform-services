import {
  ChangeDetectionStrategy, Component, OnDestroy, OnInit,
  inject, signal,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Subject, Subscription, takeUntil } from 'rxjs';

import { PaymentRealtimeService } from '../../core/services/payment-realtime.service';
import { OrderStatusService } from '../../core/services/order-status.service';
import { OrderRealtimeEvent } from '../../core/models';

type ReturnState = 'loading' | 'waiting' | 'success' | 'failed' | 'check-email';

const GLOBAL_TIMEOUT_MS = 60_000;

@Component({
  selector: 'app-payment-return',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './payment-return.component.html',
  styleUrl: './payment-return.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PaymentReturnComponent implements OnInit, OnDestroy {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly realtime = inject(PaymentRealtimeService);
  private readonly statusService = inject(OrderStatusService);

  private readonly destroy$ = new Subject<void>();
  private sseSub?: Subscription;
  private timeoutHandle?: ReturnType<typeof setTimeout>;

  protected readonly state = signal<ReturnState>('loading');
  protected readonly orderId = signal<string | null>(null);
  protected readonly trackingNumber = signal<string | null>(null);

  ngOnInit(): void {
    const orderId = this.route.snapshot.queryParamMap.get('orderId');
    if (!orderId) { void this.router.navigate(['/']); return; }
    this.orderId.set(orderId);

    // 1. Polling 1 lần — fallback khi user mở trang sau khi đơn đã xong
    this.statusService
      .fetchStatus(orderId)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (result) => {
          if (result.status === 'COMPLETED') { this.state.set('success'); return; }
          if (result.status === 'TERMINATED') { this.state.set('failed'); return; }
          this.openSse(orderId);
        },
        error: () => this.openSse(orderId),
      });

    // 2. Timeout tổng
    this.timeoutHandle = setTimeout(() => {
      if (this.state() === 'loading' || this.state() === 'waiting') {
        this.state.set('check-email');
        this.sseSub?.unsubscribe();
      }
    }, GLOBAL_TIMEOUT_MS);
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
    this.sseSub?.unsubscribe();
    if (this.timeoutHandle) clearTimeout(this.timeoutHandle);
  }

  private openSse(orderId: string): void {
    this.state.set('waiting');

    this.sseSub = this.realtime.connect(orderId).subscribe({
      next: (ev: OrderRealtimeEvent) => {
        if (ev.status === 'COMPLETED') {
          this.trackingNumber.set(ev.trackingNumber ?? null);
          this.state.set('success');
          if (this.timeoutHandle) clearTimeout(this.timeoutHandle);
        } else if (ev.status === 'FAILED') {
          this.state.set('failed');
          if (this.timeoutHandle) clearTimeout(this.timeoutHandle);
        }
      },
      error: () => {
        if (this.state() !== 'success') this.state.set('check-email');
      },
    });
  }
}