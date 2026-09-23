export interface VariableHistoryItem { 
    variableName?: string;
    oldValue?: object;
    newValue?: object;
    changeReason?: string;
    changedBy?: string;
    changedAt?: string;
}

