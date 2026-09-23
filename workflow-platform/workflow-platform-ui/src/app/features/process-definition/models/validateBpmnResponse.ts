import { ValidationIssue } from './validationIssue';


export interface ValidateBpmnResponse { 
    valid?: boolean;
    bpmnProcessId?: string;
    errors?: Array<ValidationIssue>;
    warnings?: Array<ValidationIssue>;
}

