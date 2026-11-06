package com.workflowplatform.core.selfhealing.service;

import com.workflowplatform.core.selfhealing.dto.request.ApproveCatalogSuggestionRequest;
import com.workflowplatform.core.selfhealing.dto.request.CreateErrorCatalogEntryRequest;
import com.workflowplatform.core.selfhealing.dto.request.ListCatalogRequest;
import com.workflowplatform.core.selfhealing.dto.request.UpdateErrorCatalogEntryRequest;
import com.workflowplatform.core.selfhealing.dto.response.CatalogSuggestionResponse;
import com.workflowplatform.core.selfhealing.dto.response.ErrorCatalogEntryResponse;
import java.util.List;
import java.util.UUID;

public interface ErrorCatalogService {

  ErrorCatalogEntryResponse create(
      UUID environmentId, CreateErrorCatalogEntryRequest request, UUID actorId);

  ErrorCatalogEntryResponse update(
      UUID environmentId, UUID entryId, UpdateErrorCatalogEntryRequest request, UUID actorId);

  void delete(UUID environmentId, UUID entryId, UUID actorId);

  ErrorCatalogEntryResponse detail(UUID environmentId, UUID entryId);

  PagedCatalog list(UUID environmentId, ListCatalogRequest request);

  List<CatalogSuggestionResponse> listSuggestions(UUID environmentId);

  ErrorCatalogEntryResponse approveSuggestion(
      UUID environmentId, UUID entryId, ApproveCatalogSuggestionRequest request, UUID actorId);

  ErrorCatalogEntryResponse rejectSuggestion(
      UUID environmentId, UUID entryId, ApproveCatalogSuggestionRequest request, UUID actorId);

  record PagedCatalog(
      List<ErrorCatalogEntryResponse> items, long totalItems, int page, int pageSize) {
    public PagedCatalog {
      items = items == null ? List.of() : List.copyOf(items);
    }
  }
}
