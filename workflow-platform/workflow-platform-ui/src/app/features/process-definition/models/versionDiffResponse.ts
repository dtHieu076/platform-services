import { SequenceFlowChange } from './sequenceFlowChange';
import { ElementInfo } from './elementInfo';
import { ModifiedElement } from './modifiedElement';


export interface VersionDiffResponse { 
    fromVersion?: number;
    toVersion?: number;
    addedElements?: Array<ElementInfo>;
    removedElements?: Array<ElementInfo>;
    modifiedElements?: Array<ModifiedElement>;
    sequenceFlowChanges?: Array<SequenceFlowChange>;
}

