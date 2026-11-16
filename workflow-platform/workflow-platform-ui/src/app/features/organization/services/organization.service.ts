import { inject, Injectable } from '@angular/core';
import { TypedHttpClient } from '../../../core/http/typed-http-client.service';
import { ApiResponse } from '../../../share/contracts/http';
import {
  CreateOrganizationRequest,
  InvitationResponse,
  InviteMemberRequest,
  OrganizationDetailResponse,
  OrganizationMemberResponse,
  OrganizationResponse,
  OrganizationSummary,
  TransferOwnershipRequest,
  UpdateMemberRoleRequest,
  UpdateOrganizationRequest,
} from '../models/organization.model';

@Injectable({
  providedIn: 'root',
})
export class OrganizationService {
  private readonly http = inject(TypedHttpClient);
  private readonly root = '/api/v1/organizations';

  listMyOrganizations() {
    return this.http.getJson<ApiResponse<OrganizationSummary[]>>(this.root);
  }

  createOrganization(request: CreateOrganizationRequest) {
    return this.http.postJson<ApiResponse<OrganizationResponse>, CreateOrganizationRequest>(this.root, request);
  }

  getDetail(id: string) {
    return this.http.getJson<ApiResponse<OrganizationDetailResponse>>(`${this.root}/${id}`);
  }

  update(id: string, request: UpdateOrganizationRequest) {
    return this.http.putJson<ApiResponse<OrganizationResponse>, UpdateOrganizationRequest>(
      `${this.root}/${id}`,
      request,
    );
  }

  deleteOrganization(id: string) {
    return this.http.deleteJson<void>(`${this.root}/${id}`);
  }

  listMembers(id: string) {
    return this.http.getJson<ApiResponse<OrganizationMemberResponse[]>>(`${this.root}/${id}/members`);
  }

  changeMemberRole(id: string, userId: string, role: 'owner' | 'member') {
    const body: UpdateMemberRoleRequest = { role };
    return this.http.putJson<void, UpdateMemberRoleRequest>(`${this.root}/${id}/members/${userId}/role`, body);
  }

  removeMember(id: string, userId: string) {
    return this.http.deleteJson<void>(`${this.root}/${id}/members/${userId}`);
  }

  listInvitations(id: string) {
    return this.http.getJson<ApiResponse<InvitationResponse[]>>(`${this.root}/${id}/invitations`);
  }

  invite(id: string, request: InviteMemberRequest) {
    return this.http.postJson<ApiResponse<InvitationResponse>, InviteMemberRequest>(
      `${this.root}/${id}/invitations`,
      request,
    );
  }

  resendInvitation(id: string, invitationId: string) {
    return this.http.postJson<void, Record<string, never>>(`${this.root}/${id}/invitations/${invitationId}/resend`, {});
  }

  revokeInvitation(id: string, invitationId: string) {
    return this.http.deleteJson<void>(`${this.root}/${id}/invitations/${invitationId}`);
  }

  setDefaultOrganization(id: string) {
    return this.http.putJson<void, Record<string, never>>(`${this.root}/${id}/default`, {});
  }

  leaveOrganization(id: string) {
    return this.http.postJson<void, Record<string, never>>(`${this.root}/${id}/leave`, {});
  }

  transferOwnership(id: string, request: TransferOwnershipRequest) {
    return this.http.postJson<void, TransferOwnershipRequest>(`${this.root}/${id}/transfer-ownership`, request);
  }
}
