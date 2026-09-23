import { ConnectionTestResult } from './connectionTestResult';


export interface SystemConfigResponse { 
    updatedKeys?: Array<string>;
    connectionTestResult?: ConnectionTestResult;
    updatedBy?: string;
    updatedAt?: string;
}

