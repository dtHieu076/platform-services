export interface UserResponse { 
    id?: string;
    email?: string;
    displayName?: string;
    roles?: Array<string>;
    teamScopeIds?: Array<string>;
    disabled?: boolean;
    createdAt?: string;
    updatedAt?: string;
}

