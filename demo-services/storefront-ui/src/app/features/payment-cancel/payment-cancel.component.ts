import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';

@Component({
  selector: 'app-payment-cancel',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './payment-cancel.component.html',
  styleUrl: './payment-cancel.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PaymentCancelComponent {
  private readonly route = inject(ActivatedRoute);
  protected readonly orderId = this.route.snapshot.queryParamMap.get('orderId');
}