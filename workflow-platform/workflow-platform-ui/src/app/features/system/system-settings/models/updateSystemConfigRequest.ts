import { ConfigItem } from './configItem';


export interface UpdateSystemConfigRequest { 
    group?: string;
    configs?: Array<ConfigItem>;
    reason?: string;
    testConnectionBeforeSave?: boolean;
}

