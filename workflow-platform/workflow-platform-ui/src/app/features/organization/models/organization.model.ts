export interface OrganizationResponse {
  id: string;
  name: string;
  slug: string;
  ownerUserId: string;
  plan: string;
  status: string;
  createdAt: string;
  updatedAt: string;
}

export interface OrganizationSummary {
  id: string;
  name: string;
  slug: string;
  role: string;
  isDefault: boolean;
}

export interface OrganizationMemberResponse {
  id: string;
  userId: string;
  email: string | null;
  displayName: string | null;
  role: string;
  status: string;
  joinedAt: string | null;
  invitedAt: string | null;
}

export interface InvitationResponse {
  id: string;
  email: string;
  role: string;
  invitedBy: string;
  expiresAt: string;
  createdAt: string;
  expired: boolean;
}

export interface OrganizationDetailResponse {
  organization: OrganizationResponse;
  members: OrganizationMemberResponse[];
  pendingInvitationCount: number;
}

export interface CreateOrganizationRequest {
  name: string;
  slug?: string;
}

export interface UpdateOrganizationRequest {
  name?: string;
  slug?: string;
}

export interface InviteMemberRequest {
  email: string;
  role: 'owner' | 'member';
}

export interface UpdateMemberRoleRequest {
  role: 'owner' | 'member';
}

export interface TransferOwnershipRequest {
  newOwnerUserId: string;
}
