import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { DateRelativePipe } from '../../../../../share/pipes/date-relative.pipe';
import { RecentFailureItemResponse } from '../../../models';

@Component({
  selector: 'app-service-failures-panel',
  standalone: true,
  imports: [CommonModule, RouterLink, DateRelativePipe],
  templateUrl: './service-failures-panel.component.html',
  styleUrl: './service-failures-panel.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ServiceFailuresPanelComponent {
  readonly failures = input.required<RecentFailureItemResponse[]>();
  readonly loading = input<boolean>(false);

  protected truncateError(value: string | null): string {
    if (!value) return '—';
    return value.length > 200 ? value.slice(0, 200) + '…' : value;
  }
}
