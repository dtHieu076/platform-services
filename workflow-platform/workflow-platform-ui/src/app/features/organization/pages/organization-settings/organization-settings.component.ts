import { CommonModule } from '@angular/common';
import {
  ChangeDetectionStrategy,
  Component,
  OnInit,
  inject,
  signal,
} from '@angular/core';
import {
  FormBuilder,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { ActivatedRoute, Router, RouterModule } from '@angular/router';

import { AuthService } from '../../../audit/auth/services/auth.service';
import { OrganizationService } from '../../services/organization.service';
import {
  InvitationResponse,
  OrganizationDetailResponse,
  OrganizationMemberResponse,
} from '../../models/organization.model';
import { normalizeApiError } from '../../../../core/http/http-error.util';

@Component({
  selector: 'app-organization-settings',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterModule],
  templateUrl: './organization-settings.component.html',
  styleUrl: './organization-settings.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class OrganizationSettingsComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly orgApi = inject(OrganizationService);
  private readonly formBuilder = inject(FormBuilder);

  readonly loading = signal(true);
  readonly loadError = signal<string | null>(null);
  readonly detail = signal<OrganizationDetailResponse | null>(null);
  readonly invitations = signal<InvitationResponse[]>([]);
  readonly actionBusy = signal<string | null>(null);
  readonly actionMessage = signal<string | null>(null);

  readonly inviteForm = this.formBuilder.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    role: ['member' as 'owner' | 'member', [Validators.required]],
  });

  readonly inviteSubmitting = signal(false);

  readonly deleteForm = this.formBuilder.nonNullable.group({
    slugConfirm: ['', [Validators.required]],
  });

  readonly deleteSubmitting = signal(false);
  readonly deleteError = signal<string | null>(null);

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id');
    if (!id) {
      this.loadError.set('Không xác định được workspace.');
      this.loading.set(false);
      return;
    }
    this.load(id);
  }

  isOwner(): boolean {
    const detail = this.detail();
    if (!detail) return false;
    return true; // backend guard; frontend assume owner for actions
  }

  changeRole(member: OrganizationMemberResponse, role: 'owner' | 'member'): void {
    const detail = this.detail();
    if (!detail || member.role === role) return;
    this.actionBusy.set(member.userId);
    this.actionMessage.set(null);

    this.orgApi
      .changeMemberRole(detail.organization.id, member.userId, role)
      .subscribe({
        next: () => {
          this.actionBusy.set(null);
          this.actionMessage.set(`Đã cập nhật vai trò của ${member.displayName ?? member.email}.`);
          this.load(detail.organization.id);
        },
        error: (error: unknown) => {
          this.actionBusy.set(null);
          const n = normalizeApiError(error);
          this.actionMessage.set(n.message);
        },
      });
  }

  removeMember(member: OrganizationMemberResponse): void {
    const detail = this.detail();
    if (!detail) return;
    const name = member.displayName ?? member.email ?? 'thành viên';
    if (!confirm(`Xoá ${name} khỏi workspace?`)) return;

    this.actionBusy.set(member.userId);
    this.actionMessage.set(null);

    this.orgApi.removeMember(detail.organization.id, member.userId).subscribe({
      next: () => {
        this.actionBusy.set(null);
        this.actionMessage.set(`Đã xoá ${name} khỏi workspace.`);
        this.load(detail.organization.id);
      },
      error: (error: unknown) => {
        this.actionBusy.set(null);
        const n = normalizeApiError(error);
        this.actionMessage.set(n.message);
      },
    });
  }

  submitInvite(): void {
    const detail = this.detail();
    if (!detail) return;
    this.inviteForm.markAllAsTouched();
    if (this.inviteForm.invalid || this.inviteSubmitting()) return;

    const value = this.inviteForm.getRawValue();
    this.inviteSubmitting.set(true);
    this.actionMessage.set(null);

    this.orgApi.invite(detail.organization.id, {
      email: value.email.trim().toLowerCase(),
      role: value.role,
    }).subscribe({
        next: (response) => {
          this.inviteSubmitting.set(false);
        
          const created = response.data;
          if (response.success === true && created) {
            this.invitations.update((list) => [created, ...list]);
            this.inviteForm.reset({ email: '', role: 'member' });
            this.actionMessage.set('Đã gửi lời mời.');
          } else {
            this.actionMessage.set(
              response.error?.message ?? 'Không thể gửi lời mời.',
            );
          }
        },
      error: (error: unknown) => {
        this.inviteSubmitting.set(false);
        const n = normalizeApiError(error);
        if (n.code === 'ORGANIZATION_MEMBER_ALREADY_EXISTS') {
          this.actionMessage.set('Email này đã là thành viên của workspace.');
        } else if (n.code === 'ORGANIZATION_INVITATION_ALREADY_PENDING') {
          this.actionMessage.set('Đã có lời mời đang chờ cho email này.');
        } else {
          this.actionMessage.set(n.message);
        }
      },
    });
  }

  resend(invitation: InvitationResponse): void {
    const detail = this.detail();
    if (!detail) return;
    this.actionBusy.set(invitation.id);
    this.actionMessage.set(null);

    this.orgApi.resendInvitation(detail.organization.id, invitation.id).subscribe({
      next: () => {
        this.actionBusy.set(null);
        this.actionMessage.set(`Đã gửi lại lời mời tới ${invitation.email}.`);
      },
      error: (error: unknown) => {
        this.actionBusy.set(null);
        this.actionMessage.set(normalizeApiError(error).message);
      },
    });
  }

  revoke(invitation: InvitationResponse): void {
    const detail = this.detail();
    if (!detail) return;
    if (!confirm(`Thu hồi lời mời gửi tới ${invitation.email}?`)) return;

    this.actionBusy.set(invitation.id);
    this.actionMessage.set(null);

    this.orgApi.revokeInvitation(detail.organization.id, invitation.id).subscribe({
      next: () => {
        this.actionBusy.set(null);
        this.invitations.update((list) => list.filter((i) => i.id !== invitation.id));
      },
      error: (error: unknown) => {
        this.actionBusy.set(null);
        this.actionMessage.set(normalizeApiError(error).message);
      },
    });
  }

  submitDelete(): void {
    const detail = this.detail();
    if (!detail) return;
    this.deleteForm.markAllAsTouched();
    const expected = detail.organization.slug;
    if (this.deleteForm.controls.slugConfirm.value.trim() !== expected) {
      this.deleteError.set('Slug không trùng khớp.');
      return;
    }
    if (this.deleteSubmitting()) return;

    this.deleteSubmitting.set(true);
    this.deleteError.set(null);

    this.orgApi.deleteOrganization(detail.organization.id).subscribe({
      next: () => {
        this.deleteSubmitting.set(false);
        void this.router.navigateByUrl('/dashboard');
      },
      error: (error: unknown) => {
        this.deleteSubmitting.set(false);
        this.deleteError.set(normalizeApiError(error).message);
      },
    });
  }

  private load(orgId: string): void {
    this.loading.set(true);
    this.loadError.set(null);

    this.orgApi.getDetail(orgId).subscribe({
      next: (response) => {
        if (response.success === true && response.data) {
          this.detail.set(response.data);
          this.orgApi.listInvitations(orgId).subscribe({
            next: (inv) => {
              this.invitations.set(inv.data ?? []);
              this.loading.set(false);
            },
            error: () => {
              this.invitations.set([]);
              this.loading.set(false);
            },
          });
        } else {
          this.loadError.set(
            response.error?.message ?? 'Không tải được thông tin workspace.',
          );
          this.loading.set(false);
        }
      },
      error: (error: unknown) => {
        const n = normalizeApiError(error);
        this.loadError.set(
          n.code === 'ACCESS_DENIED'
            ? 'Bạn không có quyền xem workspace này.'
            : n.message,
        );
        this.loading.set(false);
      },
    });
  }
}