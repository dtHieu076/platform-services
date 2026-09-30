import {
    ServiceCommunicationMode,
    ServiceLoadLimits,
    ServiceTransportConfiguration,
} from './registerServiceRequest';

import {
    ServiceConnectionStatus,
    ServiceLifecycleStatus,
} from './serviceListItemResponse';

export interface ServiceResponse {
    id: string;
    serviceId: string;
    displayName: string;
    description: string;
    ownerTeamId: string;
    communicationMode: ServiceCommunicationMode;

    transportConfiguration:
    | ServiceTransportConfiguration
    | null;

    loadLimits: ServiceLoadLimits;

    lifecycleStatus: ServiceLifecycleStatus;
    connectionStatus: ServiceConnectionStatus;

    createdAt: string;
    updatedAt: string;
}

export interface ServiceAvailabilityResponse {
    available: boolean;
    serviceId: string;
    reason: string | null;
}