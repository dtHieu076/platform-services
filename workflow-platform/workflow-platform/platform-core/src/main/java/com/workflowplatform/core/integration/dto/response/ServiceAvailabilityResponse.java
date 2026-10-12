package com.workflowplatform.core.integration.dto.response;

public record ServiceAvailabilityResponse(String serviceId, boolean available, String reason) {

  public static ServiceAvailabilityResponse available(String serviceId) {
    return new ServiceAvailabilityResponse(serviceId, true, null);
  }

  public static ServiceAvailabilityResponse alreadyExists(String serviceId) {
    return new ServiceAvailabilityResponse(serviceId, false, "already_exists");
  }
}
