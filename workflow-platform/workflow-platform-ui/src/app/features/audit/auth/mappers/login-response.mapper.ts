import { Injectable } from '@angular/core';
import {
    AvailableOrganization,
    SessionSnapshot,
    SessionUser,
} from '../../../../core/auth/session-user.model';
import { AuthenticationSessionResponse } from '../models';

export class LoginResponseContractError extends Error {
    readonly code = 'AUTH_RESPONSE_INVALID';

    constructor(message = 'Phản hồi đăng nhập không hợp lệ.') {
        super(message);
        this.name = 'LoginResponseContractError';
        Object.setPrototypeOf(this, LoginResponseContractError.prototype);
    }
}

@Injectable({
    providedIn: 'root',
})
export class LoginResponseMapper {
    toSession(response: AuthenticationSessionResponse): SessionSnapshot {
        if (!this.isObject(response)) {
            throw new LoginResponseContractError();
        }

        const accessToken = this.requireNonBlankString(response.accessToken, 'accessToken');
        const accessTokenExpiresAt = this.requireValidInstant(
            response.accessTokenExpiresAt,
            'accessTokenExpiresAt',
        );
        const userId = this.requireNonBlankString(response.userId, 'userId');
        const email = this.requireNonBlankString(response.email, 'email').toLowerCase();
        const displayName = this.requireNonBlankString(response.displayName, 'displayName');
        const organizationId = this.requireNonBlankString(
            response.organizationId,
            'organizationId',
        );
        const organizationName = this.requireNonBlankString(
            response.organizationName,
            'organizationName',
        );
        const roles = this.requireStringArray(response.roles, 'roles');
        const teamIds = this.requireStringArray(response.teamIds, 'teamIds');
        const availableOrganizations = this.requireAvailableOrganizations(
            response.availableOrganizations,
        );

        if (typeof response.mustChangePassword !== 'boolean') {
            throw new LoginResponseContractError(
                'Phản hồi đăng nhập thiếu trạng thái đổi mật khẩu.',
            );
        }

        const currentUser: SessionUser = {
            userId,
            email,
            displayName,
            organizationId,
            organizationName,
            roles,
            teamIds,
            mustChangePassword: response.mustChangePassword,
        };

        return {
            accessToken,
            accessTokenExpiresAt,
            currentUser,
            availableOrganizations,
            defaultEnvironmentName: response.defaultEnvironmentName,
        };
    }

    private requireAvailableOrganizations(value: unknown): readonly AvailableOrganization[] {
        if (!Array.isArray(value)) return Object.freeze([]);

        const normalized: AvailableOrganization[] = [];
        const seen = new Set<string>();

        for (const raw of value) {
            if (
                !raw ||
                typeof raw !== 'object' ||
                typeof (raw as AvailableOrganization).id !== 'string' ||
                typeof (raw as AvailableOrganization).name !== 'string' ||
                typeof (raw as AvailableOrganization).slug !== 'string' ||
                typeof (raw as AvailableOrganization).role !== 'string'
            ) {
                continue;
            }

            const org = raw as AvailableOrganization;
            const id = org.id.trim();
            if (id.length === 0 || seen.has(id)) continue;

            seen.add(id);
            normalized.push(
                Object.freeze({
                    id,
                    name: org.name.trim(),
                    slug: org.slug.trim(),
                    role: org.role.trim(),
                }),
            );
        }

        return Object.freeze(normalized);
    }

    private requireNonBlankString(value: unknown, fieldName: string): string {
        if (typeof value !== 'string' || value.trim().length === 0) {
            throw new LoginResponseContractError(
                `Phản hồi đăng nhập thiếu trường ${fieldName}.`,
            );
        }
        return value.trim();
    }

    private requireValidInstant(value: unknown, fieldName: string): string {
        const normalized = this.requireNonBlankString(value, fieldName);
        if (!Number.isFinite(Date.parse(normalized))) {
            throw new LoginResponseContractError(
                `Trường ${fieldName} không phải thời điểm hợp lệ.`,
            );
        }
        return normalized;
    }

    private requireStringArray(value: unknown, fieldName: string): readonly string[] {
        if (!Array.isArray(value)) {
            throw new LoginResponseContractError(
                `Trường ${fieldName} trong phản hồi đăng nhập không hợp lệ.`,
            );
        }

        const normalized: string[] = [];
        for (const item of value) {
            if (typeof item !== 'string' || item.trim().length === 0) {
                throw new LoginResponseContractError(
                    `Trường ${fieldName} chứa phần tử không hợp lệ.`,
                );
            }
            normalized.push(item.trim());
        }

        return Object.freeze(Array.from(new Set(normalized)));
    }

    private isObject(value: unknown): value is Record<string, unknown> {
        return value !== null && typeof value === 'object' && !Array.isArray(value);
    }
}