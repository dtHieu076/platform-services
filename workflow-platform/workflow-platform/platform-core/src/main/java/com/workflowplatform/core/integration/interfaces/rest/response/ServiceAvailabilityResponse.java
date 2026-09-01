package com.workflowplatform.core.integration.interfaces.rest.response;

public record ServiceAvailabilityResponse(
        boolean available,
        String serviceId,
        String message
) {
    public static ServiceAvailabilityResponse available(String serviceId) {
        return new ServiceAvailabilityResponse(true, serviceId, "Service ID khả dụng");
    }

    public static ServiceAvailabilityResponse duplicate(String serviceId) {
        return new ServiceAvailabilityResponse(false, serviceId, "Tên service đã tồn tại trên hệ thống");
    }
}
