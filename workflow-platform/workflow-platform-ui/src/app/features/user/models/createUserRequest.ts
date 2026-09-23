export interface CreateUserRequest { 
    email?: string;
    displayName?: string;
    initialRoles?: Array<string>;
    password?: string;
}

