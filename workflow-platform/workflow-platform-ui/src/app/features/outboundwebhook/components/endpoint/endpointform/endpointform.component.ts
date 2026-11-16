import { ChangeDetectionStrategy, Component, OnInit, computed, effect, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Store } from '@ngrx/store';
import { OUTBOUND_WEBHOOK_TIMEOUT_OPTIONS } from '../../../outboundwebhook.constants';
import { OutboundWebhookActions } from '../../../store/outboundwebhook.actions';
import {
  selectOutboundWebhookError,
  selectRevealedSecret,
  selectSavingEndpoint,
  selectSelectedEndpoint,
} from '../../../store/outboundwebhook.selectors';
import { mapEndpointFormToCreateRequest, mapEndpointFormToUpdateRequest } from '../../shared/outboundwebhook.mapper';
import { SecretDialogComponent } from '../../shared/secretdialog/secretdialog.component';
@Component({
  selector: 'app-outboundwebhook-endpointform',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, SecretDialogComponent],
  templateUrl: './endpointform.component.html',
  styleUrl: './endpointform.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class EndpointFormComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly store = inject(Store);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  readonly endpoint = this.store.selectSignal(selectSelectedEndpoint);
  readonly saving = this.store.selectSignal(selectSavingEndpoint);
  readonly error = this.store.selectSignal(selectOutboundWebhookError);
  readonly secret = this.store.selectSignal(selectRevealedSecret);
  readonly endpointId = signal<string | null>(null);
  readonly isEdit = computed(() => !!this.endpointId());
  readonly timeouts = OUTBOUND_WEBHOOK_TIMEOUT_OPTIONS;
  readonly form = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(255)]],
    description: ['', [Validators.maxLength(2000)]],
    targetUrl: ['', [Validators.required, Validators.pattern(/^https?:\/\/.+/)]],
    ownerTeamId: ['', Validators.required],
    rateLimitPerSecond: [10, [Validators.required, Validators.min(1), Validators.max(1000)]],
    timeoutMs: [15000, [Validators.required, Validators.min(1000), Validators.max(60000)]],
  });
  constructor() {
    effect(() => {
      const endpoint = this.endpoint();
      if (!endpoint || endpoint.id !== this.endpointId()) {
        return;
      }
      this.form.patchValue(
        {
          name: endpoint.name,
          description: endpoint.description ?? '',
          targetUrl: endpoint.targetUrl,
          ownerTeamId: endpoint.ownerTeamId,
          rateLimitPerSecond: endpoint.rateLimitPerSecond,
          timeoutMs: endpoint.timeoutMs,
        },
        {
          emitEvent: false,
        },
      );
    });
  }
  ngOnInit(): void {
    const endpointId = this.route.snapshot.paramMap.get('endpointId');
    this.endpointId.set(endpointId);
    if (endpointId) {
      this.store.dispatch(
        OutboundWebhookActions.loadEndpoint({
          endpointId,
        }),
      );
    }
  }
  submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const formValue = this.form.getRawValue();
    const normalizedValue = {
      ...formValue,
      description: formValue.description || null,
    };
    const endpointId = this.endpointId();
    if (endpointId) {
      this.store.dispatch(
        OutboundWebhookActions.updateEndpoint({
          endpointId,
          request: mapEndpointFormToUpdateRequest(normalizedValue),
        }),
      );
      return;
    }
    this.store.dispatch(
      OutboundWebhookActions.createEndpoint({
        request: mapEndpointFormToCreateRequest(normalizedValue),
      }),
    );
  }
  closeSecret(): void {
    this.store.dispatch(OutboundWebhookActions.clearRevealedSecret());
    const endpointId = this.endpoint()?.id;
    if (endpointId) {
      void this.router.navigate(['../', endpointId], {
        relativeTo: this.route,
      });
    }
  }
}
