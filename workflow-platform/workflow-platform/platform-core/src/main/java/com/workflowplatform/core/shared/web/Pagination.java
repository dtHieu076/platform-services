package com.workflowplatform.core.shared.web;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Pagination {
  private int page;
  private int pageSize;
  private long totalItems;
  private int totalPages;
}
