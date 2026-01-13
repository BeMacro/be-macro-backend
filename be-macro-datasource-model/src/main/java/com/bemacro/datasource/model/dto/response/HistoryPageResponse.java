package com.bemacro.datasource.model.dto.response;

import lombok.Builder;
import lombok.Value;

import java.util.List;

/**
 * Paginated response wrapper for history entries
 */
@Value
@Builder
public class HistoryPageResponse {
    List<HistoryResponse> content;
    int page;
    int size;
    long totalElements;
    int totalPages;
    boolean hasNext;
    boolean hasPrevious;
}
