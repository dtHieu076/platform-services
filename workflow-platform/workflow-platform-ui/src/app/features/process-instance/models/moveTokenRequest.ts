export interface MoveTokenRequest { 
    fromElementInstanceKey?: number;
    fromElementId?: string;
    toElementId?: string;
    cancelCurrentToken?: boolean;
    reason?: string;
    confirm?: boolean;
}

