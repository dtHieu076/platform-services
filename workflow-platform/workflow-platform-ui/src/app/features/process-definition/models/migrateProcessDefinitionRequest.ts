import { ElementMapping } from './elementMapping';
import { InstanceFilter } from './instanceFilter';


export interface MigrateProcessDefinitionRequest { 
    targetVersion?: number;
    elementMapping?: Array<ElementMapping>;
    instanceFilter?: InstanceFilter;
}

