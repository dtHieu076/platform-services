import { ChangeDetectionStrategy, Component, computed, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ServiceResponse } from '../../../models';
import { DateRelativePipe } from '../../../../../share/pipes/date-relative.pipe';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-service-hero',
  standalone: true,
  imports: [CommonModule, RouterLink, DateRelativePipe],
  templateUrl: './service-hero.component.html',
  styleUrl: './service-hero.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ServiceHeroComponent {
  readonly service = input.required<ServiceResponse>();
  readonly activeWorkerCount = input<number>(0);
  readonly isOnline = input<boolean>(false);
  readonly lastHeartbeatAt = input<string | null>(null);
  readonly ownerTeamName = input<string | null>(null);
  readonly description = input<string | null>(null);
  readonly createdAt = input<string | null>(null);
  readonly inFlightJobCount = input<number>(0);

  readonly healthCheck = output<void>();
  readonly issueCredential = output<void>();
  readonly editConfig = output<void>();
  readonly suspend = output<void>();
  readonly activate = output<void>();
  readonly unregister = output<void>();
  readonly viewJobs = output<void>();
  readonly viewIncidents = output<void>();

  protected readonly statusVariant = computed(() => {
    const s = this.service().lifecycleStatus;
    if (s === 'active') return 'active';
    if (s === 'suspended') return 'suspended';
    return 'inactive';
  });

  protected readonly connectionVariant = computed(() => {
    if (this.isOnline()) return 'online';
    return 'offline';
  });

  protected readonly canSuspend = computed(() => this.service().lifecycleStatus === 'active');
  protected readonly canActivate = computed(() => this.service().lifecycleStatus === 'suspended');
  protected readonly hasMetadata = computed(() => !!this.ownerTeamName() || !!this.description() || !!this.createdAt());
}
