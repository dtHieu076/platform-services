import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { DateRelativePipe } from '../../../../../share/pipes/date-relative.pipe';
import { ServiceCredentialListItemResponse } from '../../../models';

@Component({
  selector: 'app-service-credentials-modal',
  standalone: true,
  imports: [CommonModule, DateRelativePipe],
  templateUrl: './service-credentials-modal.component.html',
  styleUrl: './service-credentials-modal.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ServiceCredentialsModalComponent {
  readonly credentials = input.required<ServiceCredentialListItemResponse[]>();
  readonly revoking = input<boolean>(false);

  readonly close = output<void>();
  readonly issueCredential = output<void>();
  readonly revoke = output<string>();
}
