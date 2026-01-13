package com.bemacro.datasource.model.dto.request;

import com.bemacro.datasource.model.enums.HistoryCategory;
import com.bemacro.datasource.model.enums.HistoryStatus;
import lombok.Data;

import java.time.Instant;

/**
 * Filter criteria for history/activity log queries
 */
@Data
public class HistoryFilterRequest {
    private HistoryCategory category;
    private HistoryStatus status;
    private String message;
    private String endpoint;
    private Instant startDate;
    private Instant endDate;
    private String sortBy = "occurredAt";
    private String sortDirection = "DESC";
    private int page = 0;
    private int size = 10;
}
