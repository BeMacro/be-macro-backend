package com.bemacro.widgetexport.application.model;

import com.bemacro.widget.model.request.DateRange;
import com.bemacro.widget.model.request.SearchCriteria;
import com.bemacro.widget.model.request.SortCriteria;
import com.bemacro.widgetexport.domain.enums.ExportFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExportRequest {

    @NotNull(message = "analysisId is required")
    private UUID analysisId;

    @NotBlank(message = "widgetType is required")
    private String widgetType;

    @NotNull(message = "format is required")
    private ExportFormat format;

    private DateRange dateRange;
    private Map<String, Object> filters;
    private SortCriteria sort;
    private SearchCriteria search;

    /** Optional: only export these columns. null means all columns. */
    private List<String> selectedColumns;
}
