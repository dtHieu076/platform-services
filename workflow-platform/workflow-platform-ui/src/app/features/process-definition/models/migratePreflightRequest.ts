import { ElementMapping } from './elementMapping';


export interface MigratePreflightRequest { 
    targetVersion?: number;
    elementMapping?: Array<ElementMapping>;
}

