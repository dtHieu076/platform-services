export interface UpdateVariableRequest { 
    variableName?: string;
    newValue?: object;
    scopeElementInstanceKey?: number;
    reason?: string;
    confirm?: boolean;
}

