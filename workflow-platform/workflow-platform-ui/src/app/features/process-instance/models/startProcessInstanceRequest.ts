export interface StartProcessInstanceRequest { 
    processKey?: string;
    variables?: { [key: string]: object; };
    businessKey?: string;
    callerReference?: string;
}

