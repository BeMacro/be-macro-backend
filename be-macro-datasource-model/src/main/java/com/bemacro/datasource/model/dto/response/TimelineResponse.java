package com.bemacro.datasource.model.dto.response;

import lombok.Builder;
import lombok.Value;

import java.time.LocalDate;
import java.util.List;

/**
 * Timeline response grouped by date
 */
@Value
@Builder
public class TimelineResponse {
    LocalDate date;
    List<HistoryResponse> events;
    int eventCount;
}
