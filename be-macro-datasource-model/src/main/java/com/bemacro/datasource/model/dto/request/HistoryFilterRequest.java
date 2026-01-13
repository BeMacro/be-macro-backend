package com.bemacro.datasource.model.dto.request;

import com.bemacro.common.filter.BaseFilterRequest;
import com.bemacro.datasource.model.enums.HistoryCategory;
import com.bemacro.datasource.model.enums.HistoryStatus;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.Instant;

/**
 * Filter request for DatasourceHistory queries.
 * Extends BaseFilterRequest for pagination and sorting.
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class HistoryFilterRequest extends BaseFilterRequest {

    private HistoryCategory category;
    private HistoryStatus status;
    private String message;
    private String endpoint;
    private Instant startDate;
    private Instant endDate;
    private Long minDuration;
    private Long maxDuration;

    public HistoryFilterRequest() {
        // Default sort by occurredAt DESC
        setSortBy("occurredAt");
        setSortDirection("DESC");
    }

    public boolean hasCategory() {
        return category != null && category != HistoryCategory.ALL;
    }

    public boolean hasStatus() {
        return status != null;
    }

    public boolean hasMessage() {
        return message != null && !message.isBlank();
    }

    public boolean hasEndpoint() {
        return endpoint != null && !endpoint.isBlank();
    }

    public boolean hasDateRange() {
        return startDate != null || endDate != null;
    }

    public boolean hasDurationRange() {
        return minDuration != null || maxDuration != null;
    }
}
