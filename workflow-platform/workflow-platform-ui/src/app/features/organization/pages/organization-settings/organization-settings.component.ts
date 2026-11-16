import { CommonModule } from '@angular/common';
import { ChangeDetectionStrategy, Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterModule } from '@angular/router';
import { Store } from '@ngrx/store';
import { filter, take } from 'rxjs';
import { OrganizationService } from '../../services/organization.service';
import {
  InvitationResponse,
  OrganizationDetailResponse,
  OrganizationMemberResponse,
} from '../../models/organization.model';
import { normalizeApiError } from '../../../../core/http/http-error.util';
import { SharedCacheService } from '../../../../core/cache/shared-cache.service';
import { TabHistoryActions } from '../../../../share/components/tab-history/store/tab-history.action';
import { ConfirmDialogService } from '../../../../share/ui/confirm-dialog/confirm-dialog.service';
import { ToastService } from '../../../../share/ui/toast/toast.service';
import { AuthActions } from '../../../audit/auth/store/auth.action';
import { selectAvailableOrganizations, selectCurrentUser } from '../../../audit/auth/store/auth.reducer';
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
  private readonly destroyRef = inject(DestroyRef);
  private readonly store = inject(Store);
  private readonly orgApi = inject(OrganizationService);
  private readonly formBuilder = inject(FormBuilder);
  private readonly confirmDialog = inject(ConfirmDialogService);
  private readonly toast = inject(ToastService);
  private readonly sharedCache = inject(SharedCacheService);
  readonly currentUser = this.store.selectSignal(selectCurrentUser);
  readonly availableOrgs = this.store.selectSignal(selectAvailableOrganizations);
  readonly loading = signal(true);
  readonly loadError = signal<string | null>(null);
  readonly detail = signal<OrganizationDetailResponse | null>(null);
  readonly invitations = signal<InvitationResponse[]>([]);
  readonly memberSearch = signal('');
  readonly actionBusy = signal<string | null>(null);
  readonly generalSubmitting = signal(false);
  readonly currentUserId = computed(() => this.currentUser()?.userId ?? '');
  readonly isOwner = computed(() => {
    const d = this.detail();
    const uid = this.currentUserId();
    if (!d || !uid) return false;
    const member = d.members.find((m) => m.userId === uid);
    if (member) return member.role === 'owner';
    return this.availableOrgs().find((o) => o.id === d.organization.id)?.role === 'owner';
  });
  readonly filteredMembers = computed(() => {
    const list = this.detail()?.members ?? [];
    const term = this.memberSearch().trim().toLowerCase();
    if (!term) return list;
    return list.filter(
      (m) => (m.displayName ?? '').toLowerCase().includes(term) || (m.email ?? '').toLowerCase().includes(term),
    );
  });
  readonly generalForm = this.formBuilder.nonNullable.group({
    name: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(255)]],
    slug: ['', [Validators.required, Validators.pattern(/^[a-z0-9](?:[a-z0-9-]{0,62}[a-z0-9])?$/)]],
  });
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
    this.route.paramMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((params) => {
      const id = params.get('id');
      if (!id) {
        this.loadError.set('Không xác định được workspace.');
        this.loading.set(false);
        return;
      }
      this.load(id);
    });
  }
  isSelf(userId: string): boolean {
    return userId === this.currentUserId();
  }
  submitGeneral(): void {
    const detail = this.detail();
    if (!detail || !this.isOwner()) return;
    this.generalForm.markAllAsTouched();
    if (this.generalForm.invalid || this.generalSubmitting()) return;
    const { name, slug } = this.generalForm.getRawValue();
    this.generalSubmitting.set(true);
    this.orgApi
      .update(detail.organization.id, {
        name: name.trim(),
        slug: slug.trim().toLowerCase(),
      })
      .subscribe({
        next: (res) => {
          this.generalSubmitting.set(false);
          if (res.success === true && res.data) {
            this.toast.success('Đã cập nhật thông tin workspace.');
            if (this.currentUser()?.organizationId === detail.organization.id) {
              this.store.dispatch(AuthActions.switchOrganization({ organizationId: detail.organization.id }));
            }
            this.load(detail.organization.id);
          } else {
            this.toast.error(res.error?.message ?? 'Không thể cập nhật workspace.');
          }
        },
        error: (err: unknown) => {
          this.generalSubmitting.set(false);
          const n = normalizeApiError(err);
          this.toast.error(n.code === 'ORGANIZATION_SLUG_ALREADY_EXISTS' ? 'Slug này đã tồn tại.' : n.message);
        },
      });
  }
  setAsDefault(): void {
    const detail = this.detail();
    if (!detail) return;
    this.actionBusy.set('default');
    this.orgApi.setDefaultOrganization(detail.organization.id).subscribe({
      next: () => {
        this.actionBusy.set(null);
        this.toast.success('Đã đặt làm workspace mặc định.');
      },
      error: (err: unknown) => {
        this.actionBusy.set(null);
        this.toast.error(normalizeApiError(err).message);
      },
    });
  }
  changeRole(member: OrganizationMemberResponse, role: 'owner' | 'member'): void {
    const detail = this.detail();
    if (!detail || !this.isOwner() || this.isSelf(member.userId) || member.role === role) return;
    this.actionBusy.set(member.userId);
    this.orgApi.changeMemberRole(detail.organization.id, member.userId, role).subscribe({
      next: () => {
        this.actionBusy.set(null);
        this.toast.success(`Đã cập nhật vai trò của ${member.displayName ?? member.email}.`);
        this.load(detail.organization.id);
      },
      error: (error: unknown) => {
        this.actionBusy.set(null);
        this.toast.error(normalizeApiError(error).message);
      },
    });
  }
  transferOwnership(member: OrganizationMemberResponse): void {
    const detail = this.detail();
    if (!detail || !this.isOwner() || this.isSelf(member.userId)) return;
    const name = member.displayName ?? member.email ?? 'thành viên';
    this.confirmDialog
      .confirm({
        title: 'Chuyển quyền sở hữu workspace',
        message: `Chuyển quyền Owner chính sang "${name}"? Vai trò của bạn sẽ chuyển thành Member.`,
        confirmLabel: 'Chuyển quyền',
        danger: true,
      })
      .pipe(filter(Boolean), take(1))
      .subscribe(() => {
        this.actionBusy.set(member.userId);
        this.orgApi.transferOwnership(detail.organization.id, { newOwnerUserId: member.userId }).subscribe({
          next: () => {
            this.actionBusy.set(null);
            this.toast.success(`Đã chuyển quyền sở hữu cho ${name}.`);
            this.store.dispatch(AuthActions.switchOrganization({ organizationId: detail.organization.id }));
            this.load(detail.organization.id);
          },
          error: (err: unknown) => {
            this.actionBusy.set(null);
            this.toast.error(normalizeApiError(err).message);
          },
        });
      });
  }
  removeMember(member: OrganizationMemberResponse): void {
    const detail = this.detail();
    if (!detail || !this.isOwner() || this.isSelf(member.userId)) return;
    const name = member.displayName ?? member.email ?? 'thành viên';
    this.confirmDialog
      .confirm({
        title: 'Xoá thành viên',
        message: `Bạn có chắc chắn muốn xoá "${name}" khỏi workspace?`,
        confirmLabel: 'Xoá thành viên',
        danger: true,
      })
      .pipe(filter(Boolean), take(1))
      .subscribe(() => {
        this.actionBusy.set(member.userId);
        this.orgApi.removeMember(detail.organization.id, member.userId).subscribe({
          next: () => {
            this.actionBusy.set(null);
            this.toast.success(`Đã xoá ${name} khỏi workspace.`);
            this.load(detail.organization.id);
          },
          error: (error: unknown) => {
            this.actionBusy.set(null);
            this.toast.error(normalizeApiError(error).message);
          },
        });
      });
  }
  leaveWorkspace(): void {
    const detail = this.detail();
    if (!detail) return;
    this.confirmDialog
      .confirm({
        title: 'Rời workspace',
        message: `Bạn có chắc chắn muốn rời khỏi workspace "${detail.organization.name}"?`,
        confirmLabel: 'Rời workspace',
        danger: true,
      })
      .pipe(filter(Boolean), take(1))
      .subscribe(() => {
        this.actionBusy.set('leave');
        this.orgApi.leaveOrganization(detail.organization.id).subscribe({
          next: () => {
            this.actionBusy.set(null);
            this.toast.success(`Bạn đã rời workspace "${detail.organization.name}".`);
            this.switchAwayAfterExit(detail.organization.id);
          },
          error: (err: unknown) => {
            this.actionBusy.set(null);
            this.toast.error(normalizeApiError(err).message);
          },
        });
      });
  }
  submitInvite(): void {
    const detail = this.detail();
    if (!detail || !this.isOwner()) return;
    this.inviteForm.markAllAsTouched();
    if (this.inviteForm.invalid || this.inviteSubmitting()) return;
    const value = this.inviteForm.getRawValue();
    this.inviteSubmitting.set(true);
    this.orgApi
      .invite(detail.organization.id, {
        email: value.email.trim().toLowerCase(),
        role: value.role,
      })
      .subscribe({
        next: (response) => {
          this.inviteSubmitting.set(false);
          const created = response.data;
          if (response.success === true && created) {
            this.invitations.update((list) => [created, ...list]);
            this.inviteForm.reset({ email: '', role: 'member' });
            this.toast.success('Đã gửi lời mời qua email.');
          } else {
            this.toast.error(response.error?.message ?? 'Không thể gửi lời mời.');
          }
        },
        error: (error: unknown) => {
          this.inviteSubmitting.set(false);
          const n = normalizeApiError(error);
          if (n.code === 'ORGANIZATION_MEMBER_ALREADY_EXISTS') {
            this.toast.warning('Email này đã là thành viên của workspace.');
          } else if (n.code === 'ORGANIZATION_INVITATION_ALREADY_PENDING') {
            this.toast.warning('Đã có lời mời đang chờ cho email này.');
          } else {
            this.toast.error(n.message);
          }
        },
      });
  }
  resend(invitation: InvitationResponse): void {
    const detail = this.detail();
    if (!detail || !this.isOwner()) return;
    this.actionBusy.set(invitation.id);
    this.orgApi.resendInvitation(detail.organization.id, invitation.id).subscribe({
      next: () => {
        this.actionBusy.set(null);
        this.toast.success(`Đã gửi lại lời mời tới ${invitation.email}.`);
        this.reloadInvitations(detail.organization.id);
      },
      error: (error: unknown) => {
        this.actionBusy.set(null);
        this.toast.error(normalizeApiError(error).message);
      },
    });
  }
  revoke(invitation: InvitationResponse): void {
    const detail = this.detail();
    if (!detail || !this.isOwner()) return;
    this.confirmDialog
      .confirm({
        title: 'Thu hồi lời mời',
        message: `Thu hồi lời mời gửi tới ${invitation.email}?`,
        confirmLabel: 'Thu hồi',
        danger: true,
      })
      .pipe(filter(Boolean), take(1))
      .subscribe(() => {
        this.actionBusy.set(invitation.id);
        this.orgApi.revokeInvitation(detail.organization.id, invitation.id).subscribe({
          next: () => {
            this.actionBusy.set(null);
            this.invitations.update((list) => list.filter((i) => i.id !== invitation.id));
            this.toast.success('Đã thu hồi lời mời.');
          },
          error: (error: unknown) => {
            this.actionBusy.set(null);
            this.toast.error(normalizeApiError(error).message);
          },
        });
      });
  }
  submitDelete(): void {
    const detail = this.detail();
    if (!detail || !this.isOwner()) return;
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
        this.toast.success(`Đã xoá workspace "${detail.organization.name}".`);
        this.switchAwayAfterExit(detail.organization.id);
      },
      error: (error: unknown) => {
        this.deleteSubmitting.set(false);
        this.deleteError.set(normalizeApiError(error).message);
      },
    });
  }
  private switchAwayAfterExit(exitedOrgId: string): void {
    this.sharedCache.invalidateAll();
    this.store.dispatch(TabHistoryActions.clearAll());
    const fallback = this.availableOrgs().find((o) => o.id !== exitedOrgId);
    if (fallback) {
      this.store.dispatch(AuthActions.switchOrganization({ organizationId: fallback.id }));
      void this.router.navigateByUrl('/dashboard');
      return;
    }
    this.store.dispatch(AuthActions.logout());
  }
  private reloadInvitations(orgId: string): void {
    this.orgApi.listInvitations(orgId).subscribe({
      next: (inv) => this.invitations.set(inv.data ?? []),
      error: () => this.invitations.set([]),
    });
  }
  private load(orgId: string): void {
    this.loading.set(true);
    this.loadError.set(null);
    this.orgApi.getDetail(orgId).subscribe({
      next: (response) => {
        if (response.success === true && response.data) {
          const data = response.data;
          this.detail.set(data);
          this.generalForm.reset({
            name: data.organization.name,
            slug: data.organization.slug,
          });
          this.deleteForm.reset({ slugConfirm: '' });
          const me = data.members.find((m) => m.userId === this.currentUserId());
          if (me?.role === 'owner') {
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
            this.invitations.set([]);
            this.loading.set(false);
          }
        } else {
          this.loadError.set(response.error?.message ?? 'Không tải được thông tin workspace.');
          this.loading.set(false);
        }
      },
      error: (error: unknown) => {
        const n = normalizeApiError(error);
        this.loadError.set(n.code === 'ACCESS_DENIED' ? 'Bạn không có quyền xem workspace này.' : n.message);
        this.loading.set(false);
      },
    });
  }
}
