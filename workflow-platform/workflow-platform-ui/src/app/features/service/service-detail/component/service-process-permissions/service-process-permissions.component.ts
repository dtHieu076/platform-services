import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { DateRelativePipe } from '../../../../../share/pipes/date-relative.pipe';
import { ServiceProcessPermissionResponse } from '../../../models';

@Component({
  selector: 'app-service-process-permissions',
  standalone: true,
  imports: [CommonModule, RouterLink, DateRelativePipe],
  templateUrl: './service-process-permissions.component.html',
  styleUrl: './service-process-permissions.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ServiceProcessPermissionsComponent {
  readonly permissions = input.required<ServiceProcessPermissionResponse[]>();
  readonly loading = input<boolean>(false);

  protected readonly isEmpty = computed(() => this.permissions().length === 0);
}
